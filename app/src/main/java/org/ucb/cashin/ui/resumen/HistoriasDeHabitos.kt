package org.ucb.cashin.ui.resumen

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.ucb.cashin.R
import org.ucb.cashin.prediccion.CategoriaCorta
import org.ucb.cashin.prediccion.GastoRecord
import org.ucb.cashin.prediccion.Historia
import org.ucb.cashin.prediccion.HistoriaMomento
import org.ucb.cashin.prediccion.HistoriaRecords
import org.ucb.cashin.prediccion.MomentoDia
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
import org.ucb.cashin.ui.theme.Verde
import org.ucb.cashin.ui.theme.VerdeClaro
import org.ucb.cashin.ui.theme.VerdeOscuro
import org.ucb.cashin.util.Formato
import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// ================================================================== 3. Tu momento favorito

@Composable
internal fun HistoriaMomentoDelAnio(datos: HistoriaMomento, moneda: String, relleno: PaddingValues) {
    val porcentaje = rememberConteo(datos.porcentaje)
    val crecer = rememberAvanceEntrada(retardoMs = 600, duracionMs = 900)
    HistoriaConEspacio(relleno) { e ->
        FondoVivo(
            acento = Naranja,
            colorMarca = VerdeOscuro,
            marca = stringResource(R.string.resumen_porcentaje, datos.porcentaje),
            alturaMarca = 0.55f,
        )
        ColumnaHistoria(relleno, e, verticalArrangement = Arrangement.spacedBy(e.dp(10f))) {
            // Arriba: el sol, el atardecer o la luna enorme asomándose por la esquina, detrás del encabezado.
            val tamanoIcono = minOf(e.ancho * 0.5f, e.dp(200f))
            val asoma = tamanoIcono * 0.22f
            Box(modifier = Modifier.fillMaxWidth().heightIn(min = tamanoIcono * 0.92f)) {
                Aparece(1, modifier = Modifier.align(Alignment.TopEnd).offset(x = e.margen + asoma - e.margen * 0.2f)) {
                    IconoMomento(datos.momento, tamanoIcono)
                }
                Column(modifier = Modifier.padding(end = tamanoIcono - asoma - e.margen * 0.8f + 8.dp)) {
                    Aparece(0) { Text(stringResource(R.string.resumen_momento_titulo), style = EstiloEtiqueta, color = VerdeOscuro) }
                    Aparece(1) {
                        val nombre = stringResource(datos.momento.nombre())
                        TextoQueEntra(
                            texto = nombre,
                            textoFinal = nombre,
                            estilo = estiloGigante(e.sp(64f)),
                            color = VerdeOscuro,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Aparece(2) {
                        Text(
                            text = stringResource(datos.momento.frasePorcentaje(), porcentaje),
                            style = MaterialTheme.typography.bodyLarge.copy(fontSize = e.sp(16f), lineHeight = e.sp(22f)),
                            fontWeight = FontWeight.Medium,
                            color = VerdeOscuro,
                        )
                    }
                }
            }
            // Centro: las barras de L a D llenan todo el alto que queda.
            val dia = datos.diaMasGasto
            if (dia != null) {
                Aparece(3, modifier = Modifier.weight(1f)) {
                    TarjetaClara(llenar = true) {
                        Text(stringResource(R.string.resumen_momento_gasto_por_dia), style = EstiloEtiqueta.copy(fontSize = 11.sp), color = GrisTexto)
                        BarrasSemana(datos, crecer, modifier = Modifier.weight(1f))
                        Text(
                            text = stringResource(
                                R.string.resumen_momento_dia_mas_gasto,
                                stringArrayResource(R.array.resumen_los_dias)[dia.value - 1],
                                Formato.montoRedondo(datos.montoDiaMasGasto, moneda),
                            ),
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = e.sp(15f), lineHeight = e.sp(21f)),
                            fontWeight = FontWeight.Bold,
                            color = VerdeOscuro,
                            modifier = Modifier.padding(top = 10.dp),
                        )
                    }
                }
            } else {
                Spacer(Modifier.weight(1f))
            }
            // Abajo: Cashi pensando se asoma desde la esquina, junto a su frase.
            Aparece(4) {
                Row(verticalAlignment = Alignment.Bottom) {
                    ImagenCashi(
                        RecursoCashi.PENSANDO,
                        contentDescription = null,
                        modifier = Modifier
                            .offset(x = -e.margen * 0.6f)
                            .size(e.dp(124f)),
                    )
                    TarjetaRelieve(
                        fondo = NaranjaClaro,
                        relieve = BordeCampo,
                        relleno = 14.dp,
                        modifier = Modifier
                            .weight(1f)
                            .padding(bottom = e.dp(10f)),
                    ) {
                        Text(
                            text = stringResource(datos.momento.fraseFinal()),
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = e.sp(15f), lineHeight = e.sp(21f)),
                            fontWeight = FontWeight.Medium,
                            color = VerdeOscuro,
                        )
                    }
                }
            }
        }
    }
}

/** Sol, atardecer o luna, dibujados con vectores sobre un círculo verde oscuro. */
@Composable
private fun IconoMomento(momento: MomentoDia, tamano: Dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(tamano)) {
        val r = size.minDimension / 2
        val c = center
        drawCircle(VerdeOscuro, radius = r)
        when (momento) {
            MomentoDia.MANANA -> {
                val sol = r * 0.34f
                repeat(8) { i ->
                    val angulo = i * PI / 4
                    val direccion = Offset(cos(angulo).toFloat(), sin(angulo).toFloat())
                    drawLine(NaranjaClaro, c + direccion * (sol * 1.35f), c + direccion * (sol * 1.8f), strokeWidth = r * 0.09f, cap = StrokeCap.Round)
                }
                drawCircle(Naranja, radius = sol, center = c)
            }
            MomentoDia.TARDE -> {
                val horizonte = c.y + r * 0.2f
                val sol = r * 0.38f
                clipRect(bottom = horizonte) {
                    // Solo los rayos de arriba: el sol se está escondiendo.
                    for (i in 0..4) {
                        val angulo = PI + i * PI / 4
                        val direccion = Offset(cos(angulo).toFloat(), sin(angulo).toFloat())
                        drawLine(
                            NaranjaClaro,
                            Offset(c.x, horizonte) + direccion * (sol * 1.3f),
                            Offset(c.x, horizonte) + direccion * (sol * 1.72f),
                            strokeWidth = r * 0.08f,
                            cap = StrokeCap.Round,
                        )
                    }
                    drawCircle(Naranja, radius = sol, center = Offset(c.x, horizonte))
                }
                drawLine(NaranjaClaro, Offset(c.x - r * 0.6f, horizonte), Offset(c.x + r * 0.6f, horizonte), strokeWidth = r * 0.08f, cap = StrokeCap.Round)
                drawLine(
                    NaranjaClaro.copy(alpha = 0.55f),
                    Offset(c.x - r * 0.36f, horizonte + r * 0.2f),
                    Offset(c.x + r * 0.36f, horizonte + r * 0.2f),
                    strokeWidth = r * 0.07f,
                    cap = StrokeCap.Round,
                )
            }
            MomentoDia.NOCHE -> {
                val luna = r * 0.44f
                val centroLuna = c + Offset(-r * 0.06f, r * 0.04f)
                drawCircle(NaranjaClaro, radius = luna, center = centroLuna)
                drawCircle(VerdeOscuro, radius = luna * 0.86f, center = centroLuna + Offset(luna * 0.5f, -luna * 0.32f))
                drawCircle(Blanco, radius = r * 0.05f, center = c + Offset(r * 0.42f, r * 0.34f))
                drawCircle(Blanco.copy(alpha = 0.8f), radius = r * 0.035f, center = c + Offset(r * 0.2f, -r * 0.5f))
                drawCircle(Blanco.copy(alpha = 0.6f), radius = r * 0.03f, center = c + Offset(-r * 0.52f, -r * 0.34f))
            }
        }
    }
}

/** L M M J V S D con el gasto de cada día; el de más gasto en naranja. Ocupa el alto que le den. */
@Composable
private fun BarrasSemana(datos: HistoriaMomento, crecer: Float, modifier: Modifier = Modifier) {
    val maximo = datos.gastoPorDia.maxOrNull() ?: BigDecimal.ZERO
    val iniciales = stringResource(R.string.resumen_dias_semana)
    Column(modifier = modifier) {
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(top = 10.dp),
        ) {
            datos.gastoPorDia.forEachIndexed { i, monto ->
                val fraccion = if (maximo.signum() <= 0 || monto.signum() <= 0) 0.03f else
                    monto.divide(maximo, 4, RoundingMode.HALF_UP).toFloat().coerceIn(0.05f, 1f)
                val esMayor = datos.diaMasGasto?.value == i + 1
                Box(
                    contentAlignment = Alignment.BottomCenter,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(fraccion * crecer)
                            .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                            .background(if (esMayor) Naranja else VerdeClaro),
                    )
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
            iniciales.forEachIndexed { i, letra ->
                val esMayor = datos.diaMasGasto?.value == i + 1
                Text(
                    text = letra.toString(),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (esMayor) FontWeight.Bold else FontWeight.Normal,
                    color = if (esMayor) VerdeOscuro else GrisTexto,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

internal fun MomentoDia.nombre(): Int = when (this) {
    MomentoDia.MANANA -> R.string.resumen_momento_manana
    MomentoDia.TARDE -> R.string.resumen_momento_tarde
    MomentoDia.NOCHE -> R.string.resumen_momento_noche
}

private fun MomentoDia.frasePorcentaje(): Int = when (this) {
    MomentoDia.MANANA -> R.string.resumen_momento_porcentaje_manana
    MomentoDia.TARDE -> R.string.resumen_momento_porcentaje_tarde
    MomentoDia.NOCHE -> R.string.resumen_momento_porcentaje_noche
}

private fun MomentoDia.fraseFinal(): Int = when (this) {
    MomentoDia.MANANA -> R.string.resumen_momento_frase_manana
    MomentoDia.TARDE -> R.string.resumen_momento_frase_tarde
    MomentoDia.NOCHE -> R.string.resumen_momento_frase_noche
}

// ================================================================== 6. Tus récords

@Composable
internal fun HistoriaRecordsDelAnio(datos: HistoriaRecords, moneda: String, relleno: PaddingValues) {
    val mayor = rememberMontoConteo(datos.mayor.monto)
    HistoriaConEspacio(relleno) { e ->
        FondoVivo(acento = Naranja, colorMarca = VerdeOscuro, marca = datos.mayor.fecha.year.toString(), alturaMarca = 0.8f)
        ColumnaHistoria(relleno, e, verticalArrangement = Arrangement.spacedBy(e.dp(10f))) {
            Aparece(0) { Text(stringResource(R.string.resumen_records_titulo), style = EstiloEtiqueta, color = VerdeOscuro) }
            // La tarjeta héroe: el gasto más grande con el monto enorme y Cashi preocupado asomándose por arriba.
            Aparece(1, modifier = Modifier.weight(1f)) {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val tamanoCashi = minOf(maxHeight * 0.5f, maxWidth * 0.42f, e.dp(170f))
                    val asoma = tamanoCashi * 0.3f
                    TarjetaRelieve(
                        fondo = VerdeOscuro,
                        relieve = RelieveOscuro,
                        relleno = e.dp(18f),
                        llenar = true,
                        modifier = Modifier.padding(top = asoma),
                    ) {
                        Column(modifier = Modifier.padding(end = tamanoCashi * 0.85f)) {
                            Text(stringResource(R.string.resumen_records_mayor), style = EstiloEtiqueta.copy(fontSize = 11.sp), color = NaranjaClaro)
                            EtiquetaCategoria(datos.mayor.categoria, colorTexto = Blanco)
                        }
                        Spacer(Modifier.weight(1f))
                        TextoQueEntra(
                            texto = Formato.montoRedondo(mayor, moneda),
                            textoFinal = Formato.montoRedondo(datos.mayor.monto, moneda),
                            estilo = estiloGigante(e.sp(84f)),
                            color = Blanco,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(
                            text = listOfNotNull(datos.mayor.nota, Formato.fechaEnFrase(datos.mayor.fecha)).joinToString(stringResource(R.string.resumen_separador)),
                            style = MaterialTheme.typography.bodyLarge.copy(fontSize = e.sp(16f)),
                            color = Blanco.copy(alpha = 0.88f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = stringResource(R.string.resumen_records_te_acuerdas),
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = e.sp(17f)),
                            fontWeight = FontWeight.Bold,
                            color = NaranjaClaro,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                    ImagenCashi(
                        RecursoCashi.PREOCUPADO,
                        contentDescription = null,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = e.margen * 0.4f)
                            .size(tamanoCashi),
                    )
                }
            }
            datos.menor?.let { menor ->
                Aparece(2) { TarjetaGastoMenor(menor, moneda, e) }
            }
            Aparece(3) {
                TarjetaRelieve(fondo = Naranja, relieve = NaranjaRelieve, relleno = e.dp(14f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(e.dp(50f))
                                .background(Blanco, CircleShape),
                        ) {
                            Icon(Icons.Outlined.CalendarMonth, contentDescription = null, tint = Naranja, modifier = Modifier.size(e.dp(28f)))
                        }
                        Column(modifier = Modifier.padding(start = 12.dp)) {
                            Text(stringResource(R.string.resumen_records_dia), style = EstiloEtiqueta.copy(fontSize = 11.sp), color = VerdeOscuro)
                            Text(
                                text = stringResource(
                                    R.string.resumen_records_dia_texto,
                                    Formato.fechaEnFrase(datos.diaMayor),
                                    Formato.montoRedondo(datos.montoDiaMayor, moneda),
                                ),
                                style = MaterialTheme.typography.titleMedium.copy(fontSize = e.sp(17f)),
                                fontWeight = FontWeight.Bold,
                                color = Blanco,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TarjetaGastoMenor(menor: GastoRecord, moneda: String, e: Espacio) {
    TarjetaClara(relleno = e.dp(14f)) {
        Text(stringResource(R.string.resumen_records_menor), style = EstiloEtiqueta.copy(fontSize = 11.sp), color = GrisTexto)
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
            val color = colorCategoria(menor.categoria.color, Verde)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(e.dp(42f))
                    .background(color.copy(alpha = 0.18f), CircleShape),
            ) {
                Icon(iconoCategoria(menor.categoria.icono), contentDescription = null, tint = color, modifier = Modifier.size(e.dp(22f)))
            }
            Column(modifier = Modifier.padding(start = 10.dp).weight(1f)) {
                Text(
                    text = nombreDe(menor.categoria),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = VerdeOscuro,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                menor.nota?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = GrisTexto, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Text(
                text = Formato.monto(menor.monto, moneda),
                style = MaterialTheme.typography.titleLarge.copy(fontSize = e.sp(22f)),
                fontWeight = FontWeight.ExtraBold,
                color = VerdeOscuro,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
    }
}

/** Ícono y nombre de la categoría, con su color. */
@Composable
private fun EtiquetaCategoria(categoria: CategoriaCorta, colorTexto: Color) {
    val color = colorCategoria(categoria.color, Verde)
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 2.dp)) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(26.dp)
                .background(color, CircleShape),
        ) {
            Icon(iconoCategoria(categoria.icono), contentDescription = null, tint = Blanco, modifier = Modifier.size(15.dp))
        }
        Text(
            text = nombreDe(categoria),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = colorTexto,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 8.dp),
        )
    }
}

@Composable
private fun nombreDe(categoria: CategoriaCorta): String =
    categoria.nombre.ifBlank { stringResource(R.string.resumen_sin_categoria) }

// ================================================================== Vistas previas

@VistasHistoria
@Composable
private fun MomentoPreview() = CashinTheme {
    MarcoHistoria(Historia.MOMENTO, 2026, 14, 2, { 0.4f }, onCerrar = {}) { HistoriaMomentoDelAnio(resumenDeEjemplo.momento!!, "BOB", it) }
}

@Preview(name = "3 · Mañana, tarde y noche", widthDp = 390, heightDp = 120)
@Composable
private fun IconosMomentoPreview() = CashinTheme {
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(16.dp)) {
        MomentoDia.entries.forEach { IconoMomento(it, 76.dp) }
    }
}

@VistasHistoria
@Composable
private fun RecordsPreview() = CashinTheme {
    MarcoHistoria(Historia.RECORDS, 2026, 14, 5, { 0.4f }, onCerrar = {}) { HistoriaRecordsDelAnio(resumenDeEjemplo.records!!, "BOB", it) }
}
