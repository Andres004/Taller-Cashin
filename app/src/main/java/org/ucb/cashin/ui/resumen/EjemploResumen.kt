package org.ucb.cashin.ui.resumen

import org.ucb.cashin.model.AvanceMeta
import org.ucb.cashin.model.EstadoMeta
import org.ucb.cashin.model.MedioPago
import org.ucb.cashin.prediccion.CategoriaDelAnio
import org.ucb.cashin.prediccion.Fortaleza
import org.ucb.cashin.prediccion.GrupoCategoria
import org.ucb.cashin.prediccion.HistoriaAnotaciones
import org.ucb.cashin.prediccion.HistoriaCategorias
import org.ucb.cashin.prediccion.HistoriaLogros
import org.ucb.cashin.prediccion.HistoriaMeses
import org.ucb.cashin.prediccion.HistoriaMetas
import org.ucb.cashin.prediccion.HistoriaRacha
import org.ucb.cashin.prediccion.MesDelAnio
import org.ucb.cashin.prediccion.PasoDelCamino
import org.ucb.cashin.prediccion.Personalidad
import org.ucb.cashin.prediccion.ResumenAnual
import org.ucb.cashin.prediccion.TipoFortaleza
import java.math.BigDecimal
import java.time.LocalDate

/* Datos de ejemplo SOLO para las vistas previas (@Preview) de las historias. */

private fun bd(texto: String) = BigDecimal(texto)

private fun mesEjemplo(mes: Int, ingresos: String, gastos: String, enCurso: Boolean = false) =
    MesDelAnio(LocalDate.of(2026, mes, 1), bd(ingresos), bd(gastos), enCurso)

private val mesesEjemplo = listOf(
    mesEjemplo(7, "3200", "2900"),
    mesEjemplo(8, "3200", "2600"),
    mesEjemplo(9, "3400", "2850"),
    mesEjemplo(10, "3300", "2400"),
    mesEjemplo(11, "3500", "2350"),
    mesEjemplo(12, "3600", "3380", enCurso = true),
)

internal val resumenDeEjemplo = ResumenAnual(
    anio = 2026,
    nombre = "Andres",
    moneda = "BOB",
    muyPoco = false,
    totalAnotaciones = 186,
    diasAnotando = 72,
    anotaciones = HistoriaAnotaciones(
        total = 186,
        promedioPorDia = bd("2.6"),
        diasUsando = 72,
        nivel = 5,
        xp = 900,
        medioFavorito = MedioPago.QR,
        porcentajeMedio = 61,
    ),
    racha = HistoriaRacha(
        dias = 12,
        inicio = LocalDate.of(2026, 11, 3),
        fin = LocalDate.of(2026, 11, 14),
        rachaVigente = 4,
    ),
    categorias = HistoriaCategorias(
        total = bd("6320"),
        top = CategoriaDelAnio("alim", "Alimentación", "restaurant", "#4CAF50", bd("2150"), 34, GrupoCategoria.COMIDA),
        siguientes = listOf(
            CategoriaDelAnio("trans", "Transporte", "bus", "#2E7D32", bd("1260"), 20),
            CategoriaDelAnio("salidas", "Salidas y fiestas", "movie", "#8E5BA8", bd("950"), 15),
            CategoriaDelAnio("casa", "Vivienda", "home", "#5C6BC0", bd("880"), 14),
        ),
        otras = CategoriaDelAnio(null, "", null, null, bd("1080"), 17),
    ),
    meses = HistoriaMeses(meses = mesesEjemplo, mejor = mesesEjemplo[4], intenso = mesesEjemplo[5]),
    metas = HistoriaMetas(
        pasos = listOf(
            PasoDelCamino(LocalDate.of(2026, 8, 1), bd("250")),
            PasoDelCamino(LocalDate.of(2026, 9, 1), bd("300")),
            PasoDelCamino(LocalDate.of(2026, 10, 1), bd("400")),
            PasoDelCamino(LocalDate.of(2026, 11, 1), bd("350")),
        ),
        totalAhorrado = bd("1300"),
        metasLogradas = 1,
        metaLograda = AvanceMeta("m1", "u", "Bici", bd("800"), null, EstadoMeta.COMPLETADA, bd("800")),
        metaEnCurso = AvanceMeta("m2", "u", "Celular nuevo", bd("2500"), null, EstadoMeta.ACTIVA, bd("1050")),
        porcentajeEnCurso = 42,
    ),
    logros = HistoriaLogros(
        desafiosCumplidos = 14,
        xpDesafios = 700,
        titulos = listOf("Alimentación bajo control", "Anota 5 días seguidos", "Un ahorro a tu meta"),
        deudasSaldadas = 2,
        contraparte = "Amy",
    ),
    personalidad = Personalidad.REY_DEL_QR,
    fortalezas = listOf(
        Fortaleza(TipoFortaleza.RACHA, cantidad = 12),
        Fortaleza(TipoFortaleza.METAS, cantidad = 1),
        Fortaleza(TipoFortaleza.FAN_QR, cantidad = 61),
    ),
)

internal val resumenMuyPocoDeEjemplo = resumenDeEjemplo.copy(
    muyPoco = true,
    totalAnotaciones = 6,
    anotaciones = null,
    racha = null,
    categorias = null,
    meses = null,
    metas = null,
    logros = null,
    personalidad = Personalidad.PRINCIPIANTE_VALIENTE,
    fortalezas = emptyList(),
)
