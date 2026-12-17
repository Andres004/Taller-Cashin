package org.ucb.cashin.ui.perfil

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import org.ucb.cashin.R
import org.ucb.cashin.burbuja.AjustesBurbuja
import org.ucb.cashin.ui.components.CashinBoton
import org.ucb.cashin.ui.components.ImagenCashi
import org.ucb.cashin.ui.components.RecursoCashi
import org.ucb.cashin.ui.components.TarjetaJuego
import org.ucb.cashin.ui.components.VarianteBoton
import org.ucb.cashin.ui.theme.BordeCampo
import org.ucb.cashin.ui.theme.CashinTheme
import org.ucb.cashin.ui.theme.Espacio
import org.ucb.cashin.ui.theme.Naranja
import org.ucb.cashin.ui.theme.NaranjaClaro
import org.ucb.cashin.ui.theme.VerdeOscuro
import org.ucb.cashin.widget.CashinWidgetReceiver

/**
 * Perfil › Anotar rápido: encender la burbuja de Cashi (pide "Mostrar sobre otras apps"
 * la primera vez), poner el widget en la pantalla de inicio y recordar los atajos del ícono.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TarjetaAnotarRapido(modifier: Modifier = Modifier) {
    val contexto = LocalContext.current
    var burbujaActiva by remember { mutableStateOf(AjustesBurbuja.activa(contexto) && AjustesBurbuja.tienePermiso(contexto)) }
    var mostrarPermiso by rememberSaveable { mutableStateOf(false) }
    var esperandoPermiso by rememberSaveable { mutableStateOf(false) }
    val permisoNotificaciones = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

    fun encender() {
        if (!AjustesBurbuja.encender(contexto)) return
        burbujaActiva = true
        // Sin este permiso (Android 13+) la burbuja funciona igual, pero su notificación no se ve.
        val faltaNotificar = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            contexto.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        if (faltaNotificar) permisoNotificaciones.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    fun cambiarBurbuja(encendida: Boolean) {
        when {
            !encendida -> {
                AjustesBurbuja.apagar(contexto)
                burbujaActiva = false
            }
            AjustesBurbuja.tienePermiso(contexto) -> encender()
            else -> mostrarPermiso = true
        }
    }

    // Al volver de Ajustes (o si se escondió arrastrándola a la X), el interruptor se pone al día.
    LifecycleResumeEffect(Unit) {
        if (esperandoPermiso) {
            esperandoPermiso = false
            if (AjustesBurbuja.tienePermiso(contexto)) encender()
        }
        burbujaActiva = AjustesBurbuja.activa(contexto) && AjustesBurbuja.tienePermiso(contexto)
        onPauseOrDispose { }
    }

    TarjetaJuego(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Espacio.s)) {
            Icon(Icons.Outlined.Bolt, contentDescription = null, tint = Naranja, modifier = Modifier.size(22.dp))
            Text(
                text = stringResource(R.string.perfil_rapido_titulo),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }
        Text(
            text = stringResource(R.string.perfil_rapido_texto),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(Espacio.xs))

        FilaRapido(
            titulo = stringResource(R.string.perfil_burbuja),
            texto = stringResource(R.string.perfil_burbuja_texto),
            icono = {
                Image(
                    painter = painterResource(R.drawable.avatar_feliz),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.TopCenter,
                    modifier = Modifier.size(40.dp).clip(CircleShape).background(NaranjaClaro),
                )
            },
            onClick = { cambiarBurbuja(!burbujaActiva) },
            rol = Role.Switch,
            final = { Switch(checked = burbujaActiva, onCheckedChange = ::cambiarBurbuja) },
        )
        HorizontalDivider(color = BordeCampo.copy(alpha = 0.6f))
        FilaRapido(
            titulo = stringResource(R.string.perfil_widget),
            texto = stringResource(R.string.perfil_widget_texto),
            icono = { IconoFila(Icons.Outlined.Widgets) },
            onClick = {
                val gestor = AppWidgetManager.getInstance(contexto)
                if (gestor.isRequestPinAppWidgetSupported) {
                    gestor.requestPinAppWidget(ComponentName(contexto, CashinWidgetReceiver::class.java), null, null)
                } else {
                    Toast.makeText(contexto, R.string.perfil_widget_manual, Toast.LENGTH_LONG).show()
                }
            },
            final = {
                Icon(
                    Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
        )
        HorizontalDivider(color = BordeCampo.copy(alpha = 0.6f))
        FilaRapido(
            titulo = stringResource(R.string.perfil_atajos),
            texto = stringResource(R.string.perfil_atajos_texto),
            icono = { IconoFila(Icons.Outlined.TouchApp) },
        )
    }

    if (mostrarPermiso) {
        ModalBottomSheet(
            onDismissRequest = { mostrarPermiso = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = MaterialTheme.colorScheme.background,
            scrimColor = VerdeOscuro.copy(alpha = 0.55f),
            dragHandle = { BottomSheetDefaults.DragHandle(color = BordeCampo) },
        ) {
            HojaPermisoBurbuja(
                onAhoraNo = { mostrarPermiso = false },
                onIrAjustes = {
                    mostrarPermiso = false
                    esperandoPermiso = true
                    contexto.startActivity(AjustesBurbuja.intentoPermiso(contexto))
                },
            )
        }
    }
}

/** Antes de mandar a Ajustes, Cashi explica para qué es el permiso. */
@Composable
private fun HojaPermisoBurbuja(onAhoraNo: () -> Unit, onIrAjustes: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Espacio.m),
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = Espacio.pantalla, end = Espacio.pantalla, bottom = Espacio.l),
    ) {
        ImagenCashi(recurso = RecursoCashi.PENSANDO, contentDescription = null, modifier = Modifier.size(130.dp))
        Text(
            text = stringResource(R.string.burbuja_permiso_titulo),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.burbuja_permiso_texto),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(Espacio.m), modifier = Modifier.fillMaxWidth()) {
            CashinBoton(
                texto = stringResource(R.string.burbuja_permiso_ahora_no),
                onClick = onAhoraNo,
                variante = VarianteBoton.SECUNDARIO,
                modifier = Modifier.weight(1f),
            )
            CashinBoton(
                texto = stringResource(R.string.burbuja_permiso_ir),
                onClick = onIrAjustes,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun FilaRapido(
    titulo: String,
    texto: String,
    icono: @Composable () -> Unit,
    onClick: (() -> Unit)? = null,
    rol: Role = Role.Button,
    final: (@Composable () -> Unit)? = null,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Espacio.m),
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(role = rol, onClick = onClick) else Modifier)
            .heightIn(min = 56.dp)
            .padding(vertical = Espacio.s),
    ) {
        icono()
        Column(modifier = Modifier.weight(1f)) {
            Text(titulo, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
            Text(texto, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        final?.invoke()
    }
}

@Composable
private fun IconoFila(icono: ImageVector) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(40.dp).clip(CircleShape).background(NaranjaClaro),
    ) {
        Icon(icono, contentDescription = null, tint = Naranja, modifier = Modifier.size(22.dp))
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFCF7EA)
@Composable
private fun TarjetaAnotarRapidoPreview() = CashinTheme {
    TarjetaAnotarRapido(modifier = Modifier.padding(Espacio.m))
}
