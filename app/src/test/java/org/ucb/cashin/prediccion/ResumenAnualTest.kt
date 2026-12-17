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
import org.ucb.cashin.model.EstadoPlanificado
import org.ucb.cashin.model.Frecuencia
import org.ucb.cashin.model.MedioPago
import org.ucb.cashin.model.PeriodoDesafio
import org.ucb.cashin.model.ReglaDesafio
import org.ucb.cashin.model.Registro
import org.ucb.cashin.model.RegistroPlanificado
import org.ucb.cashin.model.ResumenDeuda
import org.ucb.cashin.model.TipoAporte
import org.ucb.cashin.model.TipoDeuda
import org.ucb.cashin.model.TipoRegistro
import org.ucb.cashin.model.TotalesMes
import org.ucb.cashin.util.ZONA_BOLIVIA
import java.math.BigDecimal
import java.time.DayOfWeek
import java.time.Instant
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
        hora: Int = 12,
        minuto: Int = 0,
        nota: String? = null,
    ) = Registro(
        id = "r${contador++}",
        usuarioId = "u",
        categoriaId = categoria,
        tipo = tipo,
        monto = BigDecimal(monto),
        medioPago = medio,
        fechaHora = fecha.atTime(hora, minuto).atZone(ZONA_BOLIVIA).toInstant(),
        nota = nota,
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
        // Sin ingresos ni historia de meses tampoco hay "Lo que entró" ni "Lo que viene".
        assertNull(resumen.ingresos)
        assertNull(resumen.futuro)
        assertEquals(
            listOf(
                Historia.INTRO, Historia.ANOTACIONES, Historia.MOMENTO, Historia.CATEGORIAS, Historia.RECORDS,
                Historia.USO, Historia.PERSONALIDAD, Historia.COMPARTIR,
            ),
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

    // ---------------------------------------------------------------- Intro

    @Test
    fun `se unio a cashin segun el perfil o la primera anotacion del anio`() {
        val creado = LocalDate.of(2025, 8, 3).atTime(23, 30).atZone(ZONA_BOLIVIA).toInstant()   // 4 ago en UTC
        assertEquals(LocalDate.of(2025, 8, 3), resumir(DatosResumen(hoy = hoy, registros = diezSueltas(), creadoEn = creado)).unidoEl)
        assertEquals(LocalDate.of(2026, 2, 1), resumir(DatosResumen(hoy = hoy, registros = diezSueltas())).unidoEl)
    }

    // ---------------------------------------------------------------- Tu momento favorito

    @Test
    fun `franjas horarias de manana tarde y noche`() {
        assertEquals(MomentoDia.NOCHE, momentoDelDia(4))
        assertEquals(MomentoDia.MANANA, momentoDelDia(5))
        assertEquals(MomentoDia.MANANA, momentoDelDia(11))
        assertEquals(MomentoDia.TARDE, momentoDelDia(12))
        assertEquals(MomentoDia.TARDE, momentoDelDia(18))
        assertEquals(MomentoDia.NOCHE, momentoDelDia(19))
        assertEquals(MomentoDia.NOCHE, momentoDelDia(0))
    }

    @Test
    fun `el momento se mide en hora de Bolivia y no en UTC`() {
        // 02:30 UTC del 1 de marzo son las 22:30 del 28 de febrero en Bolivia (UTC−4).
        assertEquals(MomentoDia.NOCHE, momentoDe(Instant.parse("2026-03-01T02:30:00Z")))
        // 13:00 UTC son las 9 de la mañana en Bolivia.
        assertEquals(MomentoDia.MANANA, momentoDe(Instant.parse("2026-03-01T13:00:00Z")))
        // 16:00 UTC son las 12:00 en Bolivia: ya es tarde.
        assertEquals(MomentoDia.TARDE, momentoDe(Instant.parse("2026-03-01T16:00:00Z")))
    }

    @Test
    fun `un gasto antes de medianoche cuenta para el dia de Bolivia aunque en UTC ya sea el siguiente`() {
        // Domingo 1 de marzo de 2026 a las 23:50 en Bolivia = lunes 03:50 UTC.
        val domingo = LocalDate.of(2026, 3, 1)
        assertEquals(DayOfWeek.SUNDAY, domingo.dayOfWeek)
        val porDia = gastoPorDiaDeLaSemana(listOf(registro(domingo, "40", hora = 23, minuto = 50)))
        assertEquals(BigDecimal("40"), porDia[6])
        assertEquals(BigDecimal.ZERO, porDia[0])
        assertEquals(DayOfWeek.SUNDAY, diaDeMasGasto(porDia))
        // Y a las 00:30 de Bolivia ya es de noche del lunes.
        val lunes = registro(domingo.plusDays(1), "5", hora = 0, minuto = 30)
        assertEquals(MomentoDia.NOCHE, momentoDe(lunes.fechaHora))
        assertEquals(BigDecimal("5"), gastoPorDiaDeLaSemana(listOf(lunes))[0])
    }

    @Test
    fun `momento favorito con su porcentaje y el dia de la semana con mas gasto`() {
        val viernes = LocalDate.of(2026, 5, 1)   // viernes
        val registros = (0 until 6).map { registro(viernes.plusWeeks(it.toLong()), "50", hora = 21) } +
            (0 until 4).map { registro(viernes.plusDays(1).plusWeeks(it.toLong()), "20", hora = 9) }
        val momento = resumir(DatosResumen(hoy = hoy, registros = registros)).momento!!
        assertEquals(MomentoDia.NOCHE, momento.momento)
        assertEquals(60, momento.porcentaje)
        assertEquals(7, momento.gastoPorDia.size)
        assertEquals(DayOfWeek.FRIDAY, momento.diaMasGasto)
        assertEquals(BigDecimal("300"), momento.montoDiaMasGasto)
        assertEquals(BigDecimal("80"), momento.gastoPorDia[DayOfWeek.SATURDAY.value - 1])
    }

    @Test
    fun `sin gastos no hay dia de mas gasto y si empatan gana el primero de la semana`() {
        assertNull(diaDeMasGasto(List(7) { BigDecimal.ZERO }))
        val empate = listOf("0", "30", "0", "30", "0", "0", "0").map { BigDecimal(it) }
        assertEquals(DayOfWeek.TUESDAY, diaDeMasGasto(empate))
    }

    // ---------------------------------------------------------------- Récords

    @Test
    fun `records con el gasto mas grande el mas pequeno y el dia de mas gasto`() {
        val registros = diezSueltas() + listOf(
            registro(LocalDate.of(2026, 6, 5), "1200", "trans", nota = "  Pasaje a Santa Cruz "),
            registro(LocalDate.of(2026, 6, 5), "100", "alim"),
            registro(LocalDate.of(2026, 7, 1), "1250", "sueldo", tipo = TipoRegistro.INGRESO),   // un ingreso no es récord
            registro(LocalDate.of(2026, 8, 9), "2.50", "alim", nota = "Chicle"),
        )
        val records = resumir(DatosResumen(hoy = hoy, registros = registros)).records!!
        assertEquals(BigDecimal("1200"), records.mayor.monto)
        assertEquals("Transporte", records.mayor.categoria.nombre)
        assertEquals("Pasaje a Santa Cruz", records.mayor.nota)
        assertEquals(LocalDate.of(2026, 6, 5), records.mayor.fecha)
        assertEquals(BigDecimal("2.50"), records.menor!!.monto)
        assertEquals("Chicle", records.menor!!.nota)
        assertEquals(LocalDate.of(2026, 6, 5), records.diaMayor)
        assertEquals(BigDecimal("1300"), records.montoDiaMayor)
    }

    @Test
    fun `si todos los gastos cuestan lo mismo no hay gasto mas pequeno`() {
        val records = resumir(DatosResumen(hoy = hoy, registros = diezSueltas())).records!!
        assertNull(records.menor)
        // Con días empatados, el más reciente.
        assertEquals(LocalDate.of(2026, 2, 28), records.diaMayor)
    }

    // ---------------------------------------------------------------- Ingresos y pagos fijos

    private fun planificado(nombre: String, monto: String, frecuencia: Frecuencia, tipo: TipoRegistro = TipoRegistro.GASTO, estado: EstadoPlanificado = EstadoPlanificado.ACTIVO) =
        RegistroPlanificado(
            id = nombre, usuarioId = "u", categoriaId = "casa", tipo = tipo, nombre = nombre, monto = BigDecimal(monto),
            frecuencia = frecuencia, proximaFecha = LocalDate.of(2027, 1, 5), estado = estado,
        )

    @Test
    fun `tasa de ahorro de cada 100 que entraron`() {
        assertEquals(25, ahorroPorCadaCien(BigDecimal("1000"), BigDecimal("750")))
        assertEquals(33, ahorroPorCadaCien(BigDecimal("3000"), BigDecimal("1999.99")))   // hacia abajo
        assertEquals(0, ahorroPorCadaCien(BigDecimal("1000"), BigDecimal("1200")))       // nunca negativo
        assertNull(ahorroPorCadaCien(BigDecimal.ZERO, BigDecimal("10")))
    }

    @Test
    fun `ingresos del anio con su fuente principal y lo que sobro`() {
        val registros = diezSueltas() + listOf(   // 100 de gasto
            registro(LocalDate.of(2026, 3, 30), "300", "sueldo", tipo = TipoRegistro.INGRESO),
            registro(LocalDate.of(2026, 4, 30), "300", "sueldo", tipo = TipoRegistro.INGRESO),
            registro(LocalDate.of(2026, 5, 2), "200", "regalo", tipo = TipoRegistro.INGRESO),
        )
        val ingresos = resumir(DatosResumen(hoy = hoy, registros = registros)).ingresos!!
        assertEquals(BigDecimal("800"), ingresos.total)
        assertEquals("Sueldo", ingresos.fuente.nombre)
        assertEquals(75, ingresos.fuente.porcentaje)
        assertEquals(87, ingresos.ahorroPorCien)   // 700 de 800
        assertFalse(ingresos.gastoMasDeLoQueEntro)
        assertNull(ingresos.pagosFijos)
    }

    @Test
    fun `si gasto mas de lo que entro no hay ahorro negativo`() {
        val registros = diezSueltas() + registro(LocalDate.of(2026, 3, 30), "60", "sueldo", tipo = TipoRegistro.INGRESO)
        val resumen = resumir(DatosResumen(hoy = hoy, registros = registros))
        val ingresos = resumen.ingresos!!
        assertTrue(ingresos.gastoMasDeLoQueEntro)
        assertEquals(0, ingresos.ahorroPorCien)
        assertFalse(resumen.fortalezas.any { it.tipo == TipoFortaleza.TASA_AHORRO })
    }

    @Test
    fun `pagos fijos activos con lo que suman al mes y el mas grande`() {
        val pagos = pagosFijos(
            listOf(
                planificado("Alquiler", "1500", Frecuencia.MENSUAL),
                planificado("Internet", "60", Frecuencia.SEMANAL),        // 60 × 52 ÷ 12 = 260
                planificado("Seguro", "1200", Frecuencia.ANUAL),          // 100 al mes
                planificado("Sueldo", "4000", Frecuencia.MENSUAL, TipoRegistro.INGRESO),
                planificado("Gimnasio", "200", Frecuencia.MENSUAL, estado = EstadoPlanificado.PAUSADO),
                planificado("Matrícula", "900", Frecuencia.UNICA),
            ),
        )!!
        assertEquals(3, pagos.cantidad)
        assertEquals(BigDecimal("1860.00"), pagos.mensual)
        assertEquals("Alquiler", pagos.mayorNombre)
        assertNull(pagosFijos(listOf(planificado("Sueldo", "4000", Frecuencia.MENSUAL, TipoRegistro.INGRESO))))
    }

    // ---------------------------------------------------------------- Así usaste Cashin

    @Test
    fun `cuenta las secciones de cashin que se usaron`() {
        val propias = categorias + Categoria(id = "mascota", usuarioId = "u", nombre = "Mascota", tipo = TipoRegistro.GASTO)
        val uso = resumirAnio(
            DatosResumen(
                hoy = hoy,
                registros = diezSueltas(),
                categorias = propias,
                xp = 300,
                metas = listOf(AvanceMeta("m1", "u", "Bici", BigDecimal("800"), null, EstadoMeta.ACTIVA, BigDecimal("100"))),
                planificados = listOf(
                    planificado("Alquiler", "1500", Frecuencia.MENSUAL),
                    planificado("Gimnasio", "200", Frecuencia.MENSUAL, estado = EstadoPlanificado.PAUSADO),
                    planificado("Matrícula", "900", Frecuencia.UNICA),
                    planificado("Sueldo", "4000", Frecuencia.MENSUAL, TipoRegistro.INGRESO),
                    planificado("Bono", "500", Frecuencia.UNICA, TipoRegistro.INGRESO),
                ),
            ),
        ).uso!!
        assertEquals(7, uso.secciones.size)
        assertEquals(5, uso.usadas)
        val porSeccion = uso.secciones.associate { it.seccion to it.cantidad }
        assertEquals(10, porSeccion[Seccion.ANOTAR])
        assertEquals(1, porSeccion[Seccion.METAS])
        assertEquals(0, porSeccion[Seccion.DESAFIOS])
        assertEquals(0, porSeccion[Seccion.DEUDAS])
        // Pagos fijos cuenta lo mismo que la tarjeta: solo gastos activos que se repiten.
        assertEquals(1, porSeccion[Seccion.PAGOS_FIJOS])
        assertEquals(1, uso.secciones.single { it.seccion == Seccion.PAGOS_FIJOS }.extra)   // el sueldo
        assertEquals(1, porSeccion[Seccion.CATEGORIAS_PROPIAS])
        assertEquals(300, porSeccion[Seccion.RACHA_XP])
        assertTrue(uso.secciones.filter { it.seccion != Seccion.PAGOS_FIJOS }.all { it.extra == 0 })
    }

    @Test
    fun `pagos fijos sin gastos fijos pero con ingresos fijos cuenta como usada`() {
        val uso = resumir(
            DatosResumen(
                hoy = hoy,
                registros = diezSueltas(),
                planificados = listOf(
                    planificado("Sueldo", "4000", Frecuencia.MENSUAL, TipoRegistro.INGRESO),
                    planificado("Freelance", "300", Frecuencia.QUINCENAL, TipoRegistro.INGRESO),
                ),
            ),
        ).uso!!
        val pagos = uso.secciones.single { it.seccion == Seccion.PAGOS_FIJOS }
        assertEquals(0, pagos.cantidad)
        assertEquals(2, pagos.extra)
        assertTrue(pagos.usada)
    }

    // ---------------------------------------------------------------- Lo que viene en 2027

    @Test
    fun `la historia 2027 se omite si el motor no tiene datos`() {
        // Solo el mes en curso: no hay ningún mes completo para pronosticar.
        val resumen = resumir(DatosResumen(hoy = hoy, registros = diezSueltas(), meses = listOf(mes(12, "100", "90"))))
        assertNull(resumen.futuro)
        assertFalse(Historia.FUTURO in resumen.historias)
        assertNull(resumir(DatosResumen(hoy = hoy, registros = diezSueltas())).futuro)
    }

    @Test
    fun `la historia 2027 pronostica enero con el motor y estima la meta en curso`() {
        val meses = listOf(mes(10, "3000", "2000"), mes(11, "3000", "2000"), mes(12, "3000", "1000"))
        val meta = AvanceMeta("m3", "u", "Celular", BigDecimal("2000"), null, EstadoMeta.ACTIVA, BigDecimal("500"))
        val aportes = listOf(ahorro(10, "300"), ahorro(11, "300"))
        val desglose = DesgloseGastos(listOf(DesgloseCategoria("alim", BigDecimal.ZERO, BigDecimal("400"), 2, BigDecimal("100"))))
        val resumen = resumir(
            DatosResumen(
                hoy = hoy, registros = diezSueltas(), meses = meses, metas = listOf(meta),
                aportesMetaEnCurso = aportes, desglose = desglose,
            ),
        )
        val futuro = resumen.futuro!!
        assertEquals(LocalDate.of(2027, 1, 1), futuro.mes)
        assertTrue(futuro.pronostico.confianza != Confianza.SIN_DATOS)
        assertTrue(futuro.pronostico.minimo <= futuro.pronostico.esperado && futuro.pronostico.esperado <= futuro.pronostico.maximo)
        assertEquals(Historia.FUTURO, resumen.historias[resumen.historias.indexOf(Historia.PERSONALIDAD) - 1])

        // 1500 que faltan a 300 por mes → 5 meses; con 100 más por mes → 4 meses: 4 semanas antes.
        val metaFutura = futuro.meta!!
        assertEquals("Celular", metaFutura.nombre)
        assertEquals(LocalDate.of(2027, 5, 15), metaFutura.fecha)
        assertEquals(BigDecimal("100"), metaFutura.ahorroExtra)
        assertEquals(4, metaFutura.semanasAntes)
        // La barra de la tarjeta: 500 de 2000 ahorrados y lo que falta.
        assertEquals(25, metaFutura.porcentaje)
        assertEquals(BigDecimal("1500.00"), metaFutura.faltante)
    }

    @Test
    fun `en enero el pronostico es del mes en curso`() {
        val eneroHoy = LocalDate.of(2027, 1, 10)
        val meses = listOf(mes(11, "3000", "2000"), mes(12, "3000", "2500"))
        val futuro = resumir(DatosResumen(hoy = eneroHoy, registros = diezSueltas(), meses = meses)).futuro!!
        assertEquals(LocalDate.of(2027, 1, 1), futuro.mes)
        assertNull(futuro.meta)
    }

    // ---------------------------------------------------------------- Personalidades nuevas

    @Test
    fun `el planificador con 3 pagos fijos y 10 por ciento de ahorro`() {
        assertEquals(
            Personalidad.PLANIFICADOR,
            elegirPersonalidad(0, 3, BigDecimal.ZERO, porcentajeQr = 90, grupoTop = GrupoCategoria.COMIDA, pagosFijos = 3, tasaAhorro = 10, porcentajeNoche = 90),
        )
        // Con 2 pagos fijos, o con menos de 10 %, no alcanza.
        assertEquals(
            Personalidad.REY_DEL_QR,
            elegirPersonalidad(0, 3, BigDecimal.ZERO, porcentajeQr = 90, grupoTop = null, pagosFijos = 2, tasaAhorro = 40),
        )
        assertEquals(
            Personalidad.PRINCIPIANTE_VALIENTE,
            elegirPersonalidad(0, 3, BigDecimal.ZERO, porcentajeQr = 0, grupoTop = null, pagosFijos = 5, tasaAhorro = 9),
        )
        assertEquals(
            Personalidad.PRINCIPIANTE_VALIENTE,
            elegirPersonalidad(0, 3, BigDecimal.ZERO, porcentajeQr = 0, grupoTop = null, pagosFijos = 5, tasaAhorro = null),
        )
    }

    @Test
    fun `el noctambulo con la mitad de las anotaciones de noche`() {
        assertEquals(
            Personalidad.NOCTAMBULO,
            elegirPersonalidad(0, 0, BigDecimal.ZERO, porcentajeQr = 49, grupoTop = GrupoCategoria.COMIDA, porcentajeNoche = 50),
        )
        val registros = diezSueltas().mapIndexed { i, r ->
            if (i < 5) r.copy(fechaHora = r.fechaHora.atZone(ZONA_BOLIVIA).withHour(22).toInstant()) else r
        }
        val resumen = resumir(DatosResumen(hoy = hoy, registros = registros))
        assertEquals(Personalidad.NOCTAMBULO, resumen.personalidad)
        assertEquals(TipoFortaleza.NOCTAMBULO, resumen.fortalezas.first().tipo)
        assertEquals(50, resumen.fortalezas.first().cantidad)
    }

    @Test
    fun `orden de prioridad de las personalidades`() {
        fun elegir(metas: Int = 0, racha: Int = 0, ahorro: String = "0", pagos: Int = 0, tasa: Int? = null, qr: Int = 0, noche: Int = 0, grupo: GrupoCategoria? = null) =
            elegirPersonalidad(metas, racha, BigDecimal(ahorro), qr, grupo, pagos, tasa, noche)

        val todo = elegir(metas = 2, racha = 7, ahorro = "1", pagos = 3, tasa = 10, qr = 50, noche = 50, grupo = GrupoCategoria.DIVERSION)
        assertEquals(Personalidad.CAZADOR_DE_METAS, todo)
        assertEquals(Personalidad.AHORRADOR_CONSTANTE, elegir(racha = 7, ahorro = "1", pagos = 3, tasa = 10, qr = 50, noche = 50, grupo = GrupoCategoria.DIVERSION))
        assertEquals(Personalidad.PLANIFICADOR, elegir(racha = 6, ahorro = "1", pagos = 3, tasa = 10, qr = 50, noche = 50, grupo = GrupoCategoria.DIVERSION))
        assertEquals(Personalidad.REY_DEL_QR, elegir(pagos = 3, tasa = 9, qr = 50, noche = 50, grupo = GrupoCategoria.DIVERSION))
        assertEquals(Personalidad.NOCTAMBULO, elegir(qr = 49, noche = 50, grupo = GrupoCategoria.DIVERSION))
        assertEquals(Personalidad.ANTOJADIZO, elegir(noche = 49, grupo = GrupoCategoria.DIVERSION))
        assertEquals(Personalidad.PRINCIPIANTE_VALIENTE, elegir(noche = 49, grupo = GrupoCategoria.TRANSPORTE))
    }

    @Test
    fun `el planificador muestra primero sus pagos fijos y su ahorro`() {
        val registros = (0 until 10).map { registro(LocalDate.of(2026, 9, 1).plusDays(it.toLong()), "10") } +   // racha de 10
            registro(LocalDate.of(2026, 9, 30), "1000", "sueldo", tipo = TipoRegistro.INGRESO)
        val pagos = listOf(
            planificado("Alquiler", "1500", Frecuencia.MENSUAL),
            planificado("Internet", "150", Frecuencia.MENSUAL),
            planificado("Luz", "80", Frecuencia.MENSUAL),
        )
        val resumen = resumir(DatosResumen(hoy = hoy, registros = registros, planificados = pagos))
        assertEquals(Personalidad.PLANIFICADOR, resumen.personalidad)
        assertEquals(listOf(TipoFortaleza.TASA_AHORRO, TipoFortaleza.PAGOS_FIJOS, TipoFortaleza.RACHA), resumen.fortalezas.map { it.tipo })
        assertEquals(90, resumen.fortalezas.first().cantidad)
        assertEquals(3, resumen.ingresos!!.pagosFijos!!.cantidad)
    }

    // ---------------------------------------------------------------- Récords: comparaciones

    @Test
    fun `el record dice que parte de su categoria fue y cuantas veces el promedio`() {
        val registros = diezSueltas() + listOf(   // 10 gastos de 10 en Vivienda
            registro(LocalDate.of(2026, 6, 5), "500", "alim"),
            registro(LocalDate.of(2026, 7, 1), "300", "alim"),
            registro(LocalDate.of(2026, 7, 2), "4000", "sueldo", tipo = TipoRegistro.INGRESO),   // los ingresos no cuentan
        )
        val records = resumir(DatosResumen(hoy = hoy, registros = registros)).records!!
        assertEquals(63, records.porcentajeCategoria)              // 500 de 800 en Alimentación
        assertEquals(12, records.cantidadGastos)
        assertEquals(BigDecimal("75.00"), records.promedioGasto)   // 900 ÷ 12
        assertEquals(7, records.vecesPromedio)                     // 500 ÷ 75 = 6,7
    }

    @Test
    fun `el dia de mas gasto solo se muestra si no es el mismo gasto record`() {
        val solo = diezSueltas() + registro(LocalDate.of(2026, 6, 5), "500", "alim")
        val records = resumir(DatosResumen(hoy = hoy, registros = solo)).records!!
        assertEquals(LocalDate.of(2026, 6, 5), records.diaMayor)
        assertEquals(1, records.gastosDiaMayor)
        assertFalse(records.diaDistintoAlRecord)

        // Otro gasto ese mismo día: ya es un día, no solo el récord.
        val conOtro = solo + registro(LocalDate.of(2026, 6, 5), "20", "casa")
        val dia = resumir(DatosResumen(hoy = hoy, registros = conOtro)).records!!
        assertEquals(2, dia.gastosDiaMayor)
        assertEquals(BigDecimal("520"), dia.montoDiaMayor)
        assertTrue(dia.diaDistintoAlRecord)

        // Otro día con varios gastos que suman más que el récord.
        val otroDia = solo + (0 until 3).map { registro(LocalDate.of(2026, 8, 9), "200", "alim") }
        val distinto = resumir(DatosResumen(hoy = hoy, registros = otroDia)).records!!
        assertEquals(LocalDate.of(2026, 8, 9), distinto.diaMayor)
        assertTrue(distinto.diaDistintoAlRecord)
    }

    // ---------------------------------------------------------------- Logros: retos y nivel

    @Test
    fun `logros nombra hasta 5 retos y trae el nivel con la regla de perfil`() {
        val desafios = (1..6).map { i ->
            Desafio(
                id = "d$i", usuarioId = "u", titulo = "Reto $i", periodo = PeriodoDesafio.SEMANAL,
                regla = ReglaDesafio.DIAS_REGISTRO, fechaInicio = LocalDate.of(2026, i, 1), fechaFin = LocalDate.of(2026, i, 7),
                estado = EstadoDesafio.CUMPLIDO,
            )
        }
        val logros = resumir(DatosResumen(hoy = hoy, registros = diezSueltas(), desafios = desafios, xp = 940)).logros!!
        assertEquals(6, logros.desafiosCumplidos)
        assertEquals(listOf("Reto 6", "Reto 5", "Reto 4", "Reto 3", "Reto 2"), logros.titulos)
        assertEquals(5, logros.nivel.nivel)
        assertEquals(940, logros.nivel.xp)
        assertEquals(60, logros.nivel.xpFaltante)
        assertEquals(6, logros.nivel.siguiente)
    }

    @Test
    fun `nivel igual que en perfil`() {
        assertEquals(1, nivelDe(0).nivel)
        assertEquals(200, nivelDe(0).xpFaltante)
        assertEquals(2, nivelDe(200).nivel)
        assertEquals(0.7f, nivelDe(940).progreso, 0.0001f)
    }

    @Test
    fun `el promedio por dia usa los mismos dias que la tarjeta dias usando cashin`() {
        // 138 anotaciones en 120 días distintos, y 49 "días usando Cashin" según el perfil.
        val registros = (0 until 138).map { registro(LocalDate.of(2026, 1, 1).plusDays((it % 120).toLong())) }
        val anotaciones = resumir(DatosResumen(hoy = hoy, registros = registros, diasUsando = 49)).anotaciones!!
        assertEquals(49, anotaciones.diasUsando)
        assertEquals(BigDecimal("2.8"), anotaciones.promedioPorDia)   // 138 ÷ 49 = 2,8 → "Casi 3 anotaciones por día"
        assertEquals(PromedioNatural(FormaPromedio.CASI, 3), promedioNatural(anotaciones.promedioPorDia))

        // Sin el dato del perfil, se usan los días con anotaciones.
        val sinPerfil = resumir(DatosResumen(hoy = hoy, registros = registros)).anotaciones!!
        assertNull(sinPerfil.diasUsando)
        assertEquals(BigDecimal("1.2"), sinPerfil.promedioPorDia)     // 138 ÷ 120
    }

    @Test
    fun `el promedio se dice de forma natural`() {
        assertEquals(PromedioNatural(FormaPromedio.CASI, 3), promedioNatural(BigDecimal("2.8")))
        assertEquals(PromedioNatural(FormaPromedio.CASI, 2), promedioNatural(BigDecimal("1.5")))
        assertEquals(PromedioNatural(FormaPromedio.UNAS, 2), promedioNatural(BigDecimal("2.3")))
        assertEquals(PromedioNatural(FormaPromedio.EXACTO, 2), promedioNatural(BigDecimal("2.0")))
        assertEquals(PromedioNatural(FormaPromedio.EXACTO, 1), promedioNatural(BigDecimal("1.2")))
    }
}
