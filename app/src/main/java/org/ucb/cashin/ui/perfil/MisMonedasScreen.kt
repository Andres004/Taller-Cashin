package org.ucb.cashin.ui.perfil

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import org.ucb.cashin.R
import org.ucb.cashin.model.Divisa
import org.ucb.cashin.ui.components.AvatarBurbuja
import org.ucb.cashin.ui.components.CashinBoton
import org.ucb.cashin.ui.components.CashinTopBar
import org.ucb.cashin.ui.components.Emocion
import org.ucb.cashin.ui.components.EstadoCargando
import org.ucb.cashin.ui.components.EstadoError
import org.ucb.cashin.ui.components.mensaje
import org.ucb.cashin.ui.theme.CashinTheme
import org.ucb.cashin.ui.theme.Espacio

/** Monedas favoritas (opción 1 del prototipo): lista con casillas, hasta 2. */
@Composable
fun MisMonedasScreen(
    onAtras: () -> Unit,
    onGuardado: () -> Unit,
    viewModel: MisMonedasViewModel = viewModel(factory = MisMonedasViewModel.Factory),
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(estado.guardado) {
        if (estado.guardado) onGuardado()
    }

    MisMonedasContenido(
        estado = estado,
        onAtras = onAtras,
        onReintentar = viewModel::cargar,
        onAlternar = viewModel::alternar,
        onGuardar = viewModel::guardar,
    )
}

/** Solo dibuja. Estados: cargando, error o la lista. */
@Composable
fun MisMonedasContenido(
    estado: MisMonedasUiState,
    onAtras: () -> Unit,
    onReintentar: () -> Unit,
    onAlternar: (Divisa) -> Unit,
    onGuardar: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        CashinTopBar(titulo = stringResource(R.string.monedas_titulo), onAtras = onAtras)

        when {
            estado.cargando -> EstadoCargando()
            estado.error != null -> EstadoError(mensaje = estado.error.mensaje(), onReintentar = onReintentar)
            else -> {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = Espacio.pantalla, vertical = Espacio.s),
                    verticalArrangement = Arrangement.spacedBy(Espacio.l),
                ) {
                    AvatarBurbuja(
                        mensaje = stringResource(R.string.monedas_cashi),
                        emocion = Emocion.FELIZ,
                        tamanoAvatar = 64.dp,
                    )

                    ListaMonedas(estado = estado, onAlternar = onAlternar)

                    Text(
                        text = stringResource(if (estado.llena) R.string.monedas_quita_una else R.string.monedas_ayuda),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    estado.errorGuardar?.let {
                        Text(it.mensaje(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                    }

                    // Atribución que pide la API gratuita de tipos de cambio.
                    Text(
                        text = stringResource(R.string.monedas_atribucion),
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                CashinBoton(
                    texto = stringResource(R.string.monedas_guardar),
                    onClick = onGuardar,
                    cargando = estado.guardando,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = Espacio.pantalla, vertical = Espacio.m),
                )
            }
        }
    }
}

@Composable
private fun ListaMonedas(estado: MisMonedasUiState, onAlternar: (Divisa) -> Unit) {
    val linea = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, linea),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            Divisa.entries.forEachIndexed { indice, divisa ->
                if (indice > 0) HorizontalDivider(modifier = Modifier.padding(horizontal = Espacio.m), color = linea)
                val elegida = divisa in estado.favoritas
                // Con 2 elegidas, las demás se ven apagadas hasta quitar una.
                val disponible = elegida || !estado.llena
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Espacio.m),
                    modifier = Modifier
                        .fillMaxWidth()
                        .toggleable(value = elegida, enabled = disponible && !estado.guardando, role = Role.Checkbox, onValueChange = { onAlternar(divisa) })
                        .heightIn(min = 52.dp)
                        .padding(horizontal = Espacio.m)
                        .alpha(if (disponible) 1f else 0.4f),
                ) {
                    Text(divisa.bandera, fontSize = 22.sp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(divisa.nombre()), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onBackground)
                        Text(divisa.simbolo, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Checkbox(
                        checked = elegida,
                        onCheckedChange = null, // lo maneja la fila entera
                        enabled = disponible,
                        colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary),
                    )
                }
            }
        }
    }
}

/** Nombre de la moneda para mostrar ("Dólar estadounidense"). */
@StringRes
fun Divisa.nombre(): Int = when (this) {
    Divisa.USD -> R.string.divisa_usd
    Divisa.EUR -> R.string.divisa_eur
    Divisa.BRL -> R.string.divisa_brl
    Divisa.ARS -> R.string.divisa_ars
    Divisa.CLP -> R.string.divisa_clp
    Divisa.PEN -> R.string.divisa_pen
    Divisa.CNY -> R.string.divisa_cny
}

@Preview(showBackground = true, backgroundColor = 0xFFFCF7EA, heightDp = 800)
@Composable
private fun MisMonedasPreview() = CashinTheme {
    MisMonedasContenido(
        estado = MisMonedasUiState(perfilId = "u", favoritas = listOf(Divisa.USD, Divisa.EUR), cargando = false),
        onAtras = {}, onReintentar = {}, onAlternar = {}, onGuardar = {},
    )
}
