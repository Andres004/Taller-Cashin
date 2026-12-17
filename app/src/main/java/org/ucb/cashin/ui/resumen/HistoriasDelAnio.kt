package org.ucb.cashin.ui.resumen

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.ucb.cashin.R
import org.ucb.cashin.prediccion.CategoriaDelAnio
import org.ucb.cashin.prediccion.FormaPromedio
import org.ucb.cashin.prediccion.GrupoCategoria
import org.ucb.cashin.prediccion.Historia
import org.ucb.cashin.prediccion.HistoriaAnotaciones
import org.ucb.cashin.prediccion.HistoriaCategorias
import org.ucb.cashin.prediccion.HistoriaMeses
import org.ucb.cashin.prediccion.HistoriaRacha
import org.ucb.cashin.prediccion.ResumenAnual
import org.ucb.cashin.prediccion.promedioNatural
import org.ucb.cashin.ui.components.CashinBoton
import org.ucb.cashin.ui.components.ImagenCashi
import org.ucb.cashin.ui.components.RecursoCashi
import org.ucb.cashin.ui.components.colorCategoria
import org.ucb.cashin.ui.components.iconoCategoria
import org.ucb.cashin.ui.theme.Blanco
import org.ucb.cashin.ui.theme.BordeCampo
import org.ucb.cashin.ui.theme.CashinTheme
import org.ucb.cashin.ui.theme.GrisTexto
import org.ucb.cashin.ui.theme.Naranja
import org.ucb.cashin.ui.theme.NaranjaClaro
import org.ucb.cashin.ui.theme.NaranjaRelieve
import org.ucb.cashin.ui.theme.Negro
import org.ucb.cashin.ui.theme.Verde
import org.ucb.cashin.ui.theme.VerdeClaro
import org.ucb.cashin.ui.theme.VerdeMedio
import org.ucb.cashin.ui.theme.VerdeOscuro
import org.ucb.cashin.util.Formato
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.DayOfWeek
import java.time.LocalDate

// ================================================================== 1. Intro

@Composable
internal fun HistoriaIntro(resumen: ResumenAnual, relleno: PaddingValues, onEmpezar: () -> Unit, primeraVez: Boolean = false) {
    HistoriaConEspacio(relleno) { e ->
        FondoVivo(acento = VerdeClaro, colorMarca = Blanco, marca = resumen.anio.toString(), alturaMarca = 0.36f, confeti = false, destellos = NaranjaClaro)
        ConfetiSuave()
        ColumnaHistoria(relleno, e, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(e.dp(6f))) {
            // Arriba y al centro: Cashi enorme con su halo, ocupando todo lo que sobra.
            Aparece(0, modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                // La primera vez que se abre en el año, la bienvenida grande; después, la de siempre.
                CashiConHalo(
                    pose = if (primeraVez) RecursoCashi.PANTALLA_BIENVENIDA else RecursoCashi.BIENVENIDA,
                    colorHalo = VerdeClaro,
                    maximo = e.cashi(0.45f),
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Aparece(1) {
                Text(
                    text = if (resumen.nombre.isBlank()) stringResource(R.string.resumen_intro_sin_nombre)
                    else stringResource(R.string.resumen_intro_nombre, resumen.nombre.trim().uppercase()),
                    style = estiloEtiqueta(),
                    color = NaranjaClaro,
                    textAlign = TextAlign.Center,
                )
            }
            Aparece(2) {
                Text(
                    text = stringResource(R.string.resumen_intro_titulo, resumen.anio),
                    style = estiloTitulo(e),
                    color = Blanco,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Aparece(3) {
                Text(
                    text = pluralStringResource(R.plurals.resumen_intro_texto, resumen.diasAnotando, resumen.diasAnotando),
                    style = estiloComplemento(),
                    color = Blanco.copy(alpha = 0.88f),
                    textAlign = TextAlign.Center,
                )
            }
            resumen.unidoEl?.let { fecha ->
                Aparece(4) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Blanco.copy(alpha = 0.10f),
                        border = BorderStroke(1.dp, NaranjaClaro.copy(alpha = 0.6f)),
                    ) {
                        Text(
                            text = stringResource(R.string.resumen_intro_unido, Formato.fechaEnFrase(fecha), fecha.year),
                            style = estiloApoyo(),
                            fontWeight = FontWeight.Bold,
                            color = NaranjaClaro,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.height(e.dp(8f)))
            Aparece(5) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    BotonHistoria(
                        texto = stringResource(R.string.resumen_empezar),
                        onClick = onEmpezar,
                        fondo = Naranja,
                        colorTexto = Blanco,
                    )
                    Text(
                        text = stringResource(R.string.resumen_tocar_para_avanzar),
                        style = estiloApoyo(),
                        color = Blanco.copy(alpha = 0.75f),
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }
        }
    }
}

// ================================================================== 2. Tus anotaciones

@Composable
internal fun HistoriaAnotacionesDelAnio(datos: HistoriaAnotaciones, relleno: PaddingValues) {
    val texto = VerdeOscuro
    val total = rememberConteo(datos.total)
    HistoriaConEspacio(relleno) { e ->
        // Sin marca de agua: aquí casi toda la pantalla tiene texto.
        FondoVivo(acento = Naranja, colorMarca = VerdeOscuro)
        ColumnaHistoria(relleno, e, verticalArrangement = Arrangement.spacedBy(e.dp(8f))) {
            // Arriba: el número gigante se queda con el alto que sobra (crece o se achica); las tarjetas de abajo
            // miden siempre según su contenido y nunca se aplastan.
            Column(verticalArrangement = Arrangement.Top, modifier = Modifier.weight(1f)) {
                Aparece(0) { EtiquetaHistoria(stringResource(R.string.resumen_anotaste), texto) }
                Aparece(1) {
                    TextoQueEntra(
                        texto = total.toString(),
                        textoFinal = datos.total.toString(),
                        // Crece hasta llenar el ancho (y el alto que le quede); sin aire de línea arriba ni abajo.
                        estilo = estiloGigante(e.sp(210f)),
                        color = texto,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Aparece(2) {
                    // Se lee junto al número: en negrita gigante, en una línea y casi a todo el ancho.
                    Text(
                        text = stringResource(R.string.resumen_veces_tu_plata),
                        style = estiloTitulo(e),
                        color = texto,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                Aparece(3) {
                    Text(
                        text = textoPromedio(datos.promedioPorDia),
                        style = estiloComplemento(),
                        color = texto.copy(alpha = 0.85f),
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }
            // Centro: los datos a la izquierda y Cashi con la estrella, grande, a la derecha.
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(e.dp(10f)),
                    modifier = Modifier.weight(1f),
                ) {
                    datos.diasUsando?.let { dias ->
                        Aparece(4) {
                            DatoEnTarjeta(
                                valor = rememberConteo(dias, retardoMs = 600).toString(),
                                texto = pluralStringResource(R.plurals.resumen_dias_usando, dias),
                                e = e,
                            )
                        }
                    }
                    Aparece(5) {
                        DatoEnTarjeta(
                            valor = stringResource(R.string.resumen_xp, rememberConteo(datos.xp, retardoMs = 700)),
                            // Primero qué es el número y después el nivel, cada uno en su línea.
                            texto = stringResource(R.string.resumen_xp_del_anio),
                            e = e,
                            extra = stringResource(R.string.resumen_nivel_llegaste, datos.nivel),
                        )
                    }
                }
                Aparece(5, contentAlignment = Alignment.Center) {
                    CashiConHalo(
                        RecursoCashi.XP,
                        colorHalo = Naranja,
                        proporcion = 0.96f,
                        modifier = Modifier.size(minOf(e.ancho * 0.46f, e.cashi(0.3f))),
                    )
                }
            }
            // Abajo: el medio de pago, a lo ancho.
            datos.medioFavorito?.let { medio ->
                Aparece(6) {
                    TarjetaRelieve(fondo = VerdeOscuro, relieve = RelieveOscuro, relleno = e.dp(16f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(e.dp(58f))
                                    .background(Naranja, CircleShape),
                            ) {
                                Icon(medio.icono(), contentDescription = null, tint = Blanco, modifier = Modifier.size(e.dp(32f)))
                            }
                            Column(modifier = Modifier.padding(start = 14.dp)) {
                                Text(stringResource(R.string.resumen_forma_favorita), style = estiloEtiquetaTarjeta(), color = NaranjaClaro)
                                Text(
                                    text = stringResource(R.string.resumen_medio_porcentaje, stringResource(medio.nombre()), datos.porcentajeMedio),
                                    style = estiloComplemento(),
                                    fontWeight = FontWeight.Bold,
                                    color = Blanco,
                                )
                                Text(stringResource(medio.frase()), style = estiloApoyo(), color = Blanco.copy(alpha = 0.85f))
                            }
                        }
                    }
                }
            }
        }
    }
}

/** El promedio redondeado a algo natural (ver [promedioNatural]): 138 en 49 días → "Casi 3 anotaciones por día". */
@Composable
private fun textoPromedio(promedio: BigDecimal): String {
    val natural = promedioNatural(promedio)
    val n = natural.cantidad
    return when (natural.forma) {
        FormaPromedio.CASI -> pluralStringResource(R.plurals.resumen_promedio_casi, n, n)
        FormaPromedio.UNAS -> pluralStringResource(R.plurals.resumen_promedio_mas_de, n, n)
        FormaPromedio.EXACTO -> pluralStringResource(R.plurals.resumen_promedio_exacto, n, n)
    }
}

@Composable
private fun DatoEnTarjeta(valor: String, texto: String, e: Espacio, extra: String? = null) {
    TarjetaClara(relleno = e.dp(14f)) {
        // El número entero siempre: si no entra en el ancho de la tarjeta, achica su letra (nunca se corta).
        TextoQueEntra(
            texto = valor,
            textoFinal = valor,
            estilo = MaterialTheme.typography.headlineMedium.copy(fontSize = e.sp(30f), fontWeight = FontWeight.ExtraBold),
            color = VerdeOscuro,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(texto, style = estiloApoyo(), color = GrisTexto)
        extra?.let { Text(it, style = estiloApoyo(), color = GrisTexto) }
    }
}


// ================================================================== 3. Tu mejor racha

@Composable
internal fun HistoriaRachaDelAnio(racha: HistoriaRacha, anio: Int, relleno: PaddingValues) {
    val dias = rememberConteo(racha.dias)
    HistoriaConEspacio(relleno) { e ->
        FondoVivo(acento = Naranja, colorMarca = Blanco, marca = racha.dias.toString(), alturaMarca = 0.4f, destellos = NaranjaClaro)
        ColumnaHistoria(relleno, e, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(e.dp(8f))) {
            Aparece(0) { EtiquetaHistoria(stringResource(R.string.resumen_mejor_racha), NaranjaClaro) }
            Aparece(1) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(dias.toString(), style = estiloGigante(e.sp(96f)), color = Blanco, maxLines = 1)
                    Text(
                        text = pluralStringResource(R.plurals.resumen_dias_seguidos_anotando, racha.dias),
                        style = estiloTitulo(e),
                        color = Blanco,
                        modifier = Modifier.padding(start = 12.dp),
                    )
                }
            }
            // Centro: Cashi con la llama dentro de anillos que brillan.
            Aparece(2, modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                LlamaQueBrilla(maximo = e.cashi(0.42f), modifier = Modifier.fillMaxSize())
            }
            Aparece(3) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Blanco.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, Blanco.copy(alpha = 0.18f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(e.dp(14f))) {
                        CalendarioRacha(racha, celda = e.dp(27f))
                        Text(
                            text = textoRangoRacha(racha),
                            style = estiloComplemento(),
                            fontWeight = FontWeight.Medium,
                            color = Blanco,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                        )
                    }
                }
            }
            Aparece(4) {
                Text(
                    text = if (racha.rachaVigente > 0) {
                        pluralStringResource(R.plurals.resumen_racha_hoy, racha.rachaVigente, racha.rachaVigente, anio + 1)
                    } else {
                        stringResource(R.string.resumen_racha_sin_vigente, anio + 1)
                    },
                    style = estiloComplemento(),
                    color = Blanco.copy(alpha = 0.92f),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/** Cashi abrazando la llama dentro de anillos que brillan; ocupa el lugar que le den. */
@Composable
private fun LlamaQueBrilla(maximo: Dp, modifier: Modifier = Modifier) {
    val enVistaPrevia = LocalInspectionMode.current
    val transicion = rememberInfiniteTransition(label = "brillo")
    val pulso by transicion.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1600), RepeatMode.Reverse),
        label = "pulso",
    )
    val brillo = if (enVistaPrevia) 0.5f else pulso
    BoxWithConstraints(contentAlignment = Alignment.Center, modifier = modifier) {
        val lado = minOf(maxWidth, maxHeight, maximo)
        Canvas(modifier = Modifier.size(lado)) {
            val r = size.minDimension / 2
            drawCircle(Naranja.copy(alpha = 0.10f + brillo * 0.08f), radius = r)
            drawCircle(Naranja.copy(alpha = 0.16f + brillo * 0.10f), radius = r * 0.76f)
            drawCircle(Naranja.copy(alpha = 0.24f + brillo * 0.12f), radius = r * 0.52f)
            // Anillos finos que laten por fuera.
            drawCircle(NaranjaClaro.copy(alpha = 0.25f + brillo * 0.3f), radius = r * 0.98f, style = Stroke(2.dp.toPx()))
            drawCircle(NaranjaClaro.copy(alpha = 0.15f + brillo * 0.2f), radius = r * 0.76f, style = Stroke(1.5.dp.toPx()))
        }
        ImagenCashi(RecursoCashi.RACHA, contentDescription = null, modifier = Modifier.size(lado * 0.8f))
    }
}

/** El mes donde terminó la racha, con sus días en naranja, a todo el ancho. */
@Composable
private fun CalendarioRacha(racha: HistoriaRacha, celda: Dp) {
    val mes = racha.fin.withDayOfMonth(1)
    val iniciales = stringResource(R.string.resumen_dias_semana)
    val vacios = mes.dayOfWeek.value - DayOfWeek.MONDAY.value
    val celdas: List<LocalDate?> = List(vacios) { null } + (1..mes.lengthOfMonth()).map { mes.withDayOfMonth(it) }

    Text(
        text = Formato.mes(mes),
        style = estiloApoyo(),
        fontWeight = FontWeight.Bold,
        color = Blanco,
        modifier = Modifier.padding(bottom = 6.dp),
    )
    Row(modifier = Modifier.fillMaxWidth()) {
        iniciales.forEach { letra ->
            Text(
                text = letra.toString(),
                style = estiloApoyo(),
                color = Blanco.copy(alpha = 0.7f),
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
        }
    }
    celdas.chunked(7).forEach { semana ->
        Row(modifier = Modifier.fillMaxWidth().padding(top = 3.dp)) {
            repeat(7) { i ->
                val dia = semana.getOrNull(i)
                Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f).height(celda)) {
                    if (dia != null) {
                        val enRacha = !dia.isBefore(racha.inicio) && !dia.isAfter(racha.fin)
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(celda - 2.dp)
                                .background(if (enRacha) Naranja else Color.Transparent, CircleShape),
                        ) {
                            Text(
                                text = dia.dayOfMonth.toString(),
                                style = MaterialTheme.typography.labelMedium.copy(fontSize = 14.sp, lineHeight = 16.sp),
                                fontWeight = if (enRacha) FontWeight.Bold else FontWeight.Normal,
                                color = if (enRacha) Negro else Blanco.copy(alpha = 0.55f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun textoRangoRacha(racha: HistoriaRacha): String =
    if (racha.inicio.month == racha.fin.month && racha.inicio.year == racha.fin.year) {
        stringResource(R.string.resumen_racha_rango_mismo_mes, racha.inicio.dayOfMonth, Formato.fechaEnFrase(racha.fin))
    } else {
        stringResource(R.string.resumen_racha_rango, Formato.fechaEnFrase(racha.inicio), Formato.fechaEnFrase(racha.fin))
    }

// ================================================================== 4. ¿Dónde se fue tu plata?

@Composable
internal fun HistoriaCategoriasDelAnio(
    datos: HistoriaCategorias,
    moneda: String,
    relleno: PaddingValues,
    posesPrevias: Set<RecursoCashi> = emptySet(),
) {
    // Cashi según lo que más gastó; el de la tarjeta de abajo nunca repite al de arriba ni al de la historia anterior.
    val pose = primeraPoseDistinta(listOf(datos.top.grupo.poseCashi(), RecursoCashi.FELIZ), posesPrevias)
    val poseTotal = primeraPoseDistinta(listOf(RecursoCashi.PENSANDO, RecursoCashi.FELIZ, RecursoCashi.XP), posesPrevias + pose)
    val porcentaje = rememberConteo(datos.top.porcentaje)
    val crecer = rememberAvanceEntrada(retardoMs = 650, duracionMs = 900)
    HistoriaConEspacio(relleno) { e ->
        FondoVivo(
            acento = Verde,
            colorMarca = VerdeOscuro,
        )
        ColumnaHistoria(relleno, e, verticalArrangement = Arrangement.spacedBy(e.dp(10f))) {
            Aparece(0) {
                Text(
                    text = tituloCategoria(datos.top),
                    style = estiloTitulo(e),
                    color = VerdeOscuro,
                )
            }
            // La tarjeta n.º 1, alta, con Cashi grande saliendo de ella por arriba.
            Aparece(1) {
                val tamanoCashi = minOf(e.dp(136f), e.ancho * 0.38f)
                Box(modifier = Modifier.fillMaxWidth()) {
                    TarjetaRelieve(
                        fondo = VerdeOscuro,
                        relieve = RelieveOscuro,
                        relleno = e.dp(18f),
                        modifier = Modifier.padding(top = tamanoCashi * 0.26f),
                    ) {
                        Column(modifier = Modifier.padding(end = tamanoCashi * 0.78f)) {
                            Text(stringResource(R.string.resumen_categoria_numero_uno), style = estiloEtiquetaTarjeta(), color = NaranjaClaro)
                            Text(
                                text = nombreCategoria(datos.top),
                                style = MaterialTheme.typography.titleLarge,
                                color = Blanco,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        TextoQueEntra(
                            texto = stringResource(R.string.resumen_porcentaje, porcentaje),
                            textoFinal = stringResource(R.string.resumen_porcentaje, datos.top.porcentaje),
                            estilo = estiloGigante(e.sp(76f)),
                            color = NaranjaClaro,
                            modifier = Modifier.padding(end = tamanoCashi * 0.6f),
                        )
                        Text(
                            text = Formato.montoRedondo(datos.top.monto, moneda),
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = e.sp(18f)),
                            fontWeight = FontWeight.Bold,
                            color = Blanco,
                        )
                    }
                    ImagenCashi(
                        pose,
                        contentDescription = null,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(end = 4.dp)
                            .size(tamanoCashi),
                    )
                }
            }
            // Las demás categorías se reparten hasta la tarjeta del total.
            val filas = datos.siguientes + listOfNotNull(datos.otras)
            Column(
                verticalArrangement = Arrangement.SpaceEvenly,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            ) {
                filas.forEachIndexed { i, categoria ->
                    Aparece(2 + i) {
                        FilaCategoria(categoria, datos.top.monto, crecer, moneda, grosor = e.dp(18f), icono = e.dp(46f))
                    }
                }
            }
            Aparece(3 + filas.size) {
                TarjetaRelieve(fondo = NaranjaClaro, relieve = BordeCampo, relleno = 12.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ImagenCashi(poseTotal, contentDescription = null, modifier = Modifier.size(e.dp(76f)))
                        Column(modifier = Modifier.padding(start = 10.dp)) {
                            Text(
                                text = stringResource(R.string.resumen_total_gastado, Formato.montoRedondo(datos.total, moneda)),
                                style = estiloComplemento(),
                                fontWeight = FontWeight.Bold,
                                color = VerdeOscuro,
                            )
                            Text(stringResource(fraseCategoria(datos.top.grupo)), style = estiloComplemento(), color = VerdeOscuro)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilaCategoria(
    categoria: CategoriaDelAnio,
    montoTop: BigDecimal,
    crecer: Float,
    moneda: String,
    grosor: Dp = 10.dp,
    icono: Dp = 34.dp,
) {
    val color = if (categoria.id == null) GrisTexto else colorCategoria(categoria.color, Verde)
    val relativo = if (montoTop.signum() <= 0) 0f else
        categoria.monto.divide(montoTop, 4, RoundingMode.HALF_UP).toFloat().coerceIn(0.04f, 1f)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(icono)
                .background(color.copy(alpha = 0.18f), CircleShape),
        ) {
            Icon(iconoCategoria(categoria.icono), contentDescription = null, tint = color, modifier = Modifier.size(icono * 0.52f))
        }
        Column(modifier = Modifier.padding(start = 10.dp).weight(1f)) {
            Row {
                Text(
                    text = nombreCategoria(categoria),
                    style = estiloComplemento(),
                    fontWeight = FontWeight.Bold,
                    color = VerdeOscuro,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = stringResource(R.string.resumen_porcentaje_monto, categoria.porcentaje, Formato.montoRedondo(categoria.monto, moneda)),
                    style = estiloApoyo(),
                    color = GrisTexto,
                )
            }
            Box(
                modifier = Modifier
                    .padding(top = 4.dp)
                    .fillMaxWidth()
                    .height(grosor)
                    .clip(RoundedCornerShape(50))
                    .background(BordeCampo.copy(alpha = 0.45f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(relativo * crecer)
                        .clip(RoundedCornerShape(50))
                        .background(color),
                )
            }
        }
    }
}

@Composable
private fun nombreCategoria(categoria: CategoriaDelAnio): String = when {
    categoria.id == null -> stringResource(R.string.resumen_otras_categorias)
    categoria.nombre.isBlank() -> stringResource(R.string.resumen_sin_categoria)
    else -> categoria.nombre
}

@Composable
private fun tituloCategoria(top: CategoriaDelAnio): String = when (top.grupo) {
    GrupoCategoria.COMIDA -> stringResource(R.string.resumen_categoria_titulo_comida)
    GrupoCategoria.TRANSPORTE -> stringResource(R.string.resumen_categoria_titulo_transporte)
    GrupoCategoria.CASA -> stringResource(R.string.resumen_categoria_titulo_casa)
    GrupoCategoria.SALUD -> stringResource(R.string.resumen_categoria_titulo_salud)
    GrupoCategoria.ESTUDIO -> stringResource(R.string.resumen_categoria_titulo_estudio)
    GrupoCategoria.DIVERSION -> stringResource(R.string.resumen_categoria_titulo_diversion)
    GrupoCategoria.OTRA -> stringResource(R.string.resumen_categoria_titulo_otra, nombreCategoria(top))
}

private fun fraseCategoria(grupo: GrupoCategoria): Int = when (grupo) {
    GrupoCategoria.COMIDA -> R.string.resumen_frase_comida
    GrupoCategoria.TRANSPORTE -> R.string.resumen_frase_transporte
    GrupoCategoria.CASA -> R.string.resumen_frase_casa
    GrupoCategoria.SALUD -> R.string.resumen_frase_salud
    GrupoCategoria.ESTUDIO -> R.string.resumen_frase_estudio
    GrupoCategoria.DIVERSION -> R.string.resumen_frase_diversion
    GrupoCategoria.OTRA -> R.string.resumen_frase_otra
}

// ================================================================== 5. Tus meses

@Composable
internal fun HistoriaMesesDelAnio(datos: HistoriaMeses, moneda: String, relleno: PaddingValues) {
    val crecer = rememberAvanceEntrada(retardoMs = 500, duracionMs = 1000)
    HistoriaConEspacio(relleno) { e ->
        // La marca de agua va solo detrás del nombre del mes (el texto héroe).
        FondoVivo(acento = Verde, colorMarca = VerdeOscuro, marca = datos.meses.first().mes.year.toString(), alturaMarca = 0.16f)
        ColumnaHistoria(relleno, e, verticalArrangement = Arrangement.spacedBy(e.dp(12f))) {
            val mejor = datos.mejor
            Column {
                Aparece(0) {
                    Text(
                        text = stringResource(if (mejor != null) R.string.resumen_mejor_mes else R.string.resumen_tus_meses),
                        style = estiloEtiqueta(),
                        color = VerdeOscuro,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Aparece(1) {
                    Text(
                        text = if (mejor != null) Formato.nombreMes(mejor.mes) else stringResource(R.string.resumen_sin_mejor_mes_titulo),
                        style = estiloTitulo(e),
                        color = VerdeOscuro,
                    )
                }
                Aparece(2) {
                    Text(
                        text = if (mejor != null) {
                            stringResource(R.string.resumen_mejor_mes_texto, Formato.montoRedondo(rememberMontoConteo(mejor.sobrante), moneda))
                        } else {
                            stringResource(R.string.resumen_sin_mejor_mes_texto)
                        },
                        style = estiloComplemento(),
                        color = VerdeOscuro,
                    )
                }
            }
            // Centro: la tarjeta del gráfico ocupa todo el alto entre el texto de arriba y la tarjeta de abajo,
            // y las barras crecen con ella (no queda vacía por dentro).
            Aparece(3, modifier = Modifier.weight(1f)) {
                TarjetaClara(llenar = true) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 8.dp)) {
                        Text(
                            text = stringResource(R.string.resumen_sobro_cada_mes),
                            style = estiloApoyo(),
                            fontWeight = FontWeight.Bold,
                            color = VerdeOscuro,
                            modifier = Modifier.weight(1f),
                        )
                        // Cashi celebrando en la esquina de la tarjeta, lejos de las barras y sus montos.
                        if (datos.mejor != null) {
                            ImagenCashi(RecursoCashi.CELEBRANDO, contentDescription = null, modifier = Modifier.size(e.dp(46f)))
                        }
                    }
                    BarrasMeses(datos, moneda, crecer, modifier = Modifier.weight(1f))
                }
            }
            Aparece(4) {
                TarjetaRelieve(fondo = VerdeOscuro, relieve = RelieveOscuro) {
                    Text(stringResource(R.string.resumen_mes_intenso), style = estiloEtiquetaTarjeta(), color = NaranjaClaro)
                    Text(
                        text = stringResource(
                            if (datos.intenso.enCurso) R.string.resumen_mes_intenso_en_curso else R.string.resumen_mes_intenso_texto,
                            Formato.nombreMes(datos.intenso.mes),
                            Formato.montoRedondo(datos.intenso.gastos, moneda),
                        ),
                        style = estiloComplemento(),
                        color = Blanco,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
        }
    }
}

/** Alto mínimo de una barra con sobrante (para que ningún mes "desaparezca") y de una sin sobrante. */
private const val FRACCION_MINIMA_BARRA = 0.07f
private const val FRACCION_SIN_SOBRANTE = 0.035f

/** Lo que ocupan, arriba de cada barra, su monto y la píldora del mejor mes. */
private val ALTO_MONTO = 22.dp
private val ALTO_PILDORA_MES = 30.dp

/** Los montos de las barras nunca bajan de este tamaño; si ni así entran, solo se muestran algunos. */
private const val MONTO_MINIMO_SP = 12f

/** Los nombres de los meses nunca bajan de este tamaño. */
private const val MES_MINIMO_SP = 13f

/**
 * Barras del sobrante de cada mes, del alto que les den. Cada una con su monto abreviado encima (o, si no entran a lo
 * ancho, solo el del mejor mes y el del mes en curso); el mejor mes con su píldora y en color fuerte; los meses sin
 * sobrante con una barra mínima gris y un guion; una línea base abajo.
 */
@Composable
private fun BarrasMeses(datos: HistoriaMeses, moneda: String, crecer: Float, modifier: Modifier = Modifier) {
    val meses = datos.meses
    val n = meses.size
    val maximo = meses.maxOf { it.sobrante.max(BigDecimal.ZERO) }
    val medidor = rememberTextMeasurer()
    val densidad = LocalDensity.current
    val apoyo = estiloApoyo()
    val espacio = if (n > 8) 4.dp else 8.dp
    val montos = meses.map { textoMontoAbreviado(it.sobrante, moneda) }
    val pildora = datos.mejor?.let { Formato.montoRedondo(it.sobrante, moneda) }
    val nombres = meses.map { Formato.nombreMes(it.mes).take(3) }
    // Qué parte del alto de las barras ocupa cada una (las chicas, con un mínimo visible).
    val fracciones = meses.map { mes ->
        when {
            mes.sobrante.signum() <= 0 || maximo.signum() <= 0 -> FRACCION_SIN_SOBRANTE
            else -> mes.sobrante.divide(maximo, 4, RoundingMode.HALF_UP).toFloat().coerceIn(FRACCION_MINIMA_BARRA, 1f)
        }
    }

    Column(modifier = modifier) {
        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
            val columna = (maxWidth - espacio * (n - 1)) / n
            val altoBarras = (maxHeight - ALTO_PILDORA_MES - 4.dp).coerceAtLeast(24.dp)
            val (tamanoMonto, visibles) = with(densidad) {
                val anchoColumna = columna.toPx()
                fun ancho(texto: String, sp: Float) = medidor.measure(texto, apoyo.copy(fontSize = sp.sp), softWrap = false).size.width
                // El tamaño más grande con el que entran todos los montos; si ninguno sirve, solo el mejor y el actual.
                val tamano = listOf(apoyo.fontSize.value, 13f, MONTO_MINIMO_SP).firstOrNull { sp ->
                    meses.indices.all { i -> meses[i] == datos.mejor || ancho(montos[i], sp) <= anchoColumna }
                }
                val usado = tamano ?: MONTO_MINIMO_SP
                val mostrar = meses.indices.map { i -> tamano != null || meses[i] == datos.mejor || meses[i].enCurso }.toMutableList()
                // Un texto más ancho que su columna no puede montarse sobre el de al lado.
                val anchos = meses.indices.map { i ->
                    if (meses[i] == datos.mejor && pildora != null) ancho(pildora, usado) + 16.dp.toPx() else ancho(montos[i], usado).toFloat()
                }
                val altos = meses.indices.map { i -> altoBarras.toPx() * fracciones[i] }
                val altoEtiqueta = { i: Int -> if (meses[i] == datos.mejor) ALTO_PILDORA_MES.toPx() else ALTO_MONTO.toPx() }
                val paso = anchoColumna + espacio.toPx()
                for (i in meses.indices) for (j in meses.indices) {
                    if (i == j || !mostrar[i] || !mostrar[j]) continue
                    val separados = kotlin.math.abs(i - j) * paso >= (anchos[i] + anchos[j]) / 2
                    val sinCruce = altos[i] + altoEtiqueta(i) <= altos[j] || altos[j] + altoEtiqueta(j) <= altos[i]
                    // Si chocan, se queda el más importante: el mejor mes, después el actual.
                    if (!separados && !sinCruce) {
                        val prioridad = { k: Int -> if (meses[k] == datos.mejor) 2 else if (meses[k].enCurso) 1 else 0 }
                        if (prioridad(i) < prioridad(j)) mostrar[i] = false else if (prioridad(j) < prioridad(i)) mostrar[j] = false
                    }
                }
                usado to mostrar
            }

            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(espacio),
                modifier = Modifier.fillMaxSize(),
            ) {
                meses.forEachIndexed { i, mes ->
                    val esMejor = mes == datos.mejor
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    ) {
                        if (visibles[i]) {
                            if (esMejor && pildora != null) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = VerdeMedio,
                                    modifier = Modifier.wrapContentWidth(unbounded = true).padding(bottom = 4.dp),
                                ) {
                                    Text(
                                        text = pildora,
                                        style = apoyo.copy(fontSize = tamanoMonto.sp),
                                        fontWeight = FontWeight.Bold,
                                        color = Blanco,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    )
                                }
                            } else {
                                Text(
                                    text = montos[i],
                                    style = apoyo.copy(fontSize = tamanoMonto.sp),
                                    fontWeight = FontWeight.Medium,
                                    color = if (mes.sobrante.signum() <= 0) GrisTexto else VerdeOscuro,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.wrapContentWidth(unbounded = true).padding(bottom = 2.dp),
                                )
                            }
                        }
                        val color = when {
                            esMejor -> VerdeMedio
                            mes.sobrante.signum() <= 0 -> GrisTexto.copy(alpha = 0.35f)
                            else -> Verde.copy(alpha = 0.55f)
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.86f)
                                .height(altoBarras * fracciones[i] * crecer)
                                .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                                .background(color)
                                .drawBehind { if (mes.enCurso) rayas(Blanco.copy(alpha = 0.55f)) },
                        )
                    }
                }
            }
        }
        // Línea base sutil.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.5.dp)
                .background(BordeCampo),
        )
        // Los nombres de los meses: todos, sin cortarse y nunca por debajo de 13 sp.
        BoxWithConstraints(modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
            val columna = (maxWidth - espacio * (n - 1)) / n
            val tamanoMes = with(densidad) {
                val anchoColumna = columna.toPx()
                listOf(apoyo.fontSize.value, 14f, MES_MINIMO_SP).firstOrNull { sp ->
                    nombres.all { medidor.measure(it, apoyo.copy(fontSize = sp.sp, fontWeight = FontWeight.Bold), softWrap = false).size.width <= anchoColumna }
                } ?: MES_MINIMO_SP
            }
            Row(horizontalArrangement = Arrangement.spacedBy(espacio), modifier = Modifier.fillMaxWidth()) {
                meses.forEachIndexed { i, mes ->
                    Text(
                        text = nombres[i],
                        style = apoyo.copy(fontSize = tamanoMes.sp),
                        fontWeight = if (mes == datos.mejor) FontWeight.Bold else FontWeight.Normal,
                        color = if (mes == datos.mejor) VerdeOscuro else GrisTexto,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.weight(1f).wrapContentWidth(unbounded = true),
                    )
                }
            }
        }
    }
}

/** "Bs 300", "Bs 1,2 mil", "Bs 10,4 mil", "Bs 1,2 mill."; un guion si en ese mes no sobró nada. */
@Composable
private fun textoMontoAbreviado(valor: BigDecimal, moneda: String): String {
    if (valor.signum() <= 0) return stringResource(R.string.resumen_monto_nada)
    val simbolo = Formato.simboloMoneda(moneda)
    fun corto(divisor: Long): String = valor.divide(BigDecimal(divisor), 1, RoundingMode.HALF_UP)
        .stripTrailingZeros().toPlainString().replace('.', ',')
    return when {
        valor < BigDecimal(1_000) -> Formato.montoRedondo(valor, moneda)
        valor < BigDecimal(1_000_000) -> stringResource(R.string.resumen_monto_miles, simbolo, corto(1_000))
        else -> stringResource(R.string.resumen_monto_millones, simbolo, corto(1_000_000))
    }
}

/** Rayas diagonales: el mes que todavía no termina. */
private fun DrawScope.rayas(color: Color) {
    val paso = 7.dp.toPx()
    clipRect {
        var x = -size.height
        while (x < size.width) {
            drawLine(color, Offset(x, size.height), Offset(x + size.height, 0f), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Square)
            x += paso
        }
    }
}

// ================================================================== Muy poco

@Composable
internal fun HistoriaMuyPoco(resumen: ResumenAnual, relleno: PaddingValues, onCerrar: () -> Unit) {
    HistoriaConEspacio(relleno) { e ->
        FondoVivo(acento = Naranja, colorMarca = VerdeOscuro, marca = resumen.anio.toString(), alturaMarca = 0.3f)
        ColumnaHistoria(relleno, e, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(e.dp(8f))) {
            Aparece(0, modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                CashiConHalo(RecursoCashi.PENSANDO, colorHalo = Naranja, maximo = e.cashi(0.45f), modifier = Modifier.fillMaxSize())
            }
            Aparece(1) {
                Text(
                    text = stringResource(R.string.resumen_muy_poco_titulo),
                    style = estiloTitulo(e),
                    color = VerdeOscuro,
                    textAlign = TextAlign.Center,
                )
            }
            Aparece(2) {
                Text(
                    text = stringResource(R.string.resumen_muy_poco_texto),
                    style = estiloComplemento(),
                    color = VerdeOscuro,
                    textAlign = TextAlign.Center,
                )
            }
            if (resumen.totalAnotaciones > 0) {
                Aparece(3) {
                    Text(
                        text = pluralStringResource(
                            R.plurals.resumen_muy_poco_llevas, resumen.totalAnotaciones, resumen.totalAnotaciones, resumen.anio,
                        ),
                        style = estiloApoyo(),
                        color = GrisTexto,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            Spacer(Modifier.height(e.dp(8f)))
            Aparece(4) { CashinBoton(texto = stringResource(R.string.resumen_cerrar), onClick = onCerrar) }
        }
    }
}

// ================================================================== Vistas previas

@VistasHistoria
@Composable
private fun IntroPreview() = CashinTheme {
    MarcoHistoria(Historia.INTRO, resumenDeEjemplo.anio, 14, 0, { 0.4f }, onCerrar = {}) {
        HistoriaIntro(resumenDeEjemplo, it, onEmpezar = {}, primeraVez = true)
    }
}

@VistasHistoria
@Composable
private fun AnotacionesPreview() = CashinTheme {
    MarcoHistoria(Historia.ANOTACIONES, 2026, 14, 1, { 0.4f }, onCerrar = {}) { HistoriaAnotacionesDelAnio(resumenDeEjemplo.anotaciones!!, it) }
}

@VistasHistoria
@Composable
private fun RachaPreview() = CashinTheme {
    MarcoHistoria(Historia.RACHA, 2026, 14, 3, { 0.4f }, onCerrar = {}) { HistoriaRachaDelAnio(resumenDeEjemplo.racha!!, 2026, it) }
}

@VistasHistoria
@Composable
private fun CategoriasPreview() = CashinTheme {
    MarcoHistoria(Historia.CATEGORIAS, 2026, 14, 4, { 0.4f }, onCerrar = {}) {
        HistoriaCategoriasDelAnio(resumenDeEjemplo.categorias!!, "BOB", it, posesPrevias = setOf(RecursoCashi.RACHA))
    }
}

@VistasHistoria
@Composable
private fun CategoriasSaludPreview() = CashinTheme {
    MarcoHistoria(Historia.CATEGORIAS, 2026, 14, 4, { 0.4f }, onCerrar = {}) {
        // Salud: el Cashi de arriba piensa, así que el de abajo cambia de pose.
        val salud = resumenDeEjemplo.categorias!!.let { it.copy(top = it.top.copy(nombre = "Salud", icono = "health", grupo = GrupoCategoria.SALUD)) }
        HistoriaCategoriasDelAnio(salud, "BOB", it, posesPrevias = setOf(RecursoCashi.RACHA))
    }
}

@VistasHistoria
@Composable
private fun MesesPreview() = CashinTheme {
    MarcoHistoria(Historia.MESES, 2026, 14, 6, { 0.4f }, onCerrar = {}) { HistoriaMesesDelAnio(resumenDeEjemplo.meses!!, "BOB", it) }
}

@VistasHistoria
@Composable
private fun MuyPocoPreview() = CashinTheme {
    MarcoHistoria(Historia.MUY_POCO, 2026, 1, 0, { 0.4f }, onCerrar = {}) { HistoriaMuyPoco(resumenMuyPocoDeEjemplo, it, onCerrar = {}) }
}
