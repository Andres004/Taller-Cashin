package org.ucb.cashin.widget

import android.content.Context
import android.content.Intent
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import org.ucb.cashin.MainActivity
import org.ucb.cashin.R
import org.ucb.cashin.model.TipoRegistro
import org.ucb.cashin.rapido.AnotarRapido
import org.ucb.cashin.ui.theme.Blanco
import org.ucb.cashin.ui.theme.GrisTexto
import org.ucb.cashin.ui.theme.NaranjaTexto
import org.ucb.cashin.ui.theme.VerdeOscuro
import org.ucb.cashin.util.Formato

/**
 * Widget de la pantalla de inicio: Cashi, cómo va el mes y los botones para anotar
 * un gasto o un ingreso sin abrir la app (abren la hoja de anotar rápido).
 * Los widgets no permiten Poppins ni animaciones: usan la letra del sistema y a Cashi en una pose fija.
 */
class CashinWidget : GlanceAppWidget() {

    override val sizeMode = SizeMode.Responsive(setOf(CHICO, MEDIANO))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val datos = AlmacenWidget(context).leer()
        provideContent { ContenidoWidget(datos) }
    }

    companion object {
        /** 2×1: Cashi y los dos botones. */
        val CHICO = DpSize(110.dp, 40.dp)

        /** 4×2: además, el mensaje de Cashi, cómo va el mes, la racha y el nivel. */
        val MEDIANO = DpSize(250.dp, 110.dp)
    }
}

/** Lo que Android llama al poner, actualizar o quitar el widget. */
class CashinWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CashinWidget()
}

private val textoPrincipal = ColorProvider(VerdeOscuro)
private val textoSecundario = ColorProvider(GrisTexto)
private val textoAcento = ColorProvider(NaranjaTexto)
private val textoBlanco = ColorProvider(Blanco)

@Composable
private fun ContenidoWidget(datos: DatosWidget) {
    val hoy = Formato.hoy()
    val estado = estadoWidget(datos, hoy)
    val chico = LocalSize.current.width < CashinWidget.MEDIANO.width || LocalSize.current.height < CashinWidget.MEDIANO.height
    val fondo = if (estado == EstadoWidget.SALVA_RACHA) R.drawable.widget_fondo_alerta else R.drawable.widget_fondo

    Box(
        modifier = GlanceModifier.fillMaxSize().background(ImageProvider(fondo)),
        contentAlignment = Alignment.Center,
    ) {
        if (chico) WidgetChico(datos, estado) else WidgetMediano(datos, estado, hoy)
    }
}

@Composable
private fun WidgetChico(datos: DatosWidget, estado: EstadoWidget) {
    val contexto = LocalContext.current
    Column(
        modifier = GlanceModifier.fillMaxSize().padding(start = 10.dp, top = 6.dp, end = 10.dp, bottom = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = GlanceModifier.fillMaxWidth()) {
            Image(ImageProvider(poseDe(estado)), contentDescription = null, modifier = GlanceModifier.size(32.dp))
            Spacer(GlanceModifier.width(6.dp))
            Text(
                text = contexto.getString(if (estado == EstadoWidget.SIN_SESION) R.string.widget_sin_sesion_titulo else R.string.widget_chico_titulo),
                style = TextStyle(color = textoPrincipal, fontSize = 13.sp, fontWeight = FontWeight.Bold),
                maxLines = 2,
            )
        }
        Spacer(GlanceModifier.height(6.dp))
        if (estado == EstadoWidget.SIN_SESION) {
            BotonAbrirApp()
        } else {
            Row(modifier = GlanceModifier.fillMaxWidth()) {
                BotonTipo(TipoRegistro.GASTO, alto = 34, modifier = GlanceModifier.defaultWeight())
                Spacer(GlanceModifier.width(6.dp))
                BotonTipo(TipoRegistro.INGRESO, alto = 34, modifier = GlanceModifier.defaultWeight())
            }
        }
    }
}

@Composable
private fun WidgetMediano(datos: DatosWidget, estado: EstadoWidget, hoy: java.time.LocalDate) {
    val contexto = LocalContext.current
    val racha = datos.rachaVigente(hoy)
    val gasto = datos.gastoDelMes(hoy)
    val referencia = datos.referenciaDelMes(hoy)
    val titulo = contexto.getString(
        when (estado) {
            EstadoWidget.SIN_SESION -> R.string.widget_sin_sesion_titulo
            EstadoWidget.SALVA_RACHA -> R.string.widget_salva_racha_titulo
            EstadoWidget.OJO_GASTO -> R.string.widget_ojo_titulo
            EstadoWidget.PRIMER_GASTO -> R.string.widget_primer_gasto_titulo
            EstadoWidget.VA_BIEN -> R.string.widget_va_bien_titulo
        },
    )
    val detalle = when (estado) {
        EstadoWidget.SIN_SESION -> contexto.getString(R.string.widget_sin_sesion_texto)
        EstadoWidget.SALVA_RACHA -> contexto.resources.getQuantityString(R.plurals.widget_salva_racha_texto, racha, racha)
        EstadoWidget.PRIMER_GASTO -> contexto.getString(R.string.widget_primer_gasto_texto)
        else -> {
            val llevas = Formato.montoEntero(gasto ?: java.math.BigDecimal.ZERO, datos.moneda)
            if (referencia != null) {
                contexto.getString(R.string.widget_gastaste_de, llevas, Formato.montoEntero(referencia, datos.moneda))
            } else {
                contexto.getString(R.string.widget_gastaste, llevas)
            }
        }
    }

    Column(
        modifier = GlanceModifier.fillMaxSize().padding(start = 14.dp, top = 10.dp, end = 14.dp, bottom = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = GlanceModifier.fillMaxWidth().defaultWeight()) {
            Image(ImageProvider(poseDe(estado)), contentDescription = null, modifier = GlanceModifier.size(60.dp))
            Spacer(GlanceModifier.width(10.dp))
            Column {
                Text(titulo, style = TextStyle(color = textoPrincipal, fontSize = 16.sp, fontWeight = FontWeight.Bold), maxLines = 1)
                Text(detalle, style = TextStyle(color = textoSecundario, fontSize = 12.sp), maxLines = 2)
                if (estado != EstadoWidget.SIN_SESION) {
                    Spacer(GlanceModifier.height(4.dp))
                    Row {
                        if (racha > 0) {
                            Chip(R.drawable.ic_widget_fuego, contexto.resources.getQuantityString(R.plurals.widget_dias, racha, racha))
                            Spacer(GlanceModifier.width(4.dp))
                        }
                        if (estado != EstadoWidget.SALVA_RACHA) {
                            Chip(R.drawable.ic_widget_estrella, contexto.getString(R.string.widget_nivel, datos.nivel))
                        }
                    }
                }
            }
        }
        Spacer(GlanceModifier.height(8.dp))
        if (estado == EstadoWidget.SIN_SESION) {
            BotonAbrirApp()
        } else {
            Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                BotonTipo(TipoRegistro.GASTO, alto = 44, modifier = GlanceModifier.defaultWeight())
                Spacer(GlanceModifier.width(8.dp))
                BotonTipo(TipoRegistro.INGRESO, alto = 44, modifier = GlanceModifier.defaultWeight())
                Spacer(GlanceModifier.width(8.dp))
                BotonVoz()
            }
        }
    }
}

/** "− Gasto" en rojo o "+ Ingreso" en verde, como la píldora Gasto | Ingreso de Anotar. */
@Composable
private fun BotonTipo(tipo: TipoRegistro, alto: Int, modifier: GlanceModifier) {
    val contexto = LocalContext.current
    val esGasto = tipo == TipoRegistro.GASTO
    Box(
        modifier = modifier
            .height(alto.dp)
            .background(ImageProvider(if (esGasto) R.drawable.widget_boton_gasto else R.drawable.widget_boton_ingreso))
            .clickable(abrirAnotar(contexto, tipo)),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                ImageProvider(if (esGasto) R.drawable.ic_widget_menos else R.drawable.ic_widget_mas),
                contentDescription = null,
                modifier = GlanceModifier.size(if (alto > 40) 20.dp else 16.dp),
            )
            Spacer(GlanceModifier.width(4.dp))
            Text(
                text = contexto.getString(if (esGasto) R.string.anotar_tipo_gasto else R.string.anotar_tipo_ingreso),
                style = TextStyle(color = textoBlanco, fontSize = if (alto > 40) 15.sp else 12.sp, fontWeight = FontWeight.Medium),
                maxLines = 1,
            )
        }
    }
}

/** El micrófono naranja: abre la hoja directo en "Te escucho…". */
@Composable
private fun BotonVoz() {
    val contexto = LocalContext.current
    Box(
        modifier = GlanceModifier
            .size(44.dp)
            .background(ImageProvider(R.drawable.widget_boton_voz))
            .clickable(abrirAnotar(contexto, TipoRegistro.GASTO, voz = true)),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            ImageProvider(R.drawable.ic_widget_mic),
            contentDescription = contexto.getString(R.string.voz_boton_titulo),
            modifier = GlanceModifier.size(22.dp),
        )
    }
}

@Composable
private fun BotonAbrirApp() {
    val contexto = LocalContext.current
    Box(
        modifier = GlanceModifier
            .fillMaxWidth()
            .height(40.dp)
            .background(ImageProvider(R.drawable.widget_boton_abrir))
            .clickable(actionStartActivity(Intent(contexto, MainActivity::class.java))),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = contexto.getString(R.string.widget_abrir_cashin),
            style = TextStyle(color = textoBlanco, fontSize = 14.sp, fontWeight = FontWeight.Medium),
        )
    }
}

@Composable
private fun Chip(@DrawableRes icono: Int, texto: String) {
    Row(
        modifier = GlanceModifier.background(ImageProvider(R.drawable.widget_chip)).padding(start = 5.dp, top = 1.dp, end = 8.dp, bottom = 1.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(ImageProvider(icono), contentDescription = null, modifier = GlanceModifier.size(13.dp))
        Spacer(GlanceModifier.width(3.dp))
        Text(texto, style = TextStyle(color = textoAcento, fontSize = 11.sp, fontWeight = FontWeight.Bold))
    }
}

@DrawableRes
private fun poseDe(estado: EstadoWidget): Int = when (estado) {
    EstadoWidget.SALVA_RACHA -> R.drawable.avatar_preocupado
    EstadoWidget.OJO_GASTO, EstadoWidget.SIN_SESION -> R.drawable.avatar_pensando
    EstadoWidget.VA_BIEN, EstadoWidget.PRIMER_GASTO -> R.drawable.avatar_feliz
}

private fun abrirAnotar(contexto: Context, tipo: TipoRegistro, voz: Boolean = false): Action =
    actionStartActivity(AnotarRapido.intento(contexto, tipo, voz))
