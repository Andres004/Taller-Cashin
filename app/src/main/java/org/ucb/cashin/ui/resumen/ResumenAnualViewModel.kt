package org.ucb.cashin.ui.resumen

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.ucb.cashin.data.CategoriaRepository
import org.ucb.cashin.data.DesafioRepository
import org.ucb.cashin.data.DeudaRepository
import org.ucb.cashin.data.MetaRepository
import org.ucb.cashin.data.PerfilRepository
import org.ucb.cashin.data.PlanificadoRepository
import org.ucb.cashin.data.PreferenciasCuenta
import org.ucb.cashin.data.RegistroRepository
import org.ucb.cashin.data.ResumenRepository
import org.ucb.cashin.di.fabricaDe
import org.ucb.cashin.model.ErrorApp
import org.ucb.cashin.model.EstadoMeta
import org.ucb.cashin.model.TipoRegistro
import org.ucb.cashin.model.comoErrorApp
import org.ucb.cashin.prediccion.DatosResumen
import org.ucb.cashin.prediccion.ResumenAnual
import org.ucb.cashin.prediccion.anioDelResumen
import org.ucb.cashin.prediccion.desglosarGastos
import org.ucb.cashin.prediccion.elegirMetaPrincipal
import org.ucb.cashin.prediccion.resumirAnio
import org.ucb.cashin.util.Formato
import java.time.LocalDate

/** Lo que necesitan las historias de "Tu 2026 con Cashin". */
data class ResumenAnualUiState(
    val cargando: Boolean = true,
    val error: ErrorApp? = null,
    val resumen: ResumenAnual? = null,
    /** Es la primera vez que abre el resumen de este año (en este teléfono). */
    val primeraVez: Boolean = false,
)

/**
 * "Tu 2026 con Cashin": lee lo que la persona ya anotó en el año y le pide al motor
 * ([resumirAnio]) las historias. Solo LEE: no guarda nada.
 * Sin anotaciones no hay resumen (error con "Reintentar"); si algo secundario falla,
 * se arma con lo que haya y esa historia se salta.
 * Lo único que guarda es, en el teléfono, que ya se abrió este año (para la bienvenida de la intro).
 */
class ResumenAnualViewModel(
    private val perfilRepository: PerfilRepository,
    private val registroRepository: RegistroRepository,
    private val categoriaRepository: CategoriaRepository,
    private val resumenRepository: ResumenRepository,
    private val metaRepository: MetaRepository,
    private val desafioRepository: DesafioRepository,
    private val deudaRepository: DeudaRepository,
    private val planificadoRepository: PlanificadoRepository,
    private val preferencias: PreferenciasCuenta,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ResumenAnualUiState())
    val uiState: StateFlow<ResumenAnualUiState> = _uiState.asStateFlow()

    init {
        cargar()
    }

    fun cargar() {
        viewModelScope.launch {
            _uiState.update { it.copy(cargando = true, error = null) }
            val hoy = Formato.hoy()
            val desde = LocalDate.of(anioDelResumen(hoy), 1, 1)

            // Todo se lee a la vez; lo único obligatorio son las anotaciones.
            val registros = async { registroRepository.listarDesde(desde) }
            val perfil = async { perfilRepository.obtener() }
            val estadisticas = async { perfilRepository.estadisticas() }
            val categorias = async { categoriaRepository.listarTodas() }
            val meses = async { resumenRepository.historialMensual() }
            val metas = async { metaRepository.listarAvances() }
            val ahorros = async { metaRepository.listarAhorrosDesde(desde) }
            val desafios = async { desafioRepository.listarHistorial() }
            val deudas = async { deudaRepository.listar() }
            val planificados = async { planificadoRepository.listar() }

            val anotaciones = registros.await().getOrElse { e ->
                _uiState.update { it.copy(cargando = false, error = e.comoErrorApp()) }
                return@launch
            }
            val datosPerfil = perfil.await().getOrNull()
            val numeros = estadisticas.await().getOrNull()
            val avances = metas.await().getOrDefault(emptyList())
            val historial = meses.await().getOrDefault(emptyList())
            val listaPlanificados = planificados.await().getOrDefault(emptyList())

            // Para "Lo que viene": la misma estimación de la meta en curso que muestra Metas.
            // Solo hace falta si hay una meta en curso; se lee en paralelo, como lo demás.
            val metaEnCurso = elegirMetaPrincipal(avances)
            val aportes = metaEnCurso?.let { meta -> async { metaRepository.listarAportes(meta.metaId) } }
            val gastoPorCategoria = metaEnCurso?.let { async { resumenRepository.gastoPorCategoria() } }
            val importancias = metaEnCurso?.let { async { categoriaRepository.listarConArchivadas(TipoRegistro.GASTO) } }
            val desglose = if (gastoPorCategoria != null && importancias != null) {
                desglosarGastos(
                    planificados = listaPlanificados,
                    gastoPorCategoria = gastoPorCategoria.await().getOrDefault(emptyList()),
                    importancias = importancias.await().getOrDefault(emptyList()).associate { c -> c.id to c.importancia },
                    hoy = hoy,
                )
            } else {
                null
            }

            val resumen = resumirAnio(
                DatosResumen(
                    hoy = hoy,
                    nombre = datosPerfil?.nombre.orEmpty(),
                    moneda = datosPerfil?.moneda?.name ?: "BOB",
                    nivel = datosPerfil?.nivel ?: 1,
                    xp = datosPerfil?.xp ?: 0,
                    rachaVigente = datosPerfil?.rachaVigente(hoy) ?: 0,
                    diasUsando = numeros?.diasUsando,
                    // Las metas no guardan cuándo se lograron: se cuentan las completadas.
                    metasLogradas = maxOf(numeros?.metasLogradas ?: 0, avances.count { it.estado == EstadoMeta.COMPLETADA }),
                    registros = anotaciones,
                    categorias = categorias.await().getOrDefault(emptyList()),
                    meses = historial,
                    metas = avances,
                    ahorros = ahorros.await().getOrDefault(emptyList()),
                    desafios = desafios.await().getOrDefault(emptyList()),
                    deudas = deudas.await().getOrDefault(emptyList()),
                    creadoEn = datosPerfil?.creadoEn,
                    planificados = listaPlanificados,
                    aportesMetaEnCurso = aportes?.await()?.getOrDefault(emptyList()).orEmpty(),
                    desglose = desglose,
                ),
            )
            val primeraVez = datosPerfil?.id?.let { id ->
                !preferencias.resumenAnualVisto(id, resumen.anio).also { visto ->
                    if (!visto) preferencias.marcarResumenAnualVisto(id, resumen.anio)
                }
            } ?: false
            // Al reintentar no se pierde la bienvenida: si ya era la primera vez, lo sigue siendo.
            _uiState.update { it.copy(cargando = false, error = null, resumen = resumen, primeraVez = it.primeraVez || primeraVez) }
        }
    }

    companion object {
        val Factory = fabricaDe {
            ResumenAnualViewModel(
                it.perfilRepository, it.registroRepository, it.categoriaRepository, it.resumenRepository,
                it.metaRepository, it.desafioRepository, it.deudaRepository, it.planificadoRepository, it.preferenciasCuenta,
            )
        }
    }
}
