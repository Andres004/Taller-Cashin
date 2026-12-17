package org.ucb.cashin.model

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate

/**
 * Monedas extranjeras en las que se puede anotar. El boliviano no está: siempre se puede usar
 * y es la moneda en la que se guarda todo (registro.monto). El usuario elige hasta
 * [MAX_FAVORITAS] para tenerlas en el selector de Anotar (perfil.monedas_favoritas).
 */
enum class Divisa(val codigo: String, val simbolo: String, val bandera: String) {
    USD("USD", "\$us", "🇺🇸"),
    EUR("EUR", "€", "🇪🇺"),
    BRL("BRL", "R$", "🇧🇷"),
    ARS("ARS", "AR$", "🇦🇷"),
    CLP("CLP", "CL$", "🇨🇱"),
    PEN("PEN", "S/", "🇵🇪"),
    CNY("CNY", "¥", "🇨🇳"),
    ;

    companion object {
        const val MAX_FAVORITAS = 2

        /** Las favoritas de quien todavía no eligió (igual que el DEFAULT de la migración 011). */
        val POR_DEFECTO: List<Divisa> = listOf(USD)

        fun desdeCodigo(codigo: String?): Divisa? = entries.firstOrNull { it.codigo == codigo }

        /** Lo que viene de perfil.monedas_favoritas, sin códigos desconocidos ni repetidos. */
        fun favoritasDe(codigos: List<String>): List<Divisa> =
            codigos.mapNotNull(::desdeCodigo).distinct().take(MAX_FAVORITAS)
    }
}

/**
 * Tipos de cambio del día: cuántos bolivianos vale 1 unidad de cada moneda.
 * [fecha]: el día al que corresponden los valores (según la API).
 * [consultadaEl]: el día en que la app los pidió (se piden una vez al día).
 * [sinConexion]: true si hoy no se pudo actualizar y se usa el último valor guardado.
 */
data class Cotizacion(
    val bsPorUnidad: Map<String, BigDecimal>,
    val fecha: LocalDate,
    val consultadaEl: LocalDate,
    val sinConexion: Boolean = false,
) {
    fun tasa(divisa: Divisa): BigDecimal? = bsPorUnidad[divisa.codigo]

    /** 20 $us → Bs 241,20 (redondeado a centavos, como NUMERIC(14,2)). Null si no hay tasa. */
    fun aBolivianos(monto: BigDecimal, divisa: Divisa): BigDecimal? =
        tasa(divisa)?.let { monto.multiply(it).setScale(2, RoundingMode.HALF_UP) }
}
