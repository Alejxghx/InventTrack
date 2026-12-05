package com.inventtrack.ui.movements

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.inventtrack.data.model.Producto
import com.inventtrack.data.model.TipoMovimiento
import com.inventtrack.data.model.Lote
import com.inventtrack.data.repository.LoteRepository
import com.inventtrack.data.repository.MovementRepository
import com.inventtrack.data.repository.ProductRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID

data class MovementUiState(
    val productos: List<Producto> = emptyList(),
    val lotes: List<Lote> = emptyList(),
    val tipo: TipoMovimiento = TipoMovimiento.ENTRADA,
    val productoSeleccionado: Int? = null,
    val loteSeleccionado: String? = null,
    val crearLote: Boolean = false,
    val nuevoLoteNumero: String = "",
    val nuevoLoteVencimiento: LocalDate? = null,
    val cantidad: String = "",
    val fecha: LocalDate = LocalDate.now(),
    val nota: String = "",
    val error: String? = null,
    val confirmacion: String? = null,
    val isSaving: Boolean = false,
    val isLoading: Boolean = true,
    /** Error al cargar los productos (p. ej. sin conexión); se muestra con un botón Reintentar. */
    val loadError: String? = null,
    val isRetrying: Boolean = false
) {
    val producto: Producto? get() = productos.find { it.id == productoSeleccionado }
}

class MovementViewModel(
    private val productRepository: ProductRepository,
    private val movementRepository: MovementRepository,
    private val loteRepository: LoteRepository
) : ViewModel() {
    private val form = MutableStateFlow(MovementUiState())
    private val _lotes = MutableStateFlow<List<Lote>>(emptyList())

    val uiState: StateFlow<MovementUiState> = combine(
        productRepository.observeProducts(), productRepository.observeLoadError(), _lotes, form
    ) { products, loadError, lotesList, state -> 
        val suggested = if (state.tipo == TipoMovimiento.SALIDA) {
            lotesList.filter { it.cantidad > 0 }.minByOrNull { it.fechaVencimiento }?.id
        } else null
        
        state.copy(
            productos = products, 
            isLoading = false, 
            loadError = loadError, 
            lotes = lotesList,
            loteSeleccionado = state.loteSeleccionado ?: suggested
        )
    }
        .catch { emit(form.value.copy(isLoading = false, error = "No se pudieron cargar los productos.")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), form.value)

    private fun edit(transform: (MovementUiState) -> MovementUiState) {
        form.update { if (it.isSaving) it else transform(it).copy(error = null, confirmacion = null) }
    }

    fun onTipoChange(tipo: TipoMovimiento) = edit { it.copy(tipo = tipo, loteSeleccionado = null, crearLote = false) }
    fun onProductoChange(id: Int) {
        edit { it.copy(productoSeleccionado = id, loteSeleccionado = null) }
        viewModelScope.launch {
            loteRepository.observeLotes(id).collect { ls -> _lotes.value = ls }
        }
    }
    
    fun onScanBarcode(barcode: String) {
        val prod = form.value.productos.find { it.codigoBarras == barcode }
        if (prod != null) {
            onProductoChange(prod.id)
        } else {
            form.update { it.copy(error = "Producto no encontrado con el código $barcode") }
        }
    }

    fun onLoteSeleccionado(idLote: String?) = edit { it.copy(loteSeleccionado = idLote, crearLote = false) }
    fun onCrearLoteChange(crear: Boolean) = edit { it.copy(crearLote = crear, loteSeleccionado = null) }
    fun onNuevoLoteNumeroChange(numero: String) = edit { it.copy(nuevoLoteNumero = numero) }
    fun onNuevoLoteVencimientoChange(vencimiento: LocalDate) = edit { it.copy(nuevoLoteVencimiento = vencimiento) }

    fun onCantidadChange(cantidad: String) = edit { it.copy(cantidad = cantidad) }
    fun onFechaChange(fecha: LocalDate) = edit { it.copy(fecha = fecha) }
    fun onNotaChange(nota: String) = edit { it.copy(nota = nota) }
    fun dismissConfirmation() { form.update { it.copy(confirmacion = null) } }

    fun reintentarCarga() {
        if (form.value.isRetrying) return
        viewModelScope.launch {
            form.update { it.copy(isRetrying = true) }
            productRepository.refresh()
            form.update { it.copy(isRetrying = false) }
        }
    }

    fun registrar() {
        val state = form.value
        if (state.isSaving) return
        val amount = state.cantidad.trim().toIntOrNull()
        val error = when {
            state.productoSeleccionado == null -> "Selecciona un producto."
            state.cantidad.isBlank() -> "Ingresa una cantidad."
            amount == null -> "Ingresa una cantidad entera dentro del límite permitido."
            amount <= 0 -> "La cantidad debe ser mayor que cero."
            state.tipo == TipoMovimiento.ENTRADA && state.crearLote && state.nuevoLoteNumero.isBlank() -> "Ingresa el número de lote."
            state.tipo == TipoMovimiento.ENTRADA && state.crearLote && state.nuevoLoteVencimiento == null -> "Ingresa la fecha de vencimiento."
            else -> null
        }
        if (error != null) {
            form.update { it.copy(error = error) }
            return
        }
        val productId = requireNotNull(state.productoSeleccionado)
        val quantity = requireNotNull(amount)
        form.update { it.copy(isSaving = true, error = null, confirmacion = null) }
        viewModelScope.launch {
            try {
                val product = productRepository.getProduct(productId)
                val stockError = when {
                    product == null -> "El producto ya no existe. Selecciona otro."
                    state.tipo == TipoMovimiento.SALIDA && quantity > product.stockActual ->
                        "La salida supera las existencias disponibles (${product.stockActual})."
                    state.tipo == TipoMovimiento.ENTRADA && quantity > Int.MAX_VALUE - product.stockActual ->
                        "La cantidad supera el límite permitido."
                    else -> null
                }
                if (stockError != null) {
                    form.update { it.copy(error = stockError) }
                    return@launch
                }
                
                if (state.tipo == TipoMovimiento.ENTRADA && state.crearLote) {
                    val nuevoLote = Lote(UUID.randomUUID().toString(), productId, state.nuevoLoteNumero, state.nuevoLoteVencimiento!!, quantity)
                    loteRepository.upsert(nuevoLote)
                } else if (state.tipo == TipoMovimiento.ENTRADA && state.loteSeleccionado != null) {
                    val lote = state.lotes.find { it.id == state.loteSeleccionado }
                    if (lote != null) {
                        loteRepository.upsert(lote.copy(cantidad = lote.cantidad + quantity))
                    }
                } else if (state.tipo == TipoMovimiento.SALIDA && state.loteSeleccionado != null) {
                    val lote = state.lotes.find { it.id == state.loteSeleccionado }
                    if (lote != null) {
                        val newQty = (lote.cantidad - quantity).coerceAtLeast(0)
                        loteRepository.upsert(lote.copy(cantidad = newQty))
                    }
                }

                movementRepository.register(
                    productId, state.tipo, quantity, state.fecha.atTime(java.time.LocalTime.now()), state.nota
                ).onSuccess { movement ->
                    val type = if (movement.esEntrada) "Entrada" else "Salida"
                    form.update {
                        it.copy(cantidad = "", nota = "", confirmacion =
                            "$type de ${movement.cantidad} unidades de ${movement.productoNombre} registrada.",
                            crearLote = false, nuevoLoteNumero = "", nuevoLoteVencimiento = null)
                    }
                }.onFailure { failure ->
                    if (failure is CancellationException) throw failure
                    form.update { it.copy(error = failure.message ?: "No se pudo registrar el movimiento.") }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                form.update { it.copy(error = failure.message ?: "No se pudo registrar el movimiento.") }
            } finally {
                form.update { it.copy(isSaving = false) }
            }
        }
    }
}
