package org.ucb.cashin.ui.theme

import androidx.compose.ui.graphics.Color

// Paleta de Cashin (tomada de los prototipos del Figma "Cashin-Mobile").
// REGLA: ninguna pantalla escribe Color(0x...) directamente; usa MaterialTheme.colorScheme
// o CashinColores (abajo). Si falta un color, se agrega aquí en un PR.

val Crema = Color(0xFFFCF7EA)          // fondo general
val CremaCampo = Color(0xFFFDF9EE)     // fondo de campos de texto
val CremaTarjeta = Color(0xFFFFFCF3)   // tarjetas sobre el fondo crema
val BordeCampo = Color(0xFFCCC8BE)

val VerdeOscuro = Color(0xFF2B5333)    // textos y títulos
val VerdeProfundo = Color(0xFF075D36)  // encabezados destacados
val Verde = Color(0xFF6D9A5A)          // botones principales
val VerdeMedio = Color(0xFF56A34D)
val VerdeClaro = Color(0xFFB4D5AA)     // fondos suaves, barras de progreso
val VerdeCategoria = Color(0xFF8DBE84)

val Naranja = Color(0xFFE08A2C)        // acento (avatar, XP, rachas)
val NaranjaClaro = Color(0xFFFDE7CF)
val NaranjaRelieve = Color(0xFFB96F1F) // derivado de Naranja: relieve de las monedas del camino
val NaranjaTexto = Color(0xFF9A5A14) // naranja oscuro para texto sobre fondos crema (contraste ≥ 5:1)

val RojoGasto = Color(0xFFC0473A)      // montos de gasto y errores
val VerdeIngreso = Color(0xFF2E7D32)   // montos de ingreso

val GrisTexto = Color(0xFF6B6F68)      // textos secundarios
val Blanco = Color(0xFFFFFFFF)
val Negro = Color(0xFF1C1C1A)

/** Colores con significado propio de Cashin que no existen en Material. */
object CashinColores {
    val gasto = RojoGasto
    val ingreso = VerdeIngreso
    val xp = Naranja
    val racha = Naranja
    val fondoAvatar = NaranjaClaro
    val progreso = VerdeClaro
    val progresoFondo = CremaTarjeta
}


/** Colores que se pueden elegir para una categoría propia (HU-11), en hex #RRGGBB como en la BD. */
val ColoresCategoria = listOf(
    "#4CAF50", "#2E7D32", "#1F6E8C", "#E08A2C",
    "#C0473A", "#8E5BA8", "#D4829C", "#6B6F68",
    // Sprint 5 (migración 008): para que cada categoría del sistema tenga un color distinto
    "#C9A227", "#8D6E63", "#2A9D8F", "#5C6BC0",
)
