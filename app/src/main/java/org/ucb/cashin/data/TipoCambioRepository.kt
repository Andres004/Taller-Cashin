package org.ucb.cashin.data

import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import org.ucb.cashin.model.Cotizacion
import org.ucb.cashin.model.Divisa
import org.ucb.cashin.util.Formato
import org.ucb.cashin.util.ZONA_BOLIVIA
import java.io.IOException
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate

/**
 * Tipos de cambio para anotar en otras monedas (ExchangeRate-API, acceso libre y sin clave).
 *
 * La API se consulta como máximo UNA vez al día: la respuesta se guarda en el teléfono
 * ([PreferenciasCuenta]) y en memoria. Si hoy no hay internet o la API falla, se usa el último
 * valor guardado (con [Cotizacion.sinConexion] = true). Solo si nunca se obtuvo un valor, falla.
 * Nada de esto se guarda en Supabase: cada anotación guarda su propio monto en Bs.
 */
class TipoCambioRepository(
    private val preferencias: PreferenciasCuenta,
    private val http: HttpClient = HttpClient(OkHttp),
) {
    private var enMemoria: Cotizacion? = null

    suspend fun obtener(hoy: LocalDate = Formato.hoy()): Result<Cotizacion> {
        enMemoria?.takeIf { it.consultadaEl == hoy && !it.sinConexion }?.let { return Result.success(it) }

        val guardada = preferencias.cotizacionGuardada()?.let { (json, dia) ->
            runCatching { LocalDate.parse(dia) }.getOrNull()?.let { leerRespuestaTipoCambio(json, it) }
        }
        if (guardada != null && guardada.consultadaEl == hoy) {
            enMemoria = guardada
            return Result.success(guardada)
        }

        val nueva = llamada {
            val json = withTimeoutOrNull(TIEMPO_MAXIMO_MS) { http.get(URL).bodyAsText() }
                ?: throw IOException("El tipo de cambio tardó demasiado")
            val cotizacion = leerRespuestaTipoCambio(json, hoy)
                ?: throw IOException("Respuesta inválida del tipo de cambio")
            preferencias.guardarCotizacion(json, hoy.toString())
            cotizacion
        }
        return nueva
            .onSuccess { enMemoria = it }
            .recoverCatching { error ->
                // Sin internet: el último valor que se tenga, avisando que no es de hoy.
                guardada?.copy(sinConexion = true)?.also { enMemoria = it } ?: throw error
            }
    }

    companion object {
        private const val URL = "https://open.er-api.com/v6/latest/BOB"
        private const val TIEMPO_MAXIMO_MS = 8_000L
    }
}

/**
 * Lee la respuesta de https://open.er-api.com/v6/latest/BOB. Ahí `rates.USD` dice cuántos dólares
 * vale 1 Bs (ej. 0.0829); la app necesita lo contrario, cuántos Bs vale 1 $us (1 / 0.0829 = 12.06).
 * Solo se guardan las monedas de [Divisa]. Los números se leen como texto, nunca como Double.
 * Devuelve null si la respuesta no es válida.
 */
internal fun leerRespuestaTipoCambio(json: String, consultadaEl: LocalDate): Cotizacion? = runCatching {
    val raiz = Json.parseToJsonElement(json).jsonObject
    if (raiz["result"]?.jsonPrimitive?.content != "success") return null
    val tasas = raiz["rates"] as? JsonObject ?: return null
    val bsPorUnidad = Divisa.entries.mapNotNull { divisa ->
        val porBoliviano = (tasas[divisa.codigo] as? JsonPrimitive)?.content?.toBigDecimalOrNull()
            ?.takeIf { it.signum() > 0 } ?: return@mapNotNull null
        divisa.codigo to BigDecimal.ONE.divide(porBoliviano, 6, RoundingMode.HALF_UP)
    }.toMap()
    if (bsPorUnidad.isEmpty()) return null
    val fecha = raiz["time_last_update_unix"]?.jsonPrimitive?.longOrNull
        ?.let { Instant.ofEpochSecond(it).atZone(ZONA_BOLIVIA).toLocalDate() }
        ?: consultadaEl
    Cotizacion(bsPorUnidad = bsPorUnidad, fecha = fecha, consultadaEl = consultadaEl)
}.getOrNull()
