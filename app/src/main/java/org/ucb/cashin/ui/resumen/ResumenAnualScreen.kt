package org.ucb.cashin.ui.resumen

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import org.ucb.cashin.prediccion.Historia
import org.ucb.cashin.prediccion.ResumenAnual
import org.ucb.cashin.ui.components.RecursoCashi
import org.ucb.cashin.ui.components.EstadoCargando
import org.ucb.cashin.ui.components.EstadoError
import org.ucb.cashin.ui.components.mensaje
import org.ucb.cashin.ui.theme.CashinTheme
import org.ucb.cashin.ui.theme.Crema
import org.ucb.cashin.ui.theme.VerdeOscuro

/** Alto de las barras y del encabezado (logo, título y X) debajo de la barra de estado. */
private val ALTO_ENCABEZADO = 76.dp

/** Cuánto hay que deslizar hacia abajo para cerrar. */
private val DESLIZAR_PARA_CERRAR = 120.dp

/**
 * "Tu 2026 con Cashin": el resumen del año en historias a pantalla completa.
 * Tocar a la derecha avanza, a la izquierda retrocede, mantener pausa y deslizar hacia abajo cierra.
 */
@Composable
fun ResumenAnualScreen(
    onCerrar: () -> Unit,
    viewModel: ResumenAnualViewModel = viewModel(factory = ResumenAnualViewModel.Factory),
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()
    BackHandler(onBack = onCerrar)

    val resumen = estado.resumen
    when {
        resumen != null -> HistoriasDelAnio(resumen = resumen, onCerrar = onCerrar, primeraVez = estado.primeraVez)
        estado.error != null -> Box(modifier = Modifier.fillMaxSize().background(Crema).safeDrawingPadding()) {
            EstadoError(mensaje = estado.error?.mensaje().orEmpty(), onReintentar = viewModel::cargar)
            EncabezadoHistoria(anio = 0, color = Historia.CATEGORIAS.colorTexto(), onCerrar = onCerrar, conTitulo = false)
        }
        else -> Box(modifier = Modifier.fillMaxSize().background(Crema)) { EstadoCargando() }
    }
}

/** Solo dibuja: las historias del [resumen], con sus barras, gestos y avance automático. */
@Composable
fun HistoriasDelAnio(resumen: ResumenAnual, onCerrar: () -> Unit, indiceInicial: Int = 0, primeraVez: Boolean = false) {
    val historias = resumen.historias
    var indice by rememberSaveable { mutableIntStateOf(indiceInicial.coerceIn(0, historias.lastIndex)) }
    var pausado by remember { mutableStateOf(false) }
    val historia = historias[indice]
    val enVistaPrevia = LocalInspectionMode.current
    val hapticos = LocalHapticFeedback.current

    fun irA(nuevo: Int) {
        val destino = nuevo.coerceIn(0, historias.lastIndex)
        if (destino != indice) {
            hapticos.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            indice = destino
        }
    }

    // La barra de la historia actual se llena en ~6 s; al llenarse pasa sola a la siguiente.
    // La última (compartir) se queda quieta para que se pueda usar sin apuro.
    val progreso = remember(indice) { Animatable(0f) }
    LaunchedEffect(indice, pausado) {
        if (pausado || enVistaPrevia) return@LaunchedEffect
        val restante = ((1f - progreso.value) * MS_POR_HISTORIA).toInt()
        progreso.animateTo(1f, tween(restante, easing = LinearEasing))
        if (indice < historias.lastIndex) indice++
    }

    BarraDeEstadoSegun(historia)

    // Deslizar hacia abajo para cerrar: la historia sigue al dedo y vuelve si no alcanza.
    val densidad = LocalDensity.current
    val umbral = with(densidad) { DESLIZAR_PARA_CERRAR.toPx() }
    var arrastre by remember { mutableFloatStateOf(0f) }
    val regreso = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val desplazamiento = if (regreso.isRunning) regreso.value else arrastre

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(animateColorAsState(historia.fondo(), tween(350), label = "fondo").value)
            .graphicsLayer {
                translationY = desplazamiento
                val escala = 1f - (desplazamiento / size.height).coerceIn(0f, 1f) * 0.08f
                scaleX = escala
                scaleY = escala
            },
    ) {
        // Capa de toques DEBAJO del contenido: los botones de cada historia la tapan y no avanzan por error.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(historias.size) {
                    detectTapGestures(
                        onPress = {
                            pausado = true
                            tryAwaitRelease()
                            pausado = false
                        },
                        onLongPress = { },
                        onTap = { toque -> if (toque.x > size.width * 0.3f) irA(indice + 1) else irA(indice - 1) },
                    )
                }
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragStart = { pausado = true },
                        onDragEnd = {
                            pausado = false
                            if (arrastre > umbral) {
                                onCerrar()
                            } else {
                                val desde = arrastre
                                arrastre = 0f
                                scope.launch {
                                    regreso.snapTo(desde)
                                    regreso.animateTo(0f, tween(220))
                                }
                            }
                        },
                        onDragCancel = {
                            pausado = false
                            arrastre = 0f
                        },
                        onVerticalDrag = { cambio, dy ->
                            cambio.consume()
                            arrastre = (arrastre + dy).coerceAtLeast(0f)
                        },
                    )
                },
        )

        AnimatedContent(
            targetState = indice,
            transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(180)) },
            label = "historia",
        ) { actual ->
            MarcoHistoria(
                historia = historias[actual],
                anio = resumen.anio,
                total = historias.size,
                actual = actual,
                progreso = { if (actual == indice) progreso.value else 1f },
                onCerrar = onCerrar,
                conFondo = false,
            ) { relleno ->
                ContenidoHistoria(
                    historia = historias[actual],
                    resumen = resumen,
                    relleno = relleno,
                    primeraVez = primeraVez,
                    posesPrevias = posesAnteriores(resumen, actual, primeraVez),
                    onSiguiente = { irA(actual + 1) },
                    onVerDeNuevo = { irA(0) },
                    onCerrar = onCerrar,
                )
            }
        }
    }
}

@Composable
private fun ContenidoHistoria(
    historia: Historia,
    resumen: ResumenAnual,
    relleno: PaddingValues,
    primeraVez: Boolean,
    posesPrevias: Set<RecursoCashi>,
    onSiguiente: () -> Unit,
    onVerDeNuevo: () -> Unit,
    onCerrar: () -> Unit,
) {
    when (historia) {
        Historia.INTRO -> HistoriaIntro(resumen, relleno, onEmpezar = onSiguiente, primeraVez = primeraVez)
        Historia.ANOTACIONES -> resumen.anotaciones?.let { HistoriaAnotacionesDelAnio(it, relleno) }
        Historia.MOMENTO -> resumen.momento?.let { HistoriaMomentoDelAnio(it, resumen.moneda, relleno) }
        Historia.RACHA -> resumen.racha?.let { HistoriaRachaDelAnio(it, resumen.anio, relleno) }
        Historia.CATEGORIAS -> resumen.categorias?.let { HistoriaCategoriasDelAnio(it, resumen.moneda, relleno, posesPrevias) }
        Historia.RECORDS -> resumen.records?.let { HistoriaRecordsDelAnio(it, resumen.moneda, relleno) }
        Historia.MESES -> resumen.meses?.let { HistoriaMesesDelAnio(it, resumen.moneda, relleno) }
        Historia.INGRESOS -> resumen.ingresos?.let { HistoriaIngresosDelAnio(it, resumen.moneda, resumen.anio, relleno) }
        Historia.METAS -> resumen.metas?.let { HistoriaMetasDelAnio(it, resumen.moneda, relleno) }
        Historia.LOGROS -> resumen.logros?.let { HistoriaLogrosDelAnio(it, resumen.anio, relleno, posesPrevias) }
        Historia.USO -> resumen.uso?.let { HistoriaUsoDelAnio(it, resumen.anio, relleno) }
        Historia.FUTURO -> resumen.futuro?.let { HistoriaFuturoDelAnio(it, resumen.moneda, resumen.anio, relleno) }
        Historia.PERSONALIDAD -> HistoriaPersonalidad(resumen, relleno, posesPrevias)
        Historia.COMPARTIR -> HistoriaCompartir(resumen, relleno, onVerDeNuevo = onVerDeNuevo)
        Historia.MUY_POCO -> HistoriaMuyPoco(resumen, relleno, onCerrar = onCerrar)
    }
}

/**
 * El marco de cada historia: su fondo de borde a borde, las barras, el logo con el título y la X.
 * [contenido] recibe cuánto dejar libre arriba (barras) y abajo (barra de navegación del sistema).
 */
@Composable
internal fun MarcoHistoria(
    historia: Historia,
    anio: Int,
    total: Int,
    actual: Int,
    progreso: () -> Float,
    onCerrar: () -> Unit,
    conFondo: Boolean = true,
    contenido: @Composable (PaddingValues) -> Unit,
) {
    val arriba = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val abajo = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val color = historia.colorTexto()
    Box(modifier = Modifier.fillMaxSize().then(if (conFondo) Modifier.background(historia.fondo()) else Modifier)) {
        contenido(PaddingValues(top = arriba + ALTO_ENCABEZADO, bottom = abajo + 20.dp))
        Column(
            modifier = Modifier
                .statusBarsPadding()
                .padding(start = 16.dp, end = 4.dp, top = 10.dp),
        ) {
            BarrasHistorias(
                total = total,
                actual = actual,
                progreso = progreso,
                color = if (historia.esOscura()) color else VerdeOscuro,
                modifier = Modifier.padding(end = 12.dp),
            )
            EncabezadoHistoria(anio = anio, color = color, onCerrar = onCerrar, modifier = Modifier.padding(top = 4.dp))
        }
    }
}

/** Íconos de la barra de estado claros sobre fondos oscuros y oscuros sobre claros; al salir se restauran. */
@Composable
private fun BarraDeEstadoSegun(historia: Historia) {
    val vista = LocalView.current
    val ventana = (vista.context as? Activity)?.window ?: return
    val oscura = historia.esOscura()
    DisposableEffect(oscura) {
        val control = WindowCompat.getInsetsController(ventana, vista)
        val antes = control.isAppearanceLightStatusBars
        control.isAppearanceLightStatusBars = !oscura
        onDispose { control.isAppearanceLightStatusBars = antes }
    }
}

@Preview(name = "Contenedor · Intro", widthDp = 390, heightDp = 844)
@Composable
private fun HistoriasPreview() = CashinTheme {
    HistoriasDelAnio(resumen = resumenDeEjemplo, onCerrar = {})
}

@Preview(name = "Contenedor · Muy poco", widthDp = 390, heightDp = 844)
@Composable
private fun HistoriasMuyPocoPreview() = CashinTheme {
    HistoriasDelAnio(resumen = resumenMuyPocoDeEjemplo, onCerrar = {})
}
