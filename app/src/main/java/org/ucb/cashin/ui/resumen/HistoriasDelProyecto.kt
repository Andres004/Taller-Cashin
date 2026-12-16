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
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
import org.ucb.cashin.ui.components.BarraProgreso
import org.ucb.cashin.ui.components.ImagenCashi
import org.ucb.cashin.ui.components.RecursoCashi
import org.ucb.cashin.ui.components.colorCategoria
import org.ucb.cashin.ui.components.dibujarFondoCamino
import org.ucb.cashin.ui.components.iconoCategoria
import org.ucb.cashin.ui.theme.Blanco
import org.ucb.cashin.ui.theme.CashinTheme
import org.ucb.cashin.ui.theme.GrisTexto
import org.ucb.cashin.ui.theme.Naranja
import org.ucb.cashin.ui.theme.NaranjaClaro
import org.ucb.cashin.ui.theme.NaranjaTexto
import org.ucb.cashin.ui.theme.Verde
import org.ucb.cashin.ui.theme.VerdeClaro
import org.ucb.cashin.ui.theme.VerdeOscuro
import org.ucb.cashin.util.Formato
import java.math.BigDecimal

// ================================================================== 8. Tus ingresos y pagos fijos

@Composable
internal fun HistoriaIngresosDelAnio(datos: HistoriaIngresos, moneda: String, anio: Int, relleno: PaddingValues) {
    val total = rememberMontoConteo(datos.total)
    val porCien = rememberConteo(datos.ahorroPorCien, retardoMs = 700)
    HistoriaConEspacio(relleno) { e ->
        FondoVivo(acento = Verde, colorMarca = VerdeOscuro, marca = anio.toString(), alturaMarca = 0.42f)
        ColumnaHistoria(relleno, e, verticalArrangement = Arrangement.spacedBy(e.dp(10f))) {
            // Arriba: el total, enorme y de borde a borde.
            Column {
                Aparece(0) { Text(stringResource(R.string.resumen_ingresos_titulo), style = EstiloEtiqueta, color = VerdeOscuro) }
                Aparece(1) {
                    TextoQueEntra(
                        texto = Formato.montoRedondo(total, moneda),
                        textoFinal = Formato.montoRedondo(datos.total, moneda),
                        estilo = estiloGigante(e.sp(88f)),
                        color = VerdeOscuro,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Aparece(2) {
                    Text(
                        text = stringResource(R.string.resumen_ingresos_texto),
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = e.sp(17f)),
                        color = VerdeOscuro,
                    )
                }
            }
            // Centro: Cashi con el cofre, grande, con su halo.
            Aparece(2, modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                CashiConHalo(RecursoCashi.AHORRO, colorHalo = Verde, maximo = e.cashi(0.42f), modifier = Modifier.fillMaxSize())
            }
            // Abajo: la fuente principal, lo que sobró de cada 100 y los pagos fijos al pie.
            Aparece(3) {
                TarjetaClara(relleno = e.dp(14f)) {
                    Text(stringResource(R.string.resumen_ingresos_fuente), style = EstiloEtiqueta.copy(fontSize = 11.sp), color = GrisTexto)
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                        val color = colorCategoria(datos.fuente.color, Verde)
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(e.dp(42f))
                                .background(color.copy(alpha = 0.18f), CircleShape),
                        ) {
                            Icon(iconoCategoria(datos.fuente.icono), contentDescription = null, tint = color, modifier = Modifier.size(e.dp(22f)))
                        }
                        Column(modifier = Modifier.padding(start = 10.dp).weight(1f)) {
                            Text(
                                text = datos.fuente.nombre.ifBlank { stringResource(R.string.resumen_sin_categoria) },
                                style = MaterialTheme.typography.titleMedium.copy(fontSize = e.sp(17f)),
                                fontWeight = FontWeight.Bold,
                                color = VerdeOscuro,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(Formato.montoRedondo(datos.fuente.monto, moneda), style = MaterialTheme.typography.bodySmall, color = GrisTexto)
                        }
                        Text(stringResource(R.string.resumen_porcentaje, datos.fuente.porcentaje), style = estiloGigante(e.sp(32f)), color = NaranjaTexto)
                    }
                }
            }
            Aparece(4) {
                TarjetaRelieve(fondo = VerdeOscuro, relieve = RelieveOscuro, relleno = e.dp(14f)) {
                    if (datos.gastoMasDeLoQueEntro) {
                        Text(
                            text = stringResource(R.string.resumen_ingresos_gastaste_mas),
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = e.sp(17f)),
                            fontWeight = FontWeight.Bold,
                            color = Blanco,
                        )
                        Text(
                            text = stringResource(R.string.resumen_ingresos_gastaste_mas_texto, anio + 1),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Blanco.copy(alpha = 0.88f),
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
                            estilo = estiloGigante(e.sp(40f)),
                            color = Blanco,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
            datos.pagosFijos?.let { pagos ->
                Aparece(5) { TarjetaPagosFijos(pagos, moneda, e) }
            }
        }
    }
}

@Composable
private fun TarjetaPagosFijos(pagos: PagosFijos, moneda: String, e: Espacio) {
    TarjetaClara(relleno = e.dp(14f)) {
        Text(stringResource(R.string.resumen_pagos_fijos_titulo), style = EstiloEtiqueta.copy(fontSize = 11.sp), color = GrisTexto)
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(e.dp(42f))
                    .background(Naranja.copy(alpha = 0.16f), CircleShape),
            ) {
                Icon(Icons.Outlined.EventRepeat, contentDescription = null, tint = Naranja, modifier = Modifier.size(e.dp(22f)))
            }
            Column(modifier = Modifier.padding(start = 10.dp)) {
                Text(
                    text = pluralStringResource(R.plurals.resumen_pagos_fijos_cantidad, pagos.cantidad, pagos.cantidad),
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = e.sp(17f)),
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
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

// ================================================================== 11. Así usaste Cashin

@Composable
internal fun HistoriaUsoDelAnio(datos: HistoriaUso, anio: Int, relleno: PaddingValues) {
    val usadas = rememberConteo(datos.usadas)
    HistoriaConEspacio(relleno) { e ->
        FondoVivo(
            acento = VerdeClaro,
            colorMarca = Blanco,
            destellos = NaranjaClaro,
        )
        ColumnaHistoria(relleno, e, verticalArrangement = Arrangement.spacedBy(e.dp(10f))) {
            Column {
                Aparece(0) { Text(stringResource(R.string.resumen_uso_titulo), style = EstiloEtiqueta, color = NaranjaClaro) }
                Aparece(1) {
                    Text(
                        text = stringResource(R.string.resumen_uso_exploraste, usadas, datos.secciones.size),
                        style = estiloTitulo(e),
                        color = Blanco,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
            // Centro: Cashi con su medalla se queda con el alto que sobra (las casillas no se estiran).
            Aparece(1, modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                CashiConHalo(RecursoCashi.INICIO_SESION, colorHalo = VerdeClaro, maximo = e.cashi(0.4f), modifier = Modifier.fillMaxSize())
            }
            // Las 7 casillas en 2 columnas, cada fila del alto de su contenido: la primera (anotar) ocupa las dos.
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                datos.secciones.firstOrNull()?.let { primera ->
                    Aparece(2) {
                        CasillaSeccion(primera, anio, e, ancha = true, modifier = Modifier.fillMaxWidth().heightIn(min = e.dp(58f)))
                    }
                }
                datos.secciones.drop(1).chunked(2).forEachIndexed { fila, par ->
                    Aparece(3 + fila) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.height(IntrinsicSize.Min)) {
                            par.forEach {
                                CasillaSeccion(it, anio, e, ancha = false, modifier = Modifier.weight(1f).fillMaxHeight().heightIn(min = e.dp(84f)))
                            }
                            if (par.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
            Aparece(6) {
                Text(
                    text = stringResource(R.string.resumen_uso_pie),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Blanco.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

/**
 * Una sección: blanca con ✓ si la usó; tenue con "Pruébala en 2027" si no. Llena el alto de su fila.
 * [ancha] pone el ícono al lado del texto; si no, encima, para que los nombres largos entren en media pantalla.
 */
@Composable
private fun CasillaSeccion(
    uso: UsoSeccion,
    anio: Int,
    e: Espacio,
    ancha: Boolean,
    modifier: Modifier = Modifier,
) {
    val usada = uso.usada
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (usada) Blanco else Blanco.copy(alpha = 0.08f),
        border = if (usada) null else BorderStroke(1.dp, Blanco.copy(alpha = 0.2f)),
        modifier = modifier,
    ) {
        Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            if (ancha) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    IconoSeccion(uso, e)
                    Column(modifier = Modifier.padding(start = 12.dp, end = 26.dp)) { TextosSeccion(uso, anio) }
                }
            } else {
                Column(verticalArrangement = Arrangement.Center, modifier = Modifier.fillMaxHeight()) {
                    IconoSeccion(uso, e)
                    Column(modifier = Modifier.padding(top = 6.dp)) { TextosSeccion(uso, anio) }
                }
            }
            if (usada) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(if (ancha) Alignment.CenterEnd else Alignment.TopEnd)
                        .size(22.dp)
                        .background(Naranja, CircleShape),
                ) {
                    Icon(Icons.Filled.Check, contentDescription = null, tint = Blanco, modifier = Modifier.size(14.dp))
                }
            }
        }
    }
}

@Composable
private fun IconoSeccion(uso: UsoSeccion, e: Espacio) {
    val lado = minOf(e.dp(40f), 46.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(lado)
            .background(if (uso.usada) VerdeOscuro.copy(alpha = 0.10f) else Blanco.copy(alpha = 0.08f), CircleShape),
    ) {
        Icon(
            imageVector = uso.seccion.icono(),
            contentDescription = null,
            tint = if (uso.usada) VerdeOscuro else Blanco.copy(alpha = 0.55f),
            modifier = Modifier.size(lado * 0.6f),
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
 * El cielo y las colinas del camino de la meta (ui/components/FondoCamino.kt) en la mitad de arriba,
 * con Cashi grande mirando al horizonte; abajo, lo que el motor de predicción ve para el mes que viene
 * y para la meta en curso.
 */
@Composable
internal fun HistoriaFuturoDelAnio(datos: HistoriaFuturo, moneda: String, anio: Int, relleno: PaddingValues) {
    val esperado = rememberMontoConteo(datos.pronostico.esperado)
    val avanceMeta = rememberAvanceEntrada(retardoMs = 800, duracionMs = 900)
    HistoriaConEspacio(relleno) { e ->
        // El horizonte queda a los pies de Cashi: se mide dónde terminó su zona.
        var raiz by remember { mutableFloatStateOf(0f) }
        var pies by remember { mutableFloatStateOf(Float.NaN) }
        val densidad = LocalDensity.current
        val estimado = with(densidad) { (relleno.calculateTopPadding() + e.alto * 0.48f).toPx() }
        Box(modifier = Modifier.fillMaxSize().onGloballyPositioned { raiz = it.positionInRoot().y }) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val horizonte = if (pies.isNaN()) estimado else pies - raiz - 6.dp.toPx()
                dibujarFondoCamino(yMeta = horizonte)
            }
            ConfetiSuave(cantidad = 14, alfa = 0.4f)
        }
        ColumnaHistoria(relleno, e, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(e.dp(10f))) {
            Aparece(0) { Text(stringResource(R.string.resumen_futuro_titulo, anio + 1), style = EstiloEtiqueta, color = VerdeOscuro) }
            // Arriba: el cielo con Cashi grande, de pie sobre el horizonte.
            Aparece(
                1,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .onGloballyPositioned { pies = it.positionInRoot().y + it.size.height },
                contentAlignment = Alignment.BottomCenter,
            ) {
                BoxWithConstraints(contentAlignment = Alignment.BottomCenter, modifier = Modifier.fillMaxSize()) {
                    ImagenCashi(RecursoCashi.CAMINO, contentDescription = null, modifier = Modifier.size(minOf(maxHeight, e.cashi(0.42f))))
                }
            }
            // Abajo: los datos.
            Aparece(2) {
                TarjetaClara(relleno = e.dp(16f)) {
                    Text(
                        text = stringResource(R.string.resumen_futuro_gasto_mes, Formato.nombreMes(datos.mes).uppercase()),
                        style = EstiloEtiqueta.copy(fontSize = 11.sp),
                        color = GrisTexto,
                    )
                    TextoQueEntra(
                        texto = Formato.montoAproximado(esperado, moneda),
                        textoFinal = Formato.montoAproximado(datos.pronostico.esperado, moneda),
                        estilo = estiloGigante(e.sp(60f)),
                        color = VerdeOscuro,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    // El rango solo si el motor lo da (con un solo mes de historia el margen puede ser cero).
                    if (datos.pronostico.minimo.compareTo(datos.pronostico.maximo) != 0) {
                        Text(
                            text = stringResource(
                                R.string.resumen_futuro_rango,
                                Formato.montoAproximado(datos.pronostico.minimo, moneda),
                                Formato.montoAproximado(datos.pronostico.maximo, moneda),
                            ),
                            style = MaterialTheme.typography.titleSmall.copy(fontSize = e.sp(16f)),
                            fontWeight = FontWeight.Bold,
                            color = NaranjaTexto,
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
                Aparece(3) {
                    TarjetaRelieve(fondo = VerdeOscuro, relieve = RelieveOscuro, relleno = e.dp(16f)) {
                        Text(
                            text = stringResource(R.string.resumen_futuro_meta, meta.nombre).uppercase(),
                            style = EstiloEtiqueta.copy(fontSize = 11.sp),
                            color = NaranjaClaro,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = stringResource(R.string.resumen_futuro_meta_fecha, Formato.mesEnFrase(meta.fecha)),
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = e.sp(18f)),
                            fontWeight = FontWeight.Bold,
                            color = Blanco,
                        )
                        // Cuánto lleva y cuánto le falta, como en el camino de metas.
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                            BarraProgreso(progreso = meta.porcentaje / 100f * avanceMeta, color = Naranja, modifier = Modifier.weight(1f))
                            Text(
                                text = stringResource(R.string.resumen_porcentaje, meta.porcentaje),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = NaranjaClaro,
                                modifier = Modifier.padding(start = 10.dp),
                            )
                        }
                        Text(
                            text = stringResource(R.string.resumen_futuro_meta_faltan, Formato.montoRedondo(meta.faltante, moneda)),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = Blanco,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                        val extra = meta.ahorroExtra
                        val semanas = meta.semanasAntes
                        if (extra != null && semanas != null) {
                            Text(
                                text = pluralStringResource(R.plurals.resumen_futuro_meta_extra, semanas, semanas, Formato.montoRedondo(extra, moneda)),
                                style = MaterialTheme.typography.bodyMedium,
                                color = Blanco.copy(alpha = 0.88f),
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }
                    }
                }
            }
            Aparece(4) {
                Text(
                    text = stringResource(R.string.resumen_futuro_acompana, anio + 1),
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = e.sp(18f)),
                    fontWeight = FontWeight.Bold,
                    color = VerdeOscuro,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

// ================================================================== Vistas previas

@VistasHistoria
@Composable
private fun IngresosPreview() = CashinTheme {
    MarcoHistoria(Historia.INGRESOS, 2026, 14, 7, { 0.4f }, onCerrar = {}) { HistoriaIngresosDelAnio(resumenDeEjemplo.ingresos!!, "BOB", 2026, it) }
}

@VistasHistoria
@Composable
private fun IngresosNegativoPreview() = CashinTheme {
    MarcoHistoria(Historia.INGRESOS, 2026, 14, 7, { 0.4f }, onCerrar = {}) {
        HistoriaIngresosDelAnio(resumenDeEjemplo.ingresos!!.copy(ahorroPorCien = 0, gastoMasDeLoQueEntro = true, pagosFijos = null), "BOB", 2026, it)
    }
}

@VistasHistoria
@Composable
private fun UsoPreview() = CashinTheme {
    MarcoHistoria(Historia.USO, 2026, 14, 10, { 0.4f }, onCerrar = {}) { HistoriaUsoDelAnio(resumenDeEjemplo.uso!!, 2026, it) }
}

@VistasHistoria
@Composable
private fun FuturoPreview() = CashinTheme {
    MarcoHistoria(Historia.FUTURO, 2026, 14, 11, { 0.4f }, onCerrar = {}) { HistoriaFuturoDelAnio(resumenDeEjemplo.futuro!!, "BOB", 2026, it) }
}
