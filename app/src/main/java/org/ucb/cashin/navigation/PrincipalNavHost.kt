package org.ucb.cashin.navigation

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import kotlinx.coroutines.launch
import org.ucb.cashin.R
import org.ucb.cashin.ui.categorias.CategoriasScreen
import org.ucb.cashin.ui.perfil.MisMonedasScreen
import org.ucb.cashin.ui.desafios.DesafiosScreen
import org.ucb.cashin.ui.auth.BienvenidaGoogleScreen
import org.ucb.cashin.ui.auth.BienvenidaGoogleViewModel
import org.ucb.cashin.ui.deudas.DetalleDeudaScreen
import org.ucb.cashin.ui.deudas.DeudasScreen
import org.ucb.cashin.ui.deudas.FormularioDeudaScreen
import org.ucb.cashin.ui.inicio.InicioScreen
import org.ucb.cashin.ui.metas.DetalleMetaScreen
import org.ucb.cashin.ui.metas.MetasYDesafiosScreen
import org.ucb.cashin.ui.metas.NuevaMetaScreen
import org.ucb.cashin.ui.perfil.CambiarContrasenaScreen
import org.ucb.cashin.ui.perfil.EditarPerfilScreen
import org.ucb.cashin.ui.perfil.OpcionPerfil
import org.ucb.cashin.ui.perfil.PerfilScreen
import org.ucb.cashin.ui.perfil.RecordatorioScreen
import org.ucb.cashin.model.RecompensaAnotar
import org.ucb.cashin.model.TipoDeuda
import org.ucb.cashin.model.TipoRegistro
import org.ucb.cashin.ui.components.CelebracionRacha
import org.ucb.cashin.ui.components.PremioRapido
import org.ucb.cashin.ui.racha.RachaScreen
import org.ucb.cashin.ui.planificados.NuevoPlanificadoScreen
import org.ucb.cashin.ui.planificados.PlanificadosScreen
import org.ucb.cashin.ui.registros.AnotarScreen
import org.ucb.cashin.ui.registros.HistorialScreen
import org.ucb.cashin.ui.resumen.ResumenAnualScreen
import org.ucb.cashin.ui.simulador.SimuladorScreen
import kotlin.reflect.KClass

/** Pestañas de la barra inferior: Inicio · Historial · (+) Anotar · Metas · Perfil. */
private enum class Pestana(
    val ruta: Any,
    val clase: KClass<*>,
    @StringRes val etiqueta: Int,
    val icono: ImageVector,
) {
    INICIO(Rutas.Inicio, Rutas.Inicio::class, R.string.nav_inicio, Icons.Outlined.Home),
    HISTORIAL(Rutas.Historial, Rutas.Historial::class, R.string.nav_historial, Icons.AutoMirrored.Outlined.ReceiptLong),
    ANOTAR(Rutas.Anotar, Rutas.Anotar::class, R.string.nav_anotar, Icons.Filled.Add),
    METAS(Rutas.Metas, Rutas.Metas::class, R.string.nav_metas, Icons.Outlined.Flag),
    PERFIL(Rutas.Perfil, Rutas.Perfil::class, R.string.nav_perfil, Icons.Outlined.Person),
}

/**
 * App con sesión iniciada. Las pantallas internas de cada módulo (detalle de meta,
 * mis categorías, desafíos...) se registran en este mismo NavHost.
 */
@Composable
fun PrincipalNavHost() {
    val nav = rememberNavController()
    val entrada by nav.currentBackStackEntryAsState()
    val destino = entrada?.destination

    // Mensajes cortos que siguen visibles aunque se cambie de pantalla (ej.: "¡Anotado! +10 XP").
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val textoAnotado = stringResource(R.string.anotar_guardado)
    val textoCambiosGuardados = stringResource(R.string.anotar_cambios_guardados)
    val textoEliminada = stringResource(R.string.anotar_eliminada)
    val textoPagoAnotado = stringResource(R.string.planificados_pago_anotado)
    val textoCobroAnotado = stringResource(R.string.planificados_cobro_anotado)
    val textoPlanificadoGuardado = stringResource(R.string.planificados_guardado)
    val textoMetaCreada = stringResource(R.string.metas_creada)
    val textoMetaCancelada = stringResource(R.string.metas_cancelada)
    val textoDeudaGuardada = stringResource(R.string.deuda_guardada)
    val textoDeudaEliminada = stringResource(R.string.deuda_eliminada)
    val textoPerfilGuardado = stringResource(R.string.editar_perfil_guardado)
    val textoContrasenaGuardada = stringResource(R.string.contrasena_guardada)
    val textoRecordatorioGuardado = stringResource(R.string.recordatorio_guardado)
    val textoMonedasGuardadas = stringResource(R.string.monedas_guardadas)

    // Lo que se acaba de ganar al anotar: se muestra encima de Inicio.
    var recompensa by remember { mutableStateOf<RecompensaAnotar?>(null) }

    fun mostrarMensaje(texto: String) {
        scope.launch { snackbar.showSnackbar(texto) }
    }

    /** Cambia de pestaña recordando dónde se quedó cada una. */
    fun irAPestana(ruta: Any) {
        nav.navigate(ruta) {
            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    // HU-02: la primera vez que se entra con Google, una pantalla corta confirma nombre y moneda.
    val bienvenidaGoogle: BienvenidaGoogleViewModel = viewModel(factory = BienvenidaGoogleViewModel.Factory)
    LaunchedEffect(Unit) {
        if (bienvenidaGoogle.debeMostrarse()) nav.navigate(Rutas.BienvenidaGoogle)
    }

    /** Abre una anotación para editarla o eliminarla. */
    fun abrirRegistro(registroId: String) {
        nav.navigate(Rutas.EditarRegistro(registroId))
    }

    // "Tu 2026 con Cashin" se ve a pantalla completa: sin barra inferior y de borde a borde.
    val pantallaCompleta = destino?.hasRoute(Rutas.ResumenAnual::class) == true

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            if (!pantallaCompleta) NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                Pestana.entries.forEach { pestana ->
                    val seleccionada = destino?.hierarchy?.any { it.hasRoute(pestana.clase) } == true
                    if (pestana == Pestana.ANOTAR) {
                        BotonAnotar(
                            seleccionada = seleccionada,
                            onClick = { irAPestana(pestana.ruta) },
                        )
                    } else {
                        NavigationBarItem(
                            selected = seleccionada,
                            onClick = { irAPestana(pestana.ruta) },
                            icon = { Icon(imageVector = pestana.icono, contentDescription = null) },
                            label = { Text(stringResource(pestana.etiqueta)) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.secondary,
                                selectedTextColor = MaterialTheme.colorScheme.secondary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                        )
                    }
                }
            }
        },
    ) { padding ->
        Box(modifier = if (pantallaCompleta) Modifier else Modifier.padding(padding)) {
            NavHost(
                navController = nav,
                startDestination = Rutas.Inicio,
            ) {
                composable<Rutas.Inicio> {
                    InicioScreen(
                        onAbrirDesafios = { nav.navigate(Rutas.Desafios) },
                        onMetaClick = { metaId -> nav.navigate(Rutas.DetalleMeta(metaId)) },
                        onNuevaMeta = { nav.navigate(Rutas.NuevaMeta) },
                        onAbrirRacha = { nav.navigate(Rutas.Racha) },
                        onAbrirSimulador = { nav.navigate(Rutas.Simulador) },
                        onAbrirResumenAnual = { nav.navigate(Rutas.ResumenAnual) },
                    )
                }

                composable<Rutas.Historial> {
                    HistorialScreen(
                        onRegistroClick = { registroId -> abrirRegistro(registroId) },
                        onAnotar = { irAPestana(Rutas.Anotar) },
                    )
                }

                composable<Rutas.Anotar> {
                    AnotarScreen(
                        onGuardado = { ganado ->
                            irAPestana(Rutas.Inicio)
                            if (ganado != null) recompensa = ganado else mostrarMensaje(textoAnotado)
                        },
                    )
                }

                composable<Rutas.EditarRegistro> { entradaActual ->
                    val ruta = entradaActual.toRoute<Rutas.EditarRegistro>()
                    AnotarScreen(
                        registroId = ruta.registroId,
                        onGuardado = {
                            nav.popBackStack()
                            mostrarMensaje(textoCambiosGuardados)
                        },
                        onEliminado = {
                            nav.popBackStack()
                            mostrarMensaje(textoEliminada)
                        },
                        onAtras = { nav.popBackStack() },
                    )
                }

                composable<Rutas.Metas> {
                    MetasYDesafiosScreen(
                        onNueva = { nav.navigate(Rutas.NuevaMeta) },
                        onMetaClick = { metaId -> nav.navigate(Rutas.DetalleMeta(metaId)) },
                    )
                }

                composable<Rutas.NuevaMeta> {
                    NuevaMetaScreen(
                        onAtras = { nav.popBackStack() },
                        onGuardada = { metaId ->
                            // Se reemplaza el formulario por el detalle: "atrás" vuelve a la lista de metas.
                            nav.navigate(Rutas.DetalleMeta(metaId)) {
                                popUpTo<Rutas.NuevaMeta> { inclusive = true }
                            }
                            mostrarMensaje(textoMetaCreada)
                        },
                    )
                }

                composable<Rutas.DetalleMeta> { entradaActual ->
                    val ruta = entradaActual.toRoute<Rutas.DetalleMeta>()
                    DetalleMetaScreen(
                        metaId = ruta.metaId,
                        onAtras = { nav.popBackStack() },
                        onEditar = { nav.navigate(Rutas.EditarMeta(ruta.metaId)) },
                        onCancelada = {
                            nav.popBackStack()
                            mostrarMensaje(textoMetaCancelada)
                        },
                    )
                }

                composable<Rutas.EditarMeta> { entradaActual ->
                    val ruta = entradaActual.toRoute<Rutas.EditarMeta>()
                    NuevaMetaScreen(
                        metaId = ruta.metaId,
                        onAtras = { nav.popBackStack() },
                        onGuardada = {
                            nav.popBackStack()
                            mostrarMensaje(textoCambiosGuardados)
                        },
                    )
                }

                composable<Rutas.Perfil> {
                    PerfilScreen(
                        onOpcion = { opcion -> nav.navigate(rutaDe(opcion)) },
                        onEditar = { nav.navigate(Rutas.EditarPerfil) },
                        onAbrirRacha = { nav.navigate(Rutas.Racha) },
                    )
                }
                composable<Rutas.BienvenidaGoogle> {
                    BienvenidaGoogleScreen(onLista = { nav.popBackStack() }, viewModel = bienvenidaGoogle)
                }
                composable<Rutas.EditarPerfil> {
                    EditarPerfilScreen(
                        onAtras = { nav.popBackStack() },
                        onGuardado = {
                            nav.popBackStack()
                            mostrarMensaje(textoPerfilGuardado)
                        },
                        onCambiarContrasena = { nav.navigate(Rutas.CambiarContrasena) },
                        onMisMonedas = { nav.navigate(Rutas.MisMonedas) },
                    )
                }
                composable<Rutas.CambiarContrasena> {
                    CambiarContrasenaScreen(
                        onAtras = { nav.popBackStack() },
                        onGuardada = {
                            nav.popBackStack()
                            mostrarMensaje(textoContrasenaGuardada)
                        },
                    )
                }
                composable<Rutas.Recordatorio> {
                    RecordatorioScreen(
                        onAtras = { nav.popBackStack() },
                        onGuardado = {
                            nav.popBackStack()
                            mostrarMensaje(textoRecordatorioGuardado)
                        },
                    )
                }
                composable<Rutas.Reportes> {
                    HistorialScreen(
                        onRegistroClick = { registroId -> abrirRegistro(registroId) },
                        onAnotar = { irAPestana(Rutas.Anotar) },
                        abrirEnReportes = true,
                        onAtras = { nav.popBackStack() },
                    )
                }

                // Pantallas que se abren desde el menú del Perfil.
                composable<Rutas.MisCategorias> { CategoriasScreen(onAtras = { nav.popBackStack() }) }
                composable<Rutas.MisMonedas> {
                    MisMonedasScreen(
                        onAtras = { nav.popBackStack() },
                        onGuardado = {
                            nav.popBackStack()
                            mostrarMensaje(textoMonedasGuardadas)
                        },
                    )
                }
                composable<Rutas.Planificados> {
                    PlanificadosScreen(
                        onAtras = { nav.popBackStack() },
                        onNuevo = { nav.navigate(Rutas.NuevoPlanificado) },
                        onPagoAnotado = { tipo ->
                            mostrarMensaje(if (tipo == TipoRegistro.GASTO) textoPagoAnotado else textoCobroAnotado)
                        },
                    )
                }
                composable<Rutas.NuevoPlanificado> {
                    NuevoPlanificadoScreen(
                        onAtras = { nav.popBackStack() },
                        onGuardado = {
                            nav.popBackStack()
                            mostrarMensaje(textoPlanificadoGuardado)
                        },
                    )
                }
                composable<Rutas.Deudas> {
                    DeudasScreen(
                        onAtras = { nav.popBackStack() },
                        onDeudaClick = { deudaId -> nav.navigate(Rutas.DetalleDeuda(deudaId)) },
                        onNueva = { tipo -> nav.navigate(Rutas.FormularioDeuda(tipo = tipo.name)) },
                    )
                }
                composable<Rutas.DetalleDeuda> { entradaActual ->
                    val ruta = entradaActual.toRoute<Rutas.DetalleDeuda>()
                    DetalleDeudaScreen(
                        deudaId = ruta.deudaId,
                        abrirPrestarMas = ruta.prestarMas,
                        montoInicial = ruta.monto,
                        onAtras = { nav.popBackStack() },
                        onEditar = { nav.navigate(Rutas.FormularioDeuda(deudaId = ruta.deudaId)) },
                        onEliminada = {
                            nav.popBackStack()
                            mostrarMensaje(textoDeudaEliminada)
                        },
                    )
                }
                composable<Rutas.FormularioDeuda> { entradaActual ->
                    val ruta = entradaActual.toRoute<Rutas.FormularioDeuda>()
                    FormularioDeudaScreen(
                        deudaId = ruta.deudaId,
                        tipoInicial = TipoDeuda.valueOf(ruta.tipo),
                        onAtras = { nav.popBackStack() },
                        onGuardada = { deudaId ->
                            if (ruta.deudaId == null) {
                                // Se reemplaza el formulario por el detalle: "atrás" vuelve a la lista.
                                nav.navigate(Rutas.DetalleDeuda(deudaId)) {
                                    popUpTo<Rutas.FormularioDeuda> { inclusive = true }
                                }
                            } else {
                                nav.popBackStack()
                            }
                            mostrarMensaje(textoDeudaGuardada)
                        },
                        onSumar = { deudaId, monto ->
                            nav.navigate(Rutas.DetalleDeuda(deudaId, prestarMas = true, monto = monto)) {
                                popUpTo<Rutas.FormularioDeuda> { inclusive = true }
                            }
                        },
                    )
                }
                composable<Rutas.Desafios> { DesafiosScreen(onAtras = { nav.popBackStack() }) }
                composable<Rutas.Racha> {
                    RachaScreen(onAtras = { nav.popBackStack() }, onAnotar = { irAPestana(Rutas.Anotar) })
                }
                composable<Rutas.Simulador> {
                    // Anotar y Nueva meta se abren encima del simulador: su flecha "atrás" vuelve a él.
                    SimuladorScreen(
                        onAtras = { nav.popBackStack() },
                        onAnotarGasto = { nav.navigate(Rutas.AnotarCompra) },
                        onCrearMeta = { nav.navigate(Rutas.NuevaMeta) },
                    )
                }
                composable<Rutas.ResumenAnual> {
                    // Solo cierra el resumen, aunque se toque la X y se deslice a la vez.
                    ResumenAnualScreen(onCerrar = { nav.popBackStack<Rutas.ResumenAnual>(inclusive = true) })
                }
                composable<Rutas.AnotarCompra> {
                    AnotarScreen(
                        onAtras = { nav.popBackStack() },
                        onGuardado = { ganado ->
                            irAPestana(Rutas.Inicio)
                            if (ganado != null) recompensa = ganado else mostrarMensaje(textoAnotado)
                        },
                    )
                }
            }

            recompensa?.let { ganado ->
                if (ganado.primeraDelDia) {
                    CelebracionRacha(
                        recompensa = ganado,
                        onCerrar = { recompensa = null },
                        onVerRacha = {
                            recompensa = null
                            nav.navigate(Rutas.Racha)
                        },
                    )
                } else {
                    PremioRapido(
                        recompensa = ganado,
                        onFin = { recompensa = null },
                        modifier = Modifier.align(Alignment.BottomCenter),
                    )
                }
            }
        }
    }
}

/** Ruta de cada opción del menú del Perfil. */
private fun rutaDe(opcion: OpcionPerfil): Any = when (opcion) {
    OpcionPerfil.MIS_CATEGORIAS -> Rutas.MisCategorias
    OpcionPerfil.MIS_MONEDAS -> Rutas.MisMonedas
    OpcionPerfil.PLANIFICADOS -> Rutas.Planificados
    OpcionPerfil.DEUDAS -> Rutas.Deudas
    OpcionPerfil.DESAFIOS -> Rutas.Desafios
    OpcionPerfil.REPORTES -> Rutas.Reportes
    OpcionPerfil.RECORDATORIO -> Rutas.Recordatorio
    OpcionPerfil.SIMULADOR -> Rutas.Simulador
    OpcionPerfil.RESUMEN_ANUAL -> Rutas.ResumenAnual
}

/**
 * El "+" del centro: un círculo verde oscuro con el signo en blanco, sin texto.
 * Ocupa el mismo ancho que una pestaña. Cuando se está en Anotar, lo rodea un aro verde claro.
 */
@Composable
private fun RowScope.BotonAnotar(
    seleccionada: Boolean,
    onClick: () -> Unit,
) {
    val descripcion = stringResource(R.string.nav_anotar)

    Box(
        modifier = Modifier.weight(1f),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.secondary,
            contentColor = MaterialTheme.colorScheme.onSecondary,
            border = if (seleccionada) BorderStroke(4.dp, MaterialTheme.colorScheme.primaryContainer) else null,
            shadowElevation = 4.dp,
            modifier = Modifier
                .size(56.dp)
                .semantics {
                    role = Role.Tab
                    selected = seleccionada
                },
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = descripcion,
                    modifier = Modifier.size(28.dp),
                )
            }
        }
    }
}