package org.ucb.cashin.ui.resumen

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.ucb.cashin.ui.components.ImagenCashi
import org.ucb.cashin.ui.components.RecursoCashi

/*
 * El lienzo de cada historia, como un cuadro del video de Cashin: las medidas salen del espacio
 * que de verdad queda libre (crecen en pantallas altas y se achican en las bajas), el fondo va
 * lleno de formas de borde a borde y Cashi es el protagonista con su halo.
 */

/** Las tres pantallas en las que se revisa cada historia: chica (Samsung), normal y alta. */
@Preview(name = "360×740", widthDp = 360, heightDp = 740)
@Preview(name = "390×844", widthDp = 390, heightDp = 844)
@Preview(name = "412×915", widthDp = 412, heightDp = 915)
internal annotation class VistasHistoria

/** Alto libre de referencia (una pantalla de ~800 dp con barras): ahí la escala es 1. */
private const val ALTO_REFERENCIA = 700f

/** Lo que queda libre entre el encabezado de la historia y la barra de navegación. */
@Immutable
internal class Espacio(val ancho: Dp, val alto: Dp) {
    /** Crece con el alto: 0,82 en un Samsung chico, ~1,17 en una pantalla de 915 dp. */
    val escala: Float = (alto.value / ALTO_REFERENCIA).coerceIn(0.82f, 1.22f)

    /** Margen a los lados: 16 dp en teléfonos angostos, 20 dp en el resto. */
    val margen: Dp = if (ancho < 380.dp) 16.dp else 20.dp

    /** Pantalla baja: algunas cosas secundarias se juntan. */
    val chica: Boolean = alto < 620.dp

    fun dp(base: Float): Dp = (base * escala).dp
    fun sp(base: Float): TextUnit = (base * escala).sp

    /** Cashi entre el 35 % y el 45 % del alto, según cuánto contenido acompañe. */
    fun cashi(fraccion: Float = 0.4f): Dp = alto * fraccion.coerceIn(0.2f, 0.45f)
}

/** Mide el espacio libre de la historia y se lo pasa a [contenido]. */
@Composable
internal fun HistoriaConEspacio(relleno: PaddingValues, contenido: @Composable BoxScope.(Espacio) -> Unit) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val alto = maxHeight - relleno.calculateTopPadding() - relleno.calculateBottomPadding()
        contenido(Espacio(maxWidth, alto))
    }
}

/** La columna de contenido de una historia: dentro de las barras y con los márgenes del [espacio]. */
@Composable
internal fun ColumnaHistoria(
    relleno: PaddingValues,
    espacio: Espacio,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(espacio.dp(10f)),
    contenido: @Composable ColumnScope.() -> Unit,
) {
    Column(
        horizontalAlignment = horizontalAlignment,
        verticalArrangement = verticalArrangement,
        modifier = Modifier
            .fillMaxSize()
            .padding(relleno)
            .padding(start = espacio.margen, end = espacio.margen, top = 4.dp, bottom = 6.dp),
        content = contenido,
    )
}

/**
 * Fondo vivo de borde a borde: círculos grandes recortados por los bordes, ondas abajo,
 * destellos a los costados, confeti por toda la pantalla y una [marca] gigante muy tenue.
 * Todo es tenue y va detrás: nunca tapa un texto.
 */
@Composable
internal fun FondoVivo(
    acento: Color,
    colorMarca: Color,
    marca: String? = null,
    /** De 0 (arriba) a 1 (abajo): dónde va la marca de agua. */
    alturaMarca: Float = 0.62f,
    ondas: Boolean = true,
    confeti: Boolean = true,
    destellos: Color = acento,
) {
    val enVistaPrevia = LocalInspectionMode.current
    val transicion = rememberInfiniteTransition(label = "fondo")
    val brillo by transicion.animateFloat(0.35f, 1f, infiniteRepeatable(tween(1400), RepeatMode.Reverse), label = "brillo")
    val alfaDestello = if (enVistaPrevia) 0.8f else brillo
    Box(modifier = Modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawCircle(acento.copy(alpha = 0.10f), radius = w * 0.56f, center = Offset(w * 1.04f, h * 0.13f))
            drawCircle(acento.copy(alpha = 0.07f), radius = w * 0.42f, center = Offset(-w * 0.1f, h * 0.5f))
            drawCircle(acento.copy(alpha = 0.08f), radius = w * 0.3f, center = Offset(w * 0.92f, h * 0.76f))
            if (ondas) {
                onda(acento.copy(alpha = 0.12f), y = h * 0.86f, subida = 0.05f)
                onda(acento.copy(alpha = 0.10f), y = h * 0.93f, subida = -0.04f)
            }
            // Destellos de cuatro puntas, pegados a los costados para no quedar detrás del texto.
            listOf(
                Triple(0.06f, 0.30f, 1f), Triple(0.95f, 0.42f, 0.8f), Triple(0.05f, 0.68f, 0.7f),
                Triple(0.94f, 0.88f, 1f), Triple(0.5f, 0.985f, 0.6f),
            ).forEachIndexed { i, (x, y, escala) ->
                val alfa = ((alfaDestello + i * 0.23f) % 1f).coerceAtLeast(0.3f) * 0.55f
                destello(destellos.copy(alpha = alfa), Offset(w * x, h * y), 9.dp.toPx() * escala)
            }
        }
        if (confeti) ConfetiSuave(cantidad = 18, alfa = 0.45f)
        marca?.let {
            MarcaDeAgua(
                texto = it,
                color = colorMarca,
                modifier = Modifier.align(BiasAlignment(0f, alturaMarca * 2 - 1)),
            )
        }
    }
}

/**
 * Un texto gigante y muy tenue, de borde a borde (como "2026" detrás del video).
 * Va solo detrás de zonas sin texto (Cashi) o del número héroe, nunca detrás de un párrafo.
 */
@Composable
internal fun MarcaDeAgua(texto: String, color: Color, modifier: Modifier = Modifier) {
    TextoQueEntra(
        texto = texto,
        textoFinal = texto,
        estilo = estiloGigante(420.sp),
        color = color.copy(alpha = 0.06f),
        alineacion = TextAlign.Center,
        modifier = modifier.fillMaxWidth(),
    )
}

/**
 * Cashi protagonista sobre círculos concéntricos que laten. Ocupa todo el lugar que le den
 * (por ejemplo una zona con weight), sin pasar de [maximo].
 */
@Composable
internal fun CashiConHalo(
    pose: RecursoCashi,
    colorHalo: Color,
    modifier: Modifier = Modifier,
    maximo: Dp = Dp.Unspecified,
    /** Qué parte del círculo ocupa Cashi. */
    proporcion: Float = 0.9f,
) {
    val enVistaPrevia = LocalInspectionMode.current
    val transicion = rememberInfiniteTransition(label = "halo")
    val pulso by transicion.animateFloat(0f, 1f, infiniteRepeatable(tween(1600), RepeatMode.Reverse), label = "pulso")
    val latido = if (enVistaPrevia) 0.5f else pulso
    BoxWithConstraints(contentAlignment = Alignment.Center, modifier = modifier) {
        val disponible = minOf(maxWidth, maxHeight)
        val lado = if (maximo != Dp.Unspecified) minOf(disponible, maximo) else disponible
        Canvas(modifier = Modifier.size(lado)) {
            val r = size.minDimension / 2
            drawCircle(colorHalo.copy(alpha = 0.08f + latido * 0.05f), radius = r * 1.06f)
            drawCircle(colorHalo.copy(alpha = 0.13f + latido * 0.06f), radius = r * 0.84f)
            drawCircle(colorHalo.copy(alpha = 0.20f + latido * 0.08f), radius = r * 0.6f)
        }
        ImagenCashi(pose, contentDescription = null, modifier = Modifier.size(lado * proporcion))
    }
}

private fun DrawScope.onda(color: Color, y: Float, subida: Float) {
    val w = size.width
    val camino = Path().apply {
        moveTo(0f, y)
        cubicTo(w * 0.3f, y - w * subida, w * 0.62f, y + w * subida * 1.2f, w, y - w * subida * 0.4f)
        lineTo(w, size.height)
        lineTo(0f, size.height)
        close()
    }
    drawPath(camino, color)
}

/** Estrella de cuatro puntas. */
private fun DrawScope.destello(color: Color, centro: Offset, radio: Float) {
    val fino = radio * 0.28f
    val camino = Path().apply {
        moveTo(centro.x, centro.y - radio)
        quadraticTo(centro.x + fino * 0.3f, centro.y - fino * 0.3f, centro.x + radio, centro.y)
        quadraticTo(centro.x + fino * 0.3f, centro.y + fino * 0.3f, centro.x, centro.y + radio)
        quadraticTo(centro.x - fino * 0.3f, centro.y + fino * 0.3f, centro.x - radio, centro.y)
        quadraticTo(centro.x - fino * 0.3f, centro.y - fino * 0.3f, centro.x, centro.y - radio)
        close()
    }
    drawPath(camino, color)
}
