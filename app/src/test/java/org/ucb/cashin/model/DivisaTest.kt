package org.ucb.cashin.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate

class DivisaTest {

    private val dia = LocalDate.of(2026, 12, 17)
    private val cotizacion = Cotizacion(
        bsPorUnidad = mapOf("USD" to BigDecimal("12.06"), "CLP" to BigDecimal("0.0125")),
        fecha = dia,
        consultadaEl = dia,
    )

    @Test
    fun `convierte a bolivianos redondeando a centavos`() {
        assertEquals(BigDecimal("241.20"), cotizacion.aBolivianos(BigDecimal("20"), Divisa.USD))
        assertEquals(BigDecimal("12.51"), cotizacion.aBolivianos(BigDecimal("1000.5"), Divisa.CLP))
    }

    @Test
    fun `sin tasa para esa moneda no convierte`() {
        assertNull(cotizacion.aBolivianos(BigDecimal("10"), Divisa.EUR))
    }

    @Test
    fun `las favoritas ignoran códigos desconocidos, repetidos y pasan de 2`() {
        assertEquals(listOf(Divisa.USD, Divisa.EUR), Divisa.favoritasDe(listOf("USD", "XXX", "USD", "EUR", "BRL")))
        assertEquals(emptyList<Divisa>(), Divisa.favoritasDe(emptyList()))
    }
}
