package org.ucb.cashin.ui.resumen

import org.ucb.cashin.prediccion.GrupoCategoria
import org.ucb.cashin.prediccion.Historia
import org.ucb.cashin.prediccion.Personalidad
import org.ucb.cashin.prediccion.ResumenAnual
import org.ucb.cashin.ui.components.RecursoCashi

/*
 * Qué Cashi sale en cada historia. Si dos historias seguidas pedirían la misma pose,
 * la segunda usa otra (primeraPoseDistinta), así nunca se repite de una a la siguiente.
 */

/** Cashi según el grupo de la categoría donde más gastó. */
internal fun GrupoCategoria.poseCashi(): RecursoCashi = when (this) {
    GrupoCategoria.COMIDA -> RecursoCashi.FELIZ
    GrupoCategoria.TRANSPORTE -> RecursoCashi.CAMINO
    GrupoCategoria.CASA -> RecursoCashi.AHORRO
    GrupoCategoria.DIVERSION -> RecursoCashi.COOL
    GrupoCategoria.ESTUDIO -> RecursoCashi.XP
    GrupoCategoria.SALUD, GrupoCategoria.OTRA -> RecursoCashi.PENSANDO
}

/** Cada personalidad con su propia pose (también en la tarjeta para compartir). */
internal fun Personalidad.poseCashi(): RecursoCashi = when (this) {
    Personalidad.CAZADOR_DE_METAS -> RecursoCashi.META_LOGRADA
    Personalidad.AHORRADOR_CONSTANTE -> RecursoCashi.AHORRO
    Personalidad.PLANIFICADOR -> RecursoCashi.INICIO_SESION
    Personalidad.REY_DEL_QR -> RecursoCashi.COOL
    Personalidad.NOCTAMBULO -> RecursoCashi.PENSANDO
    Personalidad.ANTOJADIZO -> RecursoCashi.FELIZ
    Personalidad.PRINCIPIANTE_VALIENTE -> RecursoCashi.CREAR_CUENTA
}

/** Las poses que se ven en [historia]. */
internal fun posesDe(historia: Historia, resumen: ResumenAnual, primeraVez: Boolean): Set<RecursoCashi> = when (historia) {
    Historia.INTRO -> setOf(if (primeraVez) RecursoCashi.PANTALLA_BIENVENIDA else RecursoCashi.BIENVENIDA)
    Historia.ANOTACIONES -> setOf(RecursoCashi.XP)
    Historia.MOMENTO -> setOf(RecursoCashi.PENSANDO)
    Historia.RACHA -> setOf(RecursoCashi.RACHA)
    Historia.CATEGORIAS -> setOfNotNull(resumen.categorias?.top?.grupo?.poseCashi(), RecursoCashi.PENSANDO)
    Historia.RECORDS -> setOf(RecursoCashi.PREOCUPADO)
    Historia.MESES -> if (resumen.meses?.mejor != null) setOf(RecursoCashi.SUBIDA_NIVEL) else emptySet()
    Historia.INGRESOS -> setOf(RecursoCashi.AHORRO)
    Historia.METAS -> if (resumen.metas?.metaLograda != null) {
        setOf(RecursoCashi.META_LOGRADA, RecursoCashi.CAMINO, RecursoCashi.META_COMPLETADA)
    } else {
        setOf(RecursoCashi.META_LOGRADA, RecursoCashi.METAS_VACIO)
    }
    Historia.LOGROS -> setOfNotNull(
        RecursoCashi.DESAFIO_CUMPLIDO,
        RecursoCashi.AHORRO.takeIf { (resumen.logros?.deudasSaldadas ?: 0) > 0 },
    )
    Historia.USO -> setOf(RecursoCashi.INICIO_SESION)
    Historia.FUTURO -> setOf(RecursoCashi.CAMINO)
    Historia.PERSONALIDAD, Historia.COMPARTIR -> setOf(resumen.personalidad.poseCashi())
    Historia.MUY_POCO -> setOf(RecursoCashi.PENSANDO)
}

/** Las poses de la historia anterior a la [indice] (vacío si es la primera). */
internal fun posesAnteriores(resumen: ResumenAnual, indice: Int, primeraVez: Boolean): Set<RecursoCashi> =
    resumen.historias.getOrNull(indice - 1)?.let { posesDe(it, resumen, primeraVez) }.orEmpty()
