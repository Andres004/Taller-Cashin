package org.ucb.cashin.ui.resumen

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.ucb.cashin.R
import org.ucb.cashin.prediccion.Historia
import org.ucb.cashin.prediccion.ResumenAnual
import org.ucb.cashin.ui.components.CashinBoton
import org.ucb.cashin.ui.components.ImagenCashi
import org.ucb.cashin.ui.components.VarianteBoton
import org.ucb.cashin.ui.theme.Blanco
import org.ucb.cashin.ui.theme.CashinTheme
import org.ucb.cashin.ui.theme.Crema
import org.ucb.cashin.ui.theme.GrisTexto
import org.ucb.cashin.ui.theme.Naranja
import org.ucb.cashin.ui.theme.NaranjaClaro
import org.ucb.cashin.ui.theme.Negro
import org.ucb.cashin.ui.theme.VerdeOscuro
import org.ucb.cashin.util.Formato
import java.io.File
import java.io.IOException
import java.io.OutputStream

/** La misma autoridad que el <provider> del AndroidManifest. */
private const val SUFIJO_AUTORIDAD = ".archivos"
private const val CARPETA_CACHE = "compartir"

// ================================================================== 9. Compartir

/**
 * La tarjeta del año (la misma que se ve) se convierte en PNG para compartirla o guardarla.
 * Nada se sube a ningún lado: la imagen queda en el teléfono y Android abre su menú de compartir.
 */
@Composable
internal fun HistoriaCompartir(resumen: ResumenAnual, relleno: PaddingValues, onVerDeNuevo: () -> Unit) {
    val contexto = LocalContext.current
    val scope = rememberCoroutineScope()
    val capa = rememberGraphicsLayer()
    var ocupado by remember { mutableStateOf(false) }
    var aviso by remember { mutableStateOf<Int?>(null) }
    val tituloMenu = stringResource(R.string.resumen_compartir_con)
    val textoEnvio = stringResource(R.string.resumen_texto_compartir, resumen.anio)

    /** Convierte la tarjeta en imagen y hace [accion] con ella; si algo falla, avisa. */
    fun conImagen(accion: suspend (ImageBitmap) -> Unit) {
        if (ocupado) return
        scope.launch {
            ocupado = true
            aviso = null
            try {
                accion(capa.toImageBitmap())
            } catch (_: IOException) {
                aviso = R.string.resumen_imagen_error
            } catch (_: IllegalStateException) {
                aviso = R.string.resumen_imagen_error
            } finally {
                ocupado = false
            }
        }
    }

    HistoriaConEspacio(relleno) { e ->
        // En pantallas bajas la tarjeta se compacta y, si ni así entra todo, el título se omite
        // (la tarjeta y los botones ya lo dicen).
        val chica = e.alto < ALTO_COMPACTO
        val conTitulo = e.alto >= ALTO_SIN_TITULO
        FondoVivo(acento = Naranja, colorMarca = VerdeOscuro, ondas = false)
        ColumnaHistoria(
            relleno,
            e,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (chica) 4.dp else e.dp(10f)),
        ) {
            if (conTitulo) {
                Aparece(0) {
                    Text(stringResource(R.string.resumen_comparte_tu_anio), style = estiloTitulo(e), color = VerdeOscuro)
                }
            }
            // La tarjeta crece hasta llenar todo el espacio entre el título y los botones.
            Aparece(1, modifier = Modifier.weight(1f)) {
                // Lo que se dibuja aquí adentro es exactamente lo que se comparte.
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithContent {
                            capa.record { this@drawWithContent.drawContent() }
                            drawLayer(capa)
                        }
                        .background(Crema)
                        .padding(8.dp),
                ) {
                    TarjetaDelAnio(resumen, compacta = chica, llenar = true)
                }
            }
            Aparece(2) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    CashinBoton(
                        texto = stringResource(R.string.resumen_compartir),
                        icono = Icons.Outlined.Share,
                        cargando = ocupado,
                        onClick = {
                            conImagen { imagen ->
                                val uri = imagenEnCache(contexto, imagen, resumen.anio)
                                if (!abrirMenuCompartir(contexto, uri, textoEnvio, tituloMenu)) aviso = R.string.resumen_imagen_error
                            }
                        },
                    )
                    // Guardar en la galería sin pedir permisos solo se puede desde Android 10.
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        CashinBoton(
                            texto = stringResource(R.string.resumen_guardar_imagen),
                            icono = Icons.Outlined.Download,
                            variante = VarianteBoton.SECUNDARIO,
                            habilitado = !ocupado,
                            onClick = {
                                conImagen { imagen ->
                                    guardarEnGaleria(contexto, imagen, resumen.anio)
                                    aviso = R.string.resumen_imagen_guardada
                                }
                            },
                        )
                    }
                    CashinBoton(
                        texto = stringResource(R.string.resumen_ver_de_nuevo),
                        variante = VarianteBoton.TEXTO,
                        onClick = onVerDeNuevo,
                    )
                    aviso?.let {
                        Text(
                            text = stringResource(it),
                            style = MaterialTheme.typography.bodySmall,
                            color = GrisTexto,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}

/** Con menos alto que esto, la tarjeta se compacta. */
private val ALTO_COMPACTO = 700.dp

/** Con menos alto que esto, ni compacta entra con el título. */
private val ALTO_SIN_TITULO = 590.dp

/** La tarjeta que se comparte: logo, personalidad, 4 números y el top del año. */
@Composable
internal fun TarjetaDelAnio(resumen: ResumenAnual, modifier: Modifier = Modifier, compacta: Boolean = false, llenar: Boolean = false) {
    TarjetaRelieve(fondo = VerdeOscuro, relieve = RelieveOscuro, relleno = if (compacta) 14.dp else 18.dp, modifier = modifier, llenar = llenar) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LogoCashin(34.dp)
            Column(modifier = Modifier.padding(start = 10.dp)) {
                Text(stringResource(R.string.resumen_mi_anio, resumen.anio), style = EstiloEtiqueta.copy(fontSize = 11.sp), color = NaranjaClaro)
                if (resumen.nombre.isNotBlank()) {
                    Text(resumen.nombre.trim(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Blanco, maxLines = 1)
                }
            }
        }
        if (llenar) {
            // La tarjeta se estira hasta los botones: ese alto lo ocupa Cashi, debajo del nombre y a todo el ancho,
            // así la tarjeta nunca queda con un hueco vacío por dentro.
            Column(modifier = Modifier.padding(top = 8.dp).weight(1f).fillMaxWidth()) {
                Text(stringResource(R.string.resumen_soy), style = EstiloEtiqueta.copy(fontSize = 11.sp), color = NaranjaClaro)
                Text(stringResource(resumen.personalidad.nombre()), style = estiloGigante(if (compacta) 22.sp else 28.sp), color = Blanco)
                CashiConHalo(
                    resumen.personalidad.poseCashi(),
                    colorHalo = NaranjaClaro,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                )
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.resumen_soy), style = EstiloEtiqueta.copy(fontSize = 11.sp), color = NaranjaClaro)
                    Text(stringResource(resumen.personalidad.nombre()), style = estiloGigante(if (compacta) 22.sp else 28.sp), color = Blanco)
                }
                ImagenCashi(resumen.personalidad.poseCashi(), contentDescription = null, modifier = Modifier.size(if (compacta) 60.dp else 84.dp))
            }
        }
        val datos = datosDeLaTarjeta(resumen)
        Column(verticalArrangement = Arrangement.spacedBy(if (compacta) 6.dp else 8.dp), modifier = Modifier.padding(top = if (compacta) 6.dp else 10.dp)) {
            datos.chunked(2).forEach { fila ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    fila.forEach { (valor, etiqueta) ->
                        Surface(shape = RoundedCornerShape(14.dp), color = Blanco.copy(alpha = 0.08f), modifier = Modifier.weight(1f)) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = if (compacta) 4.dp else 10.dp)) {
                                Text(
                                    text = valor,
                                    style = if (compacta) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                                    color = Blanco,
                                    maxLines = 1,
                                )
                                Text(etiqueta, style = MaterialTheme.typography.bodySmall, color = Blanco.copy(alpha = 0.7f), maxLines = 1)
                            }
                        }
                    }
                    if (fila.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
        textoFranja(resumen)?.let { franja ->
            Surface(shape = RoundedCornerShape(12.dp), color = Naranja, modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
                Text(
                    text = franja,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Negro,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = if (compacta) 6.dp else 8.dp),
                )
            }
        }
        textoHabitos(resumen)?.let { habitos ->
            Text(
                text = habitos,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold,
                color = NaranjaClaro,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        Text(
            text = stringResource(R.string.resumen_pie_compartir),
            style = MaterialTheme.typography.bodySmall,
            color = Blanco.copy(alpha = 0.7f),
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp),
        )
    }
}

/** Hasta 4 números del año, solo los que no son cero. */
@Composable
private fun datosDeLaTarjeta(resumen: ResumenAnual): List<Pair<String, String>> {
    val metas = resumen.metas
    val retos = resumen.logros?.desafiosCumplidos ?: 0
    return buildList {
        add(resumen.totalAnotaciones.toString() to stringResource(R.string.resumen_dato_anotaciones))
        resumen.racha?.let {
            add(pluralStringResource(R.plurals.resumen_dato_dias_valor, it.dias, it.dias) to stringResource(R.string.resumen_dato_racha))
        }
        metas?.totalAhorrado?.takeIf { it.signum() > 0 }?.let {
            add(Formato.montoRedondo(it, resumen.moneda) to stringResource(R.string.resumen_dato_ahorrado))
        }
        if (retos > 0) add(retos.toString() to stringResource(R.string.resumen_dato_retos))
        if (resumen.diasAnotando > 0) add(resumen.diasAnotando.toString() to stringResource(R.string.resumen_dato_dias))
        metas?.metasLogradas?.takeIf { it > 0 }?.let { add(it.toString() to stringResource(R.string.resumen_dato_metas)) }
    }.take(4)
}

/** "Top: Alimentación · Mejor mes: Noviembre" con lo que haya. */
@Composable
private fun textoFranja(resumen: ResumenAnual): String? {
    val partes = listOfNotNull(
        resumen.categorias?.top?.nombre?.takeIf { it.isNotBlank() }?.let { stringResource(R.string.resumen_top, it) },
        resumen.meses?.mejor?.let { stringResource(R.string.resumen_mejor_mes_corto, Formato.nombreMes(it.mes)) },
    )
    return partes.takeIf { it.isNotEmpty() }?.joinToString(stringResource(R.string.resumen_separador))
}

/** "Momento favorito: noche · Pagos fijos: 3", solo con lo que haya. */
@Composable
private fun textoHabitos(resumen: ResumenAnual): String? {
    val partes = listOfNotNull(
        resumen.momento?.let { stringResource(R.string.resumen_momento_favorito_corto, stringResource(it.momento.nombre()).lowercase()) },
        resumen.ingresos?.pagosFijos?.let { stringResource(R.string.resumen_pagos_fijos_corto, it.cantidad) },
    )
    return partes.takeIf { it.isNotEmpty() }?.joinToString(stringResource(R.string.resumen_separador))
}

// ------------------------------------------------------------------ Imagen

/** El PNG en la caché de la app (la carpeta que comparte el FileProvider). */
private suspend fun imagenEnCache(contexto: Context, imagen: ImageBitmap, anio: Int): Uri = withContext(Dispatchers.IO) {
    val carpeta = File(contexto.cacheDir, CARPETA_CACHE).apply { mkdirs() }
    val archivo = File(carpeta, "mi_${anio}_con_cashin.png")
    archivo.outputStream().use { escribirPng(imagen, it) }
    FileProvider.getUriForFile(contexto, contexto.packageName + SUFIJO_AUTORIDAD, archivo)
}

/** Imágenes › Cashin, con MediaStore (Android 10+ no pide permisos para esto). */
@RequiresApi(Build.VERSION_CODES.Q)
private suspend fun guardarEnGaleria(contexto: Context, imagen: ImageBitmap, anio: Int) = withContext(Dispatchers.IO) {
    val resolver = contexto.contentResolver
    val valores = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, "mi_${anio}_con_cashin_${System.currentTimeMillis()}.png")
        put(MediaStore.Images.Media.MIME_TYPE, "image/png")
        put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Cashin")
        put(MediaStore.Images.Media.IS_PENDING, 1)
    }
    val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, valores) ?: throw IOException("Sin espacio en la galería")
    try {
        resolver.openOutputStream(uri)?.use { escribirPng(imagen, it) } ?: throw IOException("No se pudo abrir la imagen")
        valores.clear()
        valores.put(MediaStore.Images.Media.IS_PENDING, 0)
        resolver.update(uri, valores, null, null)
    } catch (e: IOException) {
        resolver.delete(uri, null, null)
        throw e
    }
}

private fun escribirPng(imagen: ImageBitmap, salida: OutputStream) {
    var bitmap = imagen.asAndroidBitmap()
    // La captura puede venir en memoria de video: se copia a una normal para poder comprimirla.
    if (bitmap.config == Bitmap.Config.HARDWARE) {
        bitmap = bitmap.copy(Bitmap.Config.ARGB_8888, false)
    }
    if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, salida)) throw IOException("No se pudo crear el PNG")
}

/** El menú de compartir de Android con la imagen. False si no hay ninguna app para recibirla. */
private fun abrirMenuCompartir(contexto: Context, uri: Uri, texto: String, titulo: String): Boolean {
    val envio = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_TEXT, texto)
        clipData = ClipData.newRawUri(null, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    return try {
        contexto.startActivity(Intent.createChooser(envio, titulo))
        true
    } catch (_: ActivityNotFoundException) {
        false
    }
}

// ================================================================== Vistas previas

@VistasHistoria
@Composable
private fun CompartirPreview() = CashinTheme {
    MarcoHistoria(Historia.COMPARTIR, 2026, 14, 13, { 1f }, onCerrar = {}) { HistoriaCompartir(resumenDeEjemplo, it, onVerDeNuevo = {}) }
}
