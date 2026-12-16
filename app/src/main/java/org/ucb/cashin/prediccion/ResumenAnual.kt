package org.ucb.cashin.prediccion

import org.ucb.cashin.model.AporteMeta
import org.ucb.cashin.model.AvanceMeta
import org.ucb.cashin.model.Categoria
import org.ucb.cashin.model.Desafio
import org.ucb.cashin.model.EstadoDesafio
import org.ucb.cashin.model.EstadoDeuda
import org.ucb.cashin.model.EstadoMeta
import org.ucb.cashin.model.MedioPago
import org.ucb.cashin.model.Registro
import org.ucb.cashin.model.ResumenDeuda
import org.ucb.cashin.model.TipoDeuda
import org.ucb.cashin.model.TipoRegistro
import org.ucb.cashin.model.TotalesMes
import org.ucb.cashin.util.ZONA_BOLIVIA
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.ZoneId

/*
 * "Tu 2026 con Cashin": el resumen del año en historias. Solo LEE lo que la persona ya anotó;
 * este archivo no sabe nada de Android, recibe los datos ya leídos y arma cada historia.
 * Una historia sin datos queda en null y la pantalla se la salta (nunca se muestran ceros).
 */

/** Con menos anotaciones que esto en el año, el resumen dice "todavía es poco". */
const val MINIMO_ANOTACIONES_RESUMEN = 10

/** La racha más corta que vale la pena mostrar como historia. */
private const val RACHA_MINIMA_HISTORIA = 2

/** Cuántas monedas (meses con ahorro) entran en el camino de metas. */
private const val MAX_PASOS_CAMINO = 5

/** Las categorías que se muestran con su barra después de la primera. */
private const val CATEGORIAS_SIGUIENTES = 3

/** El año que se resume: el actual; en enero, el que acaba de terminar. */
fun anioDelResumen(hoy: LocalDate): Int = if (hoy.monthValue == 1) hoy.year - 1 else hoy.year

/** La tarjeta de Inicio solo aparece en diciembre y del 1 al 15 de enero, con al menos 10 anotaciones. */
fun mostrarEntradaResumen(hoy: LocalDate, anotacionesDelAnio: Int): Boolean {
    val enFecha = hoy.monthValue == 12 || (hoy.monthValue == 1 && hoy.dayOfMonth <= 15)
    return enFecha && anotacionesDelAnio >= MINIMO_ANOTACIONES_RESUMEN
}

/** Anotaciones del año según la vista de totales por mes (lo que Inicio ya tiene leído). */
fun anotacionesDelAnio(meses: List<TotalesMes>, anio: Int): Int =
    meses.filter { it.mes.year == anio }.sumOf { it.cantidadRegistros }

/** Lo que el resumen necesita, ya leído de los repositorios. */
data class DatosResumen(
    val hoy: LocalDate,
    val nombre: String = "",
    val moneda: String = "BOB",
    val nivel: Int = 1,
    val xp: Int = 0,
    val rachaVigente: Int = 0,
    /** De estadisticas_perfil(); null si no se pudo leer. */
    val diasUsando: Int? = null,
    val metasLogradas: Int = 0,
    val registros: List<Registro> = emptyList(),
    val categorias: List<Categoria> = emptyList(),
    val meses: List<TotalesMes> = emptyList(),
    val metas: List<AvanceMeta> = emptyList(),
    val ahorros: List<AporteMeta> = emptyList(),
    val desafios: List<Desafio> = emptyList(),
    val deudas: List<ResumenDeuda> = emptyList(),
    val zona: ZoneId = ZONA_BOLIVIA,
)

/** Para elegir títulos, frases y la personalidad según la categoría donde más se gastó. */
enum class GrupoCategoria { COMIDA, TRANSPORTE, CASA, SALUD, ESTUDIO, DIVERSION, OTRA }

data class CategoriaDelAnio(
    val id: String?,
    val nombre: String,
    val icono: String?,
    val color: String?,
    val monto: BigDecimal,
    val porcentaje: Int,
    val grupo: GrupoCategoria = GrupoCategoria.OTRA,
)

data class HistoriaAnotaciones(
    val total: Int,
    /** Anotaciones por cada día con al menos una anotación. */
    val promedioPorDia: BigDecimal,
    val diasUsando: Int?,
    val nivel: Int,
    val xp: Int,
    val medioFavorito: MedioPago?,
    val porcentajeMedio: Int,
)

data class HistoriaRacha(
    val dias: Int,
    val inicio: LocalDate,
    val fin: LocalDate,
    val rachaVigente: Int,
)

data class HistoriaCategorias(
    val total: BigDecimal,
    val top: CategoriaDelAnio,
    val siguientes: List<CategoriaDelAnio>,
    /** El resto junto ("Otras categorías"); null si no hay más. */
    val otras: CategoriaDelAnio?,
)

data class MesDelAnio(
    /** Primer día del mes. */
    val mes: LocalDate,
    val ingresos: BigDecimal,
    val gastos: BigDecimal,
    /** El mes de hoy: todavía no terminó ("hasta hoy"). */
    val enCurso: Boolean,
) {
    /** Ingresos − gastos: lo que sobró (es solo una diferencia de anotaciones). */
    val sobrante: BigDecimal get() = ingresos - gastos
}

data class HistoriaMeses(
    val meses: List<MesDelAnio>,
    /** El mes con mayor sobrante; null si en ningún mes sobró algo. */
    val mejor: MesDelAnio?,
    /** El mes con mayor gasto. */
    val intenso: MesDelAnio,
)

data class PasoDelCamino(val mes: LocalDate, val monto: BigDecimal)

data class HistoriaMetas(
    val pasos: List<PasoDelCamino>,
    val totalAhorrado: BigDecimal,
    val metasLogradas: Int,
    /** Una meta cumplida para el trofeo; null si no logró ninguna. */
    val metaLograda: AvanceMeta?,
    val metaEnCurso: AvanceMeta?,
    val porcentajeEnCurso: Int,
)

data class HistoriaLogros(
    val desafiosCumplidos: Int,
    /** XP que dieron esos desafíos. */
    val xpDesafios: Int,
    /** Hasta 3 títulos, del más reciente al más antiguo. */
    val titulos: List<String>,
    val deudasSaldadas: Int,
    /** A quién se le terminó de pagar (o quién terminó de pagar) más recientemente. */
    val contraparte: String?,
    /** La más reciente era una deuda que le debían (ya le pagaron), no una que debía. */
    val cobrada: Boolean = false,
)

enum class Personalidad { CAZADOR_DE_METAS, AHORRADOR_CONSTANTE, REY_DEL_QR, ANTOJADIZO, PRINCIPIANTE_VALIENTE }

enum class TipoFortaleza { RACHA, METAS, FAN_QR, ANOTACIONES, AHORRO, RETOS, DEUDAS, MEJOR_MES }

/** Una píldora de la historia de personalidad, siempre con un dato real. */
data class Fortaleza(
    val tipo: TipoFortaleza,
    val cantidad: Int = 0,
    val monto: BigDecimal = BigDecimal.ZERO,
    val mes: LocalDate? = null,
)

/** Las historias en el orden en que se ven. */
enum class Historia { INTRO, ANOTACIONES, RACHA, CATEGORIAS, MESES, METAS, LOGROS, PERSONALIDAD, COMPARTIR, MUY_POCO }

data class ResumenAnual(
    val anio: Int,
    val nombre: String,
    val moneda: String,
    /** Menos de [MINIMO_ANOTACIONES_RESUMEN] anotaciones: solo la historia "muy poco". */
    val muyPoco: Boolean,
    val totalAnotaciones: Int,
    /** Días distintos con al menos una anotación en el año. */
    val diasAnotando: Int,
    val anotaciones: HistoriaAnotaciones?,
    val racha: HistoriaRacha?,
    val categorias: HistoriaCategorias?,
    val meses: HistoriaMeses?,
    val metas: HistoriaMetas?,
    val logros: HistoriaLogros?,
    val personalidad: Personalidad,
    val fortalezas: List<Fortaleza>,
) {
    /** Las historias que se van a ver: las que no tienen datos se saltan. */
    val historias: List<Historia>
        get() = if (muyPoco) {
            listOf(Historia.MUY_POCO)
        } else {
            buildList {
                add(Historia.INTRO)
                if (anotaciones != null) add(Historia.ANOTACIONES)
                if (racha != null) add(Historia.RACHA)
                if (categorias != null) add(Historia.CATEGORIAS)
                if (meses != null) add(Historia.MESES)
                if (metas != null) add(Historia.METAS)
                if (logros != null) add(Historia.LOGROS)
                add(Historia.PERSONALIDAD)
                add(Historia.COMPARTIR)
            }
        }
}

/** Arma el resumen del año con los datos ya leídos. */
fun resumirAnio(datos: DatosResumen): ResumenAnual {
    val anio = anioDelResumen(datos.hoy)
    val registros = datos.registros.filter { it.fechaHora.atZone(datos.zona).year == anio }
    val dias = registros.map { it.fechaHora.atZone(datos.zona).toLocalDate() }.toSortedSet()
    val total = registros.size
    val muyPoco = total < MINIMO_ANOTACIONES_RESUMEN

    val anotaciones = historiaAnotaciones(registros, dias.size, datos)
    val racha = mejorRacha(dias.toList())
        ?.takeIf { it.dias >= RACHA_MINIMA_HISTORIA }
        ?.let { HistoriaRacha(it.dias, it.inicio, it.fin, datos.rachaVigente) }
    val categorias = historiaCategorias(registros, datos.categorias)
    val meses = historiaMeses(datos.meses, anio, datos.hoy)
    val metas = historiaMetas(datos, anio)
    val logros = historiaLogros(datos, anio)

    // Entre gastos e ingresos, igual que el medio favorito de la historia de anotaciones.
    val porcentajeQr = porcentajeDe(registros.count { it.medioPago == MedioPago.QR }, total)
    val ahorroMetas = metas?.totalAhorrado ?: BigDecimal.ZERO
    val personalidad = elegirPersonalidad(
        metasLogradas = datos.metasLogradas,
        mejorRacha = racha?.dias ?: 0,
        ahorroEnMetas = ahorroMetas,
        porcentajeQr = porcentajeQr,
        grupoTop = categorias?.top?.grupo,
    )

    val resumen = ResumenAnual(
        anio = anio,
        nombre = datos.nombre,
        moneda = datos.moneda,
        muyPoco = muyPoco,
        totalAnotaciones = total,
        diasAnotando = dias.size,
        anotaciones = if (muyPoco) null else anotaciones,
        racha = if (muyPoco) null else racha,
        categorias = if (muyPoco) null else categorias,
        meses = if (muyPoco) null else meses,
        metas = if (muyPoco) null else metas,
        logros = if (muyPoco) null else logros,
        personalidad = personalidad,
        fortalezas = emptyList(),
    )
    return resumen.copy(fortalezas = fortalezas(resumen, datos.metasLogradas, porcentajeQr))
}

// ------------------------------------------------------------------ Anotaciones

private fun historiaAnotaciones(registros: List<Registro>, diasConAnotacion: Int, datos: DatosResumen): HistoriaAnotaciones? {
    if (registros.isEmpty() || diasConAnotacion == 0) return null
    val conteo = registros.groupingBy { it.medioPago }.eachCount()
    // Si dos medios empatan, gana el que aparece primero en MedioPago (efectivo, QR...).
    val favorito = conteo.entries.sortedWith(compareByDescending<Map.Entry<MedioPago, Int>> { it.value }.thenBy { it.key.ordinal })
        .first()
    return HistoriaAnotaciones(
        total = registros.size,
        promedioPorDia = BigDecimal(registros.size).divide(BigDecimal(diasConAnotacion), 1, RoundingMode.HALF_UP),
        diasUsando = datos.diasUsando?.takeIf { it > 0 },
        nivel = datos.nivel,
        xp = datos.xp,
        medioFavorito = favorito.key,
        porcentajeMedio = porcentajeDe(favorito.value, registros.size),
    )
}

private fun porcentajeDe(parte: Int, total: Int): Int =
    if (total <= 0) 0 else BigDecimal(parte * 100).divide(BigDecimal(total), 0, RoundingMode.HALF_UP).toInt()

// ------------------------------------------------------------------ Racha

data class Racha(val dias: Int, val inicio: LocalDate, val fin: LocalDate)

/**
 * La secuencia más larga de días seguidos con al menos una anotación (cruza meses sin problema).
 * Si dos rachas empatan, se queda con la más reciente.
 */
fun mejorRacha(dias: List<LocalDate>): Racha? {
    val ordenados = dias.distinct().sorted()
    if (ordenados.isEmpty()) return null
    var mejor = Racha(1, ordenados.first(), ordenados.first())
    var inicio = ordenados.first()
    var largo = 1
    for (i in 1 until ordenados.size) {
        if (ordenados[i] == ordenados[i - 1].plusDays(1)) largo++ else {
            inicio = ordenados[i]
            largo = 1
        }
        if (largo >= mejor.dias) mejor = Racha(largo, inicio, ordenados[i])
    }
    return mejor
}

// ------------------------------------------------------------------ Categorías

/** Comida, transporte, diversión...: sale del ícono de la categoría o, si es propia, de su nombre. */
fun grupoDeCategoria(nombre: String, icono: String?): GrupoCategoria {
    when (icono) {
        "restaurant" -> return GrupoCategoria.COMIDA
        "bus" -> return GrupoCategoria.TRANSPORTE
        "home" -> return GrupoCategoria.CASA
        "health" -> return GrupoCategoria.SALUD
        "school" -> return GrupoCategoria.ESTUDIO
        "movie" -> return GrupoCategoria.DIVERSION
    }
    val texto = normalizarVoz(nombre)
    return when {
        listOf("comida", "aliment", "restaur", "almuerzo", "cafe", "snack", "antojo").any { it in texto } -> GrupoCategoria.COMIDA
        listOf("salida", "fiesta", "entreten", "cine", "juego", "diversion").any { it in texto } -> GrupoCategoria.DIVERSION
        listOf("transporte", "taxi", "micro", "gasolina").any { it in texto } -> GrupoCategoria.TRANSPORTE
        else -> GrupoCategoria.OTRA
    }
}

private fun historiaCategorias(registros: List<Registro>, categorias: List<Categoria>): HistoriaCategorias? {
    val gastos = registros.filter { it.tipo == TipoRegistro.GASTO && it.monto.signum() > 0 }
    if (gastos.isEmpty()) return null
    val porId = categorias.associateBy { it.id }
    val sumas = gastos.groupBy { it.categoriaId }
        .map { (id, lista) -> id to lista.fold(BigDecimal.ZERO) { suma, r -> suma + r.monto } }
        .sortedByDescending { it.second }
    val total = sumas.fold(BigDecimal.ZERO) { suma, par -> suma + par.second }

    val visibles = sumas.take(1 + CATEGORIAS_SIGUIENTES)
    val resto = sumas.drop(1 + CATEGORIAS_SIGUIENTES)
    val montoResto = resto.fold(BigDecimal.ZERO) { suma, par -> suma + par.second }
    val montos = visibles.map { it.second } + listOfNotNull(montoResto.takeIf { resto.isNotEmpty() })
    val porcentajes = porcentajesQueSuman100(montos)

    val filas = visibles.mapIndexed { i, (id, monto) ->
        val categoria = porId[id]
        val nombre = categoria?.nombre ?: ""
        CategoriaDelAnio(
            id = id,
            nombre = nombre,
            icono = categoria?.icono,
            color = categoria?.color,
            monto = monto,
            porcentaje = porcentajes[i],
            grupo = grupoDeCategoria(nombre, categoria?.icono),
        )
    }
    val otras = if (resto.isEmpty()) null else CategoriaDelAnio(
        id = null, nombre = "", icono = null, color = null, monto = montoResto, porcentaje = porcentajes.last(),
    )
    return HistoriaCategorias(total = total, top = filas.first(), siguientes = filas.drop(1), otras = otras)
}

/**
 * Porcentajes enteros que siempre suman 100 (método del mayor resto):
 * se redondea hacia abajo y el punto que falta va a quien más decimales perdió.
 */
fun porcentajesQueSuman100(montos: List<BigDecimal>): List<Int> {
    val total = montos.fold(BigDecimal.ZERO) { suma, m -> suma + m }
    if (montos.isEmpty() || total.signum() <= 0) return montos.map { 0 }
    val exactos = montos.map { it.multiply(BigDecimal(100)).divide(total, 6, RoundingMode.HALF_UP) }
    val enteros = exactos.map { it.setScale(0, RoundingMode.DOWN).toInt() }.toMutableList()
    val faltan = 100 - enteros.sum()
    exactos.indices
        .sortedByDescending { exactos[it] - BigDecimal(enteros[it]) }
        .take(faltan)
        .forEach { enteros[it]++ }
    return enteros
}

// ------------------------------------------------------------------ Meses

private fun historiaMeses(totales: List<TotalesMes>, anio: Int, hoy: LocalDate): HistoriaMeses? {
    val meses = totales
        .filter { it.mes.year == anio && it.cantidadRegistros > 0 }
        .sortedBy { it.mes }
        .map {
            MesDelAnio(
                mes = it.mes.withDayOfMonth(1),
                ingresos = it.totalIngresos,
                gastos = it.totalGastos,
                enCurso = it.mes.year == hoy.year && it.mes.monthValue == hoy.monthValue,
            )
        }
    if (meses.isEmpty()) return null
    val mejor = meses.filter { it.sobrante.signum() > 0 }.maxByOrNull { it.sobrante }
    val intenso = meses.maxBy { it.gastos }
    return HistoriaMeses(meses = meses, mejor = mejor, intenso = intenso)
}

// ------------------------------------------------------------------ Metas

private fun historiaMetas(datos: DatosResumen, anio: Int): HistoriaMetas? {
    val ahorros = datos.ahorros.filter { it.fecha.year == anio && it.monto.signum() > 0 }
    val total = ahorros.fold(BigDecimal.ZERO) { suma, a -> suma + a.monto }
    if (total.signum() <= 0 && datos.metasLogradas <= 0) return null

    val pasos = ahorros.groupBy { it.fecha.withDayOfMonth(1) }
        .map { (mes, lista) -> PasoDelCamino(mes, lista.fold(BigDecimal.ZERO) { suma, a -> suma + a.monto }) }
        .sortedBy { it.mes }
        .takeLast(MAX_PASOS_CAMINO)
    val lograda = datos.metas.filter { it.estado == EstadoMeta.COMPLETADA }.maxByOrNull { it.montoObjetivo }
    val enCurso = elegirMetaPrincipal(datos.metas)
    return HistoriaMetas(
        pasos = pasos,
        totalAhorrado = total,
        metasLogradas = datos.metasLogradas,
        metaLograda = lograda,
        metaEnCurso = enCurso,
        porcentajeEnCurso = enCurso?.let { (it.progreso * 100).toInt().coerceIn(0, 100) } ?: 0,
    )
}

// ------------------------------------------------------------------ Logros

private fun historiaLogros(datos: DatosResumen, anio: Int): HistoriaLogros? {
    val cumplidos = datos.desafios
        .filter { it.estado == EstadoDesafio.CUMPLIDO && it.fechaFin.year == anio }
        .sortedByDescending { it.fechaFin }
    val saldadas = datos.deudas.filter { d ->
        d.estado == EstadoDeuda.PAGADA && (d.fechaCancelacion ?: d.fechaInicio)?.year == anio
    }
    if (cumplidos.isEmpty() && saldadas.isEmpty()) return null
    val reciente = saldadas.maxByOrNull { it.fechaCancelacion ?: it.fechaInicio ?: LocalDate.MIN }
    return HistoriaLogros(
        desafiosCumplidos = cumplidos.size,
        xpDesafios = cumplidos.sumOf { it.xpRecompensa },
        titulos = cumplidos.map { it.titulo }.distinct().take(3),
        deudasSaldadas = saldadas.size,
        contraparte = reciente?.contraparte,
        cobrada = reciente?.tipo == TipoDeuda.ME_DEBEN,
    )
}

// ------------------------------------------------------------------ Personalidad

/** La primera que se cumpla, en este orden. */
fun elegirPersonalidad(
    metasLogradas: Int,
    mejorRacha: Int,
    ahorroEnMetas: BigDecimal,
    porcentajeQr: Int,
    grupoTop: GrupoCategoria?,
): Personalidad = when {
    metasLogradas >= 2 -> Personalidad.CAZADOR_DE_METAS
    mejorRacha >= 7 && ahorroEnMetas.signum() > 0 -> Personalidad.AHORRADOR_CONSTANTE
    porcentajeQr >= 50 -> Personalidad.REY_DEL_QR
    grupoTop == GrupoCategoria.COMIDA || grupoTop == GrupoCategoria.DIVERSION -> Personalidad.ANTOJADIZO
    else -> Personalidad.PRINCIPIANTE_VALIENTE
}

/** Hasta 3 fortalezas, todas con datos reales y en orden de lo más llamativo. */
private fun fortalezas(resumen: ResumenAnual, metasLogradas: Int, porcentajeQr: Int): List<Fortaleza> = buildList {
    resumen.racha?.let { add(Fortaleza(TipoFortaleza.RACHA, cantidad = it.dias)) }
    if (metasLogradas > 0) add(Fortaleza(TipoFortaleza.METAS, cantidad = metasLogradas))
    if (porcentajeQr >= 50) add(Fortaleza(TipoFortaleza.FAN_QR, cantidad = porcentajeQr))
    resumen.metas?.totalAhorrado?.takeIf { it.signum() > 0 }?.let { add(Fortaleza(TipoFortaleza.AHORRO, monto = it)) }
    resumen.logros?.desafiosCumplidos?.takeIf { it > 0 }?.let { add(Fortaleza(TipoFortaleza.RETOS, cantidad = it)) }
    resumen.logros?.deudasSaldadas?.takeIf { it > 0 }?.let { add(Fortaleza(TipoFortaleza.DEUDAS, cantidad = it)) }
    resumen.meses?.mejor?.let { add(Fortaleza(TipoFortaleza.MEJOR_MES, mes = it.mes)) }
    if (resumen.totalAnotaciones > 0) add(Fortaleza(TipoFortaleza.ANOTACIONES, cantidad = resumen.totalAnotaciones))
}.take(3)
