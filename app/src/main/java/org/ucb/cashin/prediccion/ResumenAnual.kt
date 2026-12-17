package org.ucb.cashin.prediccion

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
import org.ucb.cashin.model.Perfil
import org.ucb.cashin.model.Registro
import org.ucb.cashin.model.RegistroPlanificado
import org.ucb.cashin.model.ResumenDeuda
import org.ucb.cashin.model.TipoDeuda
import org.ucb.cashin.model.TipoRegistro
import org.ucb.cashin.model.TotalesMes
import org.ucb.cashin.util.ZONA_BOLIVIA
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.ChronoUnit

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

/** Cuántos retos cumplidos se nombran en la historia de logros. */
private const val MAX_RETOS_LOGROS = 5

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
    /** Perfil.creadoEn: cuándo se unió a Cashin; null si no se pudo leer. */
    val creadoEn: Instant? = null,
    /** Pagos e ingresos planificados vigentes (PlanificadoRepository.listar()). */
    val planificados: List<RegistroPlanificado> = emptyList(),
    /** Ahorros y retiros de la meta en curso, para estimarla como en Metas. */
    val aportesMetaEnCurso: List<AporteMeta> = emptyList(),
    /** Gasto fijo y recortable por categoría, como lo arma Metas; null si no se pudo leer. */
    val desglose: DesgloseGastos? = null,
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
    /** Anotaciones por cada día de [diasUsando] (o por cada día con anotaciones, si no se pudo leer). */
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

/** Nivel y XP con la misma regla que Perfil (XP_POR_NIVEL por nivel). */
data class NivelCuenta(val nivel: Int, val xp: Int, val progreso: Float, val xpFaltante: Int) {
    val siguiente: Int get() = nivel + 1
}

/** Nivel = xp / XP_POR_NIVEL + 1, como Perfil.nivel; lo que falta, como en Perfil e Inicio. */
fun nivelDe(xp: Int): NivelCuenta {
    val porNivel = Perfil.XP_POR_NIVEL
    val enNivel = xp.coerceAtLeast(0) % porNivel
    return NivelCuenta(
        nivel = xp.coerceAtLeast(0) / porNivel + 1,
        xp = xp,
        progreso = enNivel / porNivel.toFloat(),
        xpFaltante = porNivel - enNivel,
    )
}

data class HistoriaLogros(
    val desafiosCumplidos: Int,
    /** XP que dieron esos desafíos. */
    val xpDesafios: Int,
    /** Hasta 5 títulos, del más reciente al más antiguo. */
    val titulos: List<String>,
    val deudasSaldadas: Int,
    /** A quién se le terminó de pagar (o quién terminó de pagar) más recientemente. */
    val contraparte: String?,
    /** La más reciente era una deuda que le debían (ya le pagaron), no una que debía. */
    val cobrada: Boolean = false,
    /** Nivel y XP de la cuenta, para la tarjeta "Tu nivel". */
    val nivel: NivelCuenta = nivelDe(0),
)

/** Mañana de 5 a 12, tarde de 12 a 19 y noche de 19 a 5 (hora de Bolivia). */
enum class MomentoDia { MANANA, TARDE, NOCHE }

data class HistoriaMomento(
    val momento: MomentoDia,
    /** Qué parte de las anotaciones del año cayó en ese momento. */
    val porcentaje: Int,
    /** Gasto del año por día de la semana, de lunes a domingo (siempre 7). */
    val gastoPorDia: List<BigDecimal>,
    /** El día de la semana con más gasto; null si no hubo gastos. */
    val diaMasGasto: DayOfWeek?,
) {
    val montoDiaMasGasto: BigDecimal
        get() = diaMasGasto?.let { gastoPorDia[it.value - 1] } ?: BigDecimal.ZERO
}

/** Lo justo de una categoría para nombrarla y pintarla. */
data class CategoriaCorta(val id: String, val nombre: String, val icono: String?, val color: String?)

data class GastoRecord(
    val monto: BigDecimal,
    val categoria: CategoriaCorta,
    val nota: String?,
    val fecha: LocalDate,
)

data class HistoriaRecords(
    val mayor: GastoRecord,
    /** null si hubo un solo gasto (sería el mismo que el mayor). */
    val menor: GastoRecord?,
    val diaMayor: LocalDate,
    val montoDiaMayor: BigDecimal,
    /** Cuántos gastos se anotaron ese día. */
    val gastosDiaMayor: Int = 1,
    /** Qué parte de todo lo gastado en la categoría del récord fue ese gasto. */
    val porcentajeCategoria: Int = 0,
    /** Total de gastos del año ÷ cantidad de gastos. */
    val promedioGasto: BigDecimal = BigDecimal.ZERO,
    val cantidadGastos: Int = 0,
) {
    /** Cuántas veces el promedio es el récord (redondeado). */
    val vecesPromedio: Int
        get() = if (promedioGasto.signum() <= 0) 0 else mayor.monto.divide(promedioGasto, 0, RoundingMode.HALF_UP).toInt()

    /** El día de más gasto solo cuenta algo nuevo si no es el mismo gasto récord solo. */
    val diaDistintoAlRecord: Boolean
        get() = gastosDiaMayor > 1 || montoDiaMayor.compareTo(mayor.monto) != 0
}

data class PagosFijos(
    val cantidad: Int,
    /** Lo que suman al mes (montoMensual de GastosFijos). */
    val mensual: BigDecimal,
    val mayorNombre: String,
    val mayorMensual: BigDecimal,
)

data class HistoriaIngresos(
    val total: BigDecimal,
    /** La categoría de ingreso que más aportó, con su porcentaje. */
    val fuente: CategoriaDelAnio,
    /** De cada 100 que entraron, cuánto sobró (nunca negativo). */
    val ahorroPorCien: Int,
    /** Gastó más de lo que entró en el año. */
    val gastoMasDeLoQueEntro: Boolean,
    /** null si no tiene pagos fijos activos. */
    val pagosFijos: PagosFijos?,
)

/** Las 7 secciones de Cashin que cuenta "Así usaste Cashin". */
enum class Seccion { ANOTAR, METAS, DESAFIOS, DEUDAS, PAGOS_FIJOS, CATEGORIAS_PROPIAS, RACHA_XP }

/**
 * [cantidad] 0 = no la usó. [extra] solo lo usa Pagos fijos: los ingresos fijos, que se cuentan
 * aparte para que [cantidad] sea lo mismo que la tarjeta de pagos fijos y la personalidad.
 */
data class UsoSeccion(val seccion: Seccion, val cantidad: Int, val extra: Int = 0) {
    val usada: Boolean get() = cantidad > 0 || extra > 0
}

data class HistoriaUso(val secciones: List<UsoSeccion>) {
    val usadas: Int get() = secciones.count { it.usada }
}

data class MetaFutura(
    val nombre: String,
    /** Cuándo la cumpliría al ritmo actual (estimarMeta). */
    val fecha: LocalDate,
    /** Lo que el motor ve recortable por mes; null si no hay un recorte que valga la pena. */
    val ahorroExtra: BigDecimal?,
    /** Cuántas semanas antes llegaría ahorrando [ahorroExtra] más; null si no cambia nada. */
    val semanasAntes: Int?,
    /** Lo ya ahorrado, de 0 a 100 (como en el camino de metas). */
    val porcentaje: Int = 0,
    /** Lo que falta para cumplirla. */
    val faltante: BigDecimal = BigDecimal.ZERO,
)

data class HistoriaFuturo(
    /** Primer día del mes pronosticado (enero si se ve en diciembre o en enero). */
    val mes: LocalDate,
    val pronostico: Pronostico,
    val meta: MetaFutura?,
)

enum class Personalidad {
    CAZADOR_DE_METAS, AHORRADOR_CONSTANTE, PLANIFICADOR, REY_DEL_QR, NOCTAMBULO, ANTOJADIZO, PRINCIPIANTE_VALIENTE,
}

enum class TipoFortaleza {
    RACHA, METAS, FAN_QR, ANOTACIONES, AHORRO, RETOS, DEUDAS, MEJOR_MES, NOCTAMBULO, PAGOS_FIJOS, TASA_AHORRO,
}

/** Una píldora de la historia de personalidad, siempre con un dato real. */
data class Fortaleza(
    val tipo: TipoFortaleza,
    val cantidad: Int = 0,
    val monto: BigDecimal = BigDecimal.ZERO,
    val mes: LocalDate? = null,
)

/** Las historias en el orden en que se ven. */
enum class Historia {
    INTRO, ANOTACIONES, MOMENTO, RACHA, CATEGORIAS, RECORDS, MESES, INGRESOS, METAS, LOGROS, USO, FUTURO,
    PERSONALIDAD, COMPARTIR, MUY_POCO,
}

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
    /** "Te uniste a Cashin el …": Perfil.creadoEn o, si no hay, la primera anotación del año. */
    val unidoEl: LocalDate? = null,
    val momento: HistoriaMomento? = null,
    val records: HistoriaRecords? = null,
    val ingresos: HistoriaIngresos? = null,
    val uso: HistoriaUso? = null,
    val futuro: HistoriaFuturo? = null,
) {
    /** Las historias que se van a ver: las que no tienen datos se saltan. */
    val historias: List<Historia>
        get() = if (muyPoco) {
            listOf(Historia.MUY_POCO)
        } else {
            buildList {
                add(Historia.INTRO)
                if (anotaciones != null) add(Historia.ANOTACIONES)
                if (momento != null) add(Historia.MOMENTO)
                if (racha != null) add(Historia.RACHA)
                if (categorias != null) add(Historia.CATEGORIAS)
                if (records != null) add(Historia.RECORDS)
                if (meses != null) add(Historia.MESES)
                if (ingresos != null) add(Historia.INGRESOS)
                if (metas != null) add(Historia.METAS)
                if (logros != null) add(Historia.LOGROS)
                if (uso != null) add(Historia.USO)
                if (futuro != null) add(Historia.FUTURO)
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
    val momento = historiaMomento(registros, datos.zona)
    val records = historiaRecords(registros, datos.categorias, datos.zona)
    val pagosFijos = pagosFijos(datos.planificados)
    val ingresos = historiaIngresos(registros, datos.categorias, pagosFijos)
    val uso = historiaUso(datos, registros.size, anio, pagosFijos?.cantidad ?: 0)
    val futuro = historiaFuturo(datos)

    // Entre gastos e ingresos, igual que el medio favorito de la historia de anotaciones.
    val porcentajeQr = porcentajeDe(registros.count { it.medioPago == MedioPago.QR }, total)
    val porcentajeNoche = porcentajeDe(registros.count { momentoDe(it.fechaHora, datos.zona) == MomentoDia.NOCHE }, total)
    val tasaAhorro = ingresos?.takeUnless { it.gastoMasDeLoQueEntro }?.ahorroPorCien
    val ahorroMetas = metas?.totalAhorrado ?: BigDecimal.ZERO
    val personalidad = elegirPersonalidad(
        metasLogradas = datos.metasLogradas,
        mejorRacha = racha?.dias ?: 0,
        ahorroEnMetas = ahorroMetas,
        porcentajeQr = porcentajeQr,
        grupoTop = categorias?.top?.grupo,
        pagosFijos = pagosFijos?.cantidad ?: 0,
        tasaAhorro = tasaAhorro,
        porcentajeNoche = porcentajeNoche,
    )
    val unidoEl = datos.creadoEn?.atZone(datos.zona)?.toLocalDate() ?: dias.firstOrNull()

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
        unidoEl = unidoEl,
        momento = if (muyPoco) null else momento,
        records = if (muyPoco) null else records,
        ingresos = if (muyPoco) null else ingresos,
        uso = if (muyPoco) null else uso,
        futuro = if (muyPoco) null else futuro,
    )
    val extras = FortalezasExtra(porcentajeNoche = porcentajeNoche, pagosFijos = pagosFijos?.cantidad ?: 0, tasaAhorro = tasaAhorro)
    return resumen.copy(fortalezas = fortalezas(resumen, datos.metasLogradas, porcentajeQr, extras))
}

// ------------------------------------------------------------------ Anotaciones

private fun historiaAnotaciones(registros: List<Registro>, diasConAnotacion: Int, datos: DatosResumen): HistoriaAnotaciones? {
    if (registros.isEmpty() || diasConAnotacion == 0) return null
    val diasUsando = datos.diasUsando?.takeIf { it > 0 }
    val conteo = registros.groupingBy { it.medioPago }.eachCount()
    // Si dos medios empatan, gana el que aparece primero en MedioPago (efectivo, QR...).
    val favorito = conteo.entries.sortedWith(compareByDescending<Map.Entry<MedioPago, Int>> { it.value }.thenBy { it.key.ordinal })
        .first()
    return HistoriaAnotaciones(
        total = registros.size,
        // Los mismos días que muestra la tarjeta "días usando Cashin"; si no se pudieron leer, los días con anotaciones.
        promedioPorDia = BigDecimal(registros.size).divide(BigDecimal(diasUsando ?: diasConAnotacion), 1, RoundingMode.HALF_UP),
        diasUsando = diasUsando,
        nivel = datos.nivel,
        xp = datos.xp,
        medioFavorito = favorito.key,
        porcentajeMedio = porcentajeDe(favorito.value, registros.size),
    )
}

/** Cómo se dice el promedio por día: "Casi 3", "Unas 2" o "1" anotaciones por día. */
enum class FormaPromedio { CASI, UNAS, EXACTO }

data class PromedioNatural(val forma: FormaPromedio, val cantidad: Int)

/** 2,8 → Casi 3; 2,3 → Unas 2; 2,0 → 2; 1,2 → 1 (con un solo dígito, "unas 1" no suena natural). */
fun promedioNatural(promedio: BigDecimal): PromedioNatural {
    val entero = promedio.setScale(0, RoundingMode.DOWN).toInt()
    val decimales = promedio.subtract(BigDecimal(entero))
    return when {
        decimales >= BigDecimal("0.5") -> PromedioNatural(FormaPromedio.CASI, entero + 1)
        decimales.signum() == 0 || entero <= 1 -> PromedioNatural(FormaPromedio.EXACTO, entero)
        else -> PromedioNatural(FormaPromedio.UNAS, entero)
    }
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
        titulos = cumplidos.map { it.titulo }.distinct().take(MAX_RETOS_LOGROS),
        deudasSaldadas = saldadas.size,
        contraparte = reciente?.contraparte,
        cobrada = reciente?.tipo == TipoDeuda.ME_DEBEN,
        nivel = nivelDe(datos.xp),
    )
}

// ------------------------------------------------------------------ Tu momento favorito

/** El momento del día de una hora (0 a 23): mañana de 5 a 12, tarde de 12 a 19, noche de 19 a 5. */
fun momentoDelDia(hora: Int): MomentoDia = when (hora) {
    in 5..11 -> MomentoDia.MANANA
    in 12..18 -> MomentoDia.TARDE
    else -> MomentoDia.NOCHE
}

/** El momento del día de una anotación, en la hora de [zona] (Bolivia). */
fun momentoDe(instante: Instant, zona: ZoneId = ZONA_BOLIVIA): MomentoDia = momentoDelDia(instante.atZone(zona).hour)

private fun historiaMomento(registros: List<Registro>, zona: ZoneId): HistoriaMomento? {
    if (registros.isEmpty()) return null
    val conteo = registros.groupingBy { momentoDe(it.fechaHora, zona) }.eachCount()
    // Si empatan, gana el que va primero en el día.
    val favorito = MomentoDia.entries.maxBy { conteo[it] ?: 0 }
    val gastoPorDia = gastoPorDiaDeLaSemana(registros, zona)
    return HistoriaMomento(
        momento = favorito,
        porcentaje = porcentajeDe(conteo[favorito] ?: 0, registros.size),
        gastoPorDia = gastoPorDia,
        diaMasGasto = diaDeMasGasto(gastoPorDia),
    )
}

/** Suma de los gastos de cada día de la semana, de lunes (0) a domingo (6), en hora de Bolivia. */
fun gastoPorDiaDeLaSemana(registros: List<Registro>, zona: ZoneId = ZONA_BOLIVIA): List<BigDecimal> {
    val sumas = MutableList(7) { BigDecimal.ZERO }
    registros.filter { it.tipo == TipoRegistro.GASTO && it.monto.signum() > 0 }.forEach {
        val dia = it.fechaHora.atZone(zona).dayOfWeek.value - 1
        sumas[dia] = sumas[dia] + it.monto
    }
    return sumas
}

/** El día con más gasto; si empatan, el primero de la semana. Null si no hubo gastos. */
fun diaDeMasGasto(gastoPorDia: List<BigDecimal>): DayOfWeek? {
    val maximo = gastoPorDia.maxOrNull() ?: return null
    if (maximo.signum() <= 0) return null
    return DayOfWeek.of(gastoPorDia.indexOfFirst { it.compareTo(maximo) == 0 } + 1)
}

// ------------------------------------------------------------------ Tus récords

private fun historiaRecords(registros: List<Registro>, categorias: List<Categoria>, zona: ZoneId): HistoriaRecords? {
    val gastos = registros.filter { it.tipo == TipoRegistro.GASTO && it.monto.signum() > 0 }
    if (gastos.isEmpty()) return null
    val porId = categorias.associateBy { it.id }
    fun record(r: Registro): GastoRecord {
        val categoria = porId[r.categoriaId]
        return GastoRecord(
            monto = r.monto,
            categoria = CategoriaCorta(r.categoriaId, categoria?.nombre.orEmpty(), categoria?.icono, categoria?.color),
            nota = r.nota?.trim()?.takeIf { it.isNotEmpty() },
            fecha = r.fechaHora.atZone(zona).toLocalDate(),
        )
    }
    // Si empatan, el mayor es el más reciente y el menor también.
    val mayor = gastos.maxWith(compareBy<Registro> { it.monto }.thenBy { it.fechaHora })
    val menor = gastos.minWith(compareBy<Registro> { it.monto }.thenByDescending { it.fechaHora })
    val porDia = gastos.groupBy { it.fechaHora.atZone(zona).toLocalDate() }
        .map { (dia, lista) -> dia to lista.fold(BigDecimal.ZERO) { suma, r -> suma + r.monto } }
    val diaMayor = porDia.maxWith(compareBy<Pair<LocalDate, BigDecimal>> { it.second }.thenBy { it.first })
    val total = gastos.fold(BigDecimal.ZERO) { suma, r -> suma + r.monto }
    val totalCategoria = gastos.filter { it.categoriaId == mayor.categoriaId }.fold(BigDecimal.ZERO) { suma, r -> suma + r.monto }
    return HistoriaRecords(
        mayor = record(mayor),
        // Con un solo gasto, o si todos costaron lo mismo, no hay "más pequeño" que contar.
        menor = record(menor).takeIf { menor.monto.compareTo(mayor.monto) != 0 },
        diaMayor = diaMayor.first,
        montoDiaMayor = diaMayor.second,
        gastosDiaMayor = gastos.count { it.fechaHora.atZone(zona).toLocalDate() == diaMayor.first },
        porcentajeCategoria = mayor.monto.multiply(BigDecimal(100)).divide(totalCategoria, 0, RoundingMode.HALF_UP).toInt(),
        promedioGasto = total.divide(BigDecimal(gastos.size), 2, RoundingMode.HALF_UP),
        cantidadGastos = gastos.size,
    )
}

// ------------------------------------------------------------------ Ingresos y pagos fijos

/** Los pagos fijos activos (gastos que se repiten), con lo que suman al mes. Null si no hay. */
fun pagosFijos(planificados: List<RegistroPlanificado>): PagosFijos? {
    val mensuales = planificados.mapNotNull { p -> p.montoMensual()?.let { p to it } }
    if (mensuales.isEmpty()) return null
    val mayor = mensuales.maxBy { it.second }
    return PagosFijos(
        cantidad = mensuales.size,
        mensual = mensuales.fold(BigDecimal.ZERO) { suma, par -> suma + par.second },
        mayorNombre = mayor.first.nombre,
        mayorMensual = mayor.second,
    )
}

/** Ingresos activos que se repiten (como el sueldo): el mismo criterio que montoMensual() para los gastos. */
fun ingresosFijos(planificados: List<RegistroPlanificado>): Int = planificados.count {
    it.tipo == TipoRegistro.INGRESO && it.estado == EstadoPlanificado.ACTIVO && it.frecuencia != Frecuencia.UNICA
}

/**
 * De cada 100 que entraron, cuánto sobró: (ingresos − gastos) ÷ ingresos, redondeado hacia abajo
 * para no prometer de más. Null si no entró nada; nunca negativo (ver [HistoriaIngresos.gastoMasDeLoQueEntro]).
 */
fun ahorroPorCadaCien(ingresos: BigDecimal, gastos: BigDecimal): Int? {
    if (ingresos.signum() <= 0) return null
    val sobrante = ingresos - gastos
    if (sobrante.signum() <= 0) return 0
    return sobrante.multiply(BigDecimal(100)).divide(ingresos, 0, RoundingMode.DOWN).toInt()
}

private fun historiaIngresos(
    registros: List<Registro>,
    categorias: List<Categoria>,
    pagosFijos: PagosFijos?,
): HistoriaIngresos? {
    val ingresos = registros.filter { it.tipo == TipoRegistro.INGRESO && it.monto.signum() > 0 }
    if (ingresos.isEmpty()) return null
    val total = ingresos.fold(BigDecimal.ZERO) { suma, r -> suma + r.monto }
    val gastos = registros.filter { it.tipo == TipoRegistro.GASTO && it.monto.signum() > 0 }
        .fold(BigDecimal.ZERO) { suma, r -> suma + r.monto }
    val sumas = ingresos.groupBy { it.categoriaId }
        .map { (id, lista) -> id to lista.fold(BigDecimal.ZERO) { suma, r -> suma + r.monto } }
        .sortedByDescending { it.second }
    val porcentajes = porcentajesQueSuman100(sumas.map { it.second })
    val (idTop, montoTop) = sumas.first()
    val categoria = categorias.find { it.id == idTop }
    val nombre = categoria?.nombre.orEmpty()
    return HistoriaIngresos(
        total = total,
        fuente = CategoriaDelAnio(
            id = idTop,
            nombre = nombre,
            icono = categoria?.icono,
            color = categoria?.color,
            monto = montoTop,
            porcentaje = porcentajes.first(),
            grupo = grupoDeCategoria(nombre, categoria?.icono),
        ),
        ahorroPorCien = ahorroPorCadaCien(total, gastos) ?: 0,
        gastoMasDeLoQueEntro = gastos > total,
        pagosFijos = pagosFijos,
    )
}

// ------------------------------------------------------------------ Así usaste Cashin

/** Qué secciones de Cashin usó en el año y cuánto. Siempre hay al menos una: anotar. */
private fun historiaUso(datos: DatosResumen, totalAnotaciones: Int, anio: Int, pagosFijos: Int): HistoriaUso {
    val desafios = datos.desafios.count { it.estado == EstadoDesafio.CUMPLIDO && it.fechaFin.year == anio }
    return HistoriaUso(
        listOf(
            UsoSeccion(Seccion.ANOTAR, totalAnotaciones),
            UsoSeccion(Seccion.METAS, maxOf(datos.metas.size, datos.metasLogradas)),
            UsoSeccion(Seccion.DESAFIOS, desafios),
            UsoSeccion(Seccion.DEUDAS, datos.deudas.size),
            // Los mismos que la tarjeta de pagos fijos; los ingresos fijos van aparte.
            UsoSeccion(Seccion.PAGOS_FIJOS, pagosFijos, extra = ingresosFijos(datos.planificados)),
            UsoSeccion(Seccion.CATEGORIAS_PROPIAS, datos.categorias.count { it.usuarioId != null }),
            // La racha y el XP van juntos: se cuenta el XP que ganó.
            UsoSeccion(Seccion.RACHA_XP, datos.xp),
        ),
    )
}

// ------------------------------------------------------------------ Lo que viene

/** El mismo mínimo que usa el detalle de la meta para sugerir un recorte. */
private val RECORTE_MINIMO = BigDecimal.TEN

/**
 * Con el mismo motor de la app: el gasto del mes que viene (enero si se ve en diciembre o en enero)
 * y, si hay meta en curso, cuándo se cumpliría (estimarMeta, como en Metas).
 * Null si el motor no tiene datos (SIN_DATOS): no se inventa nada.
 */
private fun historiaFuturo(datos: DatosResumen): HistoriaFuturo? {
    val hoy = datos.hoy
    val serieGastos = construirSerie(datos.meses, hoy) { it.totalGastos }
    val delMes = pronosticarSiguienteMes(serieGastos)
    val (mes, pronostico) = if (hoy.monthValue == 1) {
        // En enero, el mes que viene ya empezó: es el que sigue a la serie de meses completos.
        hoy.withDayOfMonth(1) to delMes
    } else {
        val actual = YearMonth.from(hoy)
        val gastoActual = datos.meses.filter { YearMonth.from(it.mes) == actual }
            .fold(BigDecimal.ZERO) { suma, m -> suma + m.totalGastos }
        val proyeccion = proyectarMesActual(gastoActual, hoy, delMes)
        hoy.withDayOfMonth(1).plusMonths(1) to pronosticarProximoMes(serieGastos, proyeccion, hoy)
    }
    if (pronostico.confianza == Confianza.SIN_DATOS) return null
    return HistoriaFuturo(mes = mes, pronostico = pronostico, meta = metaFutura(datos, delMes))
}

private fun metaFutura(datos: DatosResumen, pronosticoGastos: Pronostico): MetaFutura? {
    val meta = elegirMetaPrincipal(datos.metas) ?: return null
    val ingresos = pronosticarSiguienteMes(construirSerie(datos.meses, datos.hoy) { it.totalIngresos })
    val estimacion = estimarMeta(meta, datos.aportesMetaEnCurso, ingresos, pronosticoGastos, datos.hoy, datos.desglose)
    val fecha = estimacion.fechaEstimada?.takeIf { !estimacion.alcanzada } ?: return null

    // "Si ahorras Bs X más": X es lo que el motor ve recortable (como en el detalle de la meta).
    val extra = datos.desglose?.porCategoria?.maxOfOrNull { it.recortable }?.takeIf { it >= RECORTE_MINIMO }
    val semanas = extra?.let {
        val meses = estimacion.faltante.divide(estimacion.ahorroMensual + it, 0, RoundingMode.CEILING).toLong()
        ChronoUnit.WEEKS.between(datos.hoy.plusMonths(meses), fecha).toInt()
    }?.takeIf { it >= 1 }
    return MetaFutura(
        nombre = meta.nombre,
        fecha = fecha,
        ahorroExtra = extra?.takeIf { semanas != null },
        semanasAntes = semanas,
        porcentaje = (meta.progreso * 100).toInt().coerceIn(0, 100),
        faltante = estimacion.faltante,
    )
}

// ------------------------------------------------------------------ Personalidad

private const val METAS_CAZADOR = 2
private const val RACHA_AHORRADOR = 7
private const val PAGOS_PLANIFICADOR = 3
private const val TASA_PLANIFICADOR = 10
private const val PORCENTAJE_QR = 50
private const val PORCENTAJE_NOCHE = 50

/** La primera que se cumpla, en este orden. */
fun elegirPersonalidad(
    metasLogradas: Int,
    mejorRacha: Int,
    ahorroEnMetas: BigDecimal,
    porcentajeQr: Int,
    grupoTop: GrupoCategoria?,
    pagosFijos: Int = 0,
    /** De cada 100 que entraron, cuánto sobró; null si no hubo ingresos o gastó más de lo que entró. */
    tasaAhorro: Int? = null,
    porcentajeNoche: Int = 0,
): Personalidad = when {
    metasLogradas >= METAS_CAZADOR -> Personalidad.CAZADOR_DE_METAS
    mejorRacha >= RACHA_AHORRADOR && ahorroEnMetas.signum() > 0 -> Personalidad.AHORRADOR_CONSTANTE
    pagosFijos >= PAGOS_PLANIFICADOR && (tasaAhorro ?: 0) >= TASA_PLANIFICADOR -> Personalidad.PLANIFICADOR
    porcentajeQr >= PORCENTAJE_QR -> Personalidad.REY_DEL_QR
    porcentajeNoche >= PORCENTAJE_NOCHE -> Personalidad.NOCTAMBULO
    grupoTop == GrupoCategoria.COMIDA || grupoTop == GrupoCategoria.DIVERSION -> Personalidad.ANTOJADIZO
    else -> Personalidad.PRINCIPIANTE_VALIENTE
}

/** Los datos de las fortalezas nuevas, que no están en las historias. */
private data class FortalezasExtra(val porcentajeNoche: Int, val pagosFijos: Int, val tasaAhorro: Int?)

/** Las fortalezas que explican cada personalidad: van primero. */
private fun Personalidad.fortalezasPropias(): Set<TipoFortaleza> = when (this) {
    Personalidad.CAZADOR_DE_METAS -> setOf(TipoFortaleza.METAS)
    Personalidad.AHORRADOR_CONSTANTE -> setOf(TipoFortaleza.RACHA, TipoFortaleza.AHORRO)
    Personalidad.PLANIFICADOR -> setOf(TipoFortaleza.PAGOS_FIJOS, TipoFortaleza.TASA_AHORRO)
    Personalidad.REY_DEL_QR -> setOf(TipoFortaleza.FAN_QR)
    Personalidad.NOCTAMBULO -> setOf(TipoFortaleza.NOCTAMBULO)
    Personalidad.ANTOJADIZO, Personalidad.PRINCIPIANTE_VALIENTE -> emptySet()
}

/** Hasta 3 fortalezas, todas con datos reales: primero las de su personalidad, luego lo más llamativo. */
private fun fortalezas(
    resumen: ResumenAnual,
    metasLogradas: Int,
    porcentajeQr: Int,
    extras: FortalezasExtra,
): List<Fortaleza> = buildList {
    resumen.racha?.let { add(Fortaleza(TipoFortaleza.RACHA, cantidad = it.dias)) }
    if (metasLogradas > 0) add(Fortaleza(TipoFortaleza.METAS, cantidad = metasLogradas))
    if (porcentajeQr >= PORCENTAJE_QR) add(Fortaleza(TipoFortaleza.FAN_QR, cantidad = porcentajeQr))
    if (extras.porcentajeNoche >= PORCENTAJE_NOCHE) add(Fortaleza(TipoFortaleza.NOCTAMBULO, cantidad = extras.porcentajeNoche))
    extras.tasaAhorro?.takeIf { it >= TASA_PLANIFICADOR }?.let { add(Fortaleza(TipoFortaleza.TASA_AHORRO, cantidad = it)) }
    if (extras.pagosFijos > 0) add(Fortaleza(TipoFortaleza.PAGOS_FIJOS, cantidad = extras.pagosFijos))
    resumen.metas?.totalAhorrado?.takeIf { it.signum() > 0 }?.let { add(Fortaleza(TipoFortaleza.AHORRO, monto = it)) }
    resumen.logros?.desafiosCumplidos?.takeIf { it > 0 }?.let { add(Fortaleza(TipoFortaleza.RETOS, cantidad = it)) }
    resumen.logros?.deudasSaldadas?.takeIf { it > 0 }?.let { add(Fortaleza(TipoFortaleza.DEUDAS, cantidad = it)) }
    resumen.meses?.mejor?.let { add(Fortaleza(TipoFortaleza.MEJOR_MES, mes = it.mes)) }
    if (resumen.totalAnotaciones > 0) add(Fortaleza(TipoFortaleza.ANOTACIONES, cantidad = resumen.totalAnotaciones))
}.let { lista ->
    val propias = resumen.personalidad.fortalezasPropias()
    lista.sortedByDescending { it.tipo in propias }
}.take(3)
