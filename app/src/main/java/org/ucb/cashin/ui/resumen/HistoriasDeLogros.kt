package org.ucb.cashin.ui.resumen

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.ucb.cashin.R
import org.ucb.cashin.prediccion.Fortaleza
import org.ucb.cashin.prediccion.Historia
import org.ucb.cashin.prediccion.HistoriaLogros
import org.ucb.cashin.prediccion.HistoriaMetas
import org.ucb.cashin.prediccion.Personalidad
import org.ucb.cashin.prediccion.ResumenAnual
import org.ucb.cashin.prediccion.TipoFortaleza
import org.ucb.cashin.ui.components.BarraProgreso
import org.ucb.cashin.ui.components.Confeti
import org.ucb.cashin.ui.components.EstiloMoneda
import org.ucb.cashin.ui.components.ImagenCashi
import org.ucb.cashin.ui.components.MonedaPaso
import org.ucb.cashin.ui.components.RecursoCashi
import org.ucb.cashin.ui.components.TarjetaJuego
import org.ucb.cashin.ui.components.dibujarFondoCamino
import org.ucb.cashin.ui.components.dibujarSendero
import org.ucb.cashin.ui.theme.Blanco
import org.ucb.cashin.ui.theme.BordeCampo
import org.ucb.cashin.ui.theme.CashinTheme
import org.ucb.cashin.ui.theme.CremaTarjeta
import org.ucb.cashin.ui.theme.GrisTexto
import org.ucb.cashin.ui.theme.Naranja
import org.ucb.cashin.ui.theme.NaranjaClaro
import org.ucb.cashin.ui.theme.Negro
import org.ucb.cashin.ui.theme.VerdeMedio
import org.ucb.cashin.ui.theme.VerdeOscuro
import org.ucb.cashin.util.Formato

private val MARGEN = 24.dp

// ================================================================== 6. Tu camino de metas

private val TAMANO_TROFEO = 96.dp
private val TAMANO_MONEDA = 34.dp

/**
 * El mismo paisaje y sendero del camino de la meta (ui/components/FondoCamino.kt):
 * el sendero sube serpenteando con una moneda por cada mes con ahorro y el trofeo arriba.
 */
@Composable
internal fun HistoriaMetasDelAnio(datos: HistoriaMetas, moneda: String, relleno: PaddingValues) {
    val direccion = LocalLayoutDirection.current
    val recorrer = rememberAvanceEntrada(retardoMs = 400, duracionMs = 1600)
    val logro = datos.metaLograda != null

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val ancho = maxWidth
        val arriba = relleno.calculateTopPadding()
        val abajo = relleno.calculateBottomPadding()
        // Zonas: títulos arriba, el trofeo, el sendero y la tarjeta de abajo.
        val yTrofeo = arriba + 70.dp + TAMANO_TROFEO / 2
        val yInicio = maxHeight - abajo - 190.dp
        val puntos = puntosDelCamino(datos.pasos.size, ancho, yTrofeo, yInicio)
        val hasta = if (logro) puntos.lastIndex else puntos.lastIndex - 1

        Canvas(modifier = Modifier.fillMaxSize()) {
            dibujarFondoCamino(yMeta = yTrofeo.toPx())
            val enPx = puntos.map { Offset(it.first.toPx(), it.second.toPx()) }
            dibujarSendero(enPx, hasta = hasta, avance = hasta * recorrer)
        }

        // Monedas con ✓ y su etiqueta "Mes · Bs X", del primer mes (abajo) al último.
        datos.pasos.forEachIndexed { i, paso ->
            val (x, y) = puntos[i + 1]
            val aparece = ((recorrer * hasta) - (i + 1) + 0.6f).coerceIn(0f, 1f)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .offset(x - 30.dp, y - 30.dp)
                    .size(60.dp)
                    .graphicsLayer {
                        scaleX = aparece
                        scaleY = aparece
                    },
            ) {
                MonedaPaso(estilo = EstiloMoneda.ORO, tamano = TAMANO_MONEDA) {
                    Icon(Icons.Filled.Check, contentDescription = null, tint = Blanco, modifier = Modifier.size(18.dp))
                }
            }
            val aLaDerecha = x < ancho / 2
            EtiquetaCamino(
                texto = stringResource(
                    R.string.resumen_nombre_monto,
                    Formato.nombreMes(paso.mes).take(3),
                    Formato.montoRedondo(paso.monto, moneda),
                ),
                modifier = Modifier
                    .align(if (aLaDerecha) Alignment.TopStart else Alignment.TopEnd)
                    .offset(x = if (aLaDerecha) x + 28.dp else -(ancho - x + 28.dp), y = y - 14.dp)
                    .graphicsLayer { alpha = aparece },
            )
        }

        // Cashi con su mochila al pie del sendero; si todavía no logró una meta, va caminando hacia ella.
        val (xInicio, yPie) = puntos.first()
        ImagenCashi(
            if (logro) RecursoCashi.CAMINO else RecursoCashi.METAS_VACIO,
            contentDescription = null,
            modifier = Modifier
                .offset(xInicio - 44.dp, yPie - 70.dp)
                .size(88.dp),
        )

        // Arriba: los títulos.
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = arriba, start = MARGEN, end = MARGEN),
        ) {
            Aparece(0) { Text(stringResource(R.string.resumen_camino_titulo), style = EstiloEtiqueta, color = VerdeOscuro) }
            Aparece(1) {
                Text(
                    text = stringResource(if (logro) R.string.resumen_camino_llegaste else R.string.resumen_camino_va_asi),
                    style = estiloGigante(28.sp),
                    color = VerdeOscuro,
                    textAlign = TextAlign.Center,
                )
            }
        }

        // El trofeo al final del sendero, con el nombre y el monto de la meta.
        Aparece(
            orden = 2,
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier
                .fillMaxWidth()
                .offset(y = yTrofeo - TAMANO_TROFEO / 2),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(TAMANO_TROFEO)
                        .background(CremaTarjeta, CircleShape)
                        .border(4.dp, Naranja, CircleShape),
                ) {
                    ImagenCashi(RecursoCashi.META_LOGRADA, contentDescription = null, modifier = Modifier.size(78.dp))
                }
                (datos.metaLograda ?: datos.metaEnCurso)?.let { meta ->
                    Surface(shape = RoundedCornerShape(50), color = VerdeMedio, modifier = Modifier.padding(top = 6.dp)) {
                        Text(
                            text = stringResource(R.string.resumen_nombre_monto, meta.nombre, Formato.montoRedondo(meta.montoObjetivo, moneda)),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Blanco,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }

        // Abajo: lo ahorrado en el año y la meta que sigue en curso.
        Aparece(
            orden = 4,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(
                    start = relleno.calculateStartPadding(direccion) + MARGEN,
                    end = relleno.calculateEndPadding(direccion) + MARGEN,
                    bottom = abajo,
                ),
        ) {
            TarjetaJuego {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Si logró una meta, el cofre lleno junto al total.
                    if (logro) {
                        ImagenCashi(
                            RecursoCashi.META_COMPLETADA,
                            contentDescription = null,
                            modifier = Modifier
                                .padding(end = 10.dp)
                                .size(56.dp),
                        )
                    }
                    Text(
                        text = textoAhorroDelAnio(datos, moneda),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = VerdeOscuro,
                        modifier = Modifier.weight(1f),
                    )
                }
                datos.metaEnCurso?.takeIf { it != datos.metaLograda }?.let { meta ->
                    Row(modifier = Modifier.padding(top = 10.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(R.string.resumen_meta_en_curso, meta.nombre),
                            style = MaterialTheme.typography.bodySmall,
                            color = GrisTexto,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = stringResource(R.string.resumen_porcentaje, datos.porcentajeEnCurso),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = VerdeOscuro,
                        )
                    }
                    BarraProgreso(progreso = datos.porcentajeEnCurso / 100f * recorrer, color = Naranja)
                }
            }
        }
    }
}

/**
 * Del pie (Cashi) al trofeo: zigzag de izquierda a derecha, en dp. Las monedas quedan debajo
 * de la etiqueta de la meta; el último tramo sube hasta el trofeo.
 */
private fun puntosDelCamino(pasos: Int, ancho: Dp, yMeta: Dp, yInicio: Dp): List<Pair<Dp, Dp>> {
    val total = pasos + 2
    val tope = yMeta + 90.dp
    return List(total) { i ->
        val y = when {
            i == total - 1 -> yMeta
            total <= 2 -> yInicio
            else -> yInicio + (tope - yInicio) * (i / (total - 2).toFloat())
        }
        val x = when {
            i == 0 || i == total - 1 -> ancho / 2
            i % 2 == 1 -> ancho * 0.30f
            else -> ancho * 0.70f
        }
        x to y
    }
}

@Composable
private fun EtiquetaCamino(texto: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = CremaTarjeta,
        border = BorderStroke(1.5.dp, BordeCampo),
        modifier = modifier,
    ) {
        Text(
            text = texto,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = VerdeOscuro,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun textoAhorroDelAnio(datos: HistoriaMetas, moneda: String): String {
    val logradas = datos.metasLogradas
    if (datos.totalAhorrado.signum() <= 0) {
        return pluralStringResource(R.plurals.resumen_camino_solo_metas, logradas, logradas)
    }
    val pasos = datos.pasos.size
    val ahorro = pluralStringResource(R.plurals.resumen_camino_ahorraste, pasos, pasos, Formato.montoRedondo(datos.totalAhorrado, moneda))
    return if (logradas > 0) {
        ahorro + " " + pluralStringResource(R.plurals.resumen_camino_cumpliste, logradas, logradas)
    } else {
        ahorro + stringResource(R.string.resumen_camino_punto)
    }
}

// ================================================================== 7. Desafíos y deudas

@Composable
internal fun HistoriaLogrosDelAnio(
    datos: HistoriaLogros,
    anio: Int,
    relleno: PaddingValues,
    posesPrevias: Set<RecursoCashi> = emptySet(),
) {
    val chica = esPantallaChica()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(relleno)
            .padding(horizontal = MARGEN),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Spacer(Modifier.weight(0.3f))
        if (datos.desafiosCumplidos > 0) {
            val cumplidos = rememberConteo(datos.desafiosCumplidos)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Aparece(0) { Text(stringResource(R.string.resumen_retos_cumplidos), style = EstiloEtiqueta, color = Negro) }
                    Aparece(1) { Text(cumplidos.toString(), style = estiloGigante(if (chica) 92.sp else 112.sp), color = Negro, maxLines = 1) }
                    Aparece(2) {
                        Text(
                            text = pluralStringResource(R.plurals.resumen_desafios_ganados, datos.desafiosCumplidos),
                            style = MaterialTheme.typography.headlineSmall,
                            color = Negro,
                        )
                    }
                    if (datos.xpDesafios > 0) {
                        Aparece(3) {
                            Text(
                                text = stringResource(R.string.resumen_xp_por_cumplirlos, rememberConteo(datos.xpDesafios, retardoMs = 600)),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Blanco,
                            )
                        }
                    }
                }
                Aparece(2) {
                    ImagenCashi(RecursoCashi.DESAFIO_CUMPLIDO, contentDescription = null, modifier = Modifier.size(if (chica) 124.dp else 150.dp))
                }
            }
            if (datos.titulos.isNotEmpty()) {
                Aparece(4) {
                    TarjetaJuego {
                        Text(stringResource(R.string.resumen_tus_favoritos), style = EstiloEtiqueta.copy(fontSize = 11.sp), color = GrisTexto)
                        datos.titulos.forEach { titulo ->
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(24.dp)
                                        .background(VerdeMedio, CircleShape),
                                ) {
                                    Icon(Icons.Filled.Check, contentDescription = null, tint = Blanco, modifier = Modifier.size(16.dp))
                                }
                                Text(
                                    text = titulo,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = VerdeOscuro,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(start = 10.dp),
                                )
                            }
                        }
                    }
                }
            }
        } else {
            Aparece(0, modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                ImagenCashi(RecursoCashi.DESAFIO_CUMPLIDO, contentDescription = null, modifier = Modifier.size(if (chica) 170.dp else 200.dp))
            }
        }
        if (datos.deudasSaldadas > 0) {
            Aparece(5) {
                TarjetaRelieve(fondo = VerdeOscuro, relieve = RelieveOscuro) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.resumen_cuentas_claras), style = EstiloEtiqueta.copy(fontSize = 11.sp), color = NaranjaClaro)
                            Text(
                                text = pluralStringResource(R.plurals.resumen_saldaste, datos.deudasSaldadas, datos.deudasSaldadas),
                                style = MaterialTheme.typography.titleLarge,
                                color = Blanco,
                            )
                            datos.contraparte?.let { quien ->
                                Text(
                                    text = stringResource(
                                        if (datos.cobrada) R.string.resumen_ya_te_pago else R.string.resumen_ya_no_debes,
                                        quien,
                                        anio + 1,
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Blanco.copy(alpha = 0.85f),
                                )
                            }
                        }
                        // Cashi con su cofre: lo que ya no se debe también es ahorro.
                        ImagenCashi(
                            primeraPoseDistinta(listOf(RecursoCashi.AHORRO, RecursoCashi.FELIZ), posesPrevias),
                            contentDescription = null,
                            modifier = Modifier
                                .padding(start = 8.dp)
                                .size(if (chica) 60.dp else 72.dp),
                        )
                    }
                }
            }
        }
        Spacer(Modifier.weight(0.5f))
    }
}

// ================================================================== 8. Tu personalidad financiera

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun HistoriaPersonalidad(resumen: ResumenAnual, relleno: PaddingValues, posesPrevias: Set<RecursoCashi> = emptySet()) {
    val chica = esPantallaChica()
    val pose = primeraPoseDistinta(listOf(resumen.personalidad.poseCashi(), RecursoCashi.CELEBRANDO), posesPrevias)
    var confeti by remember { mutableStateOf(true) }
    val enVistaPrevia = LocalInspectionMode.current
    Box(modifier = Modifier.fillMaxSize()) {
        CirculosDecorativos(Naranja)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .padding(relleno)
                .padding(horizontal = MARGEN),
        ) {
            Spacer(Modifier.weight(0.4f))
            Aparece(0) {
                Text(stringResource(R.string.resumen_personalidad_es), style = EstiloEtiqueta, color = NaranjaClaro, textAlign = TextAlign.Center)
            }
            Aparece(1, contentAlignment = Alignment.Center) { CashiEnMedalla(pose, if (chica) 212.dp else 250.dp) }
            Aparece(2) {
                Text(
                    text = stringResource(resumen.personalidad.nombre()),
                    style = estiloGigante(if (chica) 32.sp else 36.sp),
                    color = Blanco,
                    textAlign = TextAlign.Center,
                )
            }
            Aparece(3) {
                Text(
                    text = stringResource(resumen.personalidad.descripcion()),
                    style = MaterialTheme.typography.bodyLarge,
                    color = Blanco.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            Aparece(4) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 18.dp),
                ) {
                    resumen.fortalezas.forEach { PildoraFortaleza(it, resumen.moneda) }
                }
            }
            Spacer(Modifier.weight(1f))
            Aparece(5) {
                Text(
                    text = stringResource(R.string.resumen_eligio_cashi),
                    style = MaterialTheme.typography.bodySmall,
                    color = Blanco.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center,
                )
            }
            Spacer(Modifier.height(8.dp))
        }
        if (confeti && !enVistaPrevia) Confeti(foco = 320.dp, onFin = { confeti = false })
    }
}

/** Cashi (con la pose de su personalidad) en un círculo de borde punteado dorado, con destellos alrededor. */
@Composable
private fun CashiEnMedalla(pose: RecursoCashi, tamano: Dp) {
    val enVistaPrevia = LocalInspectionMode.current
    val transicion = rememberInfiniteTransition(label = "destellos")
    val giro by transicion.animateFloat(0f, 360f, infiniteRepeatable(tween(16000, easing = LinearEasing)), label = "giro")
    val brillo by transicion.animateFloat(0.35f, 1f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "brillo")
    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(tamano).padding(vertical = 8.dp)) {
        Canvas(modifier = Modifier.size(tamano * 0.84f)) {
            val u = 1.dp.toPx()
            drawCircle(VerdeOscuro, radius = size.minDimension / 2 - 4 * u)
            rotate(if (enVistaPrevia) 0f else giro) {
                drawCircle(
                    Naranja,
                    radius = size.minDimension / 2 - 3 * u,
                    style = Stroke(width = 4 * u, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10 * u, 8 * u))),
                )
            }
        }
        ImagenCashi(pose, contentDescription = null, modifier = Modifier.size(tamano * 0.68f))
        val alfa = if (enVistaPrevia) 1f else brillo
        listOf(
            Triple(Alignment.TopStart, 20.dp, 0f),
            Triple(Alignment.TopEnd, 14.dp, 0.5f),
            Triple(Alignment.BottomStart, 14.dp, 0.3f),
            Triple(Alignment.BottomEnd, 22.dp, 0.8f),
        ).forEach { (lugar, tamano, desfase) ->
            Icon(
                Icons.Filled.AutoAwesome,
                contentDescription = null,
                tint = NaranjaClaro,
                modifier = Modifier
                    .align(lugar)
                    .padding(10.dp)
                    .size(tamano)
                    .graphicsLayer { alpha = ((alfa + desfase) % 1f).coerceAtLeast(0.3f) },
            )
        }
    }
}

@Composable
private fun PildoraFortaleza(fortaleza: Fortaleza, moneda: String) {
    Surface(
        shape = RoundedCornerShape(50),
        color = Blanco.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, Naranja.copy(alpha = 0.7f)),
    ) {
        Text(
            text = textoFortaleza(fortaleza, moneda),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = Blanco,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
        )
    }
}

@Composable
internal fun textoFortaleza(fortaleza: Fortaleza, moneda: String): String = when (fortaleza.tipo) {
    TipoFortaleza.RACHA -> pluralStringResource(R.plurals.resumen_fortaleza_racha, fortaleza.cantidad, fortaleza.cantidad)
    TipoFortaleza.METAS -> pluralStringResource(R.plurals.resumen_fortaleza_metas, fortaleza.cantidad, fortaleza.cantidad)
    TipoFortaleza.FAN_QR -> stringResource(R.string.resumen_fortaleza_qr)
    TipoFortaleza.ANOTACIONES -> pluralStringResource(R.plurals.resumen_fortaleza_anotaciones, fortaleza.cantidad, fortaleza.cantidad)
    TipoFortaleza.AHORRO -> stringResource(R.string.resumen_fortaleza_ahorro, Formato.montoRedondo(fortaleza.monto, moneda))
    TipoFortaleza.RETOS -> pluralStringResource(R.plurals.resumen_fortaleza_retos, fortaleza.cantidad, fortaleza.cantidad)
    TipoFortaleza.DEUDAS -> pluralStringResource(R.plurals.resumen_fortaleza_deudas, fortaleza.cantidad, fortaleza.cantidad)
    TipoFortaleza.MEJOR_MES -> stringResource(R.string.resumen_fortaleza_mejor_mes, fortaleza.mes?.let { Formato.nombreMes(it).lowercase() }.orEmpty())
    TipoFortaleza.NOCTAMBULO -> stringResource(R.string.resumen_fortaleza_noctambulo)
    TipoFortaleza.PAGOS_FIJOS -> pluralStringResource(R.plurals.resumen_fortaleza_pagos_fijos, fortaleza.cantidad, fortaleza.cantidad)
    TipoFortaleza.TASA_AHORRO -> stringResource(R.string.resumen_fortaleza_tasa, fortaleza.cantidad)
}

internal fun Personalidad.nombre(): Int = when (this) {
    Personalidad.CAZADOR_DE_METAS -> R.string.resumen_personalidad_cazador
    Personalidad.AHORRADOR_CONSTANTE -> R.string.resumen_personalidad_ahorrador
    Personalidad.PLANIFICADOR -> R.string.resumen_personalidad_planificador
    Personalidad.REY_DEL_QR -> R.string.resumen_personalidad_qr
    Personalidad.NOCTAMBULO -> R.string.resumen_personalidad_noctambulo
    Personalidad.ANTOJADIZO -> R.string.resumen_personalidad_antojadizo
    Personalidad.PRINCIPIANTE_VALIENTE -> R.string.resumen_personalidad_principiante
}

private fun Personalidad.descripcion(): Int = when (this) {
    Personalidad.CAZADOR_DE_METAS -> R.string.resumen_personalidad_cazador_texto
    Personalidad.AHORRADOR_CONSTANTE -> R.string.resumen_personalidad_ahorrador_texto
    Personalidad.PLANIFICADOR -> R.string.resumen_personalidad_planificador_texto
    Personalidad.REY_DEL_QR -> R.string.resumen_personalidad_qr_texto
    Personalidad.NOCTAMBULO -> R.string.resumen_personalidad_noctambulo_texto
    Personalidad.ANTOJADIZO -> R.string.resumen_personalidad_antojadizo_texto
    Personalidad.PRINCIPIANTE_VALIENTE -> R.string.resumen_personalidad_principiante_texto
}

// ================================================================== Vistas previas

@Preview(name = "9 · Tu camino de metas", widthDp = 390, heightDp = 844)
@Composable
private fun MetasPreview() = CashinTheme {
    MarcoHistoria(Historia.METAS, 2026, 14, 8, { 0.4f }, onCerrar = {}) { HistoriaMetasDelAnio(resumenDeEjemplo.metas!!, "BOB", it) }
}

@Preview(name = "9 · Tu camino de metas · 360×740", widthDp = 360, heightDp = 740)
@Composable
private fun MetasChicaPreview() = CashinTheme {
    MarcoHistoria(Historia.METAS, 2026, 14, 8, { 0.4f }, onCerrar = {}) { HistoriaMetasDelAnio(resumenDeEjemplo.metas!!, "BOB", it) }
}

@Preview(name = "9 · Camino sin meta lograda", widthDp = 390, heightDp = 844)
@Composable
private fun MetasSinLogroPreview() = CashinTheme {
    MarcoHistoria(Historia.METAS, 2026, 14, 8, { 0.4f }, onCerrar = {}) {
        HistoriaMetasDelAnio(resumenDeEjemplo.metas!!.copy(metaLograda = null, metasLogradas = 0), "BOB", it)
    }
}

@Preview(name = "9 · Camino sin meta lograda · 360×740", widthDp = 360, heightDp = 740)
@Composable
private fun MetasSinLogroChicaPreview() = CashinTheme {
    MarcoHistoria(Historia.METAS, 2026, 14, 8, { 0.4f }, onCerrar = {}) {
        HistoriaMetasDelAnio(resumenDeEjemplo.metas!!.copy(metaLograda = null, metasLogradas = 0), "BOB", it)
    }
}

@Preview(name = "10 · Desafíos y deudas", widthDp = 390, heightDp = 844)
@Composable
private fun LogrosPreview() = CashinTheme {
    MarcoHistoria(Historia.LOGROS, 2026, 14, 9, { 0.4f }, onCerrar = {}) { HistoriaLogrosDelAnio(resumenDeEjemplo.logros!!, 2026, it) }
}

@Preview(name = "10 · Desafíos y deudas · 360×740", widthDp = 360, heightDp = 740)
@Composable
private fun LogrosChicaPreview() = CashinTheme {
    MarcoHistoria(Historia.LOGROS, 2026, 14, 9, { 0.4f }, onCerrar = {}) { HistoriaLogrosDelAnio(resumenDeEjemplo.logros!!, 2026, it) }
}

@Preview(name = "13 · Tu personalidad financiera", widthDp = 390, heightDp = 844)
@Composable
private fun PersonalidadPreview() = CashinTheme {
    MarcoHistoria(Historia.PERSONALIDAD, 2026, 14, 12, { 0.4f }, onCerrar = {}) { HistoriaPersonalidad(resumenDeEjemplo, it) }
}

@Preview(name = "13 · El Planificador · 360×740", widthDp = 360, heightDp = 740)
@Composable
private fun PersonalidadChicaPreview() = CashinTheme {
    val planificador = resumenDeEjemplo.copy(
        personalidad = Personalidad.PLANIFICADOR,
        fortalezas = listOf(
            Fortaleza(TipoFortaleza.PAGOS_FIJOS, cantidad = 4),
            Fortaleza(TipoFortaleza.TASA_AHORRO, cantidad = 18),
            Fortaleza(TipoFortaleza.RACHA, cantidad = 12),
        ),
    )
    MarcoHistoria(Historia.PERSONALIDAD, 2026, 14, 12, { 0.4f }, onCerrar = {}) { HistoriaPersonalidad(planificador, it) }
}
