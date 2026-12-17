package org.ucb.cashin.widget

import android.content.Context
import androidx.core.content.edit
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.ucb.cashin.data.PerfilRepository
import org.ucb.cashin.data.ResumenRepository
import org.ucb.cashin.util.Formato
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth

/**
 * Guarda en el teléfono lo que muestra el widget y le avisa que se vuelva a dibujar.
 * Lo usan Inicio (con todos sus cálculos) y la hoja de anotar rápido (después de guardar).
 */
class AlmacenWidget(contexto: Context) {

    private val contexto = contexto.applicationContext
    private val preferencias = this.contexto.getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE)

    /** Vive mientras viva la app: no se corta si se cierra la pantalla que lo pidió. */
    private val alcance = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun leer(): DatosWidget = with(preferencias) {
        DatosWidget(
            conSesion = getBoolean(CON_SESION, false),
            racha = getInt(RACHA, 0),
            ultimoRegistro = getString(ULTIMO_REGISTRO, null)?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
            nivel = getInt(NIVEL, 1),
            mes = getString(MES, null)?.let { runCatching { YearMonth.parse(it) }.getOrNull() },
            gastoMes = getString(GASTO_MES, null)?.toBigDecimalOrNull(),
            referenciaMes = getString(REFERENCIA_MES, null)?.toBigDecimalOrNull(),
            gastaMasRapido = getBoolean(GASTA_MAS_RAPIDO, false),
            moneda = getString(MONEDA, null) ?: "BOB",
        )
    }

    /** Guarda y redibuja todos los widgets que la persona haya puesto. */
    suspend fun guardar(datos: DatosWidget) {
        preferencias.edit {
            putBoolean(CON_SESION, datos.conSesion)
            putInt(RACHA, datos.racha)
            putString(ULTIMO_REGISTRO, datos.ultimoRegistro?.toString())
            putInt(NIVEL, datos.nivel)
            putString(MES, datos.mes?.toString())
            putString(GASTO_MES, datos.gastoMes?.toPlainString())
            putString(REFERENCIA_MES, datos.referenciaMes?.toPlainString())
            putBoolean(GASTA_MAS_RAPIDO, datos.gastaMasRapido)
            putString(MONEDA, datos.moneda)
        }
        redibujar()
    }

    /** Al cerrar sesión el widget invita a iniciarla y no muestra datos de nadie. */
    suspend fun cerrarSesion() = guardar(DatosWidget(conSesion = false))

    /**
     * Después de anotar fuera de la app: trae el perfil (racha, nivel) y el gasto del mes.
     * Lo que solo calcula Inicio (lo normal del mes) se conserva si sigue siendo el mismo mes.
     */
    suspend fun refrescar(perfilRepository: PerfilRepository, resumenRepository: ResumenRepository) {
        val perfil = perfilRepository.obtener().getOrNull() ?: return
        val anterior = leer()
        val mes = YearMonth.from(Formato.hoy())
        val gasto = resumenRepository.totalesDelMes().getOrNull()?.totalGastos ?: BigDecimal.ZERO
        guardar(
            anterior.copy(
                conSesion = true,
                racha = perfil.rachaActual,
                ultimoRegistro = perfil.ultimoRegistro,
                nivel = perfil.nivel,
                mes = mes,
                gastoMes = gasto,
                referenciaMes = anterior.referenciaMes.takeIf { anterior.mes == mes },
                gastaMasRapido = anterior.gastaMasRapido && anterior.mes == mes,
                moneda = perfil.moneda.name,
            ),
        )
    }

    /**
     * Igual que [refrescar], pero sin esperar: la hoja de anotar rápido se cierra enseguida
     * y el widget se pone al día por su cuenta.
     */
    fun refrescarEnSegundoPlano(perfilRepository: PerfilRepository, resumenRepository: ResumenRepository) {
        alcance.launch { refrescar(perfilRepository, resumenRepository) }
    }

    /** Si no hay ningún widget puesto, no hace nada. */
    suspend fun redibujar() {
        runCatching { CashinWidget().updateAll(contexto) }
    }

    private companion object {
        const val ARCHIVO = "widget_cashin"
        const val CON_SESION = "con_sesion"
        const val RACHA = "racha"
        const val ULTIMO_REGISTRO = "ultimo_registro"
        const val NIVEL = "nivel"
        const val MES = "mes"
        const val GASTO_MES = "gasto_mes"
        const val REFERENCIA_MES = "referencia_mes"
        const val GASTA_MAS_RAPIDO = "gasta_mas_rapido"
        const val MONEDA = "moneda"
    }
}
