package org.ucb.cashin.ui.resumen

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import org.ucb.cashin.R
import org.ucb.cashin.model.MedioPago
import org.ucb.cashin.prediccion.Historia
import org.ucb.cashin.ui.components.RecursoCashi
import org.ucb.cashin.ui.theme.Blanco
import org.ucb.cashin.ui.theme.BordeCampo
import org.ucb.cashin.ui.theme.CremaTarjeta
import org.ucb.cashin.ui.theme.Crema
import org.ucb.cashin.ui.theme.Naranja
import org.ucb.cashin.ui.theme.NaranjaClaro
import org.ucb.cashin.ui.theme.Negro
import org.ucb.cashin.ui.theme.Poppins
import org.ucb.cashin.ui.theme.Verde
import org.ucb.cashin.ui.theme.VerdeClaro
import org.ucb.cashin.ui.theme.VerdeOscuro
import org.ucb.cashin.ui.theme.VerdeProfundo
import java.math.BigDecimal
import kotlin.math.roundToInt
import kotlin.random.Random

/** Cuánto dura cada historia antes de pasar sola a la siguiente. */
internal const val MS_POR_HISTORIA = 6000

/** Primer elemento de cada historia y separación entre uno y otro (entrada escalonada). */
private const val MS_RETARDO_ENTRADA = 120L
private const val MS_ESCALON = 110L

/** El verde casi negro de la personalidad: sale de la paleta, no es un color nuevo. */
internal val VerdeNoche: Color = lerp(VerdeOscuro, Negro, 0.5f)

/** El relieve de las tarjetas oscuras (como el de TarjetaJuego, pero para fondos verdes). */
internal val RelieveOscuro: Color = lerp(VerdeOscuro, Negro, 0.35f)

/** Fondo de cada historia. */
internal fun Historia.fondo(): Color = when (this) {
    Historia.INTRO -> VerdeOscuro
    Historia.ANOTACIONES -> NaranjaClaro
    Historia.MOMENTO -> Crema
    Historia.RACHA -> VerdeProfundo
    Historia.CATEGORIAS -> Crema
    Historia.RECORDS -> NaranjaClaro
    Historia.MESES -> VerdeClaro
    Historia.INGRESOS -> VerdeClaro
    Historia.METAS -> Crema
    Historia.LOGROS -> Naranja
    Historia.USO -> VerdeOscuro
    Historia.FUTURO -> Crema
    Historia.PERSONALIDAD -> VerdeNoche
    Historia.COMPARTIR -> Crema
    Historia.MUY_POCO -> Crema
}

/** En fondos oscuros las barras y los textos van en blanco; en claros, en verde oscuro. */
internal fun Historia.esOscura(): Boolean =
    this == Historia.INTRO || this == Historia.RACHA || this == Historia.USO || this == Historia.PERSONALIDAD

/** El primer Cashi de [opciones] que no repite el de la historia anterior (ni los que ya están en esta). */
internal fun primeraPoseDistinta(opciones: List<RecursoCashi>, evitar: Set<RecursoCashi?>): RecursoCashi =
    opciones.firstOrNull { it !in evitar } ?: opciones.first()

internal fun Historia.colorTexto(): Color = when {
    esOscura() -> Blanco
    this == Historia.LOGROS -> Negro
    else -> VerdeOscuro
}

/** Estilos grandes de las historias (Poppins; el "extra negrita" usa la negrita de la fuente). */
internal fun estiloGigante(tamano: TextUnit) = TextStyle(
    fontFamily = Poppins,
    fontWeight = FontWeight.ExtraBold,
    fontSize = tamano,
    lineHeight = tamano * ALTO_LINEA_GIGANTE,
    lineHeightStyle = SinAireDeLinea,
    platformStyle = SinRellenoDeFuente,
)

/**
 * El único estilo de título de historia ("Tu 2026 con Cashin", "veces tu plata", "Comida, sin duda.",
 * el nombre de la personalidad...): Poppins negrita y el MISMO tamaño en las 14 historias.
 * Mide [TAMANO_TITULO] sp; en teléfonos angostos (menos de [ANCHO_TITULO_COMPLETO] dp) se calcula UN solo tamaño
 * menor a partir del ancho de la pantalla, igual para todas. Nunca se adapta historia por historia: si un título
 * no entra en una línea, pasa a 2 o 3 líneas sin partir palabras. Los números héroe no lo usan.
 */
internal fun estiloTitulo(e: Espacio): TextStyle {
    val tamano = if (e.ancho < ANCHO_TITULO_COMPLETO) {
        (TAMANO_TITULO * e.ancho.value / ANCHO_TITULO_COMPLETO.value).sp
    } else {
        TAMANO_TITULO.sp
    }
    return TextStyle(
        fontFamily = Poppins,
        fontWeight = FontWeight.Bold,
        fontSize = tamano,
        lineHeight = tamano * ALTO_LINEA_TITULO,
        lineHeightStyle = SinAireDeLinea,
        platformStyle = SinRellenoDeFuente,
    )
}

/** Tamaño de los títulos de historia. */
private const val TAMANO_TITULO = 39f

/** Desde este ancho de pantalla el título va con su tamaño completo. */
private val ANCHO_TITULO_COMPLETO = 390.dp

/** Las 2 o 3 líneas de un título quedan compactas, pero sin pisarse (los tildes y la ñ tienen su lugar). */
private const val ALTO_LINEA_TITULO = 1.05f

/** Los textos gigantes van con la línea justa (0,9 × el tamaño) y sin aire arriba ni abajo. */
private const val ALTO_LINEA_GIGANTE = 0.9f
private val SinAireDeLinea = LineHeightStyle(alignment = LineHeightStyle.Alignment.Center, trim = LineHeightStyle.Trim.Both)
private val SinRellenoDeFuente = PlatformTextStyle(includeFontPadding = false)

/** Un estilo con la línea ajustada a [tamano] y sin aire (lo que usa [TextoQueEntra] al achicar). */
private fun TextStyle.ajustado(tamano: TextUnit) = copy(
    fontSize = tamano,
    lineHeight = tamano * ALTO_LINEA_GIGANTE,
    lineHeightStyle = SinAireDeLinea,
    platformStyle = SinRellenoDeFuente,
)

// ------------------------------------------------------------------ Sistema de texto del resumen
//
// Cuatro estilos compartidos (más el título, [estiloTitulo]) y UNA sola escala para todos, según el ancho de la
// pantalla: nunca se achica historia por historia. Los números héroe siguen con [estiloGigante].

/** Desde este ancho de pantalla el texto va con su tamaño completo. */
private const val ANCHO_TEXTO_COMPLETO = 390f

/** La única escala de texto del resumen: 1 desde 390 dp de ancho; menos en teléfonos angostos. */
@Composable
internal fun escalaTexto(): Float = (LocalConfiguration.current.screenWidthDp / ANCHO_TEXTO_COMPLETO).coerceIn(0.8f, 1f)

/** La etiqueta en mayúsculas que nombra cada página ("ESTE AÑO ANOTASTE"...): grande, negrita y centrada. */
@Composable
internal fun estiloEtiqueta(): TextStyle {
    val escala = escalaTexto()
    return TextStyle(
        fontFamily = Poppins,
        fontWeight = FontWeight.Bold,
        fontSize = (17.5f * escala).sp,
        lineHeight = (23f * escala).sp,
        letterSpacing = 2.sp,
        textAlign = TextAlign.Center,
    )
}

/** La etiqueta en mayúsculas dentro de una tarjeta ("TU FORMA FAVORITA DE PAGAR"...). Nunca menos de 14 sp. */
@Composable
internal fun estiloEtiquetaTarjeta(): TextStyle {
    val tamano = (14.5f * escalaTexto()).coerceAtLeast(TEXTO_MINIMO)
    return TextStyle(
        fontFamily = Poppins,
        fontWeight = FontWeight.Bold,
        fontSize = tamano.sp,
        lineHeight = (tamano * 1.35f).sp,
        letterSpacing = 1.5.sp,
    )
}

/** Párrafos y frases de apoyo ("El 44 % de tus anotaciones fueron de tarde.", la burbuja de Cashi...). */
@Composable
internal fun estiloComplemento(): TextStyle {
    val escala = escalaTexto()
    return TextStyle(
        fontFamily = Poppins,
        fontWeight = FontWeight.Medium,
        fontSize = (17.5f * escala).sp,
        lineHeight = (24f * escala).sp,
    )
}

/** Textos chicos dentro de tarjetas ("días usando Cashin", "Bs 27.900"...). Nunca menos de 14 sp. */
@Composable
internal fun estiloApoyo(): TextStyle {
    val tamano = (15.2f * escalaTexto()).coerceAtLeast(TEXTO_MINIMO)
    return TextStyle(
        fontFamily = Poppins,
        fontWeight = FontWeight.Normal,
        fontSize = tamano.sp,
        lineHeight = (tamano * 1.35f).sp,
    )
}

/** Ningún texto del resumen baja de este tamaño. */
private const val TEXTO_MINIMO = 14f

/** La etiqueta de la página: centrada a todo el ancho, con [estiloEtiqueta]. */
@Composable
internal fun EtiquetaHistoria(texto: String, color: Color, modifier: Modifier = Modifier) {
    Text(text = texto, style = estiloEtiqueta(), color = color, modifier = modifier.fillMaxWidth())
}

// ------------------------------------------------------------------ Barras y encabezado

/** Las barras finas de arriba: vistas llenas, la actual avanzando y las que faltan tenues. */
@Composable
internal fun BarrasHistorias(total: Int, actual: Int, progreso: () -> Float, color: Color, modifier: Modifier = Modifier) {
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        repeat(total) { i ->
            val lleno = when {
                i < actual -> 1f
                i == actual -> progreso()
                else -> 0f
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(3.dp)
                    .clip(RoundedCornerShape(50))
                    .background(color.copy(alpha = 0.3f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(lleno.coerceIn(0f, 1f))
                        .background(color),
                )
            }
        }
    }
}

/** Logo chico de Cashin (el ícono ya trae su fondo). */
@Composable
internal fun LogoCashin(tamano: Dp, modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.logo_cashin),
        contentDescription = stringResource(R.string.resumen_logo),
        modifier = modifier
            .size(tamano)
            .clip(RoundedCornerShape(tamano / 4)),
    )
}

/** Debajo de las barras: logo, "Tu 2026 con Cashin" y la X para cerrar. */
@Composable
internal fun EncabezadoHistoria(
    anio: Int,
    color: Color,
    onCerrar: () -> Unit,
    modifier: Modifier = Modifier,
    conTitulo: Boolean = true,
) {
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        if (conTitulo) {
            LogoCashin(26.dp)
            Text(
                text = stringResource(R.string.resumen_titulo, anio),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = color,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
        Spacer(Modifier.weight(1f))
        IconButton(onClick = onCerrar) {
            Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.resumen_cerrar), tint = color)
        }
    }
}

// ------------------------------------------------------------------ Animaciones de entrada

/**
 * Sube un poco y aparece, escalonado por [orden]. Cada historia se vuelve a crear al entrar,
 * así la animación se repite. En la vista previa se ve ya terminada.
 */
@Composable
internal fun Aparece(
    orden: Int,
    modifier: Modifier = Modifier,
    contentAlignment: Alignment = Alignment.TopStart,
    contenido: @Composable BoxScope.() -> Unit,
) {
    val enVistaPrevia = LocalInspectionMode.current
    val avance = remember { Animatable(if (enVistaPrevia) 1f else 0f) }
    LaunchedEffect(Unit) {
        delay(MS_RETARDO_ENTRADA + orden * MS_ESCALON)
        avance.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
    }
    Box(
        contentAlignment = contentAlignment,
        modifier = modifier.graphicsLayer {
            alpha = avance.value
            translationY = (1f - avance.value) * 28.dp.toPx()
        },
        content = contenido,
    )
}

/** Avance de 0 a 1 que arranca al entrar a la historia: para contar números y hacer crecer barras. */
@Composable
internal fun rememberAvanceEntrada(retardoMs: Int = 250, duracionMs: Int = 1100): Float {
    val enVistaPrevia = LocalInspectionMode.current
    val avance = remember { Animatable(if (enVistaPrevia) 1f else 0f) }
    LaunchedEffect(Unit) {
        delay(retardoMs.toLong())
        avance.animateTo(1f, tween(duracionMs, easing = FastOutSlowInEasing))
    }
    return avance.value
}

/** Un número que cuenta desde 0 hasta [objetivo]. */
@Composable
internal fun rememberConteo(objetivo: Int, retardoMs: Int = 250, duracionMs: Int = 1100): Int =
    (objetivo * rememberAvanceEntrada(retardoMs, duracionMs)).roundToInt()

/** Un monto que cuenta desde 0 (solo para mostrarlo; el valor real sigue siendo el BigDecimal). */
@Composable
internal fun rememberMontoConteo(objetivo: BigDecimal, retardoMs: Int = 250, duracionMs: Int = 1100): BigDecimal {
    val avance = rememberAvanceEntrada(retardoMs, duracionMs)
    return if (avance >= 1f) objetivo else objetivo.multiply(BigDecimal(avance.toString()))
}

/**
 * Un número o una frase corta en letra gigante que achica su tamaño hasta entrar en el ancho disponible.
 * Respeta los saltos de línea de [textoFinal] (no corta palabras). Se mide con [textoFinal]
 * (el valor ya contado), así la letra no cambia mientras el número cuenta.
 * [estilo] trae el tamaño máximo: en pantallas anchas crece hasta ahí. También se achica si no entra
 * en el alto que le dejan.
 */
@Composable
internal fun TextoQueEntra(
    texto: String,
    textoFinal: String,
    estilo: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    alineacion: TextAlign = TextAlign.Start,
) {
    val medidor = rememberTextMeasurer()
    val lineas = textoFinal.lines().size
    BoxWithConstraints(modifier = modifier) {
        val ancho = constraints.maxWidth
        // Si su zona tiene un alto acotado (por ejemplo, una fila con weight), tampoco se pasa de ese alto:
        // así un número héroe nunca se sale de su lugar ni tapa el bloque de abajo.
        val alto = if (constraints.hasBoundedHeight) constraints.maxHeight else Int.MAX_VALUE
        val tamano = remember(textoFinal, estilo, ancho, alto) {
            var actual = estilo.fontSize
            val minimo = estilo.fontSize * 0.3f
            while (actual > minimo) {
                val medida = medidor.measure(textoFinal, estilo.ajustado(actual), softWrap = false).size
                if (medida.width <= ancho && medida.height <= alto) break
                actual *= 0.94f
            }
            actual
        }
        Text(
            text = texto,
            style = estilo.ajustado(tamano),
            color = color,
            maxLines = lineas,
            softWrap = false,
            textAlign = alineacion,
            modifier = if (alineacion == TextAlign.Start) Modifier else Modifier.fillMaxWidth(),
        )
    }
}

// ------------------------------------------------------------------ Decoración

/** Círculos grandes y suaves de fondo. */
@Composable
internal fun CirculosDecorativos(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val u = 1.dp.toPx()
        drawCircle(color.copy(alpha = 0.10f), radius = 170 * u, center = Offset(size.width + 30 * u, 90 * u))
        drawCircle(color.copy(alpha = 0.07f), radius = 120 * u, center = Offset(-20 * u, size.height * 0.62f))
        drawCircle(color.copy(alpha = 0.08f), radius = 60 * u, center = Offset(size.width * 0.82f, size.height * 0.86f))
    }
}

private class PapelConfeti(val x: Float, val y: Float, val velocidad: Float, val giro: Float, val color: Int, val ancho: Float)

/** Confeti que cae despacio y sin parar (decoración de la intro y de la tarjeta de Inicio). */
@Composable
internal fun ConfetiSuave(modifier: Modifier = Modifier, cantidad: Int = 22, escala: Float = 1f, alfa: Float = 0.85f) {
    val colores = remember { listOf(Naranja, NaranjaClaro, VerdeClaro, Verde) }
    val papeles = remember(cantidad) {
        val azar = Random(2026)
        List(cantidad) {
            PapelConfeti(azar.nextFloat(), azar.nextFloat(), 0.6f + azar.nextFloat() * 0.8f, azar.nextFloat() * 360f, azar.nextInt(4), 0.6f + azar.nextFloat() * 0.6f)
        }
    }
    val enVistaPrevia = LocalInspectionMode.current
    val transicion = rememberInfiniteTransition(label = "confeti")
    val tiempo by transicion.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart),
        label = "caida",
    )
    Canvas(modifier = modifier.fillMaxSize()) {
        val u = 1.dp.toPx() * escala
        val t = if (enVistaPrevia) 0f else tiempo
        papeles.forEach { p ->
            val y = ((p.y + t * p.velocidad) % 1f) * size.height
            val x = p.x * size.width + kotlin.math.sin((t * 6.28f * p.velocidad) + p.giro) * 8 * u
            val centro = Offset(x, y)
            rotate(p.giro + t * 360f * p.velocidad, centro) {
                drawRect(
                    color = colores[p.color],
                    topLeft = centro - Offset(5 * u * p.ancho, 2.5f * u),
                    size = Size(10 * u * p.ancho, 5 * u),
                    alpha = alfa,
                )
            }
        }
    }
}

// ------------------------------------------------------------------ Tarjetas y botones

/**
 * Tarjeta con relieve abajo (como TarjetaJuego) para fondos de color.
 * Con [llenar], ocupa todo el alto que le den (por ejemplo con weight) y su contenido también.
 */
@Composable
internal fun TarjetaRelieve(
    fondo: Color,
    relieve: Color,
    modifier: Modifier = Modifier,
    relleno: Dp = 16.dp,
    llenar: Boolean = false,
    contenido: @Composable ColumnScope.() -> Unit,
) {
    val alto = if (llenar) Modifier.fillMaxHeight() else Modifier
    Surface(shape = RoundedCornerShape(22.dp), color = relieve, modifier = modifier.fillMaxWidth()) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = fondo,
            modifier = Modifier.padding(bottom = 5.dp).then(alto),
        ) {
            Column(modifier = Modifier.padding(relleno).then(alto), content = contenido)
        }
    }
}

/**
 * La misma tarjeta crema con borde y relieve de TarjetaJuego (ui/components), pero que puede
 * estirarse ([llenar]) para ocupar la zona que le toca en la historia.
 */
@Composable
internal fun TarjetaClara(
    modifier: Modifier = Modifier,
    llenar: Boolean = false,
    relleno: Dp = 16.dp,
    contenido: @Composable ColumnScope.() -> Unit,
) {
    val alto = if (llenar) Modifier.fillMaxHeight() else Modifier
    Surface(shape = RoundedCornerShape(20.dp), color = BordeCampo, modifier = modifier.fillMaxWidth()) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = CremaTarjeta,
            modifier = Modifier.padding(start = 2.dp, top = 2.dp, end = 2.dp, bottom = 5.dp).then(alto),
        ) {
            Column(modifier = Modifier.padding(relleno).then(alto), content = contenido)
        }
    }
}

/** Botón píldora ancho de las historias, con los colores que pida cada fondo. */
@Composable
internal fun BotonHistoria(
    texto: String,
    onClick: () -> Unit,
    fondo: Color,
    colorTexto: Color,
    modifier: Modifier = Modifier,
) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        colors = ButtonDefaults.buttonColors(containerColor = fondo, contentColor = colorTexto),
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp),
    ) {
        Text(texto, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
    }
}

// ------------------------------------------------------------------ Medios de pago

internal fun MedioPago.icono(): ImageVector = when (this) {
    MedioPago.QR -> Icons.Outlined.QrCode2
    MedioPago.EFECTIVO -> Icons.Outlined.Payments
    MedioPago.TARJETA -> Icons.Outlined.CreditCard
    MedioPago.TRANSFERENCIA -> Icons.Outlined.SwapHoriz
    MedioPago.OTRO -> Icons.Outlined.MoreHoriz
}

internal fun MedioPago.nombre(): Int = when (this) {
    MedioPago.QR -> R.string.resumen_medio_qr
    MedioPago.EFECTIVO -> R.string.resumen_medio_efectivo
    MedioPago.TARJETA -> R.string.resumen_medio_tarjeta
    MedioPago.TRANSFERENCIA -> R.string.resumen_medio_transferencia
    MedioPago.OTRO -> R.string.resumen_medio_otro
}

internal fun MedioPago.frase(): Int = when (this) {
    MedioPago.QR -> R.string.resumen_frase_qr
    MedioPago.EFECTIVO -> R.string.resumen_frase_efectivo
    MedioPago.TARJETA -> R.string.resumen_frase_tarjeta
    MedioPago.TRANSFERENCIA -> R.string.resumen_frase_transferencia
    MedioPago.OTRO -> R.string.resumen_frase_otro
}
