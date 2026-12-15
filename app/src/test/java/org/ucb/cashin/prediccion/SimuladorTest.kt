package org.ucb.cashin.prediccion

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.ucb.cashin.model.AvanceMeta
import org.ucb.cashin.model.EstadoMeta
import java.math.BigDecimal
import java.time.LocalDate

class SimuladorTest {

    private val hoy = LocalDate.of(2026, 12, 15)

    private fun bd(texto: String) = BigDecimal(texto)

    private fun meta(
        objetivo: String = "2500",
        ahorrado: String = "1100",
        estado: EstadoMeta = EstadoMeta.ACTIVA,
    ) = AvanceMeta(
        metaId = "m",
        usuarioId = "u",
        nombre = "Celular nuevo",
        montoObjetivo = bd(objetivo),
        estado = estado,
        totalAhorrado = bd(ahorrado),
    )

    /** Ingreso esperado 3.000 Bs y gasto proyectado 2.250 Bs: sobran 750 Bs y el colchón es 300 Bs. */
    private fun simular(
        precio: String,
        ingresoEsperado: String? = "3000",
        ingresosDelMes: String = "0",
        proyeccion: String = "2250",
        meta: AvanceMeta? = meta(),
        ahorroMensual: String? = "600",
    ) = simularCompra(
        precio = bd(precio),
        ingresoEsperado = ingresoEsperado?.let(::bd),
        ingresosDelMes = bd(ingresosDelMes),
        proyeccionDelMes = bd(proyeccion),
        meta = meta,
        ahorroMensual = ahorroMensual?.let(::bd),
        hoy = hoy,
    )

    @Test fun `sin ingreso esperado no se puede calcular`() {
        val s = simular("400", ingresoEsperado = null)

        assertEquals(VeredictoCompra.SIN_DATOS, s.veredicto)
        assertNull(s.sobranteAntes)
        assertNull(s.sobranteDespues)
    }

    @Test fun `si despues de comprar sobra mas que el colchon le alcanza`() {
        val s = simular("400")

        assertEquals(VeredictoCompra.ALCANZA, s.veredicto)
        assertEquals(bd("750.00"), s.sobranteAntes)
        assertEquals(bd("350.00"), s.sobranteDespues)
        assertEquals(bd("300.00"), s.colchon)
        assertNull(s.mesesParaAhorrarlo)
    }

    @Test fun `si sobra menos que el colchon queda ajustado`() {
        val s = simular("650")

        assertEquals(VeredictoCompra.AJUSTADO, s.veredicto)
        assertEquals(bd("100.00"), s.sobranteDespues)
    }

    @Test fun `si lo que sobra queda en negativo no le alcanza`() {
        val s = simular("1800")

        assertEquals(VeredictoCompra.NO_ALCANZA, s.veredicto)
        assertEquals(bd("-1050.00"), s.sobranteDespues)
    }

    @Test fun `si no le alcanza dice en cuantos meses lo junta con su ritmo de ahorro`() {
        assertEquals(3, simular("1800").mesesParaAhorrarlo)
    }

    @Test fun `sin ritmo de ahorro usa lo que le sobra en el mes para los meses`() {
        // 1.800 ÷ 750 = 2,4 → 3 meses.
        assertEquals(3, simular("1800", ahorroMensual = null).mesesParaAhorrarlo)
    }

    @Test fun `usa lo que ya entro este mes si es mas que el ingreso esperado`() {
        val s = simular("400", ingresosDelMes = "3500")

        assertEquals(bd("1250.00"), s.sobranteAntes)
        assertEquals(bd("350.00"), s.colchon)
    }

    @Test fun `la compra atrasa la meta en semanas segun el ritmo de ahorro`() {
        // 400 ÷ 600 × 30,44 = 20,3 → 21 días → 3 semanas.
        assertEquals(3, simular("400").retrasoMeta?.semanas)
        // 650 ÷ 600 × 30,44 = 33 días → 5 semanas.
        assertEquals(5, simular("650").retrasoMeta?.semanas)
    }

    @Test fun `el retraso dice cuando llegaria a la meta con y sin la compra`() {
        val retraso = simular("400").retrasoMeta!!

        // Faltan 1.400 Bs: 1.400 ÷ 600 × 30,44 = 71,03 → 72 días desde hoy.
        assertEquals(LocalDate.of(2027, 2, 25), retraso.fechaSinCompra)
        assertEquals(LocalDate.of(2027, 3, 18), retraso.fechaConCompra)
        assertEquals("Celular nuevo", retraso.nombreMeta)
    }

    @Test fun `sin meta no hay retraso`() {
        assertNull(simular("400", meta = null).retrasoMeta)
    }

    @Test fun `una meta que ya llego al objetivo no se atrasa`() {
        assertNull(simular("400", meta = meta(ahorrado = "2500")).retrasoMeta)
    }

    @Test fun `una meta que no esta activa no se atrasa`() {
        assertNull(simular("400", meta = meta(estado = EstadoMeta.COMPLETADA)).retrasoMeta)
    }

    @Test fun `sin ritmo de ahorro no se calcula el retraso`() {
        assertNull(simular("400", ahorroMensual = null).retrasoMeta)
        assertNull(simular("400", ahorroMensual = "0").retrasoMeta)
    }
}