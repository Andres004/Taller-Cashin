package org.ucb.cashin.data

import android.content.Context

/**
 * Datos de la cuenta que se guardan solo en el teléfono.
 * Hoy: si ya se mostró la bienvenida de la primera vez con Google (una vez por usuario)
 * y si ya abrió "Tu año con Cashin" (una vez por usuario y por año).
 * También el último tipo de cambio, para no pedirlo más de una vez al día.
 */
class PreferenciasCuenta(private val contexto: Context) {

    private val prefs get() = contexto.getSharedPreferences("cuenta", Context.MODE_PRIVATE)

    fun bienvenidaGoogleVista(usuarioId: String): Boolean = prefs.getBoolean("bienvenida_google_$usuarioId", false)

    fun marcarBienvenidaGoogle(usuarioId: String) {
        prefs.edit().putBoolean("bienvenida_google_$usuarioId", true).apply()
    }

    fun resumenAnualVisto(usuarioId: String, anio: Int): Boolean = prefs.getBoolean("resumen_anual_${anio}_$usuarioId", false)

    fun marcarResumenAnualVisto(usuarioId: String, anio: Int) {
        prefs.edit().putBoolean("resumen_anual_${anio}_$usuarioId", true).apply()
    }

    /** Última respuesta de la API de tipos de cambio y el día en que se pidió (igual para toda cuenta). */
    fun cotizacionGuardada(): Pair<String, String>? {
        val json = prefs.getString("cotizacion_json", null) ?: return null
        val dia = prefs.getString("cotizacion_dia", null) ?: return null
        return json to dia
    }

    fun guardarCotizacion(json: String, dia: String) {
        prefs.edit().putString("cotizacion_json", json).putString("cotizacion_dia", dia).apply()
    }
}
