package org.ucb.cashin.ui.registros

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlin.math.abs
import org.ucb.cashin.R
import org.ucb.cashin.ui.components.AvatarBurbuja
import org.ucb.cashin.ui.components.AvatarImagen
import org.ucb.cashin.ui.components.CashinBoton
import org.ucb.cashin.ui.components.Emocion
import org.ucb.cashin.ui.components.VarianteBoton
import org.ucb.cashin.ui.theme.Blanco
import org.ucb.cashin.ui.theme.BordeCampo
import org.ucb.cashin.ui.theme.CashinTheme
import org.ucb.cashin.ui.theme.Crema
import org.ucb.cashin.ui.theme.Espacio
import org.ucb.cashin.ui.theme.GrisTexto
import org.ucb.cashin.ui.theme.Naranja
import org.ucb.cashin.ui.theme.NaranjaClaro
import org.ucb.cashin.ui.theme.Verde
import org.ucb.cashin.ui.theme.VerdeOscuro

/** En qué momento está el dictado. */
private enum class FaseDictado { CERRADO, PERMISO, ESCUCHANDO, SIN_RECONOCEDOR }

private val FORMA_HOJA = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)

/** Velo verde oscuro sobre la pantalla Anotar mientras la hoja está abierta. */
private val VELO = VerdeOscuro.copy(alpha = 0.55f)

/**
 * Todo el flujo de "Dictar con voz". Cuando [abierto] pasa a true:
 * 1. Sin reconocedor en el teléfono → cuadro estándar de Android (RecognizerIntent);
 *    si tampoco existe, Cashi explica que este teléfono no tiene reconocimiento de voz.
 * 2. Sin permiso del micrófono → Cashi explica para qué es y recién ahí se pide.
 *    Si la persona lo niega, se usa el cuadro estándar.
 * 3. Con todo listo → la hoja "Te escucho…" con el SpeechRecognizer.
 *
 * [onFrase] recibe lo que se dijo; nunca se guarda nada desde aquí. [onCerrar] se llama
 * siempre al terminar, con o sin frase.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DictadoPorVoz(
    abierto: Boolean,
    onFrase: (String) -> Unit,
    onCerrar: () -> Unit,
) {
    val contexto = LocalContext.current
    var fase by remember { mutableStateOf(FaseDictado.CERRADO) }
    val promptSistema = stringResource(R.string.voz_prompt_sistema)

    val cuadroSistema = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { resultado ->
        val frase = resultado.data
            ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            ?.firstOrNull { it.isNotBlank() }
        if (resultado.resultCode == Activity.RESULT_OK && frase != null) onFrase(frase)
        fase = FaseDictado.CERRADO
        onCerrar()
    }

    fun abrirCuadroSistema() {
        val intent = intentDeEscucha(IdiomaVoz.BOLIVIA.etiqueta, promptSistema)
        fase = try {
            cuadroSistema.launch(intent)
            FaseDictado.CERRADO
        } catch (_: ActivityNotFoundException) {
            FaseDictado.SIN_RECONOCEDOR
        }
    }

    val pedirPermiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { concedido ->
        if (concedido) fase = FaseDictado.ESCUCHANDO else abrirCuadroSistema()
    }

    LaunchedEffect(abierto) {
        if (!abierto) {
            fase = FaseDictado.CERRADO
            return@LaunchedEffect
        }
        val conPermiso = contexto.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        when {
            !SpeechRecognizer.isRecognitionAvailable(contexto) -> abrirCuadroSistema()
            !conPermiso -> fase = FaseDictado.PERMISO
            else -> fase = FaseDictado.ESCUCHANDO
        }
    }

    if (fase == FaseDictado.CERRADO) return

    val estadoHoja = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val alcance = rememberCoroutineScope()

    /** Baja la hoja con su animación y después avisa. */
    fun cerrarHoja(despues: () -> Unit) {
        alcance.launch { estadoHoja.hide() }.invokeOnCompletion {
            fase = FaseDictado.CERRADO
            despues()
        }
    }

    ModalBottomSheet(
        onDismissRequest = {
            fase = FaseDictado.CERRADO
            onCerrar()
        },
        sheetState = estadoHoja,
        shape = FORMA_HOJA,
        containerColor = Crema,
        scrimColor = VELO,
        dragHandle = { BottomSheetDefaults.DragHandle(color = BordeCampo) },
    ) {
        when (fase) {
            FaseDictado.PERMISO -> ContenidoPermiso(
                onPermitir = { pedirPermiso.launch(Manifest.permission.RECORD_AUDIO) },
                onAhoraNo = { cerrarHoja(onCerrar) },
            )

            FaseDictado.SIN_RECONOCEDOR -> ContenidoSinReconocedor(onEntendido = { cerrarHoja(onCerrar) })

            FaseDictado.ESCUCHANDO -> {
                // El reconocedor vive solo mientras se ve esta parte de la hoja: al salir se destruye.
                val reconocedor = rememberReconocedorVoz { frase ->
                    cerrarHoja {
                        onFrase(frase)
                        onCerrar()
                    }
                }
                LaunchedEffect(reconocedor) { reconocedor.iniciar() }
                ContenidoEscucha(
                    parcial = reconocedor.parcial,
                    nivel = reconocedor.nivel,
                    niveles = reconocedor.niveles,
                    idioma = reconocedor.idioma,
                    error = reconocedor.error,
                    onCancelar = {
                        reconocedor.cancelar()
                        cerrarHoja(onCerrar)
                    },
                    onListo = reconocedor::terminar,
                    onReintentar = { reconocedor.iniciar() },
                )
            }

            FaseDictado.CERRADO -> Unit
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Contenido de la hoja (sin Android: se puede previsualizar)
// ---------------------------------------------------------------------------------------------

/** "Te escucho…" o, si algo falló, Cashi preocupado con el error y "Intentar de nuevo". */
@Composable
internal fun ContenidoEscucha(
    parcial: String,
    nivel: Float,
    niveles: List<Float>,
    idioma: IdiomaVoz,
    error: ErrorVoz?,
    onCancelar: () -> Unit,
    onListo: () -> Unit,
    onReintentar: () -> Unit,
) {
    AnimatedContent(
        targetState = error,
        transitionSpec = { (fadeIn(tween(220)) + scaleIn(initialScale = 0.96f)) togetherWith fadeOut(tween(150)) },
        label = "escucha",
    ) { errorActual ->
        CuerpoHoja {
            if (errorActual == null) {
                Escuchando(parcial = parcial, nivel = nivel, niveles = niveles, idioma = idioma)
                FilaBotones(
                    izquierda = stringResource(R.string.voz_cancelar) to onCancelar,
                    derecha = stringResource(R.string.voz_listo) to onListo,
                )
            } else {
                AvatarBurbuja(
                    mensaje = stringResource(errorActual.mensaje),
                    emocion = Emocion.PREOCUPADO,
                    tamanoAvatar = 72.dp,
                    modifier = Modifier.padding(vertical = Espacio.m),
                )
                FilaBotones(
                    izquierda = stringResource(R.string.voz_cancelar) to onCancelar,
                    derecha = stringResource(R.string.voz_intentar_de_nuevo) to onReintentar,
                )
            }
        }
    }
}

@Composable
private fun ColumnScope.Escuchando(parcial: String, nivel: Float, niveles: List<Float>, idioma: IdiomaVoz) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        AvatarImagen(emocion = Emocion.NEUTRAL, tamano = 52.dp)
        Column {
            Text(
                text = stringResource(R.string.voz_escuchando_titulo),
                style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp, fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = stringResource(idioma.nombre),
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                color = GrisTexto,
            )
        }
    }

    MicrofonoQueLate(nivel = nivel, modifier = Modifier.padding(top = Espacio.l, bottom = Espacio.m))
    OndaDeAudio(niveles = niveles)

    Text(
        text = if (parcial.isBlank()) "" else stringResource(R.string.voz_frase, parcial),
        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 19.sp, lineHeight = 26.sp),
        color = MaterialTheme.colorScheme.onBackground,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(top = Espacio.m)
            .animateContentSize()
            .semantics { liveRegion = LiveRegionMode.Polite },
    )
    Text(
        text = stringResource(R.string.voz_ayuda),
        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
        color = GrisTexto,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = Espacio.xs, bottom = Espacio.l),
    )
}

/**
 * Tres círculos naranjas con el micrófono al centro. Los anillos crecen con el volumen
 * ([nivel] de 0 a 1) y "respiran" suave aunque haya silencio, para que se note que escucha.
 */
@Composable
internal fun MicrofonoQueLate(nivel: Float, modifier: Modifier = Modifier) {
    val volumen by animateFloatAsState(
        targetValue = nivel,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "volumen",
    )
    val respiracion by rememberInfiniteTransition(label = "respira").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "respiracion",
    )

    Box(contentAlignment = Alignment.Center, modifier = modifier.size(196.dp)) {
        Circulo(tamano = 168, color = NaranjaClaro, escala = 1f + 0.03f * respiracion + 0.12f * volumen)
        Circulo(tamano = 128, color = Naranja.copy(alpha = 0.45f), escala = 1f + 0.02f * respiracion + 0.09f * volumen)
        Circulo(tamano = 92, color = Naranja, escala = 1f + 0.04f * volumen)
        Icon(
            imageVector = Icons.Rounded.Mic,
            contentDescription = stringResource(R.string.voz_microfono_descripcion),
            tint = Blanco,
            modifier = Modifier.size(40.dp),
        )
    }
}

@Composable
private fun Circulo(tamano: Int, color: Color, escala: Float) {
    Box(
        modifier = Modifier
            .size(tamano.dp)
            .graphicsLayer {
                scaleX = escala
                scaleY = escala
            }
            .background(color, CircleShape),
    )
}

/** Barras verdes que siguen los últimos volúmenes: la onda corre de derecha a izquierda. */
@Composable
internal fun OndaDeAudio(niveles: List<Float>, modifier: Modifier = Modifier) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.height(48.dp),
    ) {
        niveles.forEachIndexed { i, valor ->
            // Las barras del centro son un poco más altas: la onda tiene forma de "huso".
            val centro = 1f - abs(i - niveles.size / 2f) / niveles.size
            val alto by animateFloatAsState(
                targetValue = (0.12f + valor * centro).coerceIn(0.12f, 1f),
                animationSpec = spring(stiffness = Spring.StiffnessMedium),
                label = "barra$i",
            )
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(48.dp * alto)
                    .background(Verde, RoundedCornerShape(2.dp)),
            )
        }
    }
}

/** La primera vez: Cashi explica para qué es el micrófono antes del diálogo del sistema. */
@Composable
internal fun ContenidoPermiso(onPermitir: () -> Unit, onAhoraNo: () -> Unit) {
    CuerpoHoja {
        AvatarBurbuja(
            mensaje = stringResource(R.string.voz_permiso_mensaje),
            emocion = Emocion.FELIZ,
            tamanoAvatar = 72.dp,
            modifier = Modifier.padding(vertical = Espacio.m),
        )
        FilaBotones(
            izquierda = stringResource(R.string.voz_permiso_ahora_no) to onAhoraNo,
            derecha = stringResource(R.string.voz_permiso_permitir) to onPermitir,
        )
    }
}

/** El teléfono no tiene ningún reconocedor de voz: se sigue anotando a mano. */
@Composable
internal fun ContenidoSinReconocedor(onEntendido: () -> Unit) {
    CuerpoHoja {
        AvatarBurbuja(
            mensaje = stringResource(R.string.voz_sin_reconocedor),
            emocion = Emocion.PREOCUPADO,
            tamanoAvatar = 72.dp,
            modifier = Modifier.padding(vertical = Espacio.m),
        )
        CashinBoton(texto = stringResource(R.string.voz_entendido), onClick = onEntendido)
    }
}

@Composable
private fun CuerpoHoja(contenido: @Composable ColumnScope.() -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = Espacio.pantalla, end = Espacio.pantalla, bottom = Espacio.m),
        content = contenido,
    )
}

/** Dos botones del mismo ancho: el de la izquierda con borde y el de la derecha relleno. */
@Composable
private fun FilaBotones(izquierda: Pair<String, () -> Unit>, derecha: Pair<String, () -> Unit>) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        CashinBoton(
            texto = izquierda.first,
            onClick = izquierda.second,
            variante = VarianteBoton.SECUNDARIO,
            modifier = Modifier.weight(1f),
        )
        CashinBoton(texto = derecha.first, onClick = derecha.second, modifier = Modifier.weight(1f))
    }
}

// ---------------------------------------------------------------------------------------------
// Vistas previas: la hoja sobre el velo verde, como en el mockup (390 × 844)
// ---------------------------------------------------------------------------------------------

@Composable
private fun HojaDePrueba(contenido: @Composable () -> Unit) = CashinTheme {
    Box(
        contentAlignment = Alignment.BottomCenter,
        modifier = Modifier
            .fillMaxSize()
            .background(Crema),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(VELO),
        )
        Surface(color = Crema, shape = FORMA_HOJA, modifier = Modifier.fillMaxWidth()) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier
                        .padding(vertical = 22.dp)
                        .size(width = 32.dp, height = 4.dp)
                        .background(BordeCampo, RoundedCornerShape(2.dp)),
                )
                contenido()
                Spacer(Modifier.height(Espacio.s))
            }
        }
    }
}

private val ondaDeEjemplo = List(BARRAS_ONDA) { i -> listOf(0.2f, 0.5f, 0.9f, 0.6f, 0.35f, 0.75f, 0.45f)[i % 7] }

@Composable
private fun EscuchaDePrueba(error: ErrorVoz?) = HojaDePrueba {
    ContenidoEscucha(
        parcial = "gasté 25 bolivianos en almuerzo con QR",
        nivel = 0.6f,
        niveles = ondaDeEjemplo,
        idioma = IdiomaVoz.BOLIVIA,
        error = error,
        onCancelar = {},
        onListo = {},
        onReintentar = {},
    )
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun HojaEscuchandoPreview() = EscuchaDePrueba(error = null)

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun ErrorNoEntendiPreview() = EscuchaDePrueba(ErrorVoz.NO_ENTENDI)

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun ErrorSilencioPreview() = EscuchaDePrueba(ErrorVoz.SILENCIO)

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun ErrorSinInternetPreview() = EscuchaDePrueba(ErrorVoz.SIN_INTERNET)

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun ErrorMicrofonoOcupadoPreview() = EscuchaDePrueba(ErrorVoz.MICROFONO_OCUPADO)

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun ErrorSinPermisoPreview() = EscuchaDePrueba(ErrorVoz.SIN_PERMISO)

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun ErrorOtroPreview() = EscuchaDePrueba(ErrorVoz.OTRO)

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun PermisoPreview() = HojaDePrueba { ContenidoPermiso(onPermitir = {}, onAhoraNo = {}) }

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun SinReconocedorPreview() = HojaDePrueba { ContenidoSinReconocedor(onEntendido = {}) }
