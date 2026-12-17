package org.ucb.cashin.ui.perfil

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.ucb.cashin.data.PerfilRepository
import org.ucb.cashin.di.fabricaDe
import org.ucb.cashin.model.Divisa
import org.ucb.cashin.model.ErrorApp
import org.ucb.cashin.model.comoErrorApp

data class MisMonedasUiState(
    val perfilId: String? = null,
    /** En el orden en que se eligieron: es el orden del selector de Anotar. */
    val favoritas: List<Divisa> = emptyList(),
    val cargando: Boolean = true,
    val error: ErrorApp? = null,
    val guardando: Boolean = false,
    val errorGuardar: ErrorApp? = null,
    val guardado: Boolean = false,
) {
    val llena: Boolean get() = favoritas.size >= Divisa.MAX_FAVORITAS
}

/**
 * Elige hasta 2 monedas favoritas para anotar rápido (perfil.monedas_favoritas, migración 011).
 * Bs no se elige: siempre está en el selector de Anotar.
 */
class MisMonedasViewModel(private val perfilRepository: PerfilRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(MisMonedasUiState())
    val uiState: StateFlow<MisMonedasUiState> = _uiState.asStateFlow()

    init {
        cargar()
    }

    fun cargar() {
        viewModelScope.launch {
            _uiState.update { it.copy(cargando = true, error = null) }
            perfilRepository.obtener()
                .onSuccess { perfil ->
                    _uiState.update {
                        it.copy(perfilId = perfil.id, favoritas = Divisa.favoritasDe(perfil.monedasFavoritas), cargando = false)
                    }
                }
                .onFailure { e -> _uiState.update { it.copy(cargando = false, error = e.comoErrorApp()) } }
        }
    }

    /** Marca o desmarca. Con 2 elegidas, primero hay que quitar una para elegir otra. */
    fun alternar(divisa: Divisa) =
        _uiState.update {
            when {
                divisa in it.favoritas -> it.copy(favoritas = it.favoritas - divisa, errorGuardar = null)
                it.llena -> it
                else -> it.copy(favoritas = it.favoritas + divisa, errorGuardar = null)
            }
        }

    fun guardar() {
        val estado = _uiState.value
        val id = estado.perfilId ?: return
        if (estado.guardando) return
        viewModelScope.launch {
            _uiState.update { it.copy(guardando = true, errorGuardar = null) }
            perfilRepository.actualizarMonedasFavoritas(id, estado.favoritas.map { it.codigo })
                .onSuccess { _ -> _uiState.update { it.copy(guardando = false, guardado = true) } }
                .onFailure { e -> _uiState.update { it.copy(guardando = false, errorGuardar = e.comoErrorApp()) } }
        }
    }

    companion object {
        val Factory = fabricaDe { MisMonedasViewModel(it.perfilRepository) }
    }
}
