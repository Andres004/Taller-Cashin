package org.ucb.cashin.prediccion

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.ucb.cashin.model.Categoria
import org.ucb.cashin.model.MedioPago
import org.ucb.cashin.model.TipoRegistro
import java.math.BigDecimal

class InterpreteVozTest {

    /** Las categorías del sistema, tal como vienen del seed de Supabase. */
    private val delSistema = listOf(
        cat("alim", "Alimentación", TipoRegistro.GASTO),
        cat("trans", "Transporte", TipoRegistro.GASTO),
        cat("viv", "Vivienda", TipoRegistro.GASTO),
        cat("salud", "Salud", TipoRegistro.GASTO),
        cat("edu", "Educación", TipoRegistro.GASTO),
        cat("entre", "Entretenimiento", TipoRegistro.GASTO),
        cat("otrosG", "Otros gastos", TipoRegistro.GASTO),
        cat("sueldo", "Sueldo", TipoRegistro.INGRESO),
        cat("venta", "Venta", TipoRegistro.INGRESO),
        cat("regalo", "Regalo", TipoRegistro.INGRESO),
        cat("otrosI", "Otros ingresos", TipoRegistro.INGRESO),
    )

    private fun cat(id: String, nombre: String, tipo: TipoRegistro, usuario: String? = null, archivada: Boolean = false) =
        Categoria(id = id, usuarioId = usuario, nombre = nombre, tipo = tipo, archivada = archivada)

    private fun interpretar(
        frase: String,
        tipoActual: TipoRegistro = TipoRegistro.GASTO,
        categorias: List<Categoria> = delSistema,
    ) = interpretarVoz(frase, tipoActual, categorias)

    private fun assertMonto(esperado: String, real: BigDecimal?) {
        assertEquals(BigDecimal(esperado).setScale(2), real)
    }

    @Test
    fun `gasto con moneda categoria y QR`() {
        val r = interpretar("gasté 25 bolivianos en almuerzo con QR")
        assertEquals(TipoRegistro.GASTO, r.tipo)
        assertTrue(r.tipoReconocido)
        assertMonto("25", r.monto)
        assertEquals("alim", r.categoriaId)
        assertEquals("Alimentación", r.categoriaNombre)
        assertEquals(MedioPago.QR, r.medioPago)
        assertEquals("almuerzo", r.nota)
    }

    @Test
    fun `taxi pagado en efectivo`() {
        val r = interpretar("pagué el taxi 15 en efectivo", tipoActual = TipoRegistro.INGRESO)
        assertEquals(TipoRegistro.GASTO, r.tipo)
        assertMonto("15", r.monto)
        assertEquals("trans", r.categoriaId)
        assertEquals(MedioPago.EFECTIVO, r.medioPago)
        assertEquals("taxi", r.nota)
    }

    @Test
    fun `un libro no es un boliviano`() {
        val r = interpretar("compré un libro de 120 con tarjeta")
        assertEquals(TipoRegistro.GASTO, r.tipo)
        assertMonto("120", r.monto)
        assertEquals("edu", r.categoriaId)
        assertEquals(MedioPago.TARJETA, r.medioPago)
        assertEquals("libro", r.nota)
    }

    @Test
    fun `me pagaron es ingreso aunque contenga pagar`() {
        val r = interpretar("me pagaron 3000 de sueldo")
        assertEquals(TipoRegistro.INGRESO, r.tipo)
        assertMonto("3000", r.monto)
        assertEquals("sueldo", r.categoriaId)
        assertNull(r.medioPago)
        assertEquals("sueldo", r.nota)
    }

    @Test
    fun `ingreso con monto en palabras`() {
        val r = interpretar("recibí doscientos de regalo")
        assertEquals(TipoRegistro.INGRESO, r.tipo)
        assertMonto("200", r.monto)
        assertEquals("regalo", r.categoriaId)
        assertEquals("regalo", r.nota)
    }

    @Test
    fun `centavos dichos con con`() {
        val r = interpretar("gasté veinticinco con cincuenta en salteñas")
        assertMonto("25.50", r.monto)
        assertEquals("alim", r.categoriaId)
        assertEquals("salteñas", r.nota)
    }

    @Test
    fun `sin verbo el tipo sale de la categoria`() {
        val r = interpretar("mil quinientos de alquiler por transferencia", tipoActual = TipoRegistro.INGRESO)
        assertEquals(TipoRegistro.GASTO, r.tipo)
        assertTrue(r.tipoReconocido)
        assertMonto("1500", r.monto)
        assertEquals("viv", r.categoriaId)
        assertEquals(MedioPago.TRANSFERENCIA, r.medioPago)
        assertEquals("alquiler", r.nota)
    }

    @Test
    fun `sin monto llena lo demas`() {
        val r = interpretar("pagué el taxi en efectivo")
        assertNull(r.monto)
        assertEquals("trans", r.categoriaId)
        assertEquals("Transporte", r.categoriaNombre)
        assertEquals(MedioPago.EFECTIVO, r.medioPago)
        assertEquals("taxi", r.nota)
        assertTrue(r.entendioAlgo)
    }

    @Test
    fun `frase sin datos no llena nada`() {
        val r = interpretar("hola cashi", tipoActual = TipoRegistro.INGRESO)
        assertEquals(TipoRegistro.INGRESO, r.tipo)
        assertFalse(r.tipoReconocido)
        assertNull(r.monto)
        assertNull(r.categoriaId)
        assertNull(r.medioPago)
        assertEquals("", r.nota)
        assertFalse(r.entendioAlgo)
    }

    @Test
    fun `mayusculas y tildes distintas`() {
        val r = interpretar("GASTE 40 BS EN ALMUERZO CON qr")
        assertEquals(TipoRegistro.GASTO, r.tipo)
        assertMonto("40", r.monto)
        assertEquals("alim", r.categoriaId)
        assertEquals(MedioPago.QR, r.medioPago)

        val conTildes = interpretar("Pagué 12 en el TRUFI en Efectivo")
        assertMonto("12", conTildes.monto)
        assertEquals("trans", conTildes.categoriaId)
        assertEquals(MedioPago.EFECTIVO, conTildes.medioPago)
    }

    @Test
    fun `categoria propia nombrada gana a la palabra clave`() {
        val propias = delSistema + cat("mias", "Salteñas", TipoRegistro.GASTO, usuario = "u1")
        val r = interpretar("gasté 30 en saltenas", categorias = propias)
        assertEquals("mias", r.categoriaId)
    }

    @Test
    fun `categoria propia sin palabra clave`() {
        val propias = delSistema + cat("pet", "Mascota", TipoRegistro.GASTO, usuario = "u1")
        val r = interpretar("compré comida para la mascota 60 bs", categorias = propias)
        assertEquals("pet", r.categoriaId)
        assertMonto("60", r.monto)
    }

    @Test
    fun `categoria archivada no se elige`() {
        val sinAlimentacion = delSistema.map { if (it.id == "alim") it.copy(archivada = true) else it }
        val r = interpretar("gasté 25 en almuerzo", categorias = sinAlimentacion)
        assertNull(r.categoriaId)
    }

    @Test
    fun `sin coincidencia no elige categoria`() {
        val r = interpretar("gasté 18 en cosas varias")
        assertNull(r.categoriaId)
        assertMonto("18", r.monto)
        assertEquals("cosas varias", r.nota)
    }

    @Test
    fun `formatos de cifras`() {
        assertMonto("25.50", interpretar("gasté 25,50 en pollo").monto)
        assertMonto("25.50", interpretar("gasté 25.50 en pollo").monto)
        assertMonto("25.50", interpretar("gasté 25 con 50 en pollo").monto)
        assertMonto("3000", interpretar("me depositaron 3.000 de sueldo").monto)
        assertMonto("2000", interpretar("gasté 2 mil en alquiler").monto)
    }

    @Test
    fun `numeros en palabras`() {
        assertMonto("25", interpretar("gasté veinticinco en almuerzo").monto)
        assertMonto("100", interpretar("gasté cien en la farmacia").monto)
        assertMonto("120", interpretar("gasté ciento veinte en el curso").monto)
        assertMonto("1500", interpretar("pagué mil quinientos de alquiler").monto)
        assertMonto("2000", interpretar("cobré dos mil de sueldo").monto)
        assertMonto("35", interpretar("gasté treinta y cinco en el cine").monto)
        assertMonto("1000", interpretar("gané un mil en la venta").monto)
    }

    @Test
    fun `con varios numeros gana el que va con la moneda`() {
        val r = interpretar("compré 2 cuadernos por 30 bolivianos")
        assertMonto("30", r.monto)
        assertEquals("edu", r.categoriaId)
        assertEquals("2 cuadernos", r.nota)
    }

    @Test
    fun `sin moneda gana el que va despues del verbo`() {
        val r = interpretar("en la salida 3 amigos gasté 90")
        assertMonto("90", r.monto)
    }

    @Test
    fun `verbo de ingreso solo filtra categorias de ingreso`() {
        val r = interpretar("vendí 50 de comida")
        assertEquals(TipoRegistro.INGRESO, r.tipo)
        assertEquals("venta", r.categoriaId)
    }

    @Test
    fun `la nota no pasa de 200 caracteres`() {
        val larga = "gasté 10 en " + "pan ".repeat(100)
        assertTrue(interpretar(larga).nota.length <= MAX_NOTA_VOZ)
    }
}
