package org.ucb.cashin.burbuja

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.core.content.edit


/**
 * La burbuja de Cashi es opcional (Perfil › Anotar rápido) y es de este teléfono, no de la cuenta.
 * Para flotar sobre otras apps, Android pide el permiso "Mostrar sobre otras apps".
 */
object AjustesBurbuja {
    private const val ARCHIVO = "burbuja_cashin"
    private const val ACTIVA = "activa"

    fun activa(contexto: Context): Boolean =
        contexto.getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE).getBoolean(ACTIVA, false)

    fun guardarActiva(contexto: Context, activa: Boolean) =
        contexto.getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE).edit { putBoolean(ACTIVA, activa) }

    fun tienePermiso(contexto: Context): Boolean = Settings.canDrawOverlays(contexto)

    /** La pantalla de Android donde se activa "Mostrar sobre otras apps" para Cashin. */
    fun intentoPermiso(contexto: Context): Intent =
        Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${contexto.packageName}"))

    /** Enciende la burbuja (solo si hay permiso) y lo recuerda. */
    fun encender(contexto: Context): Boolean {
        if (!tienePermiso(contexto)) return false
        guardarActiva(contexto, true)
        iniciarServicio(contexto)
        return true
    }

    fun apagar(contexto: Context) {
        guardarActiva(contexto, false)
        contexto.stopService(Intent(contexto, ServicioBurbuja::class.java))
    }

    /** Al abrir la app: si estaba encendida, vuelve a aparecer (por ejemplo, después de reiniciar). */
    fun restaurar(contexto: Context) {
        if (activa(contexto) && tienePermiso(contexto) && !ServicioBurbuja.estaActiva) iniciarServicio(contexto)
    }

    private fun iniciarServicio(contexto: Context) {
        runCatching { ContextCompat.startForegroundService(contexto, Intent(contexto, ServicioBurbuja::class.java)) }
    }
}
