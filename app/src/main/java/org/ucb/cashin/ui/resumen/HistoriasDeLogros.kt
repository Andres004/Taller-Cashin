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
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.ucb.cashin.R
import org.ucb.cashin.prediccion.Fortaleza
import org.ucb.cashin.prediccion.Historia
import org.ucb.cashin.prediccion.HistoriaLogros
import org.ucb.cashin.prediccion.HistoriaMetas
import org.ucb.cashin.prediccion.NivelCuenta
import org.ucb.cashin.prediccion.Personalidad
import org.ucb.cashin.prediccion.ResumenAnual
import org.ucb.cashin.prediccion.TipoFortaleza
import org.ucb.cashin.ui.components.BarraProgreso
import org.ucb.cashin.ui.components.Confeti
import org.ucb.cashin.ui.components.EstiloMoneda
import org.ucb.cashin.ui.components.ImagenCashi
import org.ucb.cashin.ui.components.MonedaPaso
import org.ucb.cashin.ui.components.RecursoCashi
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

// ================================================================== 6. Tu camino de metas

/**
 * El mismo paisaje y sendero del camino de la meta (ui/components/FondoCamino.kt), de arriba abajo:
 * el sendero sube serpenteando con una moneda por cada mes con ahorro y el trofeo arriba.
 */
@Composable
internal fun HistoriaMetasDelAnio(datos: HistoriaMetas, moneda: String, relleno: PaddingValues) {
    val direccion = LocalLayoutDirection.current
    val recorrer = rememberAvanceEntrada(retardoMs = 400, duracionMs = 1600)
    val logro = datos.metaLograda != null
    val conMetaEnCurso = datos.metaEnCurso != null && datos.metaEnCurso != datos.metaLograda

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val ancho = maxWidth
        val arriba = relleno.calculateTopPadding()
        val abajo = relleno.calculateBottomPadding()
        val e = Espacio(ancho, maxHeight - arriba - abajo)
        val tamanoTrofeo = e.dp(118f)
        val tamanoMoneda = e.dp(42f)
        val tamanoCashi = e.dp(120f)
        // Zonas: títulos arriba, el trofeo, el sendero que baja casi hasta la tarjeta y la tarjeta al pie.
        // Debajo de la etiqueta y del título (estilo compartido, hasta 2 líneas): ahí va el trofeo, sin tocarlos.
        val altoTitulos = with(LocalDensity.current) { EstiloEtiqueta.lineHeight.toDp() + estiloTitulo(e).lineHeight.toDp() * 2 }
        val yTrofeo = arriba + altoTitulos + e.dp(14f) + tamanoTrofeo / 2
        val altoTarjeta = if (conMetaEnCurso) e.dp(128f) else e.dp(86f)
        val yInicio = maxHeight - abajo - altoTarjeta - tamanoCashi * 0.3f
        val puntos = puntosDelCamino(datos.pasos.size, ancho, yTrofeo, yInicio, separacionTrofeo = tamanoTrofeo * 0.5f + e.dp(46f))
        val hasta = if (logro) puntos.lastIndex else puntos.lastIndex - 1

        Canvas(modifier = Modifier.fillMaxSize()) {
            dibujarFondoCamino(yMeta = yTrofeo.toPx())
            val enPx = puntos.map { Offset(it.first.toPx(), it.second.toPx()) }
            dibujarSendero(enPx, hasta = hasta, avance = hasta * recorrer, escala = e.escala)
        }
        ConfetiSuave(cantidad = 14, alfa = 0.4f)

        // Cashi con su mochila al pie del sendero; si todavía no logró una meta, va caminando hacia ella.
        // Se dibuja antes que las monedas y sus etiquetas: si se cruzan, el texto queda por delante.
        val (xInicio, yPie) = puntos.first()
        ImagenCashi(
            if (logro) RecursoCashi.CAMINO else RecursoCashi.METAS_VACIO,
            contentDescription = null,
            modifier = Modifier
                .offset(xInicio - tamanoCashi / 2, yPie - tamanoCashi * 0.8f)
                .size(tamanoCashi),
        )

        // Monedas con ✓ y su etiqueta "Mes · Bs X", del primer mes (abajo) al último.
        datos.pasos.forEachIndexed { i, paso ->
            val (x, y) = puntos[i + 1]
            val aparece = ((recorrer * hasta) - (i + 1) + 0.6f).coerceIn(0f, 1f)
            val caja = tamanoMoneda + 26.dp
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .offset(x - caja / 2, y - caja / 2)
                    .size(caja)
                    .graphicsLayer {
                        scaleX = aparece
                        scaleY = aparece
                    },
            ) {
                MonedaPaso(estilo = EstiloMoneda.ORO, tamano = tamanoMoneda) {
                    Icon(Icons.Filled.Check, contentDescription = null, tint = Blanco, modifier = Modifier.size(tamanoMoneda * 0.52f))
                }
            }
            val aLaDerecha = x < ancho / 2
            val separacion = tamanoMoneda / 2 + 12.dp
            EtiquetaCamino(
                texto = stringResource(
                    R.string.resumen_nombre_monto,
                    Formato.nombreMes(paso.mes).take(3),
                    Formato.montoRedondo(paso.monto, moneda),
                ),
                modifier = Modifier
                    .align(if (aLaDerecha) Alignment.TopStart else Alignment.TopEnd)
                    .offset(x = if (aLaDerecha) x + separacion else -(ancho - x + separacion), y = y - 15.dp)
                    .graphicsLayer { alpha = aparece },
            )
        }

        // Arriba: los títulos.
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = arriba, start = e.margen, end = e.margen),
        ) {
            Aparece(0) { Text(stringResource(R.string.resumen_camino_titulo), style = EstiloEtiqueta, color = VerdeOscuro) }
            Aparece(1) {
                Text(
                    text = stringResource(if (logro) R.string.resumen_camino_llegaste else R.string.resumen_camino_va_asi),
                    style = estiloTitulo(e),
                    color = VerdeOscuro,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                )
            }
        }

        // El trofeo al final del sendero, con el nombre y el monto de la meta.
        Aparece(
            orden = 2,
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier
                .fillMaxWidth()
                .offset(y = yTrofeo - tamanoTrofeo / 2),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(tamanoTrofeo)
                        .background(CremaTarjeta, CircleShape)
                        .border(5.dp, Naranja, CircleShape),
                ) {
                    ImagenCashi(RecursoCashi.META_LOGRADA, contentDescription = null, modifier = Modifier.size(tamanoTrofeo * 0.82f))
                }
                (datos.metaLograda ?: datos.metaEnCurso)?.let { meta ->
                    Surface(shape = RoundedCornerShape(50), color = VerdeMedio, modifier = Modifier.padding(top = 6.dp)) {
                        Text(
                            text = stringResource(R.string.resumen_nombre_monto, meta.nombre, Formato.montoRedondo(meta.montoObjetivo, moneda)),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = Blanco,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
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
                    start = relleno.calculateStartPadding(direccion) + e.margen,
                    end = relleno.calculateEndPadding(direccion) + e.margen,
                    bottom = abajo + 6.dp,
                ),
        ) {
            TarjetaClara {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Si logró una meta, el cofre lleno junto al total.
                    if (logro) {
                        ImagenCashi(
                            RecursoCashi.META_COMPLETADA,
                            contentDescription = null,
                            modifier = Modifier
                                .padding(end = 10.dp)
                                .size(e.dp(60f)),
                        )
                    }
                    Text(
                        text = textoAhorroDelAnio(datos, moneda),
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = e.sp(15f), lineHeight = e.sp(21f)),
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
private fun puntosDelCamino(pasos: Int, ancho: Dp, yMeta: Dp, yInicio: Dp, separacionTrofeo: Dp): List<Pair<Dp, Dp>> {
    val total = pasos + 2
    val tope = yMeta + separacionTrofeo
    return List(total) { i ->
        val y = when {
            i == total - 1 -> yMeta
            total <= 2 -> yInicio
            else -> yInicio + (tope - yInicio) * (i / (total - 2).toFloat())
        }
        val x = when {
            i == 0 || i == total - 1 -> ancho / 2
            i % 2 == 1 -> ancho * 0.28f
            else -> ancho * 0.72f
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
    HistoriaConEspacio(relleno) { e ->
        FondoVivo(acento = Blanco, colorMarca = Negro, destellos = Blanco)
        ColumnaHistoria(relleno, e, verticalArrangement = Arrangement.spacedBy(e.dp(12f))) {
            if (datos.desafiosCumplidos > 0) {
                val cumplidos = rememberConteo(datos.desafiosCumplidos)
                // Arriba: la etiqueta pegada al número gigante, y Cashi con el trofeo. La fila se queda con el alto
                // que sobra; el número crece hasta llenarlo (por alto y ancho) y nada se monta sobre lo de abajo.
                Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.weight(1f).fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.Bottom, modifier = Modifier.weight(1f).fillMaxHeight()) {
                        Aparece(0) { Text(stringResource(R.string.resumen_retos_cumplidos), style = EstiloEtiqueta, color = Negro) }
                        Aparece(1) {
                            TextoQueEntra(
                                texto = cumplidos.toString(),
                                textoFinal = datos.desafiosCumplidos.toString(),
                                estilo = estiloGigante(e.sp(220f)),
                                color = Negro,
                                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                            )
                        }
                    }
                    Aparece(2, modifier = Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                        CashiConHalo(RecursoCashi.DESAFIO_CUMPLIDO, colorHalo = Blanco, maximo = e.cashi(0.42f), modifier = Modifier.fillMaxSize())
                    }
                }
                // Debajo: "desafíos ganados" en una sola línea y, a su lado, la píldora negra con el XP.
                Aparece(3) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = pluralStringResource(R.plurals.resumen_desafios_ganados, datos.desafiosCumplidos),
                            style = estiloTitulo(e),
                            color = Negro,
                            modifier = Modifier.weight(1f),
                        )
                        if (datos.xpDesafios > 0) {
                            Surface(shape = RoundedCornerShape(50), color = Negro, modifier = Modifier.padding(start = 10.dp)) {
                                Text(
                                    text = stringResource(R.string.resumen_xp_pildora, rememberConteo(datos.xpDesafios, retardoMs = 600)),
                                    style = MaterialTheme.typography.titleMedium.copy(fontSize = e.sp(17f)),
                                    fontWeight = FontWeight.Bold,
                                    color = Blanco,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                }
                if (datos.titulos.isNotEmpty()) {
                    // Tarjeta compacta: los retos van juntos, uno debajo del otro.
                    Aparece(4) {
                        TarjetaClara(relleno = e.dp(14f)) {
                            Text(stringResource(R.string.resumen_tus_favoritos), style = EstiloEtiqueta.copy(fontSize = 11.sp), color = GrisTexto)
                            Column(verticalArrangement = Arrangement.spacedBy(e.dp(6f)), modifier = Modifier.padding(top = 6.dp)) {
                                datos.titulos.forEach { titulo ->
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(e.dp(30f))
                                                .background(VerdeMedio, CircleShape),
                                        ) {
                                            Icon(Icons.Filled.Check, contentDescription = null, tint = Blanco, modifier = Modifier.size(e.dp(19f)))
                                        }
                                        Text(
                                            text = titulo,
                                            style = MaterialTheme.typography.bodyLarge.copy(fontSize = e.sp(16f)),
                                            fontWeight = FontWeight.Medium,
                                            color = VerdeOscuro,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(start = 12.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                Aparece(0, modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CashiConHalo(RecursoCashi.DESAFIO_CUMPLIDO, colorHalo = Blanco, maximo = e.cashi(0.45f), modifier = Modifier.fillMaxSize())
                }
            }
            if (datos.deudasSaldadas > 0) {
                Aparece(5) {
                    TarjetaRelieve(fondo = VerdeOscuro, relieve = RelieveOscuro, relleno = e.dp(16f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(stringResource(R.string.resumen_cuentas_claras), style = EstiloEtiqueta.copy(fontSize = 11.sp), color = NaranjaClaro)
                                Text(
                                    text = pluralStringResource(R.plurals.resumen_saldaste, datos.deudasSaldadas, datos.deudasSaldadas),
                                    style = MaterialTheme.typography.titleLarge.copy(fontSize = e.sp(20f), lineHeight = e.sp(27f)),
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
                                        color = Blanco.copy(alpha = 0.88f),
                                    )
                                }
                            }
                            // Cashi con su cofre: lo que ya no se debe también es ahorro.
                            ImagenCashi(
                                primeraPoseDistinta(listOf(RecursoCashi.AHORRO, RecursoCashi.FELIZ), posesPrevias),
                                contentDescription = null,
                                modifier = Modifier
                                    .padding(start = 8.dp)
                                    .size(e.dp(84f)),
                            )
                        }
                    }
                }
            }
            // Sin deudas saldadas, su lugar lo toma "Tu nivel"; con deudas, solo si entra sin achicar nada.
            if (datos.deudasSaldadas == 0 || e.alto >= altoConNivel(datos, e)) {
                Aparece(6) { TarjetaNivel(datos.nivel, e) }
            }
        }
    }
}

/** Lo que necesitan todos los bloques de la historia para mostrar también la tarjeta de nivel. */
private fun altoConNivel(datos: HistoriaLogros, e: Espacio): Dp {
    val arriba = if (datos.desafiosCumplidos > 0) e.dp(210f) else e.dp(160f)
    val retos = if (datos.titulos.isNotEmpty()) e.dp(56f) + e.dp(36f) * datos.titulos.size else 0.dp
    val deudas = if (datos.deudasSaldadas > 0) e.dp(124f) else 0.dp
    return arriba + retos + deudas + e.dp(118f) + e.dp(12f) * 3
}

/** Nivel actual, XP total y cuánto falta para el siguiente (la misma regla que Perfil e Inicio). */
@Composable
private fun TarjetaNivel(nivel: NivelCuenta, e: Espacio) {
    val llenar = rememberAvanceEntrada(retardoMs = 700, duracionMs = 900)
    TarjetaRelieve(fondo = VerdeOscuro, relieve = RelieveOscuro, relleno = e.dp(16f)) {
        Text(stringResource(R.string.resumen_nivel_titulo), style = EstiloEtiqueta.copy(fontSize = 11.sp), color = NaranjaClaro)
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = stringResource(R.string.resumen_nivel_valor, nivel.nivel),
                style = estiloGigante(e.sp(32f)),
                color = Blanco,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = stringResource(R.string.resumen_xp, nivel.xp),
                style = MaterialTheme.typography.titleMedium.copy(fontSize = e.sp(18f)),
                fontWeight = FontWeight.Bold,
                color = NaranjaClaro,
            )
        }
        BarraProgreso(progreso = nivel.progreso * llenar, color = Naranja, modifier = Modifier.padding(top = 8.dp))
        Text(
            text = stringResource(R.string.resumen_nivel_faltan, nivel.xpFaltante, nivel.siguiente),
            style = MaterialTheme.typography.bodyMedium,
            color = Blanco.copy(alpha = 0.88f),
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

// ================================================================== 8. Tu personalidad financiera

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun HistoriaPersonalidad(resumen: ResumenAnual, relleno: PaddingValues, posesPrevias: Set<RecursoCashi> = emptySet()) {
    val pose = primeraPoseDistinta(listOf(resumen.personalidad.poseCashi(), RecursoCashi.CELEBRANDO), posesPrevias)
    var confeti by remember { mutableStateOf(true) }
    val enVistaPrevia = LocalInspectionMode.current
    HistoriaConEspacio(relleno) { e ->
        FondoVivo(acento = Naranja, colorMarca = Blanco, marca = resumen.anio.toString(), alturaMarca = 0.34f, destellos = NaranjaClaro)
        ColumnaHistoria(relleno, e, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(e.dp(8f))) {
            Aparece(0) {
                Text(stringResource(R.string.resumen_personalidad_es), style = EstiloEtiqueta, color = NaranjaClaro, textAlign = TextAlign.Center)
            }
            // Centro: Cashi enorme en su medalla dorada, con todo el alto que sobra.
            Aparece(1, modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                CashiEnMedalla(pose, maximo = e.cashi(0.45f), modifier = Modifier.fillMaxSize())
            }
            Aparece(2) {
                Text(
                    text = stringResource(resumen.personalidad.nombre()),
                    style = estiloTitulo(e),
                    color = Blanco,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Aparece(3) {
                Text(
                    text = stringResource(resumen.personalidad.descripcion()),
                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = e.sp(16f), lineHeight = e.sp(23f)),
                    color = Blanco.copy(alpha = 0.88f),
                    textAlign = TextAlign.Center,
                )
            }
            Aparece(4) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = e.dp(6f)),
                ) {
                    resumen.fortalezas.forEach { PildoraFortaleza(it, resumen.moneda, e) }
                }
            }
            Aparece(5) {
                Text(
                    text = stringResource(R.string.resumen_eligio_cashi),
                    style = MaterialTheme.typography.bodySmall,
                    color = Blanco.copy(alpha = 0.75f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = e.dp(4f)),
                )
            }
        }
        if (confeti && !enVistaPrevia) Confeti(foco = 320.dp, onFin = { confeti = false })
    }
}

/** Cashi (con la pose de su personalidad) en un círculo de borde punteado dorado, con destellos alrededor. */
@Composable
private fun CashiEnMedalla(pose: RecursoCashi, maximo: Dp, modifier: Modifier = Modifier) {
    val enVistaPrevia = LocalInspectionMode.current
    val transicion = rememberInfiniteTransition(label = "destellos")
    val giro by transicion.animateFloat(0f, 360f, infiniteRepeatable(tween(16000, easing = LinearEasing)), label = "giro")
    val brillo by transicion.animateFloat(0.35f, 1f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "brillo")
    BoxWithConstraints(contentAlignment = Alignment.Center, modifier = modifier) {
        val tamano = minOf(maxWidth, maxHeight, maximo)
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(tamano)) {
            Canvas(modifier = Modifier.size(tamano * 0.88f)) {
                val u = 1.dp.toPx()
                val r = size.minDimension / 2
                // Halo dorado por fuera de la medalla.
                drawCircle(Naranja.copy(alpha = 0.10f + brillo * 0.06f), radius = r * 1.12f)
                drawCircle(VerdeOscuro, radius = r - 4 * u)
                rotate(if (enVistaPrevia) 0f else giro) {
                    drawCircle(
                        Naranja,
                        radius = r - 3 * u,
                        style = Stroke(width = 5 * u, pathEffect = PathEffect.dashPathEffect(floatArrayOf(12 * u, 9 * u))),
                    )
                }
            }
            ImagenCashi(pose, contentDescription = null, modifier = Modifier.size(tamano * 0.72f))
            val alfa = if (enVistaPrevia) 1f else brillo
            listOf(
                Triple(Alignment.TopStart, 0.1f, 0f),
                Triple(Alignment.TopEnd, 0.07f, 0.5f),
                Triple(Alignment.BottomStart, 0.07f, 0.3f),
                Triple(Alignment.BottomEnd, 0.11f, 0.8f),
            ).forEach { (lugar, fraccion, desfase) ->
                Icon(
                    Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = NaranjaClaro,
                    modifier = Modifier
                        .align(lugar)
                        .size(tamano * fraccion + 8.dp)
                        .graphicsLayer { alpha = ((alfa + desfase) % 1f).coerceAtLeast(0.3f) },
                )
            }
        }
    }
}

@Composable
private fun PildoraFortaleza(fortaleza: Fortaleza, moneda: String, e: Espacio) {
    Surface(
        shape = RoundedCornerShape(50),
        color = Blanco.copy(alpha = 0.12f),
        border = BorderStroke(1.5.dp, Naranja.copy(alpha = 0.8f)),
    ) {
        Text(
            text = textoFortaleza(fortaleza, moneda),
            style = MaterialTheme.typography.titleSmall.copy(fontSize = e.sp(15f)),
            fontWeight = FontWeight.Bold,
            color = Blanco,
            modifier = Modifier.padding(horizontal = e.dp(16f), vertical = e.dp(9f)),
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

@VistasHistoria
@Composable
private fun MetasPreview() = CashinTheme {
    MarcoHistoria(Historia.METAS, 2026, 14, 8, { 0.4f }, onCerrar = {}) { HistoriaMetasDelAnio(resumenDeEjemplo.metas!!, "BOB", it) }
}

@VistasHistoria
@Composable
private fun MetasSinLogroPreview() = CashinTheme {
    MarcoHistoria(Historia.METAS, 2026, 14, 8, { 0.4f }, onCerrar = {}) {
        HistoriaMetasDelAnio(resumenDeEjemplo.metas!!.copy(metaLograda = null, metasLogradas = 0), "BOB", it)
    }
}

@VistasHistoria
@Composable
private fun LogrosPreview() = CashinTheme {
    MarcoHistoria(Historia.LOGROS, 2026, 14, 9, { 0.4f }, onCerrar = {}) { HistoriaLogrosDelAnio(resumenDeEjemplo.logros!!, 2026, it) }
}

@VistasHistoria
@Composable
private fun LogrosSinDeudasPreview() = CashinTheme {
    val logros = resumenDeEjemplo.logros!!.copy(deudasSaldadas = 0, contraparte = null)
    MarcoHistoria(Historia.LOGROS, 2026, 14, 9, { 0.4f }, onCerrar = {}) { HistoriaLogrosDelAnio(logros, 2026, it) }
}

@VistasHistoria
@Composable
private fun PersonalidadPreview() = CashinTheme {
    MarcoHistoria(Historia.PERSONALIDAD, 2026, 14, 12, { 0.4f }, onCerrar = {}) { HistoriaPersonalidad(resumenDeEjemplo, it) }
}

@VistasHistoria
@Composable
private fun PersonalidadPrincipiantePreview() = CashinTheme {
    val principiante = resumenDeEjemplo.copy(
        personalidad = Personalidad.PRINCIPIANTE_VALIENTE,
        fortalezas = listOf(
            Fortaleza(TipoFortaleza.PAGOS_FIJOS, cantidad = 4),
            Fortaleza(TipoFortaleza.TASA_AHORRO, cantidad = 18),
            Fortaleza(TipoFortaleza.RACHA, cantidad = 12),
        ),
    )
    MarcoHistoria(Historia.PERSONALIDAD, 2026, 14, 12, { 0.4f }, onCerrar = {}) { HistoriaPersonalidad(principiante, it) }
}
