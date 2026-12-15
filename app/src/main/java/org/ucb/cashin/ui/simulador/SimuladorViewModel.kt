package org.ucb.cashin.ui.simulador

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.ucb.cashin.R
import org.ucb.cashin.data.CategoriaRepository
import org.ucb.cashin.data.MetaRepository
import org.ucb.cashin.data.PerfilRepository
import org.ucb.cashin.data.PlanificadoRepository
import org.ucb.cashin.data.ResumenRepository
import org.ucb.cashin.di.fabricaDe
import org.ucb.cashin.model.AvanceMeta
import org.ucb.cashin.model.ErrorApp
import org.ucb.cashin.model.comoErrorApp
import org.ucb.cashin.prediccion.Confianza
import org.ucb.cashin.prediccion.FuenteAhorro
import org.ucb.cashin.prediccion.SimulacionCompra
import org.ucb.cashin.prediccion.construirSerie
import org.ucb.cashin.prediccion.elegirMetaPrincipal
import org.ucb.cashin.prediccion.estimarMeta
import org.ucb.cashin.prediccion.pronosticarSiguienteMes
import org.ucb.cashin.prediccion.proyectarMesActual
import org.ucb.cashin.prediccion.simularCompra
import org.ucb.cashin.ui.metas.cargarDatosPlan
import org.ucb.cashin.util.Formato
import java.math.BigDecimal
import java.time.LocalDate

/** Todo lo que la pantalla "¿Me lo puedo permitir?" necesita para dibujarse. */
data class SimuladorUiState(
    val cargando: Boolean = true,
    val error: ErrorApp? = null,

    // Formulario
    val nombreCompra: String = "",
    val precio: String = "",
    @StringRes val errorPrecio: Int? = null,

    // Tarjeta "Tu mes según tu historial"
    val moneda: String = "BOB",
    /** Lo que suele recibir en un mes; null si todavía no se sabe. */
    val ingresoEsperado: BigDecimal? = null,
    /** Cómo terminará el gasto de este mes al ritmo actual. */
    val proyeccionMes: BigDecimal = BigDecimal.ZERO,
    /** Lo que ya entró este mes (si es más que lo esperado, se usa esto). */
    val ingresosDelMes: BigDecimal = BigDecimal.ZERO,

    // Tarjeta de la meta
    val metaPrincipal: AvanceMeta? = null,
    /** Cuánto ahorra al mes para su meta principal; null si todavía no se sabe. */
    val ahorroMensual: BigDecimal? = null,

    /** El resultado del cálculo; null mientras se llena el formulario. */
    val resultado: SimulacionCompra? = null,
    val hoy: LocalDate = Formato.hoy(),
) {
    /** Lo que sobraría este mes sin comprar nada; null si no se conocen sus ingresos. */
    val sobranteDelMes: BigDecimal?
        get() = ingresoEsperado?.let { it.max(ingresosDelMes) - proyeccionMes }
}

/**
 * "¿Me lo puedo permitir?": junta los datos reales de la persona (historial, gasto del mes,
 * meta principal y su ritmo de ahorro) y le pide al motor ([simularCompra]) el veredicto.
 * No guarda nada: es solo una simulación.
 */
class SimuladorViewModel(
    private val perfilRepository: PerfilRepository,
    private val resumenRepository: ResumenRepository,
    private val planificadoRepository: PlanificadoRepository,
    private val categoriaRepository: CategoriaRepository,
    private val metaRepository: MetaRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SimuladorUiState())
    val uiState: StateFlow<SimuladorUiState> = _uiState.asStateFlow()

    init {
        cargar()
    }

    /** Lee lo que el motor necesita. Si algo secundario falla, se calcula con lo que haya. */
    fun cargar() {
        viewModelScope.launch {
            _uiState.update { it.copy(cargando = true, error = null) }

            val totales = resumenRepository.totalesDelMes().getOrElse { e ->
                _uiState.update { it.copy(cargando = false, error = e.comoErrorApp()) }
                return@launch
            }
            val historial = resumenRepository.historialMensual().getOrDefault(emptyList())
            val moneda = perfilRepository.obtener().getOrNull()?.moneda?.name ?: "BOB"
            val hoy = Formato.hoy()

            // Lo mismo que muestra Inicio: pronóstico del mes y cómo terminará al ritmo actual.
            val pronosticoMes = pronosticarSiguienteMes(construirSerie(historial, hoy) { it.totalGastos })
            val proyeccion = proyectarMesActual(totales?.totalGastos ?: BigDecimal.ZERO, hoy, pronosticoMes)

            // Pronósticos de ingresos y gastos, y los pagos fijos, para el ritmo de ahorro de la meta.
            val datos = cargarDatosPlan(
                resumenRepository, planificadoRepository, categoriaRepository,
                historial = historial,
            )
            val ingresoEsperado = datos.ingresos.esperado
                .takeIf { datos.ingresos.confianza != Confianza.SIN_DATOS && it.signum() > 0 }

            val meta = metaRepository.listarAvances().getOrNull()?.let(::elegirMetaPrincipal)
            val ahorroMensual = meta?.let { m ->
                val aportes = metaRepository.listarAportes(m.metaId).getOrDefault(emptyList())
                val estimacion = estimarMeta(m, aportes, datos.ingresos, datos.gastos, hoy, datos.desglose)
                estimacion.ahorroMensual.takeIf { estimacion.fuente != FuenteAhorro.SIN_DATOS }
            }

            _uiState.update {
                it.copy(
                    cargando = false,
                    moneda = moneda,
                    ingresoEsperado = ingresoEsperado,
                    proyeccionMes = proyeccion,
                    ingresosDelMes = totales?.totalIngresos ?: BigDecimal.ZERO,
                    metaPrincipal = meta,
                    ahorroMensual = ahorroMensual,
                    hoy = hoy,
                )
            }
        }
    }

    fun onNombreCambio(valor: String) =
        _uiState.update { it.copy(nombreCompra = valor.take(MAX_NOMBRE)) }

    fun onPrecioCambio(valor: String) =
        _uiState.update { it.copy(precio = valor, errorPrecio = null) }

    /** Revisa el precio y le pide el veredicto al motor. */
    fun calcular() {
        val estado = _uiState.value
        if (estado.cargando) return

        val precio = Formato.parsearMonto(estado.precio)?.takeIf { it.signum() > 0 }
        if (precio == null) {
            _uiState.update { it.copy(errorPrecio = R.string.validacion_monto) }
            return
        }

        val resultado = simularCompra(
            precio = precio,
            ingresoEsperado = estado.ingresoEsperado,
            ingresosDelMes = estado.ingresosDelMes,
            proyeccionDelMes = estado.proyeccionMes,
            meta = estado.metaPrincipal,
            ahorroMensual = estado.ahorroMensual,
            hoy = estado.hoy,
        )
        _uiState.update { it.copy(resultado = resultado) }
    }

    /** Vuelve al formulario con lo que ya escribió, para probar otro precio. */
    fun probarOtroPrecio() = _uiState.update { it.copy(resultado = null) }

    companion object {
        const val MAX_NOMBRE = 40

        val Factory = fabricaDe {
            SimuladorViewModel(
                it.perfilRepository, it.resumenRepository, it.planificadoRepository,
                it.categoriaRepository, it.metaRepository,
            )
        }
    }
}