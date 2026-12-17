package org.ucb.cashin.rapido

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import org.ucb.cashin.data.EstadoSesion
import org.ucb.cashin.model.RecompensaAnotar
import org.ucb.cashin.model.TipoRegistro
import org.ucb.cashin.ui.components.CelebracionRacha
import org.ucb.cashin.ui.components.PremioRapido
import org.ucb.cashin.ui.registros.AnotarScreen
import org.ucb.cashin.ui.theme.BordeCampo
import org.ucb.cashin.ui.theme.VerdeOscuro

private val FORMA_HOJA = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
private const val VELO_ALFA = 0.55f

/**
 * La pantalla "Anotar" de siempre dentro de una hoja. Al guardar, la hoja baja y aparece
 * el mismo premio de la app ("¡Anotado! +10 XP", o la celebración de la racha si es la
 * primera anotación del día); al terminar el premio se cierra todo.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HojaAnotarRapido(
    estadoSesion: Flow<EstadoSesion>,
    tipoInicial: TipoRegistro,
    dictarAlAbrir: Boolean,
    onGuardado: () -> Unit,
    onCerrar: () -> Unit,
    onAbrirApp: () -> Unit,
) {
    val sesion by estadoSesion.collectAsStateWithLifecycle(initialValue = EstadoSesion.CARGANDO)
    val estadoHoja = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val alcance = rememberCoroutineScope()
    var hojaAbierta by remember { mutableStateOf(true) }
    var recompensa by remember { mutableStateOf<RecompensaAnotar?>(null) }

    fun cerrarHoja(despues: () -> Unit) {
        alcance.launch { estadoHoja.hide() }.invokeOnCompletion {
            hojaAbierta = false
            despues()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when (sesion) {
            // Mientras Supabase lee la sesión guardada no se muestra nada (es un instante).
            EstadoSesion.CARGANDO -> Unit
            EstadoSesion.SIN_SESION -> LaunchedEffect(Unit) { onAbrirApp() }
            EstadoSesion.CON_SESION -> if (hojaAbierta) {
                ModalBottomSheet(
                    onDismissRequest = onCerrar,
                    sheetState = estadoHoja,
                    shape = FORMA_HOJA,
                    containerColor = MaterialTheme.colorScheme.background,
                    scrimColor = VerdeOscuro.copy(alpha = VELO_ALFA),
                    dragHandle = { BottomSheetDefaults.DragHandle(color = BordeCampo) },
                ) {
                    AnotarScreen(
                        onGuardado = { ganado ->
                            onGuardado()
                            cerrarHoja { if (ganado != null) recompensa = ganado else onCerrar() }
                        },
                        onCerrar = { cerrarHoja(onCerrar) },
                        tipoInicial = tipoInicial,
                        dictarAlAbrir = dictarAlAbrir,
                    )
                }
            }
        }

        recompensa?.let { ganado ->
            if (ganado.primeraDelDia) {
                CelebracionRacha(recompensa = ganado, onCerrar = onCerrar, onVerRacha = onAbrirApp)
            } else {
                PremioRapido(
                    recompensa = ganado,
                    onFin = onCerrar,
                    modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding(),
                )
            }
        }
    }
}
