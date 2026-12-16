package org.ucb.cashin.ui.resumen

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Handshake
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.ucb.cashin.R
import org.ucb.cashin.prediccion.Historia
import org.ucb.cashin.prediccion.HistoriaFuturo
import org.ucb.cashin.prediccion.HistoriaIngresos
import org.ucb.cashin.prediccion.HistoriaUso
import org.ucb.cashin.prediccion.PagosFijos
import org.ucb.cashin.prediccion.Seccion
import org.ucb.cashin.prediccion.UsoSeccion
import org.ucb.cashin.ui.components.ImagenCashi
import org.ucb.cashin.ui.components.RecursoCashi
import org.ucb.cashin.ui.components.TarjetaJuego
import org.ucb.cashin.ui.components.colorCategoria
import org.ucb.cashin.ui.components.dibujarFondoCamino
import org.ucb.cashin.ui.components.iconoCategoria
import org.ucb.cashin.ui.theme.Blanco
import org.ucb.cashin.ui.theme.CashinTheme
import org.ucb.cashin.ui.theme.GrisTexto
import org.ucb.cashin.ui.theme.Naranja
import org.ucb.cashin.ui.theme.NaranjaClaro
import org.ucb.cashin.ui.theme.Verde
import org.ucb.cashin.ui.theme.VerdeClaro
import org.ucb.cashin.ui.theme.VerdeOscuro
import org.ucb.cashin.util.Formato
import java.math.BigDecimal

private val MARGEN = 24.dp

// ================================================================== 8. Tus ingresos y pagos fijos

@Composable
internal fun HistoriaIngresosDelAnio(datos: HistoriaIngresos, moneda: String, anio: Int, relleno: PaddingValues) {
    val chica = esPantallaChica()
    val total = rememberMontoConteo(datos.total)
    val porCien = rememberConteo(datos.ahorroPorCien, retardoMs = 700)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(relleno)
            .padding(horizontal = MARGEN),
    ) {
        Spacer(Modifier.weight(0.2f))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Aparece(0) { Text(stringResource(R.string.resumen_ingresos_titulo), style = EstiloEtiqueta, color = VerdeOscuro) }
                Aparece(1) {
                    TextoQueEntra(
                        texto = Formato.montoRedondo(total, moneda),
                        textoFinal = Formato.montoRedondo(datos.total, moneda),
                        estilo = estiloGigante(if (chica) 38.sp else 46.sp),
                        color = VerdeOscuro,
                    )
                }
                Aparece(2) {
                    Text(stringResource(R.string.resumen_ingresos_texto), style = MaterialTheme.typography.bodyLarge, color = VerdeOscuro)
                }
            }
            Aparece(2) {
                ImagenCashi(RecursoCashi.AHORRO, contentDescription = null, modifier = Modifier.size(if (chica) 92.dp else 116.dp))
            }
        }
        Spacer(Modifier.height(if (chica) 10.dp else 16.dp))
        Aparece(3) {
            TarjetaJuego {
                Text(stringResource(R.string.resumen_ingresos_fuente), style = EstiloEtiqueta.copy(fontSize = 11.sp), color = GrisTexto)
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
                    val color = colorCategoria(datos.fuente.color, Verde)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(38.dp)
                            .background(color.copy(alpha = 0.18f), CircleShape),
                    ) {
                        Icon(iconoCategoria(datos.fuente.icono), contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
                    }
                    Column(modifier = Modifier.padding(start = 10.dp).weight(1f)) {
                        Text(
                            text = datos.fuente.nombre.ifBlank { stringResource(R.string.resumen_sin_categoria) },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = VerdeOscuro,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(Formato.montoRedondo(datos.fuente.monto, moneda), style = MaterialTheme.typography.bodySmall, color = GrisTexto)
                    }
                    Text(stringResource(R.string.resumen_porcentaje, datos.fuente.porcentaje), style = estiloGigante(28.sp), color = Naranja)
                }
            }
        }
        Spacer(Modifier.height(if (chica) 10.dp else 14.dp))
        Aparece(4) {
            TarjetaRelieve(fondo = VerdeOscuro, relieve = RelieveOscuro) {
                if (datos.gastoMasDeLoQueEntro) {
                    Text(
                        text = stringResource(R.string.resumen_ingresos_gastaste_mas),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Blanco,
                    )
                    Text(
                        text = stringResource(R.string.resumen_ingresos_gastaste_mas_texto, anio + 1),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Blanco.copy(alpha = 0.85f),
                        modifier = Modifier.padding(top = 4.dp),
                    )
                } else {
                    val cien = Formato.montoRedondo(BigDecimal(100), moneda)
                    Text(
                        text = stringResource(R.string.resumen_ingresos_de_cada_cien, cien).uppercase(),
                        style = EstiloEtiqueta.copy(fontSize = 11.sp),
                        color = NaranjaClaro,
                    )
                    TextoQueEntra(
                        texto = stringResource(R.string.resumen_ingresos_ahorraste, Formato.montoRedondo(BigDecimal(porCien), moneda)),
                        textoFinal = stringResource(R.string.resumen_ingresos_ahorraste, Formato.montoRedondo(BigDecimal(datos.ahorroPorCien), moneda)),
                        estilo = estiloGigante(if (chica) 30.sp else 34.sp),
                        color = Blanco,
                    )
                }
            }
        }
        Spacer(Modifier.weight(0.4f))
        datos.pagosFijos?.let { pagos ->
            Aparece(5) { TarjetaPagosFijos(pagos, moneda) }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun TarjetaPagosFijos(pagos: PagosFijos, moneda: String) {
    TarjetaJuego {
        Text(stringResource(R.string.resumen_pagos_fijos_titulo), style = EstiloEtiqueta.copy(fontSize = 11.sp), color = GrisTexto)
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(38.dp)
                    .background(Naranja.copy(alpha = 0.16f), CircleShape),
            ) {
                Icon(Icons.Outlined.EventRepeat, contentDescription = null, tint = Naranja, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.padding(start = 10.dp)) {
                Text(
                    text = pluralStringResource(R.plurals.resumen_pagos_fijos_cantidad, pagos.cantidad, pagos.cantidad),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = VerdeOscuro,
                )
                Text(
                    text = stringResource(R.string.resumen_pagos_fijos_mensual, Formato.montoRedondo(pagos.mensual, moneda)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = VerdeOscuro,
                )
            }
        }
        Text(
            text = stringResource(R.string.resumen_pagos_fijos_mayor, pagos.mayorNombre, Formato.montoRedondo(pagos.mayorMensual, moneda)),
            style = MaterialTheme.typography.bodySmall,
            color = GrisTexto,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

// ================================================================== 11. Así usaste Cashin

@Composable
internal fun HistoriaUsoDelAnio(datos: HistoriaUso, anio: Int, relleno: PaddingValues) {
    val chica = esPantallaChica()
    val usadas = rememberConteo(datos.usadas)
    Box(modifier = Modifier.fillMaxSize()) {
        CirculosDecorativos(VerdeClaro)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(relleno)
                .padding(horizontal = MARGEN),
        ) {
            Spacer(Modifier.weight(0.2f))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Aparece(0) { Text(stringResource(R.string.resumen_uso_titulo), style = EstiloEtiqueta, color = NaranjaClaro) }
                    Aparece(1) {
                        Text(
                            text = stringResource(R.string.resumen_uso_exploraste, usadas, datos.secciones.size),
                            style = estiloGigante(if (chica) 26.sp else 30.sp),
                            color = Blanco,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
                Aparece(1) {
                    ImagenCashi(RecursoCashi.INICIO_SESION, contentDescription = null, modifier = Modifier.size(if (chica) 84.dp else 108.dp))
                }
            }
            Spacer(Modifier.height(if (chica) 12.dp else 18.dp))
            // 7 casillas en 2 columnas: la primera (anotar, la de siempre) ocupa las dos.
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                datos.secciones.firstOrNull()?.let { primera ->
                    Aparece(2) { CasillaSeccion(primera, anio, chica, ancha = true, modifier = Modifier.fillMaxWidth()) }
                }
                datos.secciones.drop(1).chunked(2).forEachIndexed { fila, par ->
                    Aparece(3 + fila) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            // Si una casilla lleva la línea de ingresos fijos, toda la fila crece un poco.
                            val conExtra = par.any { it.extra > 0 }
                            par.forEach { CasillaSeccion(it, anio, chica, ancha = false, conExtra = conExtra, modifier = Modifier.weight(1f)) }
                            if (par.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
            Spacer(Modifier.weight(0.4f))
            Aparece(6) {
                Text(
                    text = stringResource(R.string.resumen_uso_pie),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Blanco.copy(alpha = 0.8f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

/**
 * Una sección: blanca con ✓ si la usó; tenue con "Pruébala en 2027" si no.
 * [ancha] pone el ícono al lado del texto; si no, encima, para que los nombres largos entren en media pantalla.
 */
@Composable
private fun CasillaSeccion(
    uso: UsoSeccion,
    anio: Int,
    chica: Boolean,
    ancha: Boolean,
    modifier: Modifier = Modifier,
    conExtra: Boolean = false,
) {
    val usada = uso.usada
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (usada) Blanco else Blanco.copy(alpha = 0.08f),
        border = if (usada) null else BorderStroke(1.dp, Blanco.copy(alpha = 0.18f)),
        modifier = modifier.height(
            when {
                ancha -> if (chica) 54.dp else 60.dp
                else -> (if (chica) 80.dp else 88.dp) + (if (conExtra) 14.dp else 0.dp)
            },
        ),
    ) {
        Box(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            if (ancha) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxSize()) {
                    IconoSeccion(uso)
                    Column(modifier = Modifier.padding(start = 10.dp)) { TextosSeccion(uso, anio) }
                }
            } else {
                Column {
                    IconoSeccion(uso)
                    Column(modifier = Modifier.padding(top = 4.dp)) { TextosSeccion(uso, anio) }
                }
            }
            if (usada) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(if (ancha) Alignment.CenterEnd else Alignment.TopEnd)
                        .size(20.dp)
                        .background(Naranja, CircleShape),
                ) {
                    Icon(Icons.Filled.Check, contentDescription = null, tint = Blanco, modifier = Modifier.size(13.dp))
                }
            }
        }
    }
}

@Composable
private fun IconoSeccion(uso: UsoSeccion) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(28.dp)
            .background(if (uso.usada) VerdeOscuro.copy(alpha = 0.10f) else Blanco.copy(alpha = 0.08f), CircleShape),
    ) {
        Icon(
            imageVector = uso.seccion.icono(),
            contentDescription = null,
            tint = if (uso.usada) VerdeOscuro else Blanco.copy(alpha = 0.5f),
            modifier = Modifier.size(17.dp),
        )
    }
}

@Composable
private fun TextosSeccion(uso: UsoSeccion, anio: Int) {
    Text(
        text = stringResource(uso.seccion.nombre()),
        style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp, lineHeight = 16.sp),
        fontWeight = FontWeight.Bold,
        color = if (uso.usada) VerdeOscuro else Blanco.copy(alpha = 0.6f),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
    // Con solo ingresos fijos (sin pagos), basta la línea de ingresos.
    if (!uso.usada || uso.cantidad > 0) {
        Text(
            text = if (uso.usada) detalleSeccion(uso) else stringResource(R.string.resumen_uso_pruebala, anio + 1),
            style = MaterialTheme.typography.labelSmall,
            color = if (uso.usada) GrisTexto else NaranjaClaro.copy(alpha = 0.8f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
    if (uso.extra > 0) {
        Text(
            text = pluralStringResource(R.plurals.resumen_uso_ingresos_fijos, uso.extra, uso.extra),
            style = MaterialTheme.typography.labelSmall,
            color = GrisTexto,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun Seccion.icono(): ImageVector = when (this) {
    Seccion.ANOTAR -> Icons.Outlined.EditNote
    Seccion.METAS -> Icons.Outlined.Flag
    Seccion.DESAFIOS -> Icons.Outlined.EmojiEvents
    Seccion.DEUDAS -> Icons.Outlined.Handshake
    Seccion.PAGOS_FIJOS -> Icons.Outlined.EventRepeat
    Seccion.CATEGORIAS_PROPIAS -> Icons.Outlined.Category
    Seccion.RACHA_XP -> Icons.Outlined.LocalFireDepartment
}

private fun Seccion.nombre(): Int = when (this) {
    Seccion.ANOTAR -> R.string.resumen_uso_anotar
    Seccion.METAS -> R.string.resumen_uso_metas
    Seccion.DESAFIOS -> R.string.resumen_uso_desafios
    Seccion.DEUDAS -> R.string.resumen_uso_deudas
    Seccion.PAGOS_FIJOS -> R.string.resumen_uso_pagos_fijos
    Seccion.CATEGORIAS_PROPIAS -> R.string.resumen_uso_categorias
    Seccion.RACHA_XP -> R.string.resumen_uso_racha
}

@Composable
private fun detalleSeccion(uso: UsoSeccion): String {
    val n = uso.cantidad
    return when (uso.seccion) {
        Seccion.ANOTAR -> pluralStringResource(R.plurals.resumen_uso_detalle_anotar, n, n)
        Seccion.METAS -> pluralStringResource(R.plurals.resumen_uso_detalle_metas, n, n)
        Seccion.DESAFIOS -> pluralStringResource(R.plurals.resumen_uso_detalle_desafios, n, n)
        Seccion.DEUDAS -> pluralStringResource(R.plurals.resumen_uso_detalle_deudas, n, n)
        Seccion.PAGOS_FIJOS -> pluralStringResource(R.plurals.resumen_uso_detalle_pagos_fijos, n, n)
        Seccion.CATEGORIAS_PROPIAS -> pluralStringResource(R.plurals.resumen_uso_detalle_categorias, n, n)
        Seccion.RACHA_XP -> stringResource(R.string.resumen_uso_detalle_xp, n)
    }
}

// ================================================================== 12. Lo que viene en 2027

/**
 * El cielo y las colinas del camino de la meta (ui/components/FondoCamino.kt) con Cashi mirando
 * al horizonte; abajo, lo que el motor de predicción ve para el mes que viene y para la meta en curso.
 */
@Composable
internal fun HistoriaFuturoDelAnio(datos: HistoriaFuturo, moneda: String, anio: Int, relleno: PaddingValues) {
    val chica = esPantallaChica()
    val tamanoCashi = if (chica) 104.dp else 136.dp
    val esperado = rememberMontoConteo(datos.pronostico.esperado)
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val arriba = relleno.calculateTopPadding()
        // El horizonte queda a la altura de los pies de Cashi.
        val horizonte = arriba + 30.dp + tamanoCashi * 0.8f
        Canvas(modifier = Modifier.fillMaxSize()) { dibujarFondoCamino(yMeta = horizonte.toPx()) }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .padding(relleno)
                .padding(horizontal = MARGEN),
        ) {
            Aparece(0) { Text(stringResource(R.string.resumen_futuro_titulo, anio + 1), style = EstiloEtiqueta, color = VerdeOscuro) }
            Aparece(1) {
                ImagenCashi(RecursoCashi.CAMINO, contentDescription = null, modifier = Modifier.padding(top = 8.dp).size(tamanoCashi))
            }
            Spacer(Modifier.weight(0.3f))
            Aparece(2) {
                TarjetaJuego {
                    Text(
                        text = stringResource(R.string.resumen_futuro_gasto_mes, Formato.nombreMes(datos.mes).uppercase()),
                        style = EstiloEtiqueta.copy(fontSize = 11.sp),
                        color = GrisTexto,
                    )
                    TextoQueEntra(
                        texto = Formato.montoAproximado(esperado, moneda),
                        textoFinal = Formato.montoAproximado(datos.pronostico.esperado, moneda),
                        estilo = estiloGigante(if (chica) 36.sp else 42.sp),
                        color = VerdeOscuro,
                    )
                    // El rango solo si el motor lo da (con un solo mes de historia el margen puede ser cero).
                    if (datos.pronostico.minimo.compareTo(datos.pronostico.maximo) != 0) {
                        Text(
                            text = stringResource(
                                R.string.resumen_futuro_rango,
                                Formato.montoAproximado(datos.pronostico.minimo, moneda),
                                Formato.montoAproximado(datos.pronostico.maximo, moneda),
                            ),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Naranja,
                        )
                    }
                    Text(
                        text = stringResource(R.string.resumen_futuro_motor),
                        style = MaterialTheme.typography.bodySmall,
                        color = GrisTexto,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
            datos.meta?.let { meta ->
                Spacer(Modifier.height(if (chica) 10.dp else 14.dp))
                Aparece(3) {
                    TarjetaRelieve(fondo = VerdeOscuro, relieve = RelieveOscuro) {
                        Text(
                            text = stringResource(R.string.resumen_futuro_meta, meta.nombre).uppercase(),
                            style = EstiloEtiqueta.copy(fontSize = 11.sp),
                            color = NaranjaClaro,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = stringResource(R.string.resumen_futuro_meta_fecha, Formato.mesEnFrase(meta.fecha)),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Blanco,
                        )
                        val extra = meta.ahorroExtra
                        val semanas = meta.semanasAntes
                        if (extra != null && semanas != null) {
                            Text(
                                text = pluralStringResource(R.plurals.resumen_futuro_meta_extra, semanas, semanas, Formato.montoRedondo(extra, moneda)),
                                style = MaterialTheme.typography.bodyMedium,
                                color = Blanco.copy(alpha = 0.85f),
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.weight(0.4f))
            Aparece(4) {
                Text(
                    text = stringResource(R.string.resumen_futuro_acompana, anio + 1),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = VerdeOscuro,
                    textAlign = TextAlign.Center,
                )
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

// ================================================================== Vistas previas

@Preview(name = "8 · Tus ingresos y pagos fijos", widthDp = 390, heightDp = 844)
@Composable
private fun IngresosPreview() = CashinTheme {
    MarcoHistoria(Historia.INGRESOS, 2026, 14, 7, { 0.4f }, onCerrar = {}) { HistoriaIngresosDelAnio(resumenDeEjemplo.ingresos!!, "BOB", 2026, it) }
}

@Preview(name = "8 · Tus ingresos y pagos fijos · 360×740", widthDp = 360, heightDp = 740)
@Composable
private fun IngresosChicaPreview() = CashinTheme {
    MarcoHistoria(Historia.INGRESOS, 2026, 14, 7, { 0.4f }, onCerrar = {}) { HistoriaIngresosDelAnio(resumenDeEjemplo.ingresos!!, "BOB", 2026, it) }
}

@Preview(name = "8 · Gastó más de lo que entró · 360×740", widthDp = 360, heightDp = 740)
@Composable
private fun IngresosNegativoPreview() = CashinTheme {
    MarcoHistoria(Historia.INGRESOS, 2026, 14, 7, { 0.4f }, onCerrar = {}) {
        HistoriaIngresosDelAnio(resumenDeEjemplo.ingresos!!.copy(ahorroPorCien = 0, gastoMasDeLoQueEntro = true, pagosFijos = null), "BOB", 2026, it)
    }
}

@Preview(name = "11 · Así usaste Cashin", widthDp = 390, heightDp = 844)
@Composable
private fun UsoPreview() = CashinTheme {
    MarcoHistoria(Historia.USO, 2026, 14, 10, { 0.4f }, onCerrar = {}) { HistoriaUsoDelAnio(resumenDeEjemplo.uso!!, 2026, it) }
}

@Preview(name = "11 · Así usaste Cashin · 360×740", widthDp = 360, heightDp = 740)
@Composable
private fun UsoChicaPreview() = CashinTheme {
    MarcoHistoria(Historia.USO, 2026, 14, 10, { 0.4f }, onCerrar = {}) { HistoriaUsoDelAnio(resumenDeEjemplo.uso!!, 2026, it) }
}

@Preview(name = "12 · Lo que viene en 2027", widthDp = 390, heightDp = 844)
@Composable
private fun FuturoPreview() = CashinTheme {
    MarcoHistoria(Historia.FUTURO, 2026, 14, 11, { 0.4f }, onCerrar = {}) { HistoriaFuturoDelAnio(resumenDeEjemplo.futuro!!, "BOB", 2026, it) }
}

@Preview(name = "12 · Lo que viene en 2027 · 360×740", widthDp = 360, heightDp = 740)
@Composable
private fun FuturoChicaPreview() = CashinTheme {
    MarcoHistoria(Historia.FUTURO, 2026, 14, 11, { 0.4f }, onCerrar = {}) { HistoriaFuturoDelAnio(resumenDeEjemplo.futuro!!, "BOB", 2026, it) }
}
