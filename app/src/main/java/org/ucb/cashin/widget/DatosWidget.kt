package org.ucb.cashin.widget

import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth

/**
 * Lo que el widget muestra, guardado en el teléfono. El widget no se conecta a Supabase:
 * lo llenan Inicio (al abrirse) y la hoja de anotar rápido (al guardar).
 */
data class DatosWidget(
    val conSesion: Boolean = false,
    /** Racha guardada en la base de datos al momento de leerla (racha_actual). */
    val racha: Int = 0,
    val ultimoRegistro: LocalDate? = null,
    val nivel: Int = 1,
    /** Mes al que corresponden [gastoMes], [referenciaMes] y [gastaMasRapido]. */
    val mes: YearMonth? = null,
    val gastoMes: BigDecimal? = null,
    /** Lo que suele gastar en un mes (el pronóstico de Inicio); null si aún no se sabe. */
    val referenciaMes: BigDecimal? = null,
    /** Inicio vio que este mes va más rápido que de costumbre. */
    val gastaMasRapido: Boolean = false,
    val moneda: String = "BOB",
)

/** Qué cara pone Cashi en el widget. */
enum class EstadoWidget { SIN_SESION, SALVA_RACHA, OJO_GASTO, VA_BIEN, PRIMER_GASTO }

/** La racha sigue viva si anotó hoy o ayer (igual que Perfil.rachaVigente). */
fun DatosWidget.rachaVigente(hoy: LocalDate): Int {
    val ultimo = ultimoRegistro ?: return 0
    return if (ultimo.isBefore(hoy.minusDays(1))) 0 else racha
}

fun DatosWidget.anotoHoy(hoy: LocalDate): Boolean = ultimoRegistro == hoy

/** Lo gastado en el mes de [hoy]. Si lo guardado es de otro mes, el mes nuevo empieza en cero. */
fun DatosWidget.gastoDelMes(hoy: LocalDate): BigDecimal? = when {
    mes == null -> null
    mes == YearMonth.from(hoy) -> gastoMes
    else -> BigDecimal.ZERO
}

/** La referencia del mes solo vale para el mes en que se calculó. */
fun DatosWidget.referenciaDelMes(hoy: LocalDate): BigDecimal? =
    referenciaMes?.takeIf { mes == YearMonth.from(hoy) && it.signum() > 0 }

fun estadoWidget(datos: DatosWidget, hoy: LocalDate): EstadoWidget {
    if (!datos.conSesion) return EstadoWidget.SIN_SESION
    if (!datos.anotoHoy(hoy) && datos.rachaVigente(hoy) > 0) return EstadoWidget.SALVA_RACHA
    val gasto = datos.gastoDelMes(hoy)
    if (gasto == null || gasto.signum() == 0) return EstadoWidget.PRIMER_GASTO
    if (datos.gastaMasRapido && datos.mes == YearMonth.from(hoy)) return EstadoWidget.OJO_GASTO
    return EstadoWidget.VA_BIEN
}
