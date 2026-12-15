package org.ucb.cashin.ui.simulador

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
import org.ucb.cashin.R
import org.ucb.cashin.model.AvanceMeta
import org.ucb.cashin.model.EstadoMeta
import org.ucb.cashin.prediccion.RetrasoMeta
import org.ucb.cashin.prediccion.SimulacionCompra
import org.ucb.cashin.prediccion.VeredictoCompra
import org.ucb.cashin.prediccion.simularCompra
import org.ucb.cashin.ui.components.AvatarBurbuja
import org.ucb.cashin.ui.components.CashinBoton
import org.ucb.cashin.ui.components.CashinCampoMonto
import org.ucb.cashin.ui.components.CashinCampoTexto
import org.ucb.cashin.ui.components.CashinTarjeta
import org.ucb.cashin.ui.components.CashinTopBar
import org.ucb.cashin.ui.components.ComoLoCalcule
import org.ucb.cashin.ui.components.Confeti
import org.ucb.cashin.ui.components.Emocion
import org.ucb.cashin.ui.components.EstadoCargando
import org.ucb.cashin.ui.components.EstadoError
import org.ucb.cashin.ui.components.ImagenCashi
import org.ucb.cashin.ui.components.RecursoCashi
import org.ucb.cashin.ui.components.TarjetaJuego
import org.ucb.cashin.ui.components.VarianteBoton
import org.ucb.cashin.ui.components.mensaje
import org.ucb.cashin.ui.theme.CashinColores
import org.ucb.cashin.ui.theme.CashinTheme
import org.ucb.cashin.ui.theme.Espacio
import org.ucb.cashin.ui.theme.Naranja
import org.ucb.cashin.ui.theme.NaranjaRelieve
import org.ucb.cashin.ui.theme.Verde
import org.ucb.cashin.ui.theme.VerdeClaro
import org.ucb.cashin.util.Formato
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate

/** Dónde cae el confeti cuando le alcanza: a la altura de Cashi. */
private val FOCO_CONFETI = 200.dp

/**
 * "¿Me lo puedo permitir?": el usuario escribe qué quiere comprar y cuánto cuesta,
 * y Cashi le dice con el motor de predicción cómo queda su mes y cuánto se atrasa su meta.
 */
@Composable
fun SimuladorScreen(
    onAtras: () -> Unit,
    onAnotarGasto: () -> Unit,
    onCrearMeta: () -> Unit,
    viewModel: SimuladorViewModel = viewModel(factory = SimuladorViewModel.Factory),
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()

    // Con un resultado en pantalla, "atrás" vuelve al formulario en vez de salir.
    BackHandler(enabled = estado.resultado != null) { viewModel.probarOtroPrecio() }

    SimuladorContenido(
        estado = estado,
        onAtras = { if (estado.resultado != null) viewModel.probarOtroPrecio() else onAtras() },
        onNombreCambio = viewModel::onNombreCambio,
        onPrecioCambio = viewModel::onPrecioCambio,
        onCalcular = viewModel::calcular,
        onProbarOtroPrecio = viewModel::probarOtroPrecio,
        onReintentar = viewModel::cargar,
        onAnotarGasto = onAnotarGasto,
        onCrearMeta = onCrearMeta,
    )
}

/** Solo dibuja la pantalla. Se puede previsualizar sin Supabase. */
@Composable
fun SimuladorContenido(
    estado: SimuladorUiState,
    onAtras: () -> Unit,
    onNombreCambio: (String) -> Unit,
    onPrecioCambio: (String) -> Unit,
    onCalcular: () -> Unit,
    onProbarOtroPrecio: () -> Unit,
    onReintentar: () -> Unit,
    onAnotarGasto: () -> Unit,
    onCrearMeta: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        CashinTopBar(titulo = stringResource(R.string.simulador_titulo), onAtras = onAtras)

        when {
            estado.cargando -> EstadoCargando()

            estado.error != null -> EstadoError(mensaje = estado.error.mensaje(), onReintentar = onReintentar)

            else -> AnimatedContent(
                targetState = estado.resultado,
                contentKey = { it != null },
                transitionSpec = {
                    (fadeIn(tween(300)) + slideInHorizontally(tween(300)) { it / 5 }) togetherWith fadeOut(tween(150))
                },
                label = "formulario-resultado",
            ) { resultado ->
                if (resultado == null) {
                    Formulario(estado, onNombreCambio, onPrecioCambio, onCalcular)
                } else {
                    Resultado(
                        resultado = resultado,
                        nombreCompra = estado.nombreCompra,
                        moneda = estado.moneda,
                        estado = estado,
                        onProbarOtroPrecio = onProbarOtroPrecio,
                        onAnotarGasto = onAnotarGasto,
                        onCrearMeta = onCrearMeta,
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Formulario
// ---------------------------------------------------------------------------------------------

@Composable
private fun Formulario(
    estado: SimuladorUiState,
    onNombreCambio: (String) -> Unit,
    onPrecioCambio: (String) -> Unit,
    onCalcular: () -> Unit,
) {
    val foco = LocalFocusManager.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(horizontal = Espacio.pantalla, vertical = Espacio.s),
        verticalArrangement = Arrangement.spacedBy(Espacio.l),
    ) {
        Aparece(retardo = 0) {
            AvatarBurbuja(
                mensaje = stringResource(R.string.simulador_cashi_formulario),
                emocion = Emocion.NEUTRAL,
                tamanoAvatar = 72.dp,
            )
        }

        CashinCampoTexto(
            etiqueta = stringResource(R.string.simulador_que_comprar),
            valor = estado.nombreCompra,
            onValorCambio = onNombreCambio,
            placeholder = stringResource(R.string.simulador_que_comprar_ejemplo),
            capitalizar = true,
        )

        CashinCampoMonto(
            valor = estado.precio,
            onValorCambio = onPrecioCambio,
            etiqueta = stringResource(R.string.simulador_precio),
            moneda = estado.moneda,
            error = estado.errorPrecio?.let { stringResource(it) },
        )

        Aparece(retardo = 120) { TarjetaTuMes(estado) }

        estado.metaPrincipal?.let { meta ->
            Aparece(retardo = 220) { TarjetaTuMeta(meta, estado.ahorroMensual, estado.moneda) }
        }

        Spacer(Modifier.height(Espacio.s))
        CashinBoton(
            texto = stringResource(R.string.simulador_calcular),
            onClick = { foco.clearFocus(); onCalcular() },
            icono = Icons.Outlined.Calculate,
        )
    }
}

/** Lo que dice su historial del mes: lo que suele entrar, cómo terminará el gasto y lo que sobraría. */
@Composable
private fun TarjetaTuMes(estado: SimuladorUiState) {
    CashinTarjeta {
        Text(
            text = stringResource(R.string.simulador_tu_mes).uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(Espacio.s))
        val ingreso = estado.ingresoEsperado
        val sobrante = estado.sobranteDelMes
        if (ingreso == null || sobrante == null) {
            Text(
                text = stringResource(R.string.simulador_sin_ingresos),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
        } else {
            FilaMonto(stringResource(R.string.simulador_ingreso_esperado), Formato.montoRedondo(ingreso.max(estado.ingresosDelMes), estado.moneda), CashinColores.ingreso)
            FilaMonto(stringResource(R.string.simulador_gasto_proyectado), Formato.montoRedondo(estado.proyeccionMes, estado.moneda), CashinColores.gasto)
            Box(
                modifier = Modifier
                    .padding(vertical = Espacio.s)
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant),
            )
            FilaMonto(
                etiqueta = stringResource(R.string.simulador_te_sobraria),
                valor = Formato.montoRedondo(sobrante, estado.moneda),
                color = if (sobrante.signum() < 0) CashinColores.gasto else MaterialTheme.colorScheme.onBackground,
                destacado = true,
            )
        }
    }
}

@Composable
private fun FilaMonto(etiqueta: String, valor: String, color: Color, destacado: Boolean = false) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = etiqueta,
            style = if (destacado) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
            fontWeight = if (destacado) FontWeight.Bold else FontWeight.Normal,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = valor,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = color,
        )
    }
}

/** La meta principal y su ritmo: con esto se calcula cuánto se atrasaría. */
@Composable
private fun TarjetaTuMeta(meta: AvanceMeta, ahorroMensual: BigDecimal?, moneda: String) {
    Surface(color = CashinColores.fondoAvatar, shape = MaterialTheme.shapes.medium) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Espacio.m),
            modifier = Modifier
                .fillMaxWidth()
                .padding(Espacio.m),
        ) {
            Icon(Icons.Outlined.Flag, contentDescription = null, tint = NaranjaRelieve)
            Column {
                Text(
                    text = stringResource(R.string.simulador_tu_meta, meta.nombre),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                val ahorrado = Formato.montoRedondo(meta.totalAhorrado, moneda)
                val objetivo = Formato.montoRedondo(meta.montoObjetivo, moneda)
                Text(
                    text = if (ahorroMensual != null) {
                        stringResource(R.string.simulador_meta_avance, ahorrado, objetivo, Formato.montoAproximado(ahorroMensual, moneda))
                    } else {
                        stringResource(R.string.simulador_meta_avance_sin_ritmo, ahorrado, objetivo)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Resultado
// ---------------------------------------------------------------------------------------------

@Composable
private fun Resultado(
    resultado: SimulacionCompra,
    nombreCompra: String,
    moneda: String,
    estado: SimuladorUiState,
    onProbarOtroPrecio: () -> Unit,
    onAnotarGasto: () -> Unit,
    onCrearMeta: () -> Unit,
) {
    val veredicto = resultado.veredicto
    var confeti by remember(resultado) { mutableStateOf(veredicto == VeredictoCompra.ALCANZA) }
    val hapticos = LocalHapticFeedback.current
    LaunchedEffect(resultado) {
        if (veredicto == VeredictoCompra.ALCANZA) hapticos.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Espacio.pantalla, vertical = Espacio.s),
            verticalArrangement = Arrangement.spacedBy(Espacio.m),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ChipCompra(
                nombre = nombreCompra.ifBlank { stringResource(R.string.simulador_compra_sin_nombre) },
                precio = Formato.montoRedondo(resultado.precio, moneda),
            )

            CashiDelVeredicto(veredicto)

            Aparece(retardo = 150) { TituloDelVeredicto(resultado, moneda) }

            if (resultado.sobranteAntes != null && resultado.sobranteDespues != null) {
                Aparece(retardo = 250) {
                    TarjetaSobrante(resultado.sobranteAntes, resultado.sobranteDespues, veredicto, moneda)
                }
            }

            resultado.retrasoMeta?.let { retraso ->
                Aparece(retardo = 350) { TarjetaRetraso(retraso) }
            }

            when (veredicto) {
                VeredictoCompra.AJUSTADO -> Aparece(retardo = 450) {
                    TarjetaIdea(stringResource(R.string.simulador_idea_ajustado))
                }
                VeredictoCompra.NO_ALCANZA -> resultado.mesesParaAhorrarlo?.let { meses ->
                    Aparece(retardo = 450) {
                        val tiempo = pluralStringResource(R.plurals.simulador_meses, meses, meses)
                        TarjetaIdea(
                            if (estado.ahorroMensual != null) {
                                stringResource(R.string.simulador_ahorralo_con_ritmo, Formato.montoAproximado(estado.ahorroMensual, moneda), tiempo)
                            } else {
                                stringResource(R.string.simulador_ahorralo, tiempo)
                            },
                        )
                    }
                }
                else -> Unit
            }

            // "¿Cómo lo calculé?" va pegado a los botones: el detalle solo ocupa espacio cuando se abre.
            Column(modifier = Modifier.fillMaxWidth()) {
                if (veredicto != VeredictoCompra.SIN_DATOS) {
                    ComoLoCalcule(
                        detalle = detalleDelCalculo(resultado, estado.ahorroMensual, moneda),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = Espacio.xs),
                    )
                }
                BotonesDelVeredicto(veredicto, onProbarOtroPrecio, onAnotarGasto, onCrearMeta)
            }
            Spacer(Modifier.height(Espacio.m))
        }

        if (confeti) Confeti(foco = FOCO_CONFETI, onFin = { confeti = false })
    }
}

/** "Audífonos · Bs 400" en una píldora arriba del resultado. */
@Composable
private fun ChipCompra(nombre: String, precio: String) {
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Text(
            text = "$nombre · $precio",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
        )
    }
}

/** Cashi entra con un rebote y cambia de cara según el veredicto. */
@Composable
private fun CashiDelVeredicto(veredicto: VeredictoCompra) {
    // En la vista previa de Android Studio no hay animación: se dibuja ya en su tamaño final.
    val enVistaPrevia = LocalInspectionMode.current
    val escala = remember(veredicto) { Animatable(if (enVistaPrevia) 1f else 0.4f) }
    LaunchedEffect(veredicto) {
        escala.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow))
    }
    val recurso = when (veredicto) {
        VeredictoCompra.ALCANZA -> RecursoCashi.FELIZ
        VeredictoCompra.AJUSTADO -> RecursoCashi.PENSANDO
        VeredictoCompra.NO_ALCANZA -> RecursoCashi.PREOCUPADO
        VeredictoCompra.SIN_DATOS -> RecursoCashi.PENSANDO
    }
    ImagenCashi(
        recurso = recurso,
        contentDescription = stringResource(R.string.avatar_descripcion),
        modifier = Modifier
            .size(140.dp)
            .graphicsLayer {
                scaleX = escala.value
                scaleY = escala.value
            },
    )
}

@Composable
private fun TituloDelVeredicto(resultado: SimulacionCompra, moneda: String) {
    val (titulo, color) = when (resultado.veredicto) {
        VeredictoCompra.ALCANZA -> R.string.simulador_alcanza_titulo to CashinColores.ingreso
        VeredictoCompra.AJUSTADO -> R.string.simulador_ajustado_titulo to NaranjaRelieve
        VeredictoCompra.NO_ALCANZA -> R.string.simulador_no_alcanza_titulo to CashinColores.gasto
        VeredictoCompra.SIN_DATOS -> R.string.simulador_sin_datos_titulo to MaterialTheme.colorScheme.onBackground
    }
    val despues = resultado.sobranteDespues
    val texto = when (resultado.veredicto) {
        VeredictoCompra.ALCANZA -> stringResource(R.string.simulador_alcanza_texto, Formato.montoAproximado(despues!!, moneda))
        VeredictoCompra.AJUSTADO -> stringResource(R.string.simulador_ajustado_texto, Formato.montoAproximado(despues!!, moneda))
        VeredictoCompra.NO_ALCANZA -> stringResource(R.string.simulador_no_alcanza_texto, Formato.montoAproximado(despues!!.abs(), moneda))
        VeredictoCompra.SIN_DATOS -> stringResource(R.string.simulador_sin_datos_texto)
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = stringResource(titulo),
            style = MaterialTheme.typography.headlineMedium,
            color = color,
            textAlign = TextAlign.Center,
        )
        Text(
            text = texto,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * La barra empieza llena con lo que sobra y la compra "se come" su parte con una animación.
 * Si no alcanza, la compra se come toda la barra.
 */
@Composable
private fun TarjetaSobrante(antes: BigDecimal, despues: BigDecimal, veredicto: VeredictoCompra, moneda: String) {
    val fraccionQueda = if (antes.signum() > 0) {
        despues.max(BigDecimal.ZERO).divide(antes, 4, RoundingMode.HALF_UP).toFloat().coerceIn(0f, 1f)
    } else {
        0f
    }
    val enVistaPrevia = LocalInspectionMode.current
    val avance = remember(antes, despues) { Animatable(if (enVistaPrevia) 1f else 0f) }
    LaunchedEffect(antes, despues) {
        delay(350)
        avance.animateTo(1f, tween(durationMillis = 900, easing = FastOutSlowInEasing))
    }
    val colorQueda = if (veredicto == VeredictoCompra.AJUSTADO) Naranja else Verde
    val colorCompra = if (veredicto == VeredictoCompra.NO_ALCANZA) CashinColores.gasto else CashinColores.gasto.copy(alpha = 0.35f)

    CashinTarjeta {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.simulador_lo_que_sobra),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "${Formato.montoRedondo(antes, moneda)} → ${Formato.montoRedondo(despues, moneda)}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (despues.signum() < 0) CashinColores.gasto else MaterialTheme.colorScheme.onBackground,
            )
        }
        Spacer(Modifier.height(Espacio.s))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
                .clip(RoundedCornerShape(50))
                .background(colorCompra),
        ) {
            val ancho = 1f - (1f - fraccionQueda) * avance.value
            if (ancho > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(ancho)
                        .height(14.dp)
                        .clip(RoundedCornerShape(50))
                        .background(colorQueda),
                )
            }
        }
        Spacer(Modifier.height(Espacio.s))
        if (veredicto == VeredictoCompra.NO_ALCANZA) {
            Text(
                text = stringResource(R.string.simulador_mas_que_sobra),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(Espacio.m)) {
                Leyenda(colorQueda, stringResource(R.string.simulador_te_queda))
                Leyenda(colorCompra, stringResource(R.string.simulador_la_compra))
            }
        }
    }
}

@Composable
private fun Leyenda(color: Color, texto: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(color),
        )
        Text(text = texto, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** "Celular nuevo se atrasa ~3 semanas" y las dos fechas. */
@Composable
private fun TarjetaRetraso(retraso: RetrasoMeta) {
    TarjetaJuego {
        Row(horizontalArrangement = Arrangement.spacedBy(Espacio.m), verticalAlignment = Alignment.Top) {
            IconoEnCaja(Icons.Outlined.Schedule, fondo = CashinColores.fondoAvatar, tinte = NaranjaRelieve)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(
                        R.string.simulador_retraso_meta,
                        retraso.nombreMeta,
                        pluralStringResource(R.plurals.simulador_semanas, retraso.semanas, retraso.semanas),
                    ),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = stringResource(
                        R.string.simulador_retraso_fechas,
                        Formato.fechaEnFrase(retraso.fechaConCompra),
                        Formato.fechaEnFrase(retraso.fechaSinCompra),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** Un consejo corto de Cashi con el foco encendido. */
@Composable
private fun TarjetaIdea(texto: String) {
    Surface(color = VerdeClaro.copy(alpha = 0.45f), shape = MaterialTheme.shapes.medium) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Espacio.s),
            verticalAlignment = Alignment.Top,
            modifier = Modifier
                .fillMaxWidth()
                .padding(Espacio.m),
        ) {
            Icon(Icons.Outlined.Lightbulb, contentDescription = null, tint = MaterialTheme.colorScheme.onBackground)
            Text(
                text = stringResource(R.string.simulador_idea_cashi) + " " + texto,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }
    }
}

@Composable
private fun IconoEnCaja(icono: ImageVector, fondo: Color, tinte: Color) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(fondo),
    ) {
        Icon(icono, contentDescription = null, tint = tinte, modifier = Modifier.size(22.dp))
    }
}

/** Qué puede hacer después, según cómo le fue. */
@Composable
private fun BotonesDelVeredicto(
    veredicto: VeredictoCompra,
    onProbarOtroPrecio: () -> Unit,
    onAnotarGasto: () -> Unit,
    onCrearMeta: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Espacio.xs), modifier = Modifier.fillMaxWidth()) {
        when (veredicto) {
            VeredictoCompra.ALCANZA -> {
                CashinBoton(stringResource(R.string.simulador_anotar_gasto), onAnotarGasto)
                CashinBoton(stringResource(R.string.simulador_otro_precio), onProbarOtroPrecio, variante = VarianteBoton.TEXTO)
            }
            VeredictoCompra.AJUSTADO -> {
                CashinBoton(stringResource(R.string.simulador_guardar_meta), onCrearMeta)
                CashinBoton(stringResource(R.string.simulador_anotar_igual), onAnotarGasto, variante = VarianteBoton.SECUNDARIO)
                CashinBoton(stringResource(R.string.simulador_otro_precio), onProbarOtroPrecio, variante = VarianteBoton.TEXTO)
            }
            VeredictoCompra.NO_ALCANZA -> {
                CashinBoton(stringResource(R.string.simulador_crear_meta), onCrearMeta)
                CashinBoton(stringResource(R.string.simulador_otro_precio), onProbarOtroPrecio, variante = VarianteBoton.TEXTO)
            }
            VeredictoCompra.SIN_DATOS -> {
                CashinBoton(stringResource(R.string.simulador_otro_precio), onProbarOtroPrecio, variante = VarianteBoton.SECUNDARIO)
            }
        }
    }
}

/** El texto de "¿Cómo lo calculé?": los números que usó el motor, uno por línea. */
@Composable
private fun detalleDelCalculo(resultado: SimulacionCompra, ahorroMensual: BigDecimal?, moneda: String): String {
    val lineas = buildList {
        resultado.sobranteAntes?.let { add(stringResource(R.string.simulador_detalle_sobrante, Formato.montoRedondo(it, moneda))) }
        resultado.colchon?.let { add(stringResource(R.string.simulador_detalle_colchon, Formato.montoRedondo(it, moneda))) }
        resultado.sobranteDespues?.let { add(stringResource(R.string.simulador_detalle_despues, Formato.montoRedondo(it, moneda))) }
        ahorroMensual?.let { add(stringResource(R.string.simulador_detalle_ritmo, Formato.montoAproximado(it, moneda))) }
        add(stringResource(R.string.simulador_detalle_origen))
    }
    return lineas.joinToString("\n")
}

/** Aparece suave desde abajo, con un [retardo] en milisegundos para que todo no llegue a la vez. */
@Composable
private fun Aparece(retardo: Int, contenido: @Composable () -> Unit) {
    if (LocalInspectionMode.current) {
        contenido()
        return
    }
    val visible = remember { MutableTransitionState(false).apply { targetState = true } }
    AnimatedVisibility(
        visibleState = visible,
        enter = fadeIn(tween(400, delayMillis = retardo)) + slideInVertically(tween(400, delayMillis = retardo)) { it / 3 },
    ) {
        contenido()
    }
}

// ---------------------------------------------------------------------------------------------
// Vistas previas
// ---------------------------------------------------------------------------------------------

private val metaDeEjemplo = AvanceMeta(
    metaId = "m",
    usuarioId = "u",
    nombre = "Celular nuevo",
    montoObjetivo = BigDecimal("2500"),
    estado = EstadoMeta.ACTIVA,
    totalAhorrado = BigDecimal("1100"),
)

private fun estadoDeEjemplo(precio: String? = null): SimuladorUiState {
    val base = SimuladorUiState(
        cargando = false,
        nombreCompra = "Audífonos",
        precio = precio ?: "400",
        ingresoEsperado = BigDecimal("3000"),
        proyeccionMes = BigDecimal("2250"),
        metaPrincipal = metaDeEjemplo,
        ahorroMensual = BigDecimal("600"),
        hoy = LocalDate.of(2026, 12, 15),
    )
    if (precio == null) return base
    return base.copy(
        resultado = simularCompra(
            precio = BigDecimal(precio),
            ingresoEsperado = base.ingresoEsperado,
            ingresosDelMes = base.ingresosDelMes,
            proyeccionDelMes = base.proyeccionMes,
            meta = base.metaPrincipal,
            ahorroMensual = base.ahorroMensual,
            hoy = base.hoy,
        ),
    )
}

@Composable
private fun VistaPrevia(estado: SimuladorUiState) = CashinTheme {
    Surface(color = MaterialTheme.colorScheme.background) {
        SimuladorContenido(estado, {}, {}, {}, {}, {}, {}, {}, {})
    }
}

@Preview(showBackground = true, heightDp = 860)
@Composable
private fun FormularioPreview() = VistaPrevia(estadoDeEjemplo())

@Preview(showBackground = true, heightDp = 860)
@Composable
private fun AlcanzaPreview() = VistaPrevia(estadoDeEjemplo("400"))

@Preview(showBackground = true, heightDp = 860)
@Composable
private fun AjustadoPreview() = VistaPrevia(estadoDeEjemplo("650"))

@Preview(showBackground = true, heightDp = 860)
@Composable
private fun NoAlcanzaPreview() = VistaPrevia(estadoDeEjemplo("1800"))