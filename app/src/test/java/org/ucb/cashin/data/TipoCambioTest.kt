package org.ucb.cashin.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate

class TipoCambioTest {

    private val hoy = LocalDate.of(2026, 12, 17)

    private fun respuesta(tasas: String, resultado: String = "success") = """
        {"result":"$resultado","time_last_update_unix":1797465600,"base_code":"BOB","rates":{$tasas}}
    """.trimIndent()

    @Test
    fun `invierte la tasa por boliviano a bolivianos por unidad`() {
        // 1 Bs = 0.08 $us  →  1 $us = 12.5 Bs
        val cotizacion = leerRespuestaTipoCambio(respuesta(""""BOB":1,"USD":0.08,"EUR":0.0625"""), hoy)!!
        assertEquals(0, BigDecimal("12.5").compareTo(cotizacion.bsPorUnidad.getValue("USD")))
        assertEquals(0, BigDecimal("16").compareTo(cotizacion.bsPorUnidad.getValue("EUR")))
        assertEquals(hoy, cotizacion.consultadaEl)
    }

    @Test
    fun `ignora monedas que la app no usa y tasas en cero`() {
        val cotizacion = leerRespuestaTipoCambio(respuesta(""""USD":0.08,"JPY":22.1,"EUR":0"""), hoy)!!
        assertEquals(setOf("USD"), cotizacion.bsPorUnidad.keys)
    }

    @Test
    fun `una respuesta de error o mal formada da null`() {
        assertNull(leerRespuestaTipoCambio(respuesta(""""USD":0.08""", resultado = "error"), hoy))
        assertNull(leerRespuestaTipoCambio("no es json", hoy))
        assertNull(leerRespuestaTipoCambio(respuesta(""""JPY":22.1"""), hoy))
    }
}
