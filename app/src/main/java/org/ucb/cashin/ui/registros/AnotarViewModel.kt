package org.ucb.cashin.ui.registros

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.ucb.cashin.R
import org.ucb.cashin.data.CategoriaRepository
import org.ucb.cashin.data.PerfilRepository
import org.ucb.cashin.data.RegistroRepository
import org.ucb.cashin.data.TipoCambioRepository
import org.ucb.cashin.di.fabricaDe
import org.ucb.cashin.notificaciones.RecordatorioLocal
import org.ucb.cashin.prediccion.ResultadoVoz
import org.ucb.cashin.prediccion.interpretarVoz
import org.ucb.cashin.model.Categoria
import org.ucb.cashin.model.Cotizacion
import org.ucb.cashin.model.Divisa
import org.ucb.cashin.model.ErrorApp
import org.ucb.cashin.model.MedioPago
import org.ucb.cashin.model.NuevoRegistro
import org.ucb.cashin.model.Perfil
import org.ucb.cashin.model.RecompensaAnotar
import org.ucb.cashin.model.Registro
import org.ucb.cashin.model.TipoRegistro
import org.ucb.cashin.model.calcularRecompensa
import org.ucb.cashin.model.comoErrorApp
import org.ucb.cashin.util.Formato
import java.math.BigDecimal

/** Todo lo que la pantalla Anotar (o Editar) necesita para dibujarse. */
data class AnotarUiState(
    val esEdicion: Boolean = false,
    val tipo: TipoRegistro = TipoRegistro.GASTO,
    val monto: String = "",
    val categorias: List<Categoria> = emptyList(),
    val categoriaId: String? = null,
    /** Empieza vacío a propósito: el usuario tiene que elegir el medio de pago. */
    val medioPago: MedioPago? = null,
    val nota: String = "",
    val cargandoRegistro: Boolean = false,
    val errorRegistro: ErrorApp? = null,
    val cargandoCategorias: Boolean = true,
    val errorCategorias: ErrorApp? = null,
    @StringRes val errorMonto: Int? = null,
    @StringRes val errorCategoria: Int? = null,
    @StringRes val errorMedioPago: Int? = null,
    val error: ErrorApp? = null,
    val cargando: Boolean = false,
    val eliminando: Boolean = false,
    val guardado: Boolean = false,
    val eliminado: Boolean = false,
    /** Lo ganado con una anotación nueva; null al corregir una que ya existía. */
    val recompensa: RecompensaAnotar? = null,
    /** Lo último que se dictó por voz; null si no se usó la voz. */
    val voz: VozAnotar? = null,
    /** Monedas del selector además de Bs: las favoritas del perfil (hasta 2). Vacío → no hay selector. */
    val monedas: List<Divisa> = emptyList(),
    /** Moneda en la que se escribe el monto; null = bolivianos. */
    val moneda: Divisa? = null,
    val cotizacion: Cotizacion? = null,
    val cargandoCotizacion: Boolean = false,
    /** No se pudo traer el tipo de cambio y no hay ninguno guardado. */
    val sinCotizacion: Boolean = false,
) {
    /** Lo que se guardará en Bs si el monto está en otra moneda; null si está en Bs o falta algo. */
    val montoEnBs: BigDecimal?
        get() {
            val divisa = moneda ?: return null
            val valor = Formato.parsearMonto(monto)?.takeIf { it.signum() > 0 } ?: return null
            return cotizacion?.aBolivianos(valor, divisa)
        }
}

/**
 * Lo que la voz llenó en el formulario. Cada bandera "porVoz" se apaga cuando el usuario
 * cambia ese campo a mano (y con ella la insignia "por voz").
 */
data class VozAnotar(
    val resultado: ResultadoVoz,
    val montoPorVoz: Boolean,
    val categoriaPorVoz: Boolean,
    val medioPorVoz: Boolean,
    /** Sube en cada dictado, para volver a resaltar los campos. */
    val vez: Int,
)

/**
 * Llena el formulario con lo que se entendió de la voz. Solo llena: no guarda nada
 * (para eso el usuario revisa y toca Guardar). Si cambia el tipo, se parte de un formulario vacío,
 * igual que al tocar Gasto | Ingreso a mano. Lo que no se escuchó queda como estaba.
 */
internal fun AnotarUiState.conVoz(resultado: ResultadoVoz): AnotarUiState {
    val base = if (resultado.tipo != tipo) {
        copy(tipo = resultado.tipo, monto = "", categorias = emptyList(), categoriaId = null, medioPago = null, nota = "")
    } else {
        this
    }
    return base.copy(
        monto = resultado.monto?.let(::montoComoTexto) ?: base.monto,
        categoriaId = resultado.categoriaId ?: base.categoriaId,
        medioPago = resultado.medioPago ?: base.medioPago,
        nota = resultado.nota.ifBlank { base.nota }.take(AnotarViewModel.MAX_NOTA),
        errorMonto = if (resultado.monto != null) null else base.errorMonto,
        errorCategoria = if (resultado.categoriaId != null) null else base.errorCategoria,
        errorMedioPago = if (resultado.medioPago != null) null else base.errorMedioPago,
        error = null,
        voz = VozAnotar(
            resultado = resultado,
            montoPorVoz = resultado.monto != null,
            categoriaPorVoz = resultado.categoriaId != null,
            medioPorVoz = resultado.medioPago != null,
            vez = (voz?.vez ?: 0) + 1,
        ),
    )
}

/** 20.50 → "20,5": el monto como se escribe en el campo, con coma como en el resto de la app. */
internal fun montoComoTexto(monto: BigDecimal): String =
    monto.stripTrailingZeros().toPlainString().replace('.', ',')

/**
 * HU-06 / HU-07: anotar un gasto o un ingreso en pocos segundos.
 * HU-08: con un [registroId], el mismo formulario sirve para corregir o borrar esa anotación.
 */
class AnotarViewModel(
    private val registroRepository: RegistroRepository,
    private val categoriaRepository: CategoriaRepository,
    private val perfilRepository: PerfilRepository,
    private val registroId: String? = null,
    /** Recordatorio diario: se le avisa que hoy ya se anotó (para no recordar de más). */
    private val recordatorio: RecordatorioLocal? = null,
    /** Monedas favoritas: tipo de cambio del día. Sin él, solo se anota en Bs. */
    private val tipoCambioRepository: TipoCambioRepository? = null,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        AnotarUiState(esEdicion = registroId != null, cargandoRegistro = registroId != null),
    )
    val uiState: StateFlow<AnotarUiState> = _uiState.asStateFlow()

    private var cargaDeCategorias: Job? = null

    /** En modo edición: la anotación tal como estaba antes de cambiarla. */
    private var original: Registro? = null

    init {
        if (registroId != null) cargarRegistro() else cargarCategorias()
        // Las monedas se cargan desde la pantalla (cargarMonedas), cada vez que se entra.
    }

    /**
     * Trae las monedas favoritas del perfil y el tipo de cambio del día. Se llama cada vez que
     * se entra a Anotar, por si se cambiaron las favoritas en el Perfil (el tipo de cambio se
     * pide a la API como máximo una vez al día).
     */
    fun cargarMonedas() {
        if (tipoCambioRepository == null) return
        viewModelScope.launch {
            val favoritas = perfilRepository.obtener().getOrNull()
                ?.let { Divisa.favoritasDe(it.monedasFavoritas) }
                ?: Divisa.POR_DEFECTO
            _uiState.update { estado ->
                // Al editar, la moneda de la anotación siempre está disponible aunque ya no sea favorita.
                val monedas = (favoritas + listOfNotNull(estado.moneda)).distinct()
                estado.copy(monedas = monedas)
            }
            cargarCotizacion()
        }
    }

    /** Pide el tipo de cambio (o lo toma del teléfono). "Reintentar" llama aquí. */
    fun cargarCotizacion() {
        val repositorio = tipoCambioRepository ?: return
        if (_uiState.value.cargandoCotizacion) return
        viewModelScope.launch {
            _uiState.update { it.copy(cargandoCotizacion = true) }
            repositorio.obtener()
                .onSuccess { cotizacion -> _uiState.update { it.copy(cotizacion = cotizacion, cargandoCotizacion = false, sinCotizacion = false) } }
                .onFailure {
                    _uiState.update { estado ->
                        // Sin ningún tipo de cambio no se puede anotar en otra moneda: vuelve a Bs.
                        estado.copy(cargandoCotizacion = false, sinCotizacion = estado.cotizacion == null, moneda = if (estado.cotizacion == null && !estado.esEdicion) null else estado.moneda)
                    }
                }
        }
    }

    /** Bs (null) o una de las favoritas. El número escrito se mantiene; solo cambia en qué moneda está. */
    fun onMonedaCambio(divisa: Divisa?) {
        _uiState.update { it.copy(moneda = divisa, errorMonto = null, error = null) }
        if (divisa != null && _uiState.value.cotizacion == null) cargarCotizacion()
    }

    /** Modo edición: trae la anotación y llena el formulario con sus datos. */
    fun cargarRegistro() {
        val id = registroId ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(cargandoRegistro = true, errorRegistro = null) }
            registroRepository.obtener(id)
                .onSuccess { registro ->
                    original = registro
                    // Si se anotó en otra moneda, se edita en esa moneda (ej. "$us 20", no "Bs 241,20").
                    val divisa = Divisa.desdeCodigo(registro.monedaOriginal)
                    val montoOriginal = registro.montoOriginal.takeIf { divisa != null }
                    _uiState.update {
                        it.copy(
                            cargandoRegistro = false,
                            tipo = registro.tipo,
                            monto = montoParaEditar(montoOriginal ?: registro.monto),
                            moneda = if (montoOriginal != null) divisa else null,
                            monedas = if (montoOriginal != null) (it.monedas + listOfNotNull(divisa)).distinct() else it.monedas,
                            categoriaId = registro.categoriaId,
                            medioPago = registro.medioPago,
                            nota = registro.nota.orEmpty(),
                        )
                    }
                    cargarCategorias()
                }
                .onFailure { e -> _uiState.update { it.copy(cargandoRegistro = false, errorRegistro = e.comoErrorApp()) } }
        }
    }

    /** Trae las categorías del tipo elegido. Si el usuario cambia de tipo, se olvida la carga anterior. */
    fun cargarCategorias() {
        val tipo = _uiState.value.tipo
        cargaDeCategorias?.cancel()
        cargaDeCategorias = viewModelScope.launch {
            _uiState.update { it.copy(cargandoCategorias = true, errorCategorias = null) }
            categoriaRepository.listar(tipo)
                .onSuccess { lista -> _uiState.update { it.copy(categorias = lista, cargandoCategorias = false) } }
                .onFailure { e -> _uiState.update { it.copy(cargandoCategorias = false, errorCategorias = e.comoErrorApp()) } }
        }
    }

    /**
     * Al pasar de Gasto a Ingreso (o al revés) el formulario vuelve a quedar vacío:
     * lo que se escribió para un gasto no tiene por qué servir para un ingreso.
     */
    fun onTipoCambio(tipo: TipoRegistro) {
        if (tipo == _uiState.value.tipo) return
        _uiState.update {
            it.copy(
                tipo = tipo,
                monto = "",
                categorias = emptyList(),
                categoriaId = null,
                medioPago = null,
                nota = "",
                errorMonto = null,
                errorCategoria = null,
                errorMedioPago = null,
                error = null,
                voz = null,
            )
        }
        cargarCategorias()
    }

    fun onMontoCambio(valor: String) =
        _uiState.update {
            it.copy(
                monto = valor, errorMonto = null, error = null,
                voz = it.voz?.copy(montoPorVoz = it.voz.montoPorVoz && valor == it.monto),
            )
        }

    fun onCategoriaElegida(categoria: Categoria) =
        _uiState.update {
            it.copy(
                categoriaId = categoria.id, errorCategoria = null, error = null,
                voz = it.voz?.copy(categoriaPorVoz = it.voz.categoriaPorVoz && categoria.id == it.categoriaId),
            )
        }

    fun onMedioPagoCambio(medioPago: MedioPago) =
        _uiState.update {
            it.copy(
                medioPago = medioPago, errorMedioPago = null, error = null,
                voz = it.voz?.copy(medioPorVoz = it.voz.medioPorVoz && medioPago == it.medioPago),
            )
        }

    /**
     * "Dictar con voz": interpreta la frase con las categorías del usuario (de los dos tipos,
     * para poder deducir si es gasto o ingreso) y solo LLENA el formulario. Nunca guarda.
     */
    fun aplicarVoz(frase: String) {
        val inicial = _uiState.value
        if (inicial.esEdicion || inicial.cargando || frase.isBlank()) return
        viewModelScope.launch {
            // Si no se pueden traer todas, se usan las del tipo que ya está en pantalla.
            val todas = categoriaRepository.listarTodas().getOrNull()
            val actual = _uiState.value
            val resultado = interpretarVoz(frase, actual.tipo, todas ?: actual.categorias)
            val cambiaTipo = resultado.tipo != actual.tipo
            // La voz entiende montos en bolivianos: si dictó un monto, el selector vuelve a Bs.
            _uiState.update { it.conVoz(resultado).let { lleno -> if (resultado.monto != null) lleno.copy(moneda = null) else lleno } }
            if (cambiaTipo) cargarCategorias()
        }
    }

    /** La nota no puede pasar de 200 caracteres, igual que en la base de datos. */
    fun onNotaCambio(valor: String) =
        _uiState.update { it.copy(nota = valor.take(MAX_NOTA)) }

    /**
     * Revisa el formulario y, si está bien, guarda la anotación nueva o los cambios.
     * Son obligatorios: monto mayor a 0, categoría y medio de pago. Si falta algo,
     * se marcan todos los campos que faltan a la vez (no uno por uno).
     */
    fun guardar() {
        val estado = _uiState.value
        if (estado.cargando || estado.eliminando) return

        val monto = Formato.parsearMonto(estado.monto)?.takeIf { it.signum() > 0 }
        val categoriaId = estado.categoriaId
        val medioPago = estado.medioPago
        if (monto == null || categoriaId == null || medioPago == null) {
            _uiState.update {
                it.copy(
                    errorMonto = if (monto == null) R.string.validacion_monto else null,
                    errorCategoria = if (categoriaId == null) R.string.validacion_categoria else null,
                    errorMedioPago = if (medioPago == null) R.string.validacion_medio_pago else null,
                )
            }
            return
        }

        val anterior = original
        if (estado.esEdicion && anterior == null) return

        // En otra moneda: se guarda el monto en Bs y, aparte, la moneda y el monto que se escribieron.
        val divisa = estado.moneda
        val montoBs = when {
            divisa == null -> monto
            // Al corregir otra cosa (categoría, nota...) no se vuelve a convertir con el tipo de cambio de hoy.
            anterior != null && anterior.monedaOriginal == divisa.codigo && anterior.montoOriginal?.compareTo(monto) == 0 -> anterior.monto
            else -> estado.cotizacion?.aBolivianos(monto, divisa)
        }
        if (montoBs == null || montoBs.signum() <= 0) {
            _uiState.update {
                it.copy(errorMonto = if (montoBs == null) R.string.monedas_sin_tipo_cambio else R.string.monedas_monto_muy_chico)
            }
            return
        }

        val datos = NuevoRegistro(
            categoriaId = categoriaId,
            tipo = estado.tipo,
            monto = montoBs,
            medioPago = medioPago,
            nota = estado.nota.trim().ifBlank { null },
            monedaOriginal = divisa?.codigo,
            montoOriginal = if (divisa != null) monto else null,
        )
        val quitarMonedaOriginal = divisa == null && anterior?.monedaOriginal != null

        viewModelScope.launch {
            _uiState.update { it.copy(cargando = true, error = null) }
            // El perfil de antes permite saber cuánto XP y racha dio esta anotación.
            val perfilAntes = if (anterior == null) perfilRepository.obtener().getOrNull() else null
            val resultado = if (anterior == null) {
                registroRepository.crear(datos)
            } else {
                // Al corregir se mantiene la fecha original: la anotación no se mueve a "ahora".
                registroRepository.actualizar(
                    id = anterior.id,
                    cambios = datos.copy(fechaHora = anterior.fechaHora, planificadoId = anterior.planificadoId),
                    quitarMonedaOriginal = quitarMonedaOriginal,
                )
            }
            resultado
                .onSuccess { _ ->
                    val recompensa = if (anterior == null) recompensaDeEstaAnotacion(perfilAntes, estado.tipo) else null
                    if (anterior == null) recordatorio?.let { it.conocer(Formato.hoy(), recompensa?.racha ?: it.racha) }
                    _uiState.update { it.copy(cargando = false, guardado = true, recompensa = recompensa) }
                }
                .onFailure { e -> _uiState.update { it.copy(cargando = false, error = e.comoErrorApp()) } }
        }
    }

    /** Modo edición: borra la anotación (la pantalla ya pidió confirmación). */
    fun eliminar() {
        val id = registroId ?: return
        if (_uiState.value.eliminando || _uiState.value.cargando) return
        viewModelScope.launch {
            _uiState.update { it.copy(eliminando = true, error = null) }
            registroRepository.eliminar(id)
                .onSuccess { _ -> _uiState.update { it.copy(eliminando = false, eliminado = true) } }
                .onFailure { e -> _uiState.update { it.copy(eliminando = false, error = e.comoErrorApp()) } }
        }
    }

    /**
     * Deja el formulario vacío para la siguiente anotación, manteniendo el tipo y sus categorías.
     * El medio de pago también vuelve a vacío: en cada anotación se elige de nuevo.
     */
    fun limpiarFormulario() =
        _uiState.update {
            AnotarUiState(
                esEdicion = it.esEdicion,
                tipo = it.tipo,
                categorias = it.categorias,
                cargandoCategorias = it.cargandoCategorias,
                errorCategorias = it.errorCategorias,
                // Las monedas y el tipo de cambio siguen; la siguiente anotación empieza en Bs.
                monedas = it.monedas,
                cotizacion = it.cotizacion,
                sinCotizacion = it.sinCotizacion,
            )
        }

    private suspend fun recompensaDeEstaAnotacion(antes: Perfil?, tipo: TipoRegistro): RecompensaAnotar =
        calcularRecompensa(
            antes = antes,
            despues = perfilRepository.obtener().getOrNull(),
            hoy = Formato.hoy(),
            tipo = tipo,
            ganoXp = ganoXpConEsteRegistro(),
        )

    /** La base de datos solo da XP a las 5 primeras anotaciones del día. */
    private suspend fun ganoXpConEsteRegistro(): Boolean =
        registroRepository.contarCreadosHoy()
            .map { cantidad -> cantidad <= MAX_REGISTROS_CON_XP }
            .getOrDefault(false)

    /** 20.50 → "20,5": el monto como se escribe en el campo, con coma como en el resto de la app. */
    private fun montoParaEditar(monto: BigDecimal): String =
        monto.stripTrailingZeros().toPlainString().replace('.', ',')

    companion object {
        const val MAX_NOTA = 200
        private const val MAX_REGISTROS_CON_XP = 5

        /** Sin id: anotar algo nuevo. Con id: editar esa anotación. */
        fun fabrica(registroId: String? = null) =
            fabricaDe {
                AnotarViewModel(
                    it.registroRepository, it.categoriaRepository, it.perfilRepository, registroId, it.recordatorio,
                    it.tipoCambioRepository,
                )
            }
    }
}