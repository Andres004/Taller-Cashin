package org.ucb.cashin.ui.resumen

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.ucb.cashin.R
import org.ucb.cashin.ui.components.ImagenCashi
import org.ucb.cashin.ui.components.RecursoCashi
import org.ucb.cashin.ui.theme.Blanco
import org.ucb.cashin.ui.theme.CashinTheme
import org.ucb.cashin.ui.theme.Espacio
import org.ucb.cashin.ui.theme.Naranja
import org.ucb.cashin.ui.theme.Verde
import org.ucb.cashin.ui.theme.VerdeOscuro

private val FORMA = RoundedCornerShape(22.dp)

/**
 * Tarjeta de Inicio en diciembre (y hasta el 15 de enero): "Tu 2026 con Cashin ya está listo".
 * [enEnero] cambia la píldora, porque en enero ya no es "solo en diciembre".
 */
@Composable
fun TarjetaResumenAnual(anio: Int, enEnero: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(onClick = onClick, shape = FORMA, color = RelieveOscuro, modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .padding(bottom = 5.dp)
                .clip(FORMA),
        ) {
            Surface(color = VerdeOscuro, modifier = Modifier.matchParentSize()) {}
            // Círculo decorativo más claro y confeti chico.
            Canvas(modifier = Modifier.matchParentSize()) {
                val u = 1.dp.toPx()
                drawCircle(Verde.copy(alpha = 0.35f), radius = 110 * u, center = Offset(size.width - 50 * u, size.height * 0.55f))
            }
            ConfetiSuave(modifier = Modifier.matchParentSize(), cantidad = 12, escala = 0.7f)
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = Espacio.m, top = Espacio.m, bottom = Espacio.m)) {
                Column(modifier = Modifier.weight(1f)) {
                    Surface(shape = RoundedCornerShape(50), color = Naranja) {
                        Text(
                            text = stringResource(if (enEnero) R.string.resumen_entrada_hasta_enero else R.string.resumen_entrada_solo_diciembre),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Blanco,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                        )
                    }
                    Text(
                        text = stringResource(R.string.resumen_entrada_titulo, anio),
                        style = estiloGigante(22.sp),
                        color = Blanco,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                    Text(
                        text = stringResource(R.string.resumen_entrada_texto),
                        style = MaterialTheme.typography.bodySmall,
                        color = Blanco.copy(alpha = 0.85f),
                        modifier = Modifier.padding(top = 4.dp),
                    )
                    Surface(
                        onClick = onClick,
                        shape = RoundedCornerShape(50),
                        color = Blanco,
                        modifier = Modifier
                            .padding(top = 12.dp)
                            .height(40.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 18.dp)) {
                            Text(
                                text = stringResource(R.string.resumen_entrada_boton),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = VerdeOscuro,
                            )
                        }
                    }
                }
                ImagenCashi(RecursoCashi.CELEBRANDO, contentDescription = null, modifier = Modifier.size(128.dp))
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFCF7EA, widthDp = 390)
@Composable
private fun TarjetaResumenAnualPreview() = CashinTheme {
    TarjetaResumenAnual(anio = 2026, enEnero = false, onClick = {}, modifier = Modifier.padding(Espacio.pantalla))
}

@Preview(showBackground = true, backgroundColor = 0xFFFCF7EA, widthDp = 390)
@Composable
private fun TarjetaResumenAnualEneroPreview() = CashinTheme {
    TarjetaResumenAnual(anio = 2026, enEnero = true, onClick = {}, modifier = Modifier.padding(Espacio.pantalla))
}
