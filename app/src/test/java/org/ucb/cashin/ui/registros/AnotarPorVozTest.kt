package org.ucb.cashin.ui.registros

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.ucb.cashin.model.Categoria
import org.ucb.cashin.model.MedioPago
import org.ucb.cashin.model.TipoRegistro
import org.ucb.cashin.prediccion.interpretarVoz
import java.math.BigDecimal

/** La voz solo llena el formulario de Anotar: nunca lo guarda. */
class AnotarPorVozTest {

    private val categorias = listOf(
        Categoria(id = "alim", nombre = "Alimentación", tipo = TipoRegistro.GASTO),
        Categoria(id = "trans", nombre = "Transporte", tipo = TipoRegistro.GASTO),
        Categoria(id = "sueldo", nombre = "Sueldo", tipo = TipoRegistro.INGRESO),
    )

    private val formulario = AnotarUiState(
        categorias = categorias.filter { it.tipo == TipoRegistro.GASTO },
        cargandoCategorias = false,
    )

    private fun dictar(estado: AnotarUiState, frase: String) =
        estado.conVoz(interpretarVoz(frase, estado.tipo, categorias))

    @Test
    fun `llena el formulario pero no lo guarda`() {
        val estado = dictar(formulario, "gasté 25,50 bolivianos en almuerzo con QR")
        assertEquals("25,5", estado.monto)
        assertEquals("alim", estado.categoriaId)
        assertEquals(MedioPago.QR, estado.medioPago)
        assertEquals("almuerzo", estado.nota)
        assertFalse(estado.guardado)
        assertFalse(estado.cargando)
        assertNull(estado.recompensa)

        val voz = estado.voz!!
        assertTrue(voz.montoPorVoz && voz.categoriaPorVoz && voz.medioPorVoz)
        assertEquals(1, voz.vez)
        assertEquals(FaltasVoz(monto = false, categoria = false, medio = false), estado.faltasVoz())
    }

    @Test
    fun `si cambia el tipo empieza de un formulario vacio`() {
        val conAlgo = formulario.copy(monto = "99", nota = "algo", medioPago = MedioPago.TARJETA)
        val estado = dictar(conAlgo, "me pagaron 3000 de sueldo")
        assertEquals(TipoRegistro.INGRESO, estado.tipo)
        assertEquals("3000", estado.monto)
        assertEquals("sueldo", estado.categoriaId)
        assertNull(estado.medioPago)
        assertTrue(estado.categorias.isEmpty())
        assertTrue(estado.faltasVoz().medio)
    }

    @Test
    fun `lo que no se escucho queda como estaba y se marca lo que falta`() {
        val estado = dictar(formulario, "pagué el taxi en efectivo")
        assertEquals("", estado.monto)
        assertEquals("trans", estado.categoriaId)
        assertEquals(MedioPago.EFECTIVO, estado.medioPago)
        assertFalse(estado.voz!!.montoPorVoz)
        assertEquals(FaltasVoz(monto = true, categoria = false, medio = false), estado.faltasVoz())
    }

    @Test
    fun `una frase sin datos no toca nada ni marca errores`() {
        val conMonto = formulario.copy(monto = "10")
        val estado = dictar(conMonto, "hola cashi")
        assertEquals("10", estado.monto)
        assertNull(estado.categoriaId)
        assertEquals("", estado.nota)
        assertEquals(FaltasVoz(monto = false, categoria = false, medio = false), estado.faltasVoz())
    }

    @Test
    fun `repetir vuelve a resaltar`() {
        val primera = dictar(formulario, "gasté 10 en pollo")
        val segunda = dictar(primera, "gasté 12 en pollo con QR")
        assertEquals(2, segunda.voz!!.vez)
        assertEquals("12", segunda.monto)
    }

    @Test
    fun `monto como se escribe en el campo`() {
        assertEquals("25", montoComoTexto(BigDecimal("25.00")))
        assertEquals("25,5", montoComoTexto(BigDecimal("25.50")))
        assertEquals("1500", montoComoTexto(BigDecimal("1500.00")))
    }
}
