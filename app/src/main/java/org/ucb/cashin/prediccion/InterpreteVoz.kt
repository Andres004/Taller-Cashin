package org.ucb.cashin.prediccion

import org.ucb.cashin.model.Categoria
import org.ucb.cashin.model.MedioPago
import org.ucb.cashin.model.TipoRegistro
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.Normalizer

/**
 * Lo que se entendió de una frase dictada ("gasté 25 bolivianos en almuerzo con QR").
 * Solo sirve para LLENAR el formulario de Anotar: nunca se guarda nada sin que el usuario toque Guardar.
 */
data class ResultadoVoz(
    /** La frase tal como llegó del reconocedor. */
    val frase: String,
    /** El tipo reconocido o, si no se supo, el que ya estaba seleccionado. */
    val tipo: TipoRegistro,
    /** true si el tipo salió de la frase (por un verbo o por la categoría). */
    val tipoReconocido: Boolean,
    /** null si no se escuchó ningún monto mayor a cero. */
    val monto: BigDecimal?,
    /** null si ninguna categoría del usuario coincide. */
    val categoriaId: String?,
    /** Nombre de la categoría elegida, para que Cashi lo diga. */
    val categoriaNombre: String?,
    val medioPago: MedioPago?,
    /** Lo que sobra de la frase (ej. "almuerzo"); vacío si no queda nada. Máximo [MAX_NOTA_VOZ]. */
    val nota: String,
) {
    /** false si de la frase no se pudo sacar ningún dato ("hola cashi"). */
    val entendioAlgo: Boolean
        get() = tipoReconocido || monto != null || categoriaId != null || medioPago != null
}

const val MAX_NOTA_VOZ = 200

/**
 * Convierte una frase dictada en los datos del formulario de Anotar.
 *
 * 1. Tipo: por verbo ("gasté", "me pagaron"…). Si no hay verbo, el de la categoría reconocida;
 *    si tampoco, [tipoActual].
 * 2. Medio de pago: "con QR", "con tarjeta", "en efectivo", "por transferencia".
 * 3. Monto: en cifras ("25", "25,50", "25.50", "3.000") o en palabras ("mil quinientos"),
 *    con "con" para los centavos ("25 con 50"). Si hay varios números gana el que va junto
 *    a la moneda; si no, el primero después del verbo; si no, el primero.
 * 4. Categoría: una categoría propia nombrada en la frase gana; luego cualquier categoría
 *    nombrada; luego palabras clave (almuerzo → Alimentación). Solo categorías no archivadas.
 * 5. Nota: lo que queda sin el monto, la moneda, el verbo ni el medio de pago.
 */
fun interpretarVoz(
    frase: String,
    tipoActual: TipoRegistro,
    categorias: List<Categoria>,
): ResultadoVoz {
    val originales = PATRON_PALABRA.findAll(frase).map { it.value }.toList()
    val palabras = originales.map(::normalizarVoz)
    val usadas = BooleanArray(palabras.size)

    val verbo = buscarTipo(palabras, usadas)
    val tipoVerbo = verbo?.first
    val medio = buscarMedio(palabras, usadas)
    val monto = buscarMonto(palabras, usadas, inicioVerbo = verbo?.second ?: -1)

    val activas = categorias.filter { !it.archivada }
    val candidatas = if (tipoVerbo != null) activas.filter { it.tipo == tipoVerbo } else activas
    val categoria = buscarCategoria(palabras, candidatas)

    val tipo = tipoVerbo ?: categoria?.tipo ?: tipoActual
    val tipoReconocido = tipoVerbo != null || categoria != null
    val entendio = tipoReconocido || monto != null || medio != null

    return ResultadoVoz(
        frase = frase.trim(),
        tipo = tipo,
        tipoReconocido = tipoReconocido,
        monto = monto,
        categoriaId = categoria?.id,
        categoriaNombre = categoria?.nombre,
        medioPago = medio,
        nota = if (entendio) armarNota(originales, palabras, usadas) else "",
    )
}

/** Minúsculas y sin tildes: "Gasté" → "gaste", "Salteñas" → "saltenas". */
fun normalizarVoz(texto: String): String =
    Normalizer.normalize(texto.lowercase(), Normalizer.Form.NFD)
        .replace(MARCAS_DIACRITICAS, "")

// ---------------------------------------------------------------------------------------------
// Tipo
// ---------------------------------------------------------------------------------------------

private val VERBOS: List<Pair<List<String>, TipoRegistro>> = listOf(
    // Las frases de dos palabras van primero: "me pagaron" no es "pagué".
    listOf("me", "pagaron") to TipoRegistro.INGRESO,
    listOf("me", "depositaron") to TipoRegistro.INGRESO,
    listOf("me", "costo") to TipoRegistro.GASTO,
    listOf("recibi") to TipoRegistro.INGRESO,
    listOf("cobre") to TipoRegistro.INGRESO,
    listOf("gane") to TipoRegistro.INGRESO,
    listOf("vendi") to TipoRegistro.INGRESO,
    listOf("ingreso") to TipoRegistro.INGRESO,
    listOf("gaste") to TipoRegistro.GASTO,
    listOf("pague") to TipoRegistro.GASTO,
    listOf("compre") to TipoRegistro.GASTO,
    listOf("costo") to TipoRegistro.GASTO,
    listOf("gasto") to TipoRegistro.GASTO,
)

/** El tipo y la posición del verbo en la frase. */
private fun buscarTipo(palabras: List<String>, usadas: BooleanArray): Pair<TipoRegistro, Int>? {
    for (i in palabras.indices) {
        for ((verbo, tipo) in VERBOS) {
            if (coincideEn(palabras, i, verbo)) {
                for (k in verbo.indices) usadas[i + k] = true
                return tipo to i
            }
        }
    }
    return null
}

// ---------------------------------------------------------------------------------------------
// Medio de pago
// ---------------------------------------------------------------------------------------------

private val MEDIOS = mapOf(
    "qr" to MedioPago.QR,
    "tarjeta" to MedioPago.TARJETA,
    "efectivo" to MedioPago.EFECTIVO,
    "transferencia" to MedioPago.TRANSFERENCIA,
)
private val PREPOSICIONES_MEDIO = setOf("con", "en", "por", "de", "al")

private fun buscarMedio(palabras: List<String>, usadas: BooleanArray): MedioPago? {
    for (i in palabras.indices) {
        val medio = MEDIOS[palabras[i]] ?: continue
        usadas[i] = true
        if (i > 0 && palabras[i - 1] in PREPOSICIONES_MEDIO && !usadas[i - 1]) usadas[i - 1] = true
        return medio
    }
    return null
}

// ---------------------------------------------------------------------------------------------
// Monto
// ---------------------------------------------------------------------------------------------

private val MONEDAS = setOf("bolivianos", "boliviano", "bs", "bob", "pesos", "peso")
private val CENTAVOS = setOf("centavos", "centavo")

private val UNIDADES = mapOf(
    "uno" to 1, "dos" to 2, "tres" to 3, "cuatro" to 4, "cinco" to 5,
    "seis" to 6, "siete" to 7, "ocho" to 8, "nueve" to 9,
)
private val DECENAS = mapOf(
    "treinta" to 30, "cuarenta" to 40, "cincuenta" to 50, "sesenta" to 60,
    "setenta" to 70, "ochenta" to 80, "noventa" to 90,
)
private val PALABRAS_NUMERO: Map<String, Int> = UNIDADES + DECENAS + mapOf(
    "diez" to 10, "once" to 11, "doce" to 12, "trece" to 13, "catorce" to 14, "quince" to 15,
    "dieciseis" to 16, "diecisiete" to 17, "dieciocho" to 18, "diecinueve" to 19,
    "veinte" to 20, "veintiuno" to 21, "veintiun" to 21, "veintiuna" to 21, "veintidos" to 22,
    "veintitres" to 23, "veinticuatro" to 24, "veinticinco" to 25, "veintiseis" to 26,
    "veintisiete" to 27, "veintiocho" to 28, "veintinueve" to 29,
    "cien" to 100, "ciento" to 100,
    "doscientos" to 200, "doscientas" to 200, "trescientos" to 300, "trescientas" to 300,
    "cuatrocientos" to 400, "cuatrocientas" to 400, "quinientos" to 500, "quinientas" to 500,
    "seiscientos" to 600, "seiscientas" to 600, "setecientos" to 700, "setecientas" to 700,
    "ochocientos" to 800, "ochocientas" to 800, "novecientos" to 900, "novecientas" to 900,
)

/** Un número encontrado en la frase, entre las palabras [inicio] y [fin] (exclusivo). */
private data class Candidato(
    val valor: BigDecimal,
    val inicio: Int,
    val fin: Int,
    val conMoneda: Boolean,
)

/** Un número simple (sin centavos): su valor y dónde termina. */
private data class Numero(val valor: BigDecimal, val fin: Int)

private fun buscarMonto(palabras: List<String>, usadas: BooleanArray, inicioVerbo: Int): BigDecimal? {
    val candidatos = mutableListOf<Candidato>()
    var i = 0
    while (i < palabras.size) {
        val numero = if (usadas[i]) null else leerNumero(palabras, usadas, i)
        if (numero == null) {
            i++
            continue
        }
        var valor = numero.valor
        var fin = numero.fin
        var conMoneda = i > 0 && palabras[i - 1] in MONEDAS && !usadas[i - 1]
        if (fin < palabras.size && palabras[fin] in MONEDAS) {
            conMoneda = true
            fin++
        }
        // "25 con 50" o "veinticinco con cincuenta (centavos)".
        if (fin + 1 < palabras.size && palabras[fin] == "con" && !usadas[fin]) {
            val centavos = leerNumero(palabras, usadas, fin + 1)
            if (centavos != null && centavos.valor < CIEN && centavos.valor.scale() <= 0) {
                valor += centavos.valor.movePointLeft(2)
                fin = centavos.fin
                if (fin < palabras.size && palabras[fin] in CENTAVOS) fin++
            }
        }
        candidatos += Candidato(valor, i, fin, conMoneda)
        i = fin
    }

    val validos = candidatos.filter { it.valor.signum() > 0 }
    val elegido = validos.firstOrNull { it.conMoneda }
        ?: validos.firstOrNull { inicioVerbo >= 0 && it.inicio > inicioVerbo }
        ?: validos.firstOrNull()
        ?: return null

    for (k in elegido.inicio until elegido.fin) usadas[k] = true
    if (elegido.inicio > 0 && palabras[elegido.inicio - 1] in MONEDAS) usadas[elegido.inicio - 1] = true
    return elegido.valor.setScale(2, RoundingMode.HALF_UP)
}

/** Lee un número en cifras o en palabras que empieza en [inicio]; null si ahí no hay número. */
private fun leerNumero(palabras: List<String>, usadas: BooleanArray, inicio: Int): Numero? {
    if (inicio >= palabras.size || usadas[inicio]) return null
    val primera = palabras[inicio]

    if (primera.first().isDigit()) {
        val valor = leerCifras(primera) ?: return null
        // "3 mil"
        if (inicio + 1 < palabras.size && palabras[inicio + 1] == "mil") {
            return Numero(valor * MIL, inicio + 2)
        }
        return Numero(valor, inicio + 1)
    }

    // "un"/"una" solo cuentan en "un mil" o "un boliviano": "compré un libro" no es 1 Bs.
    if (primera == "un" || primera == "una") {
        val siguiente = palabras.getOrNull(inicio + 1)
        return when {
            siguiente == "mil" -> leerPalabras(palabras, inicio + 1)
            siguiente in MONEDAS -> Numero(BigDecimal.ONE, inicio + 1)
            else -> null
        }
    }

    if (primera !in PALABRAS_NUMERO && primera != "mil") return null
    return leerPalabras(palabras, inicio)
}

/** "mil quinientos" → 1500, "ciento veinte" → 120, "treinta y cinco" → 35. */
private fun leerPalabras(palabras: List<String>, inicio: Int): Numero? {
    var total = 0
    var actual = 0
    var j = inicio
    var leyo = false
    while (j < palabras.size) {
        val palabra = palabras[j]
        when {
            palabra == "mil" -> {
                total += (if (actual == 0) 1 else actual) * 1000
                actual = 0
            }
            palabra in PALABRAS_NUMERO -> actual += PALABRAS_NUMERO.getValue(palabra)
            // "treinta y cinco": la "y" solo une una decena con una unidad.
            palabra == "y" && leyo && palabras[j - 1] in DECENAS &&
                palabras.getOrNull(j + 1) in UNIDADES -> Unit
            else -> break
        }
        leyo = true
        j++
    }
    if (!leyo) return null
    return Numero(BigDecimal(total + actual), j)
}

/** "25" → 25, "25,50" / "25.50" → 25.50, "3.000" / "1,500" → miles. */
private fun leerCifras(texto: String): BigDecimal? {
    val partes = texto.split('.', ',')
    if (partes.any { it.isEmpty() || !it.all(Char::isDigit) }) return null
    return when {
        partes.size == 1 -> BigDecimal(partes[0])
        partes.drop(1).all { it.length == 3 } -> BigDecimal(partes.joinToString(""))
        partes.size == 2 && partes[1].length <= 2 -> BigDecimal("${partes[0]}.${partes[1]}")
        else -> null
    }
}

private val CIEN = BigDecimal(100)
private val MIL = BigDecimal(1000)

// ---------------------------------------------------------------------------------------------
// Categoría
// ---------------------------------------------------------------------------------------------

/** Palabra clave → nombre normalizado de la categoría del sistema. */
private val PALABRAS_CLAVE: Map<String, String> = buildMap {
    fun agregar(categoria: String, vararg claves: String) = claves.forEach { put(it, categoria) }
    agregar(
        "alimentacion", "almuerzo", "almorce", "comida", "pollo", "saltena", "cena", "cene",
        "desayuno", "merienda", "restaurante", "hamburguesa", "pizza", "api", "tucumana",
    )
    agregar(
        "transporte", "micro", "trufi", "taxi", "pasaje", "gasolina", "minibus", "bus",
        "teleferico", "uber", "radiotaxi",
    )
    agregar("vivienda", "alquiler", "luz", "agua", "internet", "gas", "anticretico")
    agregar("salud", "farmacia", "medico", "medicina", "remedio", "doctor", "clinica", "dentista")
    agregar("educacion", "universidad", "libro", "curso", "colegio", "cuaderno", "matricula")
    agregar("entretenimiento", "cine", "juego", "salida", "fiesta", "concierto")
    agregar("sueldo", "sueldo", "salario", "quincena")
    agregar("venta", "venta", "vendi")
    agregar("regalo", "regalo")
}

private fun buscarCategoria(palabras: List<String>, categorias: List<Categoria>): Categoria? {
    if (categorias.isEmpty()) return null
    val conNombre = categorias.map { it to normalizarVoz(it.nombre).split(ESPACIOS).filter(String::isNotEmpty) }
        .filter { (_, nombre) -> nombre.isNotEmpty() }

    fun nombrada(lista: List<Pair<Categoria, List<String>>>): Categoria? =
        lista.filter { (_, nombre) -> palabras.indices.any { mencionaEn(palabras, it, nombre) } }
            .maxByOrNull { (_, nombre) -> nombre.size }
            ?.first

    // 1) Una categoría propia dicha por su nombre gana a todo.
    nombrada(conNombre.filter { !it.first.esDelSistema })?.let { return it }
    // 2) Cualquier categoría dicha por su nombre ("en transporte").
    nombrada(conNombre)?.let { return it }
    // 3) Palabras clave, en el orden en que aparecen en la frase.
    for (palabra in palabras) {
        val destino = PALABRAS_CLAVE.entries.firstOrNull { esLaPalabra(palabra, it.key) }?.value ?: continue
        conNombre.firstOrNull { (_, nombre) -> nombre.joinToString(" ") == destino }?.let { return it.first }
    }
    return null
}

/** La palabra o su plural: "saltena" ↔ "saltenas", "farmacia" ↔ "farmacias". */
private fun esLaPalabra(palabra: String, base: String): Boolean =
    palabra == base || palabra == base + "s" || palabra == base + "es"

private fun mencionaEn(palabras: List<String>, inicio: Int, nombre: List<String>): Boolean {
    if (inicio + nombre.size > palabras.size) return false
    return nombre.indices.all { esLaPalabra(palabras[inicio + it], nombre[it]) }
}

// ---------------------------------------------------------------------------------------------
// Nota
// ---------------------------------------------------------------------------------------------

private val PALABRAS_VACIAS = setOf(
    "el", "la", "los", "las", "un", "una", "unos", "unas", "de", "del", "en", "con", "por",
    "para", "a", "al", "y", "que", "me", "mi", "mis", "lo", "le", "se",
)

/** Une los trozos que sobran, sin artículos ni preposiciones sueltas en sus bordes. */
private fun armarNota(originales: List<String>, palabras: List<String>, usadas: BooleanArray): String {
    val trozos = mutableListOf<List<Int>>()
    var actual = mutableListOf<Int>()
    for (i in palabras.indices) {
        if (usadas[i]) {
            if (actual.isNotEmpty()) trozos += actual
            actual = mutableListOf()
        } else {
            actual += i
        }
    }
    if (actual.isNotEmpty()) trozos += actual

    return trozos.map { trozo ->
        trozo.dropWhile { palabras[it] in PALABRAS_VACIAS }
            .dropLastWhile { palabras[it] in PALABRAS_VACIAS }
    }
        .filter { it.isNotEmpty() }
        .joinToString(" ") { trozo -> trozo.joinToString(" ") { originales[it] } }
        .take(MAX_NOTA_VOZ)
        .trim()
}

private fun coincideEn(palabras: List<String>, inicio: Int, frase: List<String>): Boolean {
    if (inicio + frase.size > palabras.size) return false
    return frase.indices.all { palabras[inicio + it] == frase[it] }
}

private val PATRON_PALABRA = Regex("""[\p{L}\p{N}]+(?:[.,]\p{N}+)*""")
private val MARCAS_DIACRITICAS = Regex("""\p{Mn}+""")
private val ESPACIOS = Regex("""\s+""")
