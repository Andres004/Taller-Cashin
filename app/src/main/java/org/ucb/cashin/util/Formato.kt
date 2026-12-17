package org.ucb.cashin.util

import org.ucb.cashin.model.Divisa
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Zona horaria oficial del proyecto: todo cálculo por día o por mes usa la hora de Bolivia. */
val ZONA_BOLIVIA: ZoneId = ZoneId.of("America/La_Paz")

private val LOCALE_BO: Locale = Locale.forLanguageTag("es-BO")

/** Formatos de montos y fechas. Usar SIEMPRE estas funciones en la UI. */
object Formato {

    private val simbolos = DecimalFormatSymbols(LOCALE_BO).apply {
        groupingSeparator = '.'
        decimalSeparator = ','
    }

    /** 1250.5 → "Bs 1.250,50" ; moneda "USD" → "$us 1.250,50". */
    fun monto(valor: BigDecimal, moneda: String = "BOB"): String {
        val patron = DecimalFormat("#,##0.00", simbolos)
        val texto = patron.format(valor.setScale(2, RoundingMode.HALF_UP))
        return "${simboloMoneda(moneda)} $texto"
    }

    /** Lleva una estimación a múltiplos de 10: 3465,48 → 3470. Un monto futuro no tiene centavos. */
    fun aproximado(valor: BigDecimal): BigDecimal =
        valor.divide(BigDecimal.TEN, 0, RoundingMode.HALF_UP).multiply(BigDecimal.TEN)

    /** Para estimaciones: 3465.48 → "Bs 3.470". */
    fun montoAproximado(valor: BigDecimal, moneda: String = "BOB"): String =
        "${simboloMoneda(moneda)} ${DecimalFormat("#,##0", simbolos).format(aproximado(valor))}"

    /** Sin centavos y hacia abajo, para no prometer de más: 18.33 → "Bs 18". */
    fun montoEntero(valor: BigDecimal, moneda: String = "BOB"): String =
        "${simboloMoneda(moneda)} ${DecimalFormat("#,##0", simbolos).format(valor.setScale(0, RoundingMode.DOWN))}"

    /** Redondeado y sin centavos, para reportes y frases: 639.6 → "Bs 640". */
    fun montoRedondo(valor: BigDecimal, moneda: String = "BOB"): String =
        "${simboloMoneda(moneda)} ${DecimalFormat("#,##0", simbolos).format(valor.setScale(0, RoundingMode.HALF_UP))}"

    /** Monto con signo para el historial: gasto "- Bs 20,00", ingreso "+ Bs 20,00". */
    fun montoConSigno(valor: BigDecimal, esGasto: Boolean, moneda: String = "BOB"): String =
        (if (esGasto) "- " else "+ ") + monto(valor, moneda)

    /** "BOB" → "Bs", "USD" → "$us", "EUR" → "€"… (ver [Divisa]). */
    fun simboloMoneda(moneda: String): String = Divisa.desdeCodigo(moneda)?.simbolo ?: "Bs"

    /** Tipo de cambio en Bs: "12,06"; si vale menos de 1 Bs, con 4 decimales ("0,0075"). */
    fun tasa(valor: BigDecimal): String {
        val patron = if (valor < BigDecimal.ONE) "#,##0.0000" else "#,##0.00"
        return "Bs " + DecimalFormat(patron, simbolos).format(valor)
    }

    /** "16/12" para decir de qué día es un tipo de cambio. */
    fun diaMes(fecha: LocalDate): String = fecha.format(formatoDiaMes)

    /**
     * Convierte lo que el usuario escribe ("20", "20,5", "1.250,50", "20.5") a BigDecimal.
     * Devuelve null si no es un número válido. Nunca usa Double.
     */
    fun parsearMonto(texto: String): BigDecimal? {
        val limpio = texto.trim().replace(" ", "")
        if (limpio.isEmpty()) return null
        val normalizado = when {
            // "1.250,50" → "1250.50"
            limpio.contains(',') -> limpio.replace(".", "").replace(',', '.')
            // "1.250.000" (solo separadores de miles) → "1250000"
            limpio.count { it == '.' } > 1 -> limpio.replace(".", "")
            else -> limpio
        }
        // Máximo 2 decimales, como NUMERIC(14,2) en la base de datos.
        return normalizado.toBigDecimalOrNull()?.takeIf { it.stripTrailingZeros().scale() <= 2 }
    }

    // ---------------------------------------------------------------- Fechas

    private val fechaCorta = DateTimeFormatter.ofPattern("d MMM", LOCALE_BO)
    private val fechaLarga = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", LOCALE_BO)
    private val fechaEnFrase = DateTimeFormatter.ofPattern("d 'de' MMMM", LOCALE_BO)
    private val mesAnio = DateTimeFormatter.ofPattern("MMMM yyyy", LOCALE_BO)
    private val soloMes = DateTimeFormatter.ofPattern("MMMM", LOCALE_BO)
    private val hora = DateTimeFormatter.ofPattern("HH:mm", LOCALE_BO)
    private val formatoDiaMes = DateTimeFormatter.ofPattern("dd/MM", LOCALE_BO)

    fun hoy(): LocalDate = LocalDate.now(ZONA_BOLIVIA)

    fun fechaDe(instante: Instant): LocalDate = instante.atZone(ZONA_BOLIVIA).toLocalDate()

    /** "24 oct." */
    fun fechaCorta(fecha: LocalDate): String = fecha.format(fechaCorta)

    /** Para usar dentro de una frase: "31 de diciembre". */
    fun fechaEnFrase(fecha: LocalDate): String = fecha.format(fechaEnFrase)

    /** "Hoy", "Ayer" o "sábado 24 de octubre" (para agrupar el historial por día). */
    fun encabezadoDia(fecha: LocalDate): String = when (fecha) {
        hoy() -> "Hoy"
        hoy().minusDays(1) -> "Ayer"
        else -> fecha.format(fechaLarga).replaceFirstChar { it.uppercase() }
    }

    /** "Octubre 2026" */
    fun mes(fecha: LocalDate): String = fecha.format(mesAnio).replaceFirstChar { it.uppercase() }

    /** "Noviembre" */
    fun nombreMes(fecha: LocalDate): String = fecha.format(soloMes).replaceFirstChar { it.uppercase() }

    /** Para usar dentro de una frase: "marzo de 2027". */
    fun mesEnFrase(fecha: LocalDate): String = fecha.format(mesAnio).lowercase().replace(" ", " de ")

    /** "14:35" en hora de Bolivia. */
    fun hora(instante: Instant): String = instante.atZone(ZONA_BOLIVIA).format(hora)
}
