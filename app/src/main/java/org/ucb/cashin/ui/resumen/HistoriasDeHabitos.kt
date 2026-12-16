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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.zIndex
import org.ucb.cashin.ui.theme.Negro
import org.ucb.cashin.ui.theme.NaranjaTexto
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
        FondoVivo(acento = Naranja, colorMarca = VerdeOscuro)
        ColumnaHistoria(relleno, e, verticalArrangement = Arrangement.spacedBy(e.dp(10f))) {
            // Arriba: el sol, el atardecer o la luna enorme asomándose por la esquina, detrás del encabezado.
            val tamanoIcono = minOf(e.ancho * 0.5f, e.dp(200f))
            val asoma = tamanoIcono * 0.22f
            Box(modifier = Modifier.fillMaxWidth().heightIn(min = tamanoIcono * 0.92f)) {
                Aparece(1, modifier = Modifier.align(Alignment.TopEnd).offset(x = e.margen + asoma - e.margen * 0.2f)) {
                    IconoMomento(datos.momento, tamanoIcono)
                }
                // Los textos van pegados abajo del encabezado, junto a la tarjeta: el aire queda arriba, al lado del sol.
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(end = tamanoIcono - asoma - e.margen * 0.8f + 8.dp),
                ) {
                    Aparece(0) { Text(stringResource(R.string.resumen_momento_titulo), style = EstiloEtiqueta, color = VerdeOscuro) }
                    Aparece(1) {
                        Text(
                            text = stringResource(datos.momento.nombre()),
                            style = estiloTitulo(e),
                            color = VerdeOscuro,
                            modifier = Modifier.padding(top = 4.dp, bottom = 4.dp),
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
            }
            // Abajo: Cashi pensando se asoma desde la esquina, junto a su frase. Sin barras (no hubo gastos),
            // esta fila se queda con el alto que sobra y Cashi crece con ella: nunca un espacio vacío.
            val sinBarras = dia == null
            Aparece(4, modifier = if (sinBarras) Modifier.weight(1f) else Modifier) {
                Row(verticalAlignment = Alignment.Bottom, modifier = if (sinBarras) Modifier.fillMaxHeight() else Modifier) {
                    if (sinBarras) {
                        CashiConHalo(
                            RecursoCashi.PENSANDO,
                            colorHalo = Naranja,
                            maximo = e.cashi(0.45f),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                    } else {
                        ImagenCashi(
                            RecursoCashi.PENSANDO,
                            contentDescription = null,
                            modifier = Modifier
                                .offset(x = -e.margen * 0.6f)
                                .size(e.dp(124f)),
                        )
                    }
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
        // Sin marca de agua: las tarjetas y sus textos ocupan casi toda la pantalla.
        FondoVivo(acento = Naranja, colorMarca = VerdeOscuro)
        ColumnaHistoria(relleno, e, verticalArrangement = Arrangement.spacedBy(e.dp(10f))) {
            // En pantallas muy bajas (o con la letra agrandada) se omiten las líneas secundarias para que nada
            // quede cortado: primero "¿Te acuerdas?" y "Es N veces tu promedio", después la tarjeta del más pequeño.
            val altoEfectivo = e.alto / LocalDensity.current.fontScale
            val compacto = altoEfectivo < ALTO_RECORDS_COMPLETO
            val sinMenor = altoEfectivo < ALTO_RECORDS_CON_MENOR
            // Arriba de la tarjeta: la etiqueta y el título (estilo compartido) pegados a la izquierda, y a la derecha
            // Cashi preocupado, en el lugar que deja el título, asomándose sobre la tarjeta. Nunca encima del título.
            ZonaTituloRecords(
                e = e,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                titulo = {
                    Column {
                        Aparece(0) { Text(stringResource(R.string.resumen_records_titulo), style = EstiloEtiqueta, color = VerdeOscuro) }
                        Aparece(1) {
                            Text(
                                text = stringResource(R.string.resumen_records_momentos),
                                style = estiloTitulo(e),
                                color = VerdeOscuro,
                                modifier = Modifier.padding(top = SEPARACION_TITULO),
                            )
                        }
                    }
                },
                tarjeta = { Aparece(1) { TarjetaGastoMayor(datos, mayor, moneda, e, reservaCashi = e.ancho * 0.4f, compacto = compacto) } },
                cashi = { Aparece(1) { ImagenCashi(RecursoCashi.PREOCUPADO, contentDescription = null, modifier = Modifier.fillMaxSize()) } },
            )
            if (!sinMenor) {
                datos.menor?.let { menor ->
                    Aparece(2) { TarjetaGastoMenor(menor, moneda, e) }
                }
            }
            // El día de más gasto solo si dice algo distinto del récord; si no, el gasto promedio.
            Aparece(3) {
                if (datos.diaDistintoAlRecord) {
                    TarjetaNaranja(
                        icono = Icons.Outlined.CalendarMonth,
                        etiqueta = stringResource(R.string.resumen_records_dia),
                        texto = stringResource(
                            R.string.resumen_records_dia_texto,
                            Formato.fechaEnFrase(datos.diaMayor),
                            Formato.montoRedondo(datos.montoDiaMayor, moneda),
                        ),
                        detalle = null,
                        e = e,
                    )
                } else {
                    TarjetaNaranja(
                        icono = Icons.AutoMirrored.Outlined.ReceiptLong,
                        etiqueta = stringResource(R.string.resumen_records_promedio),
                        texto = stringResource(R.string.resumen_records_promedio_texto, Formato.montoRedondo(datos.promedioGasto, moneda)),
                        detalle = pluralStringResource(R.plurals.resumen_records_cantidad_gastos, datos.cantidadGastos, datos.cantidadGastos),
                        e = e,
                    )
                }
            }
        }
    }
}

/**
 * Qué parte de Cashi queda por delante del borde de la tarjeta. Es menos que el relleno de la tarjeta más
 * su primera línea, así Cashi nunca tapa la categoría.
 */
private const val ASOMA_CASHI = 0.18f

/** Lo que separa el título de la etiqueta, de Cashi y de la tarjeta (8 dp). */
private val SEPARACION_TITULO = 8.dp

/** Con menos alto que esto (a letra normal), la tarjeta del récord omite sus líneas secundarias. */
private val ALTO_RECORDS_COMPLETO = 600.dp

/** Con menos alto que esto, tampoco entra la tarjeta del gasto más pequeño. */
private val ALTO_RECORDS_CON_MENOR = 520.dp

/** Si a Cashi le queda menos que esto al lado del título, no se dibuja (nunca se achica hasta tapar algo). */
private val CASHI_MINIMO_RECORDS = 56.dp

/**
 * La etiqueta y el título, la tarjeta del récord debajo y Cashi a la derecha del título. Primero se miden el
 * título y la tarjeta con su alto natural (nunca se aplastan); la fila del título se queda con el alto que sobre,
 * y Cashi crece con ella, solo en el ancho que deja el título (puede salirse hacia el borde derecho).
 */
@Composable
private fun ZonaTituloRecords(
    e: Espacio,
    modifier: Modifier,
    titulo: @Composable () -> Unit,
    tarjeta: @Composable () -> Unit,
    cashi: @Composable () -> Unit,
) {
    Layout(contents = listOf(titulo, tarjeta, cashi), modifier = modifier) { (medibleTitulo, medibleTarjeta, medibleCashi), restricciones ->
        val ancho = restricciones.maxWidth
        val separacion = SEPARACION_TITULO.roundToPx()
        val libres = Constraints(maxWidth = ancho)
        val tituloMedido = medibleTitulo.first().measure(libres)
        val tarjetaMedida = medibleTarjeta.first().measure(Constraints(minWidth = ancho, maxWidth = ancho))
        val alto = if (restricciones.hasBoundedHeight) restricciones.maxHeight else tituloMedido.height + separacion + tarjetaMedida.height
        // La fila del título: su alto natural, o todo lo que sobre arriba de la tarjeta si es más.
        val fila = maxOf(tituloMedido.height + separacion, alto - tarjetaMedida.height)
        val yTarjeta = fila
        val anchoParaCashi = ancho - tituloMedido.width - separacion + e.margen.roundToPx()
        val lado = minOf((fila / (1f - ASOMA_CASHI)).toInt(), anchoParaCashi, e.cashi(0.42f).roundToPx())
        val cashiMedido = if (lado >= CASHI_MINIMO_RECORDS.roundToPx()) medibleCashi.first().measure(Constraints.fixed(lado, lado)) else null
        layout(ancho, maxOf(alto, fila + tarjetaMedida.height)) {
            tituloMedido.place(0, yTarjeta - separacion - tituloMedido.height)
            tarjetaMedida.place(0, yTarjeta)
            // Se asoma sobre el borde de la tarjeta y se dibuja por encima de ella, nunca sobre el título.
            cashiMedido?.place(tituloMedido.width + separacion, yTarjeta - (lado * (1f - ASOMA_CASHI)).toInt(), zIndex = 1f)
        }
    }
}

/** El gasto más grande, de arriba abajo: categoría, nota, fecha, el monto enorme y cómo se compara. */
@Composable
private fun TarjetaGastoMayor(
    datos: HistoriaRecords,
    mayor: BigDecimal,
    moneda: String,
    e: Espacio,
    reservaCashi: Dp,
    compacto: Boolean = false,
) {
    val record = datos.mayor
    TarjetaRelieve(fondo = VerdeOscuro, relieve = RelieveOscuro, relleno = e.dp(18f)) {
        // La primera línea deja libre la esquina donde se asoma Cashi.
        Text(
            text = stringResource(R.string.resumen_records_mayor),
            style = EstiloEtiqueta.copy(fontSize = 11.sp),
            color = NaranjaClaro,
            modifier = Modifier.padding(end = reservaCashi),
        )
        EtiquetaCategoria(record.categoria, colorTexto = Blanco)
        // Una nota de menos de 3 letras («si») no aporta nada: la fecha sube a su lugar.
        record.nota?.takeIf { nota -> nota.count { it.isLetter() } >= 3 }?.let { nota ->
            Text(
                text = stringResource(R.string.resumen_records_nota, nota),
                style = MaterialTheme.typography.titleMedium.copy(fontSize = e.sp(17f)),
                fontWeight = FontWeight.Bold,
                color = Blanco,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
        Text(
            text = Formato.fechaEnFrase(record.fecha),
            style = MaterialTheme.typography.bodyMedium,
            color = Blanco.copy(alpha = 0.85f),
            modifier = Modifier.padding(top = 2.dp),
        )
        TextoQueEntra(
            texto = Formato.montoRedondo(mayor, moneda),
            textoFinal = Formato.montoRedondo(record.monto, moneda),
            estilo = estiloGigante(e.sp(84f)),
            color = Blanco,
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        )
        Text(
            text = stringResource(R.string.resumen_records_parte_categoria, datos.porcentajeCategoria, nombreDe(record.categoria)),
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = e.sp(15f), lineHeight = e.sp(21f)),
            color = Blanco,
        )
        if (!compacto && datos.vecesPromedio >= 2) {
            Text(
                text = stringResource(R.string.resumen_records_veces_promedio, datos.vecesPromedio, Formato.montoRedondo(datos.promedioGasto, moneda)),
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = e.sp(15f), lineHeight = e.sp(21f)),
                fontWeight = FontWeight.Bold,
                color = NaranjaClaro,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        if (!compacto) Text(
            text = stringResource(R.string.resumen_records_te_acuerdas),
            style = MaterialTheme.typography.titleMedium.copy(fontSize = e.sp(17f)),
            fontWeight = FontWeight.Bold,
            color = NaranjaClaro,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

/** Tarjeta naranja con ícono; el texto va en negro, que es el que se lee bien sobre naranja. */
@Composable
private fun TarjetaNaranja(icono: ImageVector, etiqueta: String, texto: String, detalle: String?, e: Espacio) {
    TarjetaRelieve(fondo = Naranja, relieve = NaranjaRelieve, relleno = e.dp(14f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(e.dp(50f))
                    .background(Blanco, CircleShape),
            ) {
                Icon(icono, contentDescription = null, tint = NaranjaTexto, modifier = Modifier.size(e.dp(28f)))
            }
            Column(modifier = Modifier.padding(start = 12.dp)) {
                Text(etiqueta, style = EstiloEtiqueta.copy(fontSize = 11.sp), color = Negro)
                Text(
                    text = texto,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = e.sp(17f)),
                    fontWeight = FontWeight.Bold,
                    color = Negro,
                )
                detalle?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = Negro) }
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
    // El día de más gasto es el mismo récord solo: se muestra el gasto promedio.
    MarcoHistoria(Historia.RECORDS, 2026, 14, 5, { 0.4f }, onCerrar = {}) { HistoriaRecordsDelAnio(resumenDeEjemplo.records!!, "BOB", it) }
}

@VistasHistoria
@Composable
private fun RecordsDiaDistintoPreview() = CashinTheme {
    val records = resumenDeEjemplo.records!!.copy(montoDiaMayor = BigDecimal("1620"), gastosDiaMayor = 3)
    MarcoHistoria(Historia.RECORDS, 2026, 14, 5, { 0.4f }, onCerrar = {}) { HistoriaRecordsDelAnio(records, "BOB", it) }
}
