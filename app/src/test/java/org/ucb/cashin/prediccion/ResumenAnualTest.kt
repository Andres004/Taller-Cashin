package org.ucb.cashin.prediccion

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.ucb.cashin.model.AporteMeta
import org.ucb.cashin.model.AvanceMeta
import org.ucb.cashin.model.Categoria
import org.ucb.cashin.model.Desafio
import org.ucb.cashin.model.EstadoDesafio
import org.ucb.cashin.model.EstadoDeuda
import org.ucb.cashin.model.EstadoMeta
import org.ucb.cashin.model.MedioPago
import org.ucb.cashin.model.PeriodoDesafio
import org.ucb.cashin.model.ReglaDesafio
import org.ucb.cashin.model.Registro
import org.ucb.cashin.model.ResumenDeuda
import org.ucb.cashin.model.TipoAporte
import org.ucb.cashin.model.TipoDeuda
import org.ucb.cashin.model.TipoRegistro
import org.ucb.cashin.model.TotalesMes
import org.ucb.cashin.util.ZONA_BOLIVIA
import java.math.BigDecimal
import java.time.LocalDate

class ResumenAnualTest {

    private val hoy = LocalDate.of(2026, 12, 15)

    private val categorias = listOf(
        Categoria(id = "alim", nombre = "Alimentación", tipo = TipoRegistro.GASTO, icono = "restaurant"),
        Categoria(id = "trans", nombre = "Transporte", tipo = TipoRegistro.GASTO, icono = "bus"),
        Categoria(id = "casa", nombre = "Vivienda", tipo = TipoRegistro.GASTO, icono = "home"),
        Categoria(id = "salud", nombre = "Salud", tipo = TipoRegistro.GASTO, icono = "health"),
        Categoria(id = "edu", nombre = "Educación", tipo = TipoRegistro.GASTO, icono = "school"),
        Categoria(id = "sueldo", nombre = "Sueldo", tipo = TipoRegistro.INGRESO, icono = "work"),
    )

    private var contador = 0

    private fun registro(
        fecha: LocalDate,
        monto: String = "10",
        categoria: String = "casa",
        medio: MedioPago = MedioPago.EFECTIVO,
        tipo: TipoRegistro = TipoRegistro.GASTO,
    ) = Registro(
        id = "r${contador++}",
        usuarioId = "u",
        categoriaId = categoria,
        tipo = tipo,
        monto = BigDecimal(monto),
        medioPago = medio,
        fechaHora = fecha.atTime(12, 0).atZone(ZONA_BOLIVIA).toInstant(),
    )

    /** Diez anotaciones en días separados (sin racha), en efectivo y en Vivienda. */
    private fun diezSueltas(anio: Int = 2026) = (0 until 10).map { registro(LocalDate.of(anio, 2, 1).plusDays(it * 3L)) }

    private fun mes(m: Int, ingresos: String, gastos: String, anio: Int = 2026) = TotalesMes(
        usuarioId = "u", mes = LocalDate.of(anio, m, 1),
        totalGastos = BigDecimal(gastos), totalIngresos = BigDecimal(ingresos), cantidadRegistros = 5,
    )

    private fun resumir(datos: DatosResumen = DatosResumen(hoy = hoy)) = resumirAnio(datos.copy(categorias = categorias))

    // ---------------------------------------------------------------- Año del resumen

    @Test
    fun `en enero se resume el anio anterior`() {
        assertEquals(2026, anioDelResumen(LocalDate.of(2027, 1, 10)))
        assertEquals(2026, anioDelResumen(LocalDate.of(2026, 12, 31)))
        assertEquals(2026, anioDelResumen(LocalDate.of(2026, 2, 1)))

        // Las anotaciones de enero de 2027 no entran en el resumen de 2026.
        val registros = diezSueltas() + registro(LocalDate.of(2027, 1, 5))
        val resumen = resumir(DatosResumen(hoy = LocalDate.of(2027, 1, 10), registros = registros))
        assertEquals(2026, resumen.anio)
        assertEquals(10, resumen.totalAnotaciones)
    }

    @Test
    fun `la tarjeta de inicio sale en diciembre y hasta el 15 de enero con 10 anotaciones`() {
        assertTrue(mostrarEntradaResumen(LocalDate.of(2026, 12, 1), 10))
        assertTrue(mostrarEntradaResumen(LocalDate.of(2027, 1, 15), 25))
        assertFalse(mostrarEntradaResumen(LocalDate.of(2027, 1, 16), 25))
        assertFalse(mostrarEntradaResumen(LocalDate.of(2026, 11, 30), 25))
        assertFalse(mostrarEntradaResumen(LocalDate.of(2026, 12, 20), 9))
        assertEquals(10, anotacionesDelAnio(listOf(mes(3, "0", "0"), mes(4, "0", "0"), mes(12, "0", "0", anio = 2025)), 2026))
    }

    // ---------------------------------------------------------------- Umbral

    @Test
    fun `con menos de 10 anotaciones solo queda la historia muy poco`() {
        val resumen = resumir(DatosResumen(hoy = hoy, registros = diezSueltas().drop(1)))
        assertTrue(resumen.muyPoco)
        assertEquals(listOf(Historia.MUY_POCO), resumen.historias)
        assertNull(resumen.anotaciones)
        assertNull(resumen.categorias)
    }

    @Test
    fun `con 10 anotaciones ya hay resumen`() {
        val resumen = resumir(DatosResumen(hoy = hoy, registros = diezSueltas()))
        assertFalse(resumen.muyPoco)
        assertEquals(Historia.INTRO, resumen.historias.first())
        assertEquals(Historia.COMPARTIR, resumen.historias.last())
    }

    // ---------------------------------------------------------------- Historias sin datos

    @Test
    fun `las historias sin datos se omiten`() {
        val resumen = resumir(DatosResumen(hoy = hoy, registros = diezSueltas()))
        // Sin días seguidos, sin meses, sin metas, sin desafíos ni deudas.
        assertNull(resumen.racha)
        assertNull(resumen.meses)
        assertNull(resumen.metas)
        assertNull(resumen.logros)
        assertEquals(
            listOf(Historia.INTRO, Historia.ANOTACIONES, Historia.CATEGORIAS, Historia.PERSONALIDAD, Historia.COMPARTIR),
            resumen.historias,
        )
    }

    @Test
    fun `solo ingresos no arma la historia de categorias`() {
        val ingresos = (0 until 10).map {
            registro(LocalDate.of(2026, 3, 1).plusDays(it * 2L), categoria = "sueldo", tipo = TipoRegistro.INGRESO)
        }
        assertNull(resumir(DatosResumen(hoy = hoy, registros = ingresos)).categorias)
    }

    // ---------------------------------------------------------------- Racha

    @Test
    fun `la racha mas larga cruza de un mes a otro`() {
        val dias = (0 until 6).map { LocalDate.of(2026, 10, 29).plusDays(it.toLong()) } +   // 29 oct → 3 nov
            (0 until 4).map { LocalDate.of(2026, 11, 20).plusDays(it.toLong()) }
        val racha = mejorRacha(dias.shuffled())!!
        assertEquals(6, racha.dias)
        assertEquals(LocalDate.of(2026, 10, 29), racha.inicio)
        assertEquals(LocalDate.of(2026, 11, 3), racha.fin)
    }

    @Test
    fun `varias anotaciones el mismo dia cuentan una vez y gana la racha mas reciente`() {
        val dias = listOf(
            LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 2),
            LocalDate.of(2026, 7, 10), LocalDate.of(2026, 7, 11),
        )
        val racha = mejorRacha(dias)!!
        assertEquals(2, racha.dias)
        assertEquals(LocalDate.of(2026, 7, 10), racha.inicio)
        assertNull(mejorRacha(emptyList()))
    }

    @Test
    fun `la historia de racha trae la racha vigente`() {
        val registros = (0 until 12).map { registro(LocalDate.of(2026, 11, 3).plusDays(it.toLong())) }
        val resumen = resumir(DatosResumen(hoy = hoy, registros = registros, rachaVigente = 4))
        val racha = resumen.racha!!
        assertEquals(12, racha.dias)
        assertEquals(LocalDate.of(2026, 11, 14), racha.fin)
        assertEquals(4, racha.rachaVigente)
        assertEquals(12, resumen.diasAnotando)
    }

    // ---------------------------------------------------------------- Categorías

    @Test
    fun `los porcentajes de categorias suman 100`() {
        val registros = listOf(
            registro(LocalDate.of(2026, 1, 2), "333.33", "alim"),
            registro(LocalDate.of(2026, 1, 3), "333.33", "trans"),
            registro(LocalDate.of(2026, 1, 4), "333.34", "casa"),
            registro(LocalDate.of(2026, 1, 5), "100", "salud"),
            registro(LocalDate.of(2026, 1, 6), "50", "edu"),
            registro(LocalDate.of(2026, 1, 7), "17", "otra"),
        ) + diezSueltas().map { it.copy(monto = BigDecimal("1")) }
        val categorias = resumir(DatosResumen(hoy = hoy, registros = registros)).categorias!!
        val todos = listOf(categorias.top) + categorias.siguientes + listOfNotNull(categorias.otras)
        assertEquals(100, todos.sumOf { it.porcentaje })
        assertEquals("casa", categorias.top.id)
        assertEquals(3, categorias.siguientes.size)
        assertNotNull(categorias.otras)
        assertEquals(BigDecimal("1177.00"), categorias.total)
    }

    @Test
    fun `mayor resto reparte los puntos que faltan`() {
        assertEquals(listOf(34, 33, 33), porcentajesQueSuman100(listOf(BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ONE)))
        assertEquals(listOf(100), porcentajesQueSuman100(listOf(BigDecimal("5"))))
        assertEquals(listOf(0, 0), porcentajesQueSuman100(listOf(BigDecimal.ZERO, BigDecimal.ZERO)))
    }

    // ---------------------------------------------------------------- Meses

    @Test
    fun `mejor mes es el de mas sobrante y el mas intenso el de mas gasto`() {
        val meses = listOf(
            mes(3, ingresos = "3000", gastos = "2000"),
            mes(6, ingresos = "4000", gastos = "2500"),   // sobran 1500
            mes(12, ingresos = "3500", gastos = "3400"),  // el que más gastó, todavía en curso
            mes(12, ingresos = "9000", gastos = "100", anio = 2025),
        )
        val historia = resumir(DatosResumen(hoy = hoy, registros = diezSueltas(), meses = meses)).meses!!
        assertEquals(3, historia.meses.size)
        assertEquals(6, historia.mejor!!.mes.monthValue)
        assertEquals(12, historia.intenso.mes.monthValue)
        assertTrue(historia.meses.last().enCurso)
        assertFalse(historia.meses.first().enCurso)
    }

    @Test
    fun `si en ningun mes sobro nada no hay mejor mes`() {
        val meses = listOf(mes(4, "100", "500"), mes(5, "0", "300"))
        val historia = resumir(DatosResumen(hoy = hoy, registros = diezSueltas(), meses = meses)).meses!!
        assertNull(historia.mejor)
        assertEquals(4, historia.intenso.mes.monthValue)
    }

    // ---------------------------------------------------------------- Metas y logros

    private fun ahorro(mes: Int, monto: String) =
        AporteMeta(id = "a$mes$monto", metaId = "m", tipo = TipoAporte.AHORRO, monto = BigDecimal(monto), fecha = LocalDate.of(2026, mes, 10))

    @Test
    fun `el camino toma los ultimos 5 meses con ahorro`() {
        val ahorros = (1..7).map { ahorro(it, "100") } + ahorro(7, "50")
        val metas = resumir(DatosResumen(hoy = hoy, registros = diezSueltas(), ahorros = ahorros)).metas!!
        assertEquals(5, metas.pasos.size)
        assertEquals(3, metas.pasos.first().mes.monthValue)
        assertEquals(BigDecimal("150"), metas.pasos.last().monto)
        assertEquals(BigDecimal("750"), metas.totalAhorrado)
    }

    @Test
    fun `logros cuenta desafios del anio y la deuda saldada mas reciente`() {
        fun desafio(titulo: String, fin: LocalDate, estado: EstadoDesafio = EstadoDesafio.CUMPLIDO) = Desafio(
            id = titulo, usuarioId = "u", titulo = titulo, periodo = PeriodoDesafio.SEMANAL,
            regla = ReglaDesafio.DIAS_REGISTRO, fechaInicio = fin.minusDays(6), fechaFin = fin, estado = estado, xpRecompensa = 50,
        )
        fun deuda(quien: String, pagada: LocalDate) = ResumenDeuda(
            deudaId = quien, usuarioId = "u", tipo = TipoDeuda.DEBO, contraparte = quien, montoTotal = BigDecimal.TEN,
            estado = EstadoDeuda.PAGADA, pendiente = BigDecimal.ZERO, fechaCancelacion = pagada,
        )
        val logros = resumir(
            DatosResumen(
                hoy = hoy,
                registros = diezSueltas(),
                desafios = listOf(
                    desafio("Uno", LocalDate.of(2026, 3, 8)),
                    desafio("Dos", LocalDate.of(2026, 11, 8)),
                    desafio("Fallido", LocalDate.of(2026, 5, 8), EstadoDesafio.FALLIDO),
                    desafio("Viejo", LocalDate.of(2025, 12, 1)),
                ),
                deudas = listOf(deuda("Amy", LocalDate.of(2026, 4, 1)), deuda("Leo", LocalDate.of(2026, 9, 1))),
            ),
        ).logros!!
        assertEquals(2, logros.desafiosCumplidos)
        assertEquals(100, logros.xpDesafios)
        assertEquals(listOf("Dos", "Uno"), logros.titulos)
        assertEquals(2, logros.deudasSaldadas)
        assertEquals("Leo", logros.contraparte)
    }

    // ---------------------------------------------------------------- Personalidad

    @Test
    fun `cazador de metas con dos metas logradas`() {
        assertEquals(
            Personalidad.CAZADOR_DE_METAS,
            elegirPersonalidad(metasLogradas = 2, mejorRacha = 30, ahorroEnMetas = BigDecimal.TEN, porcentajeQr = 90, grupoTop = GrupoCategoria.COMIDA),
        )
    }

    @Test
    fun `ahorrador constante con racha de 7 y ahorro en metas`() {
        assertEquals(
            Personalidad.AHORRADOR_CONSTANTE,
            elegirPersonalidad(metasLogradas = 1, mejorRacha = 7, ahorroEnMetas = BigDecimal.ONE, porcentajeQr = 90, grupoTop = null),
        )
        // Sin ahorro no alcanza, aunque la racha sea larga.
        assertEquals(
            Personalidad.PRINCIPIANTE_VALIENTE,
            elegirPersonalidad(metasLogradas = 0, mejorRacha = 20, ahorroEnMetas = BigDecimal.ZERO, porcentajeQr = 10, grupoTop = GrupoCategoria.CASA),
        )
    }

    @Test
    fun `rey del qr con la mitad de los pagos en qr`() {
        val registros = diezSueltas().mapIndexed { i, r -> if (i < 5) r.copy(medioPago = MedioPago.QR) else r }
        val resumen = resumir(DatosResumen(hoy = hoy, registros = registros))
        assertEquals(Personalidad.REY_DEL_QR, resumen.personalidad)
        assertTrue(resumen.fortalezas.any { it.tipo == TipoFortaleza.FAN_QR && it.cantidad == 50 })
    }

    @Test
    fun `antojadizo si lo que mas gasto fue comida o salidas`() {
        val registros = diezSueltas() + registro(LocalDate.of(2026, 8, 1), "900", "alim")
        val resumen = resumir(DatosResumen(hoy = hoy, registros = registros))
        assertEquals(GrupoCategoria.COMIDA, resumen.categorias!!.top.grupo)
        assertEquals(Personalidad.ANTOJADIZO, resumen.personalidad)
        assertEquals(GrupoCategoria.DIVERSION, grupoDeCategoria("Salidas y fiestas", "movie"))
        assertEquals(GrupoCategoria.COMIDA, grupoDeCategoria("Comida rápida", null))
    }

    @Test
    fun `principiante valiente por defecto y fortalezas solo con datos reales`() {
        val resumen = resumir(DatosResumen(hoy = hoy, registros = diezSueltas()))
        assertEquals(Personalidad.PRINCIPIANTE_VALIENTE, resumen.personalidad)
        assertEquals(listOf(TipoFortaleza.ANOTACIONES), resumen.fortalezas.map { it.tipo })
        assertEquals(10, resumen.fortalezas.single().cantidad)
    }

    @Test
    fun `medio favorito con su porcentaje entre gastos e ingresos`() {
        val registros = diezSueltas().mapIndexed { i, r -> if (i < 3) r.copy(medioPago = MedioPago.TARJETA) else r } +
            registro(LocalDate.of(2026, 9, 9), categoria = "sueldo", tipo = TipoRegistro.INGRESO, medio = MedioPago.TRANSFERENCIA)
        val anotaciones = resumir(DatosResumen(hoy = hoy, registros = registros)).anotaciones!!
        assertEquals(11, anotaciones.total)
        assertEquals(MedioPago.EFECTIVO, anotaciones.medioFavorito)
        assertEquals(64, anotaciones.porcentajeMedio)   // 7 de 11
        assertEquals(BigDecimal("1.0"), anotaciones.promedioPorDia)
    }

    @Test
    fun `metas con dos logradas aunque no haya ahorros este anio`() {
        val logradas = listOf(
            AvanceMeta("m1", "u", "Bici", BigDecimal("800"), null, EstadoMeta.COMPLETADA, BigDecimal("800")),
            AvanceMeta("m2", "u", "Viaje", BigDecimal("3000"), null, EstadoMeta.COMPLETADA, BigDecimal("3000")),
            AvanceMeta("m3", "u", "Celular", BigDecimal("2000"), null, EstadoMeta.ACTIVA, BigDecimal("500")),
        )
        val resumen = resumir(DatosResumen(hoy = hoy, registros = diezSueltas(), metas = logradas, metasLogradas = 2))
        val metas = resumen.metas!!
        assertTrue(metas.pasos.isEmpty())
        assertEquals("Viaje", metas.metaLograda!!.nombre)
        assertEquals("Celular", metas.metaEnCurso!!.nombre)
        assertEquals(25, metas.porcentajeEnCurso)
        assertEquals(Personalidad.CAZADOR_DE_METAS, resumen.personalidad)
    }
}
