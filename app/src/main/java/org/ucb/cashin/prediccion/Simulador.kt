package org.ucb.cashin.prediccion

import org.ucb.cashin.model.AvanceMeta
import org.ucb.cashin.model.EstadoMeta
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate

/** "¿Me lo puedo permitir?": qué tan bien queda el mes si se hace la compra. */
enum class VeredictoCompra {
    /** Después de comprarlo sobra más que el colchón del mes. */
    ALCANZA,

    /** Alcanza, pero queda menos que el colchón: el mes queda justo. */
    AJUSTADO,

    /** Después de comprarlo, lo que sobra queda en negativo. */
    NO_ALCANZA,

    /** Todavía no se conocen sus ingresos: no se puede calcular. */
    SIN_DATOS,
}

/** Cómo afecta la compra a la meta principal. */
data class RetrasoMeta(
    val nombreMeta: String,
    /** Semanas que se atrasa la meta (mínimo 1). */
    val semanas: Int,
    /** Cuándo se llegaría a la meta sin la compra. */
    val fechaSinCompra: LocalDate,
    /** Cuándo se llegaría a la meta con la compra. */
    val fechaConCompra: LocalDate,
)

/** El resultado de simular una compra. No guarda nada: es solo un cálculo. */
data class SimulacionCompra(
    val veredicto: VeredictoCompra,
    val precio: BigDecimal,
    /** Lo que sobraría este mes sin la compra; null si no hay datos. */
    val sobranteAntes: BigDecimal?,
    /** Lo que sobraría este mes con la compra (negativo = faltaría); null si no hay datos. */
    val sobranteDespues: BigDecimal?,
    /** Lo mínimo que conviene que sobre para que el mes quede tranquilo; null si no hay datos. */
    val colchon: BigDecimal?,
    /** null si no tiene meta activa o si todavía no se sabe a qué ritmo ahorra. */
    val retrasoMeta: RetrasoMeta?,
    /** Solo si no alcanza: cuántos meses ahorrando haría falta para comprarlo. */
    val mesesParaAhorrarlo: Int?,
)

/** El colchón es el 10 % de lo que entra en el mes. */
private val PARTE_COLCHON = BigDecimal("0.10")
private val DIAS_POR_MES = BigDecimal("30.44")
private const val DIAS_POR_SEMANA = 7.0

/**
 * Simula una compra de [precio] con el motor de predicción.
 *
 * 1. Ingreso del mes = el mayor entre [ingresoEsperado] y lo que ya entró este mes ([ingresosDelMes]).
 * 2. Sobrante antes = ingreso del mes − [proyeccionDelMes] (cómo terminará el gasto del mes).
 * 3. Sobrante después = sobrante antes − precio.
 * 4. Veredicto: negativo → NO_ALCANZA; menor al colchón (10 % del ingreso) → AJUSTADO; si no, ALCANZA.
 * 5. Retraso de la meta: días = precio ÷ [ahorroMensual] × 30,44, redondeado hacia arriba, en semanas.
 * 6. Si no alcanza: meses para ahorrarlo = precio ÷ ritmo de ahorro (o el sobrante del mes, si no hay ritmo).
 *
 * Sin ingreso esperado el veredicto es SIN_DATOS: no se inventan números.
 */
fun simularCompra(
    precio: BigDecimal,
    ingresoEsperado: BigDecimal?,
    ingresosDelMes: BigDecimal,
    proyeccionDelMes: BigDecimal,
    meta: AvanceMeta?,
    ahorroMensual: BigDecimal?,
    hoy: LocalDate,
): SimulacionCompra {
    val monto = precio.setScale(2, RoundingMode.HALF_UP)
    val ritmo = ahorroMensual?.takeIf { it.signum() > 0 }
    val retraso = retrasoDeLaMeta(monto, meta, ritmo, hoy)

    if (ingresoEsperado == null || ingresoEsperado.signum() <= 0) {
        return SimulacionCompra(
            veredicto = VeredictoCompra.SIN_DATOS,
            precio = monto,
            sobranteAntes = null,
            sobranteDespues = null,
            colchon = null,
            retrasoMeta = retraso,
            mesesParaAhorrarlo = null,
        )
    }

    val ingresoDelMes = ingresoEsperado.max(ingresosDelMes)
    val antes = (ingresoDelMes - proyeccionDelMes).setScale(2, RoundingMode.HALF_UP)
    val despues = (antes - monto).setScale(2, RoundingMode.HALF_UP)
    val colchon = (ingresoDelMes * PARTE_COLCHON).setScale(2, RoundingMode.HALF_UP)

    val veredicto = when {
        despues.signum() < 0 -> VeredictoCompra.NO_ALCANZA
        despues < colchon -> VeredictoCompra.AJUSTADO
        else -> VeredictoCompra.ALCANZA
    }

    val meses = if (veredicto == VeredictoCompra.NO_ALCANZA) {
        val capacidad = ritmo ?: antes.takeIf { it.signum() > 0 }
        capacidad?.let { monto.divide(it, 0, RoundingMode.CEILING).toInt() }
    } else {
        null
    }

    return SimulacionCompra(
        veredicto = veredicto,
        precio = monto,
        sobranteAntes = antes,
        sobranteDespues = despues,
        colchon = colchon,
        retrasoMeta = retraso,
        mesesParaAhorrarlo = meses,
    )
}

/** Solo para una meta activa que todavía no llegó y con un ritmo de ahorro conocido. */
private fun retrasoDeLaMeta(
    precio: BigDecimal,
    meta: AvanceMeta?,
    ritmo: BigDecimal?,
    hoy: LocalDate,
): RetrasoMeta? {
    if (meta == null || ritmo == null) return null
    if (meta.estado != EstadoMeta.ACTIVA) return null
    val faltante = meta.montoObjetivo - meta.totalAhorrado
    if (faltante.signum() <= 0) return null

    val diasSinCompra = diasParaJuntar(faltante, ritmo)
    val diasDeRetraso = diasParaJuntar(precio, ritmo)
    val fechaSinCompra = hoy.plusDays(diasSinCompra)
    return RetrasoMeta(
        nombreMeta = meta.nombre,
        semanas = Math.ceil(diasDeRetraso / DIAS_POR_SEMANA).toInt().coerceAtLeast(1),
        fechaSinCompra = fechaSinCompra,
        fechaConCompra = fechaSinCompra.plusDays(diasDeRetraso),
    )
}

/** Cuántos días se tarda en juntar [monto] ahorrando [ritmoMensual] al mes. */
private fun diasParaJuntar(monto: BigDecimal, ritmoMensual: BigDecimal): Long =
    (monto * DIAS_POR_MES).divide(ritmoMensual, 0, RoundingMode.CEILING).toLong()