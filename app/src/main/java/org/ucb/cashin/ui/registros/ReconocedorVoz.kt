package org.ucb.cashin.ui.registros

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import org.ucb.cashin.R

/** Por qué no se pudo escuchar. Cada uno tiene su mensaje de Cashi en strings.xml. */
enum class ErrorVoz(@StringRes val mensaje: Int) {
    NO_ENTENDI(R.string.voz_error_no_entendi),
    SILENCIO(R.string.voz_error_silencio),
    SIN_INTERNET(R.string.voz_error_sin_internet),
    MICROFONO_OCUPADO(R.string.voz_error_microfono_ocupado),
    SIN_PERMISO(R.string.voz_error_sin_permiso),
    OTRO(R.string.voz_error_otro),
}

/** Idiomas que se prueban en orden: si el reconocedor no tiene es-BO, pasa al siguiente. */
enum class IdiomaVoz(val etiqueta: String, @StringRes val nombre: Int) {
    BOLIVIA("es-BO", R.string.voz_idioma_bolivia),
    LATAM("es-419", R.string.voz_idioma_latam),
    ESPANA("es-ES", R.string.voz_idioma_espana),
}

/** Cuántas barras tiene la onda de audio de la hoja. */
internal const val BARRAS_ONDA = 21

/**
 * Envuelve el [SpeechRecognizer] de Android para la hoja "Te escucho…".
 * Todo lo que cambia (texto parcial, volumen, error) es estado de Compose.
 * Solo escucha entre [iniciar] y el resultado; [liberar] suelta el micrófono.
 */
@Stable
class ReconocedorVoz internal constructor(
    private val contexto: Context,
    private val alTerminar: (String) -> Unit,
) {
    /** Lo que se va entendiendo mientras la persona habla. */
    var parcial by mutableStateOf("")
        private set

    /** Volumen de 0 a 1 (sale de onRmsChanged). */
    var nivel by mutableFloatStateOf(0f)
        private set

    /** Los últimos volúmenes, de más viejo a más nuevo, para dibujar la onda. */
    val niveles = mutableStateListOf<Float>().apply { repeat(BARRAS_ONDA) { add(0f) } }

    var error by mutableStateOf<ErrorVoz?>(null)
        private set

    var idioma by mutableStateOf(IdiomaVoz.BOLIVIA)
        private set

    /** Cambia en cada intento, para reiniciar animaciones. */
    var intento by mutableIntStateOf(0)
        private set

    private var reconocedor: SpeechRecognizer? = null
    private var terminado = false

    /** Empieza a escuchar desde cero (también sirve para "Intentar de nuevo"). */
    fun iniciar(idiomaInicial: IdiomaVoz = IdiomaVoz.BOLIVIA) {
        liberar()
        parcial = ""
        nivel = 0f
        error = null
        terminado = false
        idioma = idiomaInicial
        intento++
        for (i in niveles.indices) niveles[i] = 0f

        val nuevo = try {
            SpeechRecognizer.createSpeechRecognizer(contexto)
        } catch (_: RuntimeException) {
            null
        }
        if (nuevo == null) {
            error = ErrorVoz.OTRO
            return
        }
        reconocedor = nuevo
        nuevo.setRecognitionListener(Escucha())
        nuevo.startListening(intentDeEscucha(idiomaInicial.etiqueta))
    }

    /** "Listo": deja de escuchar y espera el resultado final. */
    fun terminar() {
        if (reconocedor == null || terminado) return
        reconocedor?.stopListening()
    }

    /** "Cancelar" o cerrar la hoja: descarta lo escuchado. */
    fun cancelar() {
        terminado = true
        reconocedor?.cancel()
        liberar()
    }

    /** Suelta el micrófono. Se llama siempre al cerrar la hoja o salir de la pantalla. */
    fun liberar() {
        reconocedor?.let {
            it.setRecognitionListener(null)
            it.destroy()
        }
        reconocedor = null
    }

    private fun entregar(frase: String) {
        if (terminado) return
        terminado = true
        liberar()
        alTerminar(frase)
    }

    private inner class Escucha : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) = Unit
        override fun onBeginningOfSpeech() = Unit
        override fun onBufferReceived(buffer: ByteArray?) = Unit
        override fun onEndOfSpeech() = Unit
        override fun onEvent(eventType: Int, params: Bundle?) = Unit

        override fun onRmsChanged(rmsdB: Float) {
            // El reconocedor da más o menos de -2 dB (silencio) a 10 dB (voz fuerte).
            val valor = ((rmsdB - RMS_MINIMO) / (RMS_MAXIMO - RMS_MINIMO)).coerceIn(0f, 1f)
            nivel = valor
            niveles.removeAt(0)
            niveles.add(valor)
        }

        override fun onPartialResults(partialResults: Bundle?) {
            primeraFrase(partialResults)?.let { parcial = it }
        }

        override fun onResults(results: Bundle?) {
            val frase = primeraFrase(results) ?: parcial
            if (frase.isNotBlank()) {
                entregar(frase)
            } else {
                liberar()
                nivel = 0f
                error = ErrorVoz.NO_ENTENDI
            }
        }

        override fun onError(codigo: Int) {
            if (terminado) return
            // Si no tiene el español de Bolivia, prueba con el siguiente idioma.
            if (codigo == ERROR_IDIOMA_NO_SOPORTADO || codigo == ERROR_IDIOMA_NO_DISPONIBLE) {
                val siguiente = IdiomaVoz.entries.getOrNull(idioma.ordinal + 1)
                if (siguiente != null) {
                    iniciar(siguiente)
                    return
                }
            }
            // Algunos reconocedores terminan con "no match" aunque ya entendieron algo: se usa lo parcial.
            if (parcial.isNotBlank() && (codigo == SpeechRecognizer.ERROR_NO_MATCH || codigo == SpeechRecognizer.ERROR_SPEECH_TIMEOUT)) {
                entregar(parcial)
                return
            }
            liberar()
            nivel = 0f
            error = errorDesdeCodigo(codigo)
        }
    }

    private companion object {
        const val RMS_MINIMO = -2f
        const val RMS_MAXIMO = 10f

        // SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED / ERROR_LANGUAGE_UNAVAILABLE (Android 12+).
        const val ERROR_IDIOMA_NO_SOPORTADO = 12
        const val ERROR_IDIOMA_NO_DISPONIBLE = 13

        fun primeraFrase(datos: Bundle?): String? =
            datos?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull { it.isNotBlank() }
    }
}

/** Traduce el código de error de Android al mensaje que Cashi sabe explicar. */
internal fun errorDesdeCodigo(codigo: Int): ErrorVoz = when (codigo) {
    SpeechRecognizer.ERROR_NO_MATCH -> ErrorVoz.NO_ENTENDI
    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> ErrorVoz.SILENCIO
    SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT, SpeechRecognizer.ERROR_SERVER -> ErrorVoz.SIN_INTERNET
    SpeechRecognizer.ERROR_RECOGNIZER_BUSY, SpeechRecognizer.ERROR_AUDIO -> ErrorVoz.MICROFONO_OCUPADO
    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> ErrorVoz.SIN_PERMISO
    else -> ErrorVoz.OTRO
}

/** El pedido de escucha: español, frase libre y resultados parciales para mostrarlos en vivo. */
internal fun intentDeEscucha(idioma: String, prompt: String? = null): Intent =
    Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE, idioma)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, idioma)
        putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        if (prompt != null) putExtra(RecognizerIntent.EXTRA_PROMPT, prompt)
    }

/**
 * Un [ReconocedorVoz] que vive mientras esté en pantalla quien lo llama (la hoja).
 * Al salir de la composición se destruye, para no dejar el micrófono tomado.
 */
@Composable
fun rememberReconocedorVoz(alTerminar: (String) -> Unit): ReconocedorVoz {
    val contexto = LocalContext.current.applicationContext
    val callback by rememberUpdatedState(alTerminar)
    val reconocedor = remember { ReconocedorVoz(contexto) { callback(it) } }
    DisposableEffect(reconocedor) {
        onDispose { reconocedor.cancelar() }
    }
    return reconocedor
}
