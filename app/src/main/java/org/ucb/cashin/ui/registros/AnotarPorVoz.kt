package org.ucb.cashin.ui.registros

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.ucb.cashin.R
import org.ucb.cashin.model.Categoria
import org.ucb.cashin.model.MedioPago
import org.ucb.cashin.model.TipoRegistro
import org.ucb.cashin.prediccion.interpretarVoz
import org.ucb.cashin.ui.components.AvatarBurbuja
import org.ucb.cashin.ui.components.CashinBoton
import org.ucb.cashin.ui.components.Emocion
import org.ucb.cashin.ui.components.VarianteBoton
import org.ucb.cashin.ui.theme.Blanco
import org.ucb.cashin.ui.theme.BordeCampo
import org.ucb.cashin.ui.theme.CashinTheme
import org.ucb.cashin.ui.theme.CremaTarjeta
import org.ucb.cashin.ui.theme.GrisTexto
import org.ucb.cashin.ui.theme.Naranja
import org.ucb.cashin.ui.theme.VerdeClaro
import org.ucb.cashin.ui.theme.VerdeOscuro
import org.ucb.cashin.util.Formato
import java.math.BigDecimal
import java.math.RoundingMode

/** Píldora verde oscuro con el micrófono naranja: abre la hoja "Te escucho…". */
@Composable
internal fun BotonDictarVoz(onClick: () -> Unit, habilitado: Boolean, modifier: Modifier = Modifier) {
    val interaccion = remember { MutableInteractionSource() }
    val presionado by interaccion.collectIsPressedAsState()
    val escala by animateFloatAsState(if (presionado) 0.97f else 1f, label = "presion")

    Surface(
        onClick = onClick,
        enabled = habilitado,
        shape = RoundedCornerShape(50),
        color = VerdeOscuro,
        interactionSource = interaccion,
        modifier = modifier
            .fillMaxWidth()
            .height(68.dp)
            .graphicsLayer {
                scaleX = escala
                scaleY = escala
            },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.padding(start = 10.dp, end = 20.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .background(Naranja, CircleShape),
            ) {
                Icon(Icons.Rounded.Mic, contentDescription = null, tint = Blanco, modifier = Modifier.size(26.dp))
            }
            Column {
                Text(
                    text = stringResource(R.string.voz_boton_titulo),
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold),
                    color = Blanco,
                )
                Text(
                    text = stringResource(R.string.voz_boton_ejemplo),
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                    color = Blanco.copy(alpha = 0.78f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** La frase reconocida en una pastilla, con "Repetir" para volver a dictar. */
@Composable
internal fun PastillaFrase(frase: String, onRepetir: () -> Unit, habilitado: Boolean) {
    Surface(
        shape = RoundedCornerShape(50),
        color = CremaTarjeta,
        border = BorderStroke(1.dp, BordeCampo),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(start = 14.dp, end = 4.dp),
        ) {
            Icon(Icons.Rounded.Mic, contentDescription = null, tint = GrisTexto, modifier = Modifier.size(18.dp))
            Text(
                text = stringResource(R.string.voz_frase, frase),
                style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                color = GrisTexto,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            CashinBoton(
                texto = stringResource(R.string.voz_repetir),
                onClick = onRepetir,
                variante = VarianteBoton.TEXTO,
                habilitado = habilitado,
            )
        }
    }
}

/** Insignia "por voz" junto a la etiqueta de un campo; desaparece si el usuario cambia ese campo. */
@Composable
internal fun InsigniaPorVoz(visible: Boolean) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + scaleIn(initialScale = 0.6f),
        exit = fadeOut() + scaleOut(targetScale = 0.6f),
    ) {
        Surface(shape = RoundedCornerShape(50), color = VerdeClaro) {
            Text(
                text = stringResource(R.string.voz_por_voz),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                color = VerdeOscuro,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            )
        }
    }
}

/** Los campos que la voz no llenó y siguen vacíos (se marcan en rojo). */
internal data class FaltasVoz(val monto: Boolean, val categoria: Boolean, val medio: Boolean)

/** Solo hay "faltas" si se dictó algo que se entendió; con "hola cashi" no se marca nada. */
internal fun AnotarUiState.faltasVoz(): FaltasVoz {
    val entendio = voz?.resultado?.entendioAlgo == true
    return FaltasVoz(
        monto = entendio && monto.isBlank(),
        categoria = entendio && categoriaId == null,
        medio = entendio && medioPago == null,
    )
}

/**
 * Lo que dice Cashi después de dictar:
 * - todo completo → celebra y resume ("¡Listo! Gasto de 25 Bs en Alimentación con QR…");
 * - falta algo → pensando, dice lo que entendió y lo que falta;
 * - no se entendió nada → pide otra frase de ejemplo.
 */
@Composable
internal fun CashiDeVoz(estado: AnotarUiState, voz: VozAnotar) {
    val resultado = voz.resultado
    val nombreCategoria = estado.categorias.firstOrNull { it.id == estado.categoriaId }?.nombre
        ?: resultado.categoriaNombre.takeIf { estado.categoriaId == resultado.categoriaId }
    val monto = Formato.parsearMonto(estado.monto)?.takeIf { it.signum() > 0 }
    val medio = estado.medioPago

    val (mensaje, emocion) = when {
        !resultado.entendioAlgo -> stringResource(R.string.voz_cashi_no_entendi) to Emocion.NEUTRAL

        monto != null && nombreCategoria != null && medio != null -> stringResource(
            R.string.voz_cashi_listo,
            stringResource(if (estado.tipo == TipoRegistro.GASTO) R.string.anotar_tipo_gasto else R.string.anotar_tipo_ingreso),
            stringResource(R.string.voz_monto, montoParaFrase(monto)),
            nombreCategoria,
            stringResource(medio.frase()),
        ) to Emocion.CELEBRANDO

        else -> {
            // Lo que sí entendió, en el orden en que se dice: "25 Bs en Transporte en efectivo".
            val partes = buildList {
                if (voz.montoPorVoz && monto != null) add(stringResource(R.string.voz_monto, montoParaFrase(monto)))
                if (voz.categoriaPorVoz && nombreCategoria != null) {
                    add(if (isEmpty()) nombreCategoria else stringResource(R.string.voz_en_categoria, nombreCategoria))
                }
                if (voz.medioPorVoz && medio != null) add(stringResource(medio.frase()))
            }
            val entendido = partes.joinToString(" ").ifEmpty {
                stringResource(if (estado.tipo == TipoRegistro.GASTO) R.string.voz_un_gasto else R.string.voz_un_ingreso)
            }
            val falta = when {
                monto == null -> R.string.voz_cashi_falta_monto
                estado.categoriaId == null -> R.string.voz_cashi_falta_categoria
                else -> R.string.voz_cashi_falta_medio
            }
            stringResource(falta, entendido) to Emocion.NEUTRAL
        }
    }

    AvatarBurbuja(mensaje = mensaje, emocion = emocion, tamanoAvatar = 56.dp)
}

/** 25 → "25", 25.5 → "25,50". */
private fun montoParaFrase(monto: BigDecimal): String {
    val sinCeros = monto.stripTrailingZeros()
    return if (sinCeros.scale() <= 0) {
        sinCeros.toPlainString()
    } else {
        monto.setScale(2, RoundingMode.HALF_UP).toPlainString().replace('.', ',')
    }
}

@StringRes
private fun MedioPago.frase(): Int = when (this) {
    MedioPago.EFECTIVO -> R.string.voz_medio_efectivo
    MedioPago.QR -> R.string.voz_medio_qr
    MedioPago.TARJETA -> R.string.voz_medio_tarjeta
    MedioPago.TRANSFERENCIA -> R.string.voz_medio_transferencia
    MedioPago.OTRO -> R.string.voz_medio_otro
}

// ---------------------------------------------------------------------------------------------
// Vistas previas de Anotar con voz (390 × 844, como el mockup)
// ---------------------------------------------------------------------------------------------

private val categoriasDePrueba = listOf(
    Categoria(id = "1", nombre = "Alimentación", tipo = TipoRegistro.GASTO, icono = "restaurant", color = "#4CAF50"),
    Categoria(id = "2", nombre = "Transporte", tipo = TipoRegistro.GASTO, icono = "bus", color = "#2E7D32"),
    Categoria(id = "3", nombre = "Vivienda", tipo = TipoRegistro.GASTO, icono = "home", color = "#81C784"),
    Categoria(id = "4", nombre = "Salud", tipo = TipoRegistro.GASTO, icono = "health", color = "#FF8C32"),
    Categoria(id = "5", nombre = "Educación", tipo = TipoRegistro.GASTO, icono = "school", color = "#1F6E8C"),
    Categoria(id = "6", nombre = "Entretenimiento", tipo = TipoRegistro.GASTO, icono = "movie", color = "#6A4FB0"),
    Categoria(id = "7", nombre = "Otros gastos", tipo = TipoRegistro.GASTO, icono = "more", color = "#9E9E9E"),
)

/** El formulario tal como queda después de dictar [frase] (sin Supabase: usa el intérprete real). */
private fun estadoDictado(frase: String): AnotarUiState {
    val inicial = AnotarUiState(categorias = categoriasDePrueba, cargandoCategorias = false)
    return inicial.conVoz(interpretarVoz(frase, inicial.tipo, categoriasDePrueba))
}

@Composable
private fun AnotarDePrueba(estado: AnotarUiState) = CashinTheme {
    Surface(color = MaterialTheme.colorScheme.background) {
        AnotarContenido(
            estado = estado,
            onTipoCambio = {}, onMontoCambio = {}, onCategoriaElegida = {}, onMedioPagoCambio = {},
            onNotaCambio = {}, onGuardar = {}, onEliminar = {}, onReintentarCategorias = {},
            onReintentarRegistro = {}, onAtras = null, onDictarVoz = {},
        )
    }
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun AnotarConBotonDeVozPreview() =
    AnotarDePrueba(AnotarUiState(categorias = categoriasDePrueba, cargandoCategorias = false))

@Preview(widthDp = 390, heightDp = 1000)
@Composable
private fun AnotarLlenadoPorVozPreview() = AnotarDePrueba(estadoDictado("gasté 25 bolivianos en almuerzo con QR"))

@Preview(widthDp = 390, heightDp = 1000)
@Composable
private fun AnotarFaltaMontoPreview() = AnotarDePrueba(estadoDictado("pagué el taxi en efectivo"))

@Preview(widthDp = 390, heightDp = 1000)
@Composable
private fun AnotarNoEntendiPreview() = AnotarDePrueba(estadoDictado("hola cashi"))
