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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.ucb.cashin.R
import org.ucb.cashin.prediccion.CategoriaDelAnio
import org.ucb.cashin.prediccion.GrupoCategoria
import org.ucb.cashin.prediccion.Historia
import org.ucb.cashin.prediccion.HistoriaAnotaciones
import org.ucb.cashin.prediccion.HistoriaCategorias
import org.ucb.cashin.prediccion.HistoriaMeses
import org.ucb.cashin.prediccion.HistoriaRacha
import org.ucb.cashin.prediccion.ResumenAnual
import org.ucb.cashin.ui.components.CashinBoton
import org.ucb.cashin.ui.components.ImagenCashi
import org.ucb.cashin.ui.components.RecursoCashi
import org.ucb.cashin.ui.components.TarjetaJuego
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

private val MARGEN = 24.dp

// ================================================================== 1. Intro

@Composable
internal fun HistoriaIntro(resumen: ResumenAnual, relleno: PaddingValues, onEmpezar: () -> Unit, primeraVez: Boolean = false) {
    val chica = esPantallaChica()
    Box(modifier = Modifier.fillMaxSize()) {
        CirculosDecorativos(VerdeClaro)
        ConfetiSuave()
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .padding(relleno)
                .padding(horizontal = MARGEN),
        ) {
            Spacer(Modifier.weight(0.6f))
            Aparece(0) {
                // La primera vez que se abre en el año, la bienvenida grande; después, la de siempre.
                ImagenCashi(
                    if (primeraVez) RecursoCashi.PANTALLA_BIENVENIDA else RecursoCashi.BIENVENIDA,
                    contentDescription = null,
                    modifier = Modifier.size(if (chica) 176.dp else 220.dp),
                )
            }
            Aparece(1) {
                Text(
                    text = if (resumen.nombre.isBlank()) stringResource(R.string.resumen_intro_sin_nombre)
                    else stringResource(R.string.resumen_intro_nombre, resumen.nombre.trim().uppercase()),
                    style = EstiloEtiqueta.copy(letterSpacing = 3.sp),
                    color = NaranjaClaro,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 12.dp),
                )
            }
            Aparece(2) {
                Text(
                    text = stringResource(R.string.resumen_intro_titulo, resumen.anio),
                    style = estiloGigante(if (chica) 38.sp else 44.sp),
                    color = Blanco,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
            Aparece(3) {
                Text(
                    text = pluralStringResource(R.plurals.resumen_intro_texto, resumen.diasAnotando, resumen.diasAnotando),
                    style = MaterialTheme.typography.bodyLarge,
                    color = Blanco.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = if (chica) 10.dp else 14.dp),
                )
            }
            resumen.unidoEl?.let { fecha ->
                Aparece(4) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Blanco.copy(alpha = 0.10f),
                        border = BorderStroke(1.dp, NaranjaClaro.copy(alpha = 0.6f)),
                        modifier = Modifier.padding(top = 12.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.resumen_intro_unido, Formato.fechaEnFrase(fecha), fecha.year),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = NaranjaClaro,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.weight(1f))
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
                        style = MaterialTheme.typography.bodySmall,
                        color = Blanco.copy(alpha = 0.7f),
                        modifier = Modifier.padding(top = 10.dp),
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
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(relleno)
            .padding(horizontal = MARGEN),
    ) {
        Spacer(Modifier.weight(0.3f))
        Aparece(0) { Text(stringResource(R.string.resumen_anotaste), style = EstiloEtiqueta, color = texto) }
        Aparece(1) {
            Text(
                text = total.toString(),
                style = estiloGigante(112.sp),
                color = texto,
                maxLines = 1,
            )
        }
        Aparece(2) {
            Text(stringResource(R.string.resumen_veces_tu_plata), style = MaterialTheme.typography.headlineSmall, color = texto)
        }
        Aparece(3) {
            Text(
                text = textoPromedio(datos.promedioPorDia),
                style = MaterialTheme.typography.bodyLarge,
                color = texto.copy(alpha = 0.85f),
                modifier = Modifier.padding(top = 6.dp),
            )
        }
        Spacer(Modifier.weight(0.5f))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                datos.diasUsando?.let { dias ->
                    Aparece(4) {
                        DatoEnTarjeta(
                            valor = rememberConteo(dias, retardoMs = 600).toString(),
                            texto = pluralStringResource(R.plurals.resumen_dias_usando, dias),
                        )
                    }
                }
                Aparece(5) {
                    DatoEnTarjeta(
                        valor = stringResource(R.string.resumen_xp, rememberConteo(datos.xp, retardoMs = 700)),
                        texto = stringResource(R.string.resumen_llegaste_nivel, datos.nivel),
                    )
                }
            }
            Aparece(5) {
                ImagenCashi(RecursoCashi.XP, contentDescription = null, modifier = Modifier.size(130.dp))
            }
        }
        Spacer(Modifier.weight(0.4f))
        datos.medioFavorito?.let { medio ->
            Aparece(6) {
                TarjetaRelieve(fondo = VerdeOscuro, relieve = RelieveOscuro) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(52.dp)
                                .background(Naranja, CircleShape),
                        ) {
                            Icon(medio.icono(), contentDescription = null, tint = Blanco, modifier = Modifier.size(28.dp))
                        }
                        Column(modifier = Modifier.padding(start = 14.dp)) {
                            Text(stringResource(R.string.resumen_forma_favorita), style = EstiloEtiqueta.copy(fontSize = 11.sp), color = NaranjaClaro)
                            Text(
                                text = stringResource(R.string.resumen_medio_porcentaje, stringResource(medio.nombre()), datos.porcentajeMedio),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Blanco,
                            )
                            Text(stringResource(medio.frase()), style = MaterialTheme.typography.bodySmall, color = Blanco.copy(alpha = 0.8f))
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

/** "Casi 3", "Más de 2" o "2" anotaciones por día. */
@Composable
private fun textoPromedio(promedio: BigDecimal): String {
    val entero = promedio.setScale(0, RoundingMode.DOWN).toInt()
    val decimales = promedio.subtract(BigDecimal(entero))
    return when {
        decimales.signum() == 0 -> pluralStringResource(R.plurals.resumen_promedio_exacto, entero, entero)
        decimales >= BigDecimal("0.5") -> pluralStringResource(R.plurals.resumen_promedio_casi, entero + 1, entero + 1)
        else -> pluralStringResource(R.plurals.resumen_promedio_mas_de, entero, entero)
    }
}

@Composable
private fun DatoEnTarjeta(valor: String, texto: String) {
    TarjetaJuego {
        Text(valor, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold, color = VerdeOscuro)
        Text(texto, style = MaterialTheme.typography.bodySmall, color = GrisTexto)
    }
}

// ================================================================== 3. Tu mejor racha

@Composable
internal fun HistoriaRachaDelAnio(racha: HistoriaRacha, anio: Int, relleno: PaddingValues) {
    val dias = rememberConteo(racha.dias)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxSize()
            .padding(relleno)
            .padding(horizontal = MARGEN),
    ) {
        Spacer(Modifier.weight(0.2f))
        Aparece(0) { Text(stringResource(R.string.resumen_mejor_racha), style = EstiloEtiqueta, color = NaranjaClaro) }
        Aparece(1) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(dias.toString(), style = estiloGigante(84.sp), color = Blanco)
                Text(
                    text = pluralStringResource(R.plurals.resumen_dias_seguidos_anotando, racha.dias),
                    style = MaterialTheme.typography.headlineSmall,
                    color = Blanco,
                    modifier = Modifier
                        .padding(start = 12.dp)
                        .width(150.dp),
                )
            }
        }
        Aparece(2, contentAlignment = Alignment.Center) {
            LlamaQueBrilla()
        }
        Aparece(3) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Blanco.copy(alpha = 0.10f),
                border = BorderStroke(1.dp, Blanco.copy(alpha = 0.18f)),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    CalendarioRacha(racha)
                    Text(
                        text = textoRangoRacha(racha),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = Blanco,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp),
                    )
                }
            }
        }
        Spacer(Modifier.weight(0.4f))
        Aparece(4) {
            Text(
                text = if (racha.rachaVigente > 0) {
                    pluralStringResource(R.plurals.resumen_racha_hoy, racha.rachaVigente, racha.rachaVigente, anio + 1)
                } else {
                    stringResource(R.string.resumen_racha_sin_vigente, anio + 1)
                },
                style = MaterialTheme.typography.bodyLarge,
                color = Blanco.copy(alpha = 0.9f),
                textAlign = TextAlign.Center,
            )
        }
        Spacer(Modifier.height(8.dp))
    }
}

/** Cashi abrazando la llama sobre círculos que brillan. */
@Composable
private fun LlamaQueBrilla() {
    val enVistaPrevia = LocalInspectionMode.current
    val transicion = rememberInfiniteTransition(label = "brillo")
    val pulso by transicion.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1600), RepeatMode.Reverse),
        label = "pulso",
    )
    val brillo = if (enVistaPrevia) 0.5f else pulso
    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(176.dp)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = size.minDimension / 2
            drawCircle(Naranja.copy(alpha = 0.10f + brillo * 0.08f), radius = r)
            drawCircle(Naranja.copy(alpha = 0.16f + brillo * 0.10f), radius = r * 0.76f)
            drawCircle(Naranja.copy(alpha = 0.24f + brillo * 0.12f), radius = r * 0.52f)
        }
        ImagenCashi(RecursoCashi.RACHA, contentDescription = null, modifier = Modifier.size(140.dp))
    }
}

/** El mes donde terminó la racha, con sus días en naranja. */
@Composable
private fun CalendarioRacha(racha: HistoriaRacha) {
    val mes = racha.fin.withDayOfMonth(1)
    val iniciales = stringResource(R.string.resumen_dias_semana)
    val vacios = mes.dayOfWeek.value - DayOfWeek.MONDAY.value
    val celdas: List<LocalDate?> = List(vacios) { null } + (1..mes.lengthOfMonth()).map { mes.withDayOfMonth(it) }

    Text(
        text = Formato.mes(mes),
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = Blanco,
        modifier = Modifier.padding(bottom = 6.dp),
    )
    Row(modifier = Modifier.fillMaxWidth()) {
        iniciales.forEach { letra ->
            Text(
                text = letra.toString(),
                style = MaterialTheme.typography.labelSmall,
                color = Blanco.copy(alpha = 0.6f),
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
        }
    }
    celdas.chunked(7).forEach { semana ->
        Row(modifier = Modifier.fillMaxWidth().padding(top = 3.dp)) {
            repeat(7) { i ->
                val dia = semana.getOrNull(i)
                Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f).height(26.dp)) {
                    if (dia != null) {
                        val enRacha = !dia.isBefore(racha.inicio) && !dia.isAfter(racha.fin)
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(24.dp)
                                .background(if (enRacha) Naranja else Color.Transparent, CircleShape),
                        ) {
                            Text(
                                text = dia.dayOfMonth.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (enRacha) FontWeight.Bold else FontWeight.Normal,
                                color = if (enRacha) Negro else Blanco.copy(alpha = 0.45f),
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
    val chica = esPantallaChica()
    // Cashi según lo que más gastó; el de la tarjeta de abajo nunca repite al de arriba ni al de la historia anterior.
    val pose = primeraPoseDistinta(listOf(datos.top.grupo.poseCashi(), RecursoCashi.FELIZ), posesPrevias)
    val poseTotal = primeraPoseDistinta(listOf(RecursoCashi.PENSANDO, RecursoCashi.FELIZ, RecursoCashi.XP), posesPrevias + pose)
    val porcentaje = rememberConteo(datos.top.porcentaje)
    val crecer = rememberAvanceEntrada(retardoMs = 650, duracionMs = 900)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(relleno)
            .padding(horizontal = MARGEN),
    ) {
        Spacer(Modifier.weight(0.2f))
        Aparece(0) {
            Text(
                text = tituloCategoria(datos.top),
                style = estiloGigante(32.sp),
                color = VerdeOscuro,
            )
        }
        Spacer(Modifier.height(14.dp))
        Aparece(1) {
            TarjetaRelieve(fondo = VerdeOscuro, relieve = RelieveOscuro) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.resumen_categoria_numero_uno), style = EstiloEtiqueta.copy(fontSize = 11.sp), color = NaranjaClaro)
                        Text(
                            text = nombreCategoria(datos.top),
                            style = MaterialTheme.typography.titleLarge,
                            color = Blanco,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(stringResource(R.string.resumen_porcentaje, porcentaje), style = estiloGigante(if (chica) 44.sp else 52.sp), color = NaranjaClaro)
                        Text(
                            text = Formato.montoRedondo(datos.top.monto, moneda),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Blanco,
                        )
                    }
                    ImagenCashi(pose, contentDescription = null, modifier = Modifier.size(if (chica) 96.dp else 112.dp))
                }
            }
        }
        Spacer(Modifier.height(if (chica) 12.dp else 18.dp))
        val filas = datos.siguientes + listOfNotNull(datos.otras)
        Column(verticalArrangement = Arrangement.spacedBy(if (chica) 8.dp else 12.dp)) {
            filas.forEachIndexed { i, categoria ->
                Aparece(2 + i) {
                    FilaCategoria(categoria, datos.top.monto, crecer, moneda)
                }
            }
        }
        Spacer(Modifier.weight(0.5f))
        Aparece(3 + filas.size) {
            TarjetaRelieve(fondo = NaranjaClaro, relieve = BordeCampo, relleno = 12.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ImagenCashi(poseTotal, contentDescription = null, modifier = Modifier.size(if (chica) 56.dp else 64.dp))
                    Column(modifier = Modifier.padding(start = 10.dp)) {
                        Text(
                            text = stringResource(R.string.resumen_total_gastado, Formato.montoRedondo(datos.total, moneda)),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = VerdeOscuro,
                        )
                        Text(stringResource(fraseCategoria(datos.top.grupo)), style = MaterialTheme.typography.bodySmall, color = VerdeOscuro)
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun FilaCategoria(categoria: CategoriaDelAnio, montoTop: BigDecimal, crecer: Float, moneda: String) {
    val color = if (categoria.id == null) GrisTexto else colorCategoria(categoria.color, Verde)
    val relativo = if (montoTop.signum() <= 0) 0f else
        categoria.monto.divide(montoTop, 4, RoundingMode.HALF_UP).toFloat().coerceIn(0.04f, 1f)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(34.dp)
                .background(color.copy(alpha = 0.18f), CircleShape),
        ) {
            Icon(iconoCategoria(categoria.icono), contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
        }
        Column(modifier = Modifier.padding(start = 10.dp).weight(1f)) {
            Row {
                Text(
                    text = nombreCategoria(categoria),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = VerdeOscuro,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = stringResource(R.string.resumen_porcentaje_monto, categoria.porcentaje, Formato.montoRedondo(categoria.monto, moneda)),
                    style = MaterialTheme.typography.labelMedium,
                    color = GrisTexto,
                )
            }
            Box(
                modifier = Modifier
                    .padding(top = 4.dp)
                    .fillMaxWidth()
                    .height(10.dp)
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
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(relleno)
            .padding(horizontal = MARGEN),
    ) {
        Spacer(Modifier.weight(0.2f))
        val mejor = datos.mejor
        Aparece(0) {
            Text(
                text = stringResource(if (mejor != null) R.string.resumen_mejor_mes else R.string.resumen_tus_meses),
                style = EstiloEtiqueta,
                color = VerdeOscuro,
            )
        }
        Aparece(1) {
            Text(
                text = if (mejor != null) Formato.nombreMes(mejor.mes) else stringResource(R.string.resumen_sin_mejor_mes_titulo),
                style = estiloGigante(52.sp),
                color = VerdeOscuro,
                maxLines = 1,
            )
        }
        Aparece(2) {
            Text(
                text = if (mejor != null) {
                    stringResource(R.string.resumen_mejor_mes_texto, Formato.montoRedondo(rememberMontoConteo(mejor.sobrante), moneda))
                } else {
                    stringResource(R.string.resumen_sin_mejor_mes_texto)
                },
                style = MaterialTheme.typography.bodyLarge,
                color = VerdeOscuro,
            )
        }
        Spacer(Modifier.weight(0.3f))
        Aparece(3) {
            TarjetaJuego {
                Text(
                    text = stringResource(R.string.resumen_sobro_cada_mes),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = VerdeOscuro,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
                BarrasMeses(datos, crecer)
            }
        }
        Spacer(Modifier.weight(0.3f))
        Aparece(4) {
            TarjetaRelieve(fondo = VerdeOscuro, relieve = RelieveOscuro) {
                Text(stringResource(R.string.resumen_mes_intenso), style = EstiloEtiqueta.copy(fontSize = 11.sp), color = NaranjaClaro)
                Text(
                    text = stringResource(
                        if (datos.intenso.enCurso) R.string.resumen_mes_intenso_en_curso else R.string.resumen_mes_intenso_texto,
                        Formato.nombreMes(datos.intenso.mes),
                        Formato.montoRedondo(datos.intenso.gastos, moneda),
                    ),
                    style = MaterialTheme.typography.titleSmall,
                    color = Blanco,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

private val ALTO_BARRAS = 120.dp

/** Barras verticales del sobrante de cada mes; la mejor con Cashi y su medalla encima. */
@Composable
private fun BarrasMeses(datos: HistoriaMeses, crecer: Float) {
    val maximo = datos.meses.maxOf { it.sobrante.max(BigDecimal.ZERO) }
    Row(
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(ALTO_BARRAS + 46.dp),
    ) {
        datos.meses.forEach { mes ->
            val esMejor = mes == datos.mejor
            val fraccion = if (maximo.signum() <= 0 || mes.sobrante.signum() <= 0) 0.04f else
                mes.sobrante.divide(maximo, 4, RoundingMode.HALF_UP).toFloat().coerceIn(0.04f, 1f)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            ) {
                if (esMejor) {
                    ImagenCashi(RecursoCashi.SUBIDA_NIVEL, contentDescription = null, modifier = Modifier.size(42.dp))
                }
                if (mes.enCurso) {
                    Text(
                        text = stringResource(R.string.resumen_hasta_hoy),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, lineHeight = 10.sp),
                        color = GrisTexto,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                    )
                }
                val color = when {
                    esMejor -> VerdeMedio
                    mes.sobrante.signum() <= 0 -> NaranjaRelieve.copy(alpha = 0.5f)
                    else -> Verde.copy(alpha = 0.55f)
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.8f)
                        .height(ALTO_BARRAS * fraccion * crecer)
                        .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                        .background(color)
                        .drawBehind { if (mes.enCurso) rayas(Blanco.copy(alpha = 0.55f)) },
                )
            }
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
        datos.meses.forEach { mes ->
            Text(
                text = Formato.nombreMes(mes.mes).take(3),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (mes == datos.mejor) FontWeight.Bold else FontWeight.Normal,
                color = if (mes == datos.mejor) VerdeOscuro else GrisTexto,
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
        }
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
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxSize()
            .padding(relleno)
            .padding(horizontal = MARGEN),
    ) {
        Spacer(Modifier.weight(1f))
        Aparece(0) { ImagenCashi(RecursoCashi.PENSANDO, contentDescription = null, modifier = Modifier.size(200.dp)) }
        Aparece(1) {
            Text(
                text = stringResource(R.string.resumen_muy_poco_titulo),
                style = MaterialTheme.typography.headlineMedium,
                color = VerdeOscuro,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 16.dp),
            )
        }
        Aparece(2) {
            Text(
                text = stringResource(R.string.resumen_muy_poco_texto),
                style = MaterialTheme.typography.bodyLarge,
                color = VerdeOscuro,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        if (resumen.totalAnotaciones > 0) {
            Aparece(3) {
                Text(
                    text = pluralStringResource(
                        R.plurals.resumen_muy_poco_llevas, resumen.totalAnotaciones, resumen.totalAnotaciones, resumen.anio,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = GrisTexto,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        }
        Spacer(Modifier.weight(1f))
        Aparece(4) { CashinBoton(texto = stringResource(R.string.resumen_cerrar), onClick = onCerrar) }
        Spacer(Modifier.height(8.dp))
    }
}

// ================================================================== Vistas previas

@Preview(name = "1 · Intro", widthDp = 390, heightDp = 844)
@Composable
private fun IntroPreview() = CashinTheme {
    MarcoHistoria(Historia.INTRO, resumenDeEjemplo.anio, 14, 0, { 0.4f }, onCerrar = {}) { HistoriaIntro(resumenDeEjemplo, it, onEmpezar = {}) }
}

@Preview(name = "1 · Intro · primera vez · 360×740", widthDp = 360, heightDp = 740)
@Composable
private fun IntroChicaPreview() = CashinTheme {
    MarcoHistoria(Historia.INTRO, resumenDeEjemplo.anio, 14, 0, { 0.4f }, onCerrar = {}) {
        HistoriaIntro(resumenDeEjemplo, it, onEmpezar = {}, primeraVez = true)
    }
}

@Preview(name = "2 · Tus anotaciones", widthDp = 390, heightDp = 844)
@Composable
private fun AnotacionesPreview() = CashinTheme {
    MarcoHistoria(Historia.ANOTACIONES, 2026, 14, 1, { 0.4f }, onCerrar = {}) { HistoriaAnotacionesDelAnio(resumenDeEjemplo.anotaciones!!, it) }
}

@Preview(name = "4 · Tu mejor racha", widthDp = 390, heightDp = 844)
@Composable
private fun RachaPreview() = CashinTheme {
    MarcoHistoria(Historia.RACHA, 2026, 14, 3, { 0.4f }, onCerrar = {}) { HistoriaRachaDelAnio(resumenDeEjemplo.racha!!, 2026, it) }
}

@Preview(name = "5 · ¿Dónde se fue tu plata?", widthDp = 390, heightDp = 844)
@Composable
private fun CategoriasPreview() = CashinTheme {
    MarcoHistoria(Historia.CATEGORIAS, 2026, 14, 4, { 0.4f }, onCerrar = {}) { HistoriaCategoriasDelAnio(resumenDeEjemplo.categorias!!, "BOB", it) }
}

@Preview(name = "5 · ¿Dónde se fue tu plata? · 360×740", widthDp = 360, heightDp = 740)
@Composable
private fun CategoriasChicaPreview() = CashinTheme {
    MarcoHistoria(Historia.CATEGORIAS, 2026, 14, 4, { 0.4f }, onCerrar = {}) {
        // Salud: el Cashi de arriba piensa, así que el de abajo cambia de pose.
        val salud = resumenDeEjemplo.categorias!!.let { it.copy(top = it.top.copy(nombre = "Salud", icono = "health", grupo = GrupoCategoria.SALUD)) }
        HistoriaCategoriasDelAnio(salud, "BOB", it, posesPrevias = setOf(RecursoCashi.RACHA))
    }
}

@Preview(name = "7 · Tus meses", widthDp = 390, heightDp = 844)
@Composable
private fun MesesPreview() = CashinTheme {
    MarcoHistoria(Historia.MESES, 2026, 14, 6, { 0.4f }, onCerrar = {}) { HistoriaMesesDelAnio(resumenDeEjemplo.meses!!, "BOB", it) }
}

@Preview(name = "Muy poco", widthDp = 390, heightDp = 844)
@Composable
private fun MuyPocoPreview() = CashinTheme {
    MarcoHistoria(Historia.MUY_POCO, 2026, 1, 0, { 0.4f }, onCerrar = {}) { HistoriaMuyPoco(resumenMuyPocoDeEjemplo, it, onCerrar = {}) }
}
