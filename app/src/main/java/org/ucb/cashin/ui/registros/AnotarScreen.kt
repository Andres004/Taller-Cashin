package org.ucb.cashin.ui.registros

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import kotlinx.coroutines.delay
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import org.ucb.cashin.R
import org.ucb.cashin.model.Categoria
import org.ucb.cashin.model.MedioPago
import org.ucb.cashin.model.RecompensaAnotar
import org.ucb.cashin.model.TipoRegistro
import org.ucb.cashin.ui.components.AvatarBurbuja
import org.ucb.cashin.ui.components.CashinBoton
import org.ucb.cashin.ui.components.CashinCampoMonto
import org.ucb.cashin.ui.components.CashinCampoTexto
import org.ucb.cashin.ui.components.CashinTopBar
import org.ucb.cashin.ui.components.Emocion
import org.ucb.cashin.ui.components.EstadoCargando
import org.ucb.cashin.ui.components.EstadoError
import org.ucb.cashin.ui.components.RecursoCashi
import org.ucb.cashin.ui.components.SelectorCategoria
import org.ucb.cashin.ui.components.VarianteBoton
import org.ucb.cashin.ui.components.mensaje
import org.ucb.cashin.ui.theme.CashinColores
import org.ucb.cashin.ui.theme.CashinTheme
import org.ucb.cashin.ui.theme.Espacio
import org.ucb.cashin.ui.theme.VerdeClaro

/**
 * HU-06 / HU-07: anotar un gasto o un ingreso.
 * HU-08: con un [registroId] abre la misma pantalla para corregir o borrar esa anotación.
 * Anotar rápido (widget, burbuja y atajos): la misma pantalla dentro de una hoja, con una X
 * ([onCerrar]), el tipo ya elegido ([tipoInicial]) y, si se pide, dictando desde el inicio.
 */
@Composable
fun AnotarScreen(
    onGuardado: (recompensa: RecompensaAnotar?) -> Unit,
    registroId: String? = null,
    onEliminado: () -> Unit = {},
    onAtras: (() -> Unit)? = null,
    onCerrar: (() -> Unit)? = null,
    tipoInicial: TipoRegistro? = null,
    dictarAlAbrir: Boolean = false,
    viewModel: AnotarViewModel = viewModel(factory = AnotarViewModel.fabrica(registroId)),
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()
    var dictando by remember { mutableStateOf(dictarAlAbrir) }

    // Solo la primera vez: si se vuelve a crear la pantalla, se respeta lo que ya eligió.
    var tipoAplicado by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!tipoAplicado) {
            tipoInicial?.let(viewModel::onTipoCambio)
            tipoAplicado = true
        }
    }

    // Cuando se guarda: limpia el formulario y avisa a quien abrió la pantalla.
    LaunchedEffect(estado.guardado) {
        if (estado.guardado) {
            val recompensa = estado.recompensa
            viewModel.limpiarFormulario()
            onGuardado(recompensa)
        }
    }

    LaunchedEffect(estado.eliminado) {
        if (estado.eliminado) onEliminado()
    }

    AnotarContenido(
        estado = estado,
        onTipoCambio = viewModel::onTipoCambio,
        onMontoCambio = viewModel::onMontoCambio,
        onCategoriaElegida = viewModel::onCategoriaElegida,
        onMedioPagoCambio = viewModel::onMedioPagoCambio,
        onNotaCambio = viewModel::onNotaCambio,
        onGuardar = viewModel::guardar,
        onEliminar = viewModel::eliminar,
        onReintentarCategorias = viewModel::cargarCategorias,
        onReintentarRegistro = viewModel::cargarRegistro,
        onAtras = onAtras,
        onDictarVoz = { dictando = true },
        onCerrar = onCerrar,
    )

    // "Dictar con voz": la frase solo llena el formulario; se guarda al tocar Guardar.
    DictadoPorVoz(
        abierto = dictando,
        onFrase = viewModel::aplicarVoz,
        onCerrar = { dictando = false },
    )
}

/** Solo dibuja el formulario. Se puede previsualizar sin Supabase. */
@Composable
fun AnotarContenido(
    estado: AnotarUiState,
    onTipoCambio: (TipoRegistro) -> Unit,
    onMontoCambio: (String) -> Unit,
    onCategoriaElegida: (Categoria) -> Unit,
    onMedioPagoCambio: (MedioPago) -> Unit,
    onNotaCambio: (String) -> Unit,
    onGuardar: () -> Unit,
    onEliminar: () -> Unit,
    onReintentarCategorias: () -> Unit,
    onReintentarRegistro: () -> Unit,
    onAtras: (() -> Unit)?,
    onDictarVoz: () -> Unit = {},
    /** Anotar rápido: muestra una X arriba a la derecha para cerrar la hoja. */
    onCerrar: (() -> Unit)? = null,
) {
    val foco = LocalFocusManager.current
    var confirmarEliminar by rememberSaveable { mutableStateOf(false) }
    val ocupado = estado.cargando || estado.eliminando
    val voz = estado.voz
    val faltas = estado.faltasVoz()
    val resalte = rememberResalteVoz(voz?.vez)

    Column(modifier = Modifier.fillMaxSize()) {
        CashinTopBar(
            titulo = stringResource(if (estado.esEdicion) R.string.anotar_editar_titulo else R.string.nav_anotar),
            onAtras = onAtras,
            acciones = {
                if (onCerrar != null) {
                    IconButton(onClick = onCerrar) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.accion_cerrar),
                            tint = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                }
            },
        )

        when {
            estado.cargandoRegistro -> EstadoCargando()

            estado.errorRegistro != null -> EstadoError(
                mensaje = estado.errorRegistro.mensaje(),
                onReintentar = onReintentarRegistro,
            )

            else -> Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .imePadding()
                    .padding(horizontal = Espacio.pantalla, vertical = Espacio.s),
                verticalArrangement = Arrangement.spacedBy(Espacio.l),
            ) {
                // Lo que aparece y desaparece con la voz va junto a su vecino, con el espacio
                // adentro de la animación: así no queda un hueco cuando está oculto.
                if (!estado.esEdicion) {
                    Column {
                        AnimatedVisibility(visible = voz != null, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
                            Box(Modifier.padding(bottom = Espacio.m)) {
                                PastillaFrase(frase = voz?.resultado?.frase.orEmpty(), onRepetir = onDictarVoz, habilitado = !ocupado)
                            }
                        }
                        if (voz != null) CashiDeVoz(estado, voz) else GuiaDeCashi(estado)
                    }
                }

                Column {
                    SelectorTipo(tipo = estado.tipo, onTipoCambio = onTipoCambio, habilitado = !ocupado)
                    if (!estado.esEdicion) {
                        AnimatedVisibility(visible = voz == null, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
                            Box(Modifier.padding(top = Espacio.m)) {
                                BotonDictarVoz(onClick = onDictarVoz, habilitado = !ocupado)
                            }
                        }
                    }
                }

                CashinCampoMonto(
                    valor = estado.monto,
                    onValorCambio = onMontoCambio,
                    etiqueta = stringResource(R.string.anotar_monto),
                    error = estado.errorMonto?.let { stringResource(it) }
                        ?: if (faltas.monto) stringResource(R.string.voz_falta_monto) else null,
                    colorMonto = colorDelTipo(estado.tipo),
                    habilitado = !ocupado,
                    resalte = if (voz?.montoPorVoz == true) resalte else 0f,
                    grosorBordeError = if (faltas.monto) 2.dp else 1.5.dp,
                    insignia = { InsigniaPorVoz(visible = voz?.montoPorVoz == true) },
                )

                Column {
                    EtiquetaSeccion(texto = stringResource(R.string.anotar_categoria), porVoz = voz?.categoriaPorVoz == true)
                    SeccionCategorias(
                        estado = estado,
                        onCategoriaElegida = onCategoriaElegida,
                        onReintentar = onReintentarCategorias,
                        habilitado = !ocupado,
                        resalte = if (voz?.categoriaPorVoz == true) resalte else 0f,
                        conErrorVoz = faltas.categoria,
                    )
                    (estado.errorCategoria ?: if (faltas.categoria) R.string.voz_falta_categoria else null)
                        ?.let { MensajeError(texto = stringResource(it)) }
                }

                Column {
                    EtiquetaSeccion(texto = stringResource(R.string.anotar_medio_pago), porVoz = voz?.medioPorVoz == true)
                    SelectorMedioPago(
                        medioPago = estado.medioPago,
                        onMedioPagoCambio = onMedioPagoCambio,
                        conError = estado.errorMedioPago != null || faltas.medio,
                        habilitado = !ocupado,
                        resalte = if (voz?.medioPorVoz == true) resalte else 0f,
                    )
                    (estado.errorMedioPago ?: if (faltas.medio) R.string.voz_falta_medio else null)
                        ?.let { MensajeError(texto = stringResource(it)) }
                }

                CashinCampoTexto(
                    etiqueta = stringResource(R.string.anotar_nota),
                    valor = estado.nota,
                    onValorCambio = onNotaCambio,
                    placeholder = stringResource(R.string.anotar_nota_ejemplo),
                    accionIme = ImeAction.Done,
                    onAccionIme = { foco.clearFocus() },
                    habilitado = !ocupado,
                )

                estado.error?.let { MensajeError(texto = it.mensaje()) }

                Column(verticalArrangement = Arrangement.spacedBy(Espacio.s)) {
                    CashinBoton(
                        texto = stringResource(if (estado.esEdicion) R.string.anotar_guardar_cambios else R.string.anotar_guardar),
                        onClick = onGuardar,
                        cargando = estado.cargando,
                        habilitado = !estado.eliminando,
                    )
                    if (estado.esEdicion) {
                        CashinBoton(
                            texto = stringResource(R.string.anotar_eliminar),
                            onClick = { confirmarEliminar = true },
                            variante = VarianteBoton.PELIGRO,
                            icono = Icons.Outlined.Delete,
                            cargando = estado.eliminando,
                            habilitado = !estado.cargando,
                        )
                    }
                }
            }
        }
    }

    if (confirmarEliminar) {
        AlertDialog(
            onDismissRequest = { confirmarEliminar = false },
            title = { Text(stringResource(R.string.anotar_eliminar_titulo)) },
            text = { Text(stringResource(R.string.anotar_eliminar_mensaje)) },
            confirmButton = {
                TextButton(onClick = { confirmarEliminar = false; onEliminar() }) {
                    Text(stringResource(R.string.anotar_eliminar), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmarEliminar = false }) { Text(stringResource(R.string.accion_cancelar)) }
            },
            containerColor = MaterialTheme.colorScheme.background,
        )
    }
}

/** Cashi acompaña el formulario: pide lo que falta y celebra cuando ya se puede guardar. */
@Composable
private fun GuiaDeCashi(estado: AnotarUiState) {
    val esGasto = estado.tipo == TipoRegistro.GASTO
    val (mensaje, emocion) = when {
        estado.monto.isBlank() -> R.string.voz_cashi_saludo to Emocion.FELIZ
        estado.categoriaId == null ->
            (if (esGasto) R.string.anotar_cashi_categoria_gasto else R.string.anotar_cashi_categoria_ingreso) to Emocion.FELIZ
        estado.medioPago == null -> R.string.anotar_cashi_medio to Emocion.FELIZ
        else -> R.string.anotar_cashi_listo to Emocion.CELEBRANDO
    }
    AvatarBurbuja(
        mensaje = stringResource(mensaje),
        emocion = emocion,
        recurso = if (emocion == Emocion.CELEBRANDO) RecursoCashi.XP else emocion.recurso,
        tamanoAvatar = 56.dp,
    )
}

/**
 * Resalte de los campos llenados por voz, de 0 a 1: aparece rápido, se mantiene
 * unos segundos y se desvanece suave. Vuelve a empezar con cada dictado ([vez]).
 */
@Composable
private fun rememberResalteVoz(vez: Int?): Float {
    val resalte = remember { Animatable(if (vez != null) 1f else 0f) }
    LaunchedEffect(vez) {
        if (vez == null) {
            resalte.snapTo(0f)
            return@LaunchedEffect
        }
        resalte.snapTo(0f)
        resalte.animateTo(1f, tween(durationMillis = 350))
        delay(2600)
        resalte.animateTo(0f, tween(durationMillis = 1400))
    }
    return resalte.value
}

/** Rojo para gastos y verde para ingresos, igual que en el historial. */
@Composable
private fun colorDelTipo(tipo: TipoRegistro): Color =
    if (tipo == TipoRegistro.GASTO) CashinColores.gasto else CashinColores.ingreso

/**
 * "Gasto | Ingreso" como una píldora con dos mitades. La mitad elegida se pinta
 * del color de su tipo (rojo o verde) con el texto en blanco.
 */
@Composable
private fun SelectorTipo(tipo: TipoRegistro, onTipoCambio: (TipoRegistro) -> Unit, habilitado: Boolean) {
    val pildora = RoundedCornerShape(50)
    Surface(
        shape = pildora,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .padding(4.dp)
                .selectableGroup(),
        ) {
            TipoRegistro.entries.forEach { opcion ->
                val elegido = opcion == tipo
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(pildora)
                        .background(if (elegido) colorDelTipo(opcion) else Color.Transparent)
                        .selectable(
                            selected = elegido,
                            enabled = habilitado,
                            role = Role.RadioButton,
                            onClick = { onTipoCambio(opcion) },
                        ),
                ) {
                    Text(
                        text = stringResource(opcion.etiqueta()),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (elegido) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/** Grilla de categorías, o lo que corresponda mientras carga, si falla o si no hay ninguna. */
@Composable
private fun SeccionCategorias(
    estado: AnotarUiState,
    onCategoriaElegida: (Categoria) -> Unit,
    onReintentar: () -> Unit,
    habilitado: Boolean,
    resalte: Float = 0f,
    conErrorVoz: Boolean = false,
) {
    when {
        estado.cargandoCategorias -> Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = Espacio.m),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }

        estado.errorCategorias != null -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
            MensajeError(texto = estado.errorCategorias.mensaje())
            CashinBoton(
                texto = stringResource(R.string.estado_reintentar),
                onClick = onReintentar,
                variante = VarianteBoton.TEXTO,
            )
        }

        estado.categorias.isEmpty() -> Text(
            text = stringResource(R.string.anotar_sin_categorias_mensaje),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        else -> SelectorCategoria(
            categorias = estado.categorias,
            seleccionadaId = estado.categoriaId,
            onSeleccionar = onCategoriaElegida,
            conError = estado.errorCategoria != null || conErrorVoz,
            habilitado = habilitado,
            resalte = resalte,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/**
 * Efectivo, QR, Tarjeta, Transferencia u Otro. Ninguno viene marcado: el usuario
 * tiene que tocar uno. Con [conError] = true los bordes se pintan de rojo.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SelectorMedioPago(
    medioPago: MedioPago?,
    onMedioPagoCambio: (MedioPago) -> Unit,
    conError: Boolean,
    habilitado: Boolean,
    resalte: Float = 0f,
) {
    FlowRow(
        modifier = Modifier.selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(Espacio.s),
        verticalArrangement = Arrangement.spacedBy(Espacio.xs),
    ) {
        MedioPago.entries.forEach { opcion ->
            val elegido = opcion == medioPago
            FilterChip(
                selected = elegido,
                onClick = { onMedioPagoCambio(opcion) },
                enabled = habilitado,
                label = { Text(stringResource(opcion.etiqueta())) },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    selectedContainerColor = lerp(MaterialTheme.colorScheme.primaryContainer, VerdeClaro, resalte),
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = habilitado,
                    selected = elegido,
                    borderColor = if (conError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline,
                    selectedBorderColor = MaterialTheme.colorScheme.primary,
                    selectedBorderWidth = lerp(1.dp, 2.dp, resalte),
                ),
            )
        }
    }
}

/** Título pequeño sobre cada sección, con el mismo estilo que las etiquetas de los campos de texto. */
@Composable
private fun EtiquetaSeccion(texto: String, porVoz: Boolean = false) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Espacio.s),
        modifier = Modifier.padding(start = 12.dp, bottom = 6.dp),
    ) {
        Text(
            text = texto,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        InsigniaPorVoz(visible = porVoz)
    }
}

@Composable
private fun MensajeError(texto: String) {
    Text(
        text = texto,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.error,
        modifier = Modifier.padding(start = 12.dp, top = 4.dp),
    )
}

@StringRes
private fun TipoRegistro.etiqueta(): Int = when (this) {
    TipoRegistro.GASTO -> R.string.anotar_tipo_gasto
    TipoRegistro.INGRESO -> R.string.anotar_tipo_ingreso
}

@StringRes
private fun MedioPago.etiqueta(): Int = when (this) {
    MedioPago.EFECTIVO -> R.string.anotar_medio_efectivo
    MedioPago.QR -> R.string.anotar_medio_qr
    MedioPago.TARJETA -> R.string.anotar_medio_tarjeta
    MedioPago.TRANSFERENCIA -> R.string.anotar_medio_transferencia
    MedioPago.OTRO -> R.string.anotar_medio_otro
}

private val categoriasDeEjemplo = listOf(
    Categoria(id = "1", nombre = "Alimentación", tipo = TipoRegistro.GASTO, icono = "restaurant", color = "#E08A2C"),
    Categoria(id = "2", nombre = "Transporte", tipo = TipoRegistro.GASTO, icono = "bus", color = "#1F6E8C"),
    Categoria(id = "3", nombre = "Vivienda", tipo = TipoRegistro.GASTO, icono = "home", color = "#2E7D32"),
    Categoria(id = "4", nombre = "Salud", tipo = TipoRegistro.GASTO, icono = "health", color = "#D4829C"),
    Categoria(id = "5", nombre = "Educación", tipo = TipoRegistro.GASTO, icono = "school", color = "#1F6E8C"),
)

@Preview(showBackground = true, backgroundColor = 0xFFFCF7EA, heightDp = 900)
@Composable
private fun AnotarConErroresPreview() = CashinTheme {
    AnotarContenido(
        estado = AnotarUiState(
            categorias = categoriasDeEjemplo,
            cargandoCategorias = false,
            errorMonto = R.string.validacion_monto,
            errorCategoria = R.string.validacion_categoria,
            errorMedioPago = R.string.validacion_medio_pago,
        ),
        onTipoCambio = {}, onMontoCambio = {}, onCategoriaElegida = {}, onMedioPagoCambio = {},
        onNotaCambio = {}, onGuardar = {}, onEliminar = {}, onReintentarCategorias = {},
        onReintentarRegistro = {}, onAtras = null,
    )
}

@Preview(showBackground = true, backgroundColor = 0xFFFCF7EA, heightDp = 900)
@Composable
private fun EditarPreview() = CashinTheme {
    AnotarContenido(
        estado = AnotarUiState(
            esEdicion = true,
            monto = "20",
            categorias = categoriasDeEjemplo,
            categoriaId = "1",
            medioPago = MedioPago.QR,
            nota = "Almuerzo",
            cargandoCategorias = false,
        ),
        onTipoCambio = {}, onMontoCambio = {}, onCategoriaElegida = {}, onMedioPagoCambio = {},
        onNotaCambio = {}, onGuardar = {}, onEliminar = {}, onReintentarCategorias = {},
        onReintentarRegistro = {}, onAtras = {},
    )
}