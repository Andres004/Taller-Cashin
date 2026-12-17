package org.ucb.cashin.rapido

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import org.ucb.cashin.CashinApp
import org.ucb.cashin.MainActivity
import org.ucb.cashin.burbuja.ServicioBurbuja
import org.ucb.cashin.model.TipoRegistro
import org.ucb.cashin.ui.theme.CashinTheme

/** Cómo se abre la hoja de anotar rápido desde el widget, la burbuja, los atajos o la notificación. */
object AnotarRapido {
    const val EXTRA_TIPO = "org.ucb.cashin.extra.TIPO"
    const val EXTRA_VOZ = "org.ucb.cashin.extra.VOZ"

    /**
     * Cada combinación lleva su propia acción para que Android no confunda los botones
     * (el de Gasto y el de Ingreso del widget son intentos distintos).
     */
    fun intento(contexto: Context, tipo: TipoRegistro = TipoRegistro.GASTO, voz: Boolean = false): Intent =
        Intent(contexto, AnotarRapidoActivity::class.java)
            .setAction("org.ucb.cashin.ANOTAR_${tipo.name}" + if (voz) "_VOZ" else "")
            .putExtra(EXTRA_TIPO, tipo.name)
            .putExtra(EXTRA_VOZ, voz)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
}

/**
 * Pantalla transparente que solo muestra la hoja "Anotar" encima de lo que la persona
 * estaba usando. Al guardar o cerrar, desaparece y se vuelve a donde estaba.
 */
class AnotarRapidoActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val container = (application as CashinApp).container
        if (container == null) {
            // Sin local.properties la app explica qué falta: se abre ella.
            abrirApp()
            return
        }

        val tipo = intent.getStringExtra(AnotarRapido.EXTRA_TIPO)
            ?.let { nombre -> TipoRegistro.entries.firstOrNull { it.name == nombre } }
            ?: TipoRegistro.GASTO
        // Los atajos (res/xml/atajos.xml) solo pueden mandar texto: "true" o "false".
        val voz = intent.getStringExtra(AnotarRapido.EXTRA_VOZ)?.toBooleanStrictOrNull()
            ?: intent.getBooleanExtra(AnotarRapido.EXTRA_VOZ, false)

        // La burbuja se esconde mientras se anota y vuelve al cerrar.
        ServicioBurbuja.esconder()

        setContent {
            CashinTheme {
                HojaAnotarRapido(
                    estadoSesion = container.authRepository.estadoSesion,
                    tipoInicial = tipo,
                    dictarAlAbrir = voz,
                    onGuardado = { container.almacenWidget.refrescarEnSegundoPlano(container.perfilRepository, container.resumenRepository) },
                    onCerrar = ::finish,
                    onAbrirApp = ::abrirApp,
                )
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isFinishing) ServicioBurbuja.mostrar()
    }

    /** Sin sesión (o para ver la racha) se abre la app completa. */
    private fun abrirApp() {
        startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        finish()
    }
}
