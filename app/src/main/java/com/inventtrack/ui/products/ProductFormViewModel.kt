package com.inventtrack.ui.products

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.inventtrack.data.model.Producto
import com.inventtrack.data.repository.ProductRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProductFormUiState(
    val isEditing: Boolean = false,
    val nombre: String = "",
    val categoria: String = "",
    val descripcion: String = "",
    val precio: String = "",
    val stockActual: String = "",
    val stockMinimo: String = "",
    val codigoBarras: String? = null,
    val isSaving: Boolean = false,
    val nameError: String? = null,
    val priceError: String? = null,
    val stockError: String? = null,
    val stockMinimoError: String? = null,
    val categoryError: String? = null,
    /** Error al guardar (sin conexión, sin permiso, código repetido...). */
    val saveError: String? = null,
    val categoriasDisponibles: List<String> = emptyList(),
    val lotes: List<com.inventtrack.data.model.Lote> = emptyList()
)

class ProductFormViewModel(
    savedStateHandle: SavedStateHandle,
    private val productRepository: ProductRepository,
    private val categoryRepository: com.inventtrack.data.repository.CategoryRepository,
    private val loteRepository: com.inventtrack.data.repository.LoteRepository
) : ViewModel() {

    private val productId: String? = savedStateHandle["id"]

    private val _uiState = MutableStateFlow(ProductFormUiState(isEditing = !productId.isNullOrBlank()))
    val uiState: StateFlow<ProductFormUiState> = _uiState.asStateFlow()

    private val _navigateBack = MutableSharedFlow<Unit>()
    val navigateBack: SharedFlow<Unit> = _navigateBack.asSharedFlow()

    init {
        viewModelScope.launch {
            categoryRepository.observeCategories().collect { cats ->
                _uiState.update { it.copy(categoriasDisponibles = cats.map { c -> c.nombre }) }
            }
        }
        
        productId?.toIntOrNull()?.let { id ->
            viewModelScope.launch {
                val producto = productRepository.getProduct(id)
                if (producto != null) {
                    _uiState.update {
                        it.copy(
                            isEditing = true,
                            nombre = producto.nombre,
                            categoria = producto.categoria,
                            descripcion = producto.descripcion,
                            precio = producto.precio.toString(),
                            stockActual = producto.stockActual.toString(),
                            stockMinimo = producto.stockMinimo.toString(),
                            codigoBarras = producto.codigoBarras
                        )
                    }
                    loteRepository.observeLotes(id).collect { ls ->
                        _uiState.update { it.copy(lotes = ls) }
                    }
                } else {
                    _uiState.update { it.copy(saveError = "Producto no encontrado") }
                }
            }
        }
    }

    fun onNombreChange(nombre: String) {
        _uiState.update { it.copy(nombre = nombre, nameError = null) }
    }

    fun onCategoriaChange(categoria: String) {
        _uiState.update { it.copy(categoria = categoria, categoryError = null) }
    }

    fun onDescripcionChange(descripcion: String) {
        _uiState.update { it.copy(descripcion = descripcion) }
    }

    fun onPrecioChange(precio: String) {
        _uiState.update { it.copy(precio = precio, priceError = null) }
    }

    fun onStockActualChange(stock: String) {
        _uiState.update { it.copy(stockActual = stock, stockError = null) }
    }

    fun onStockMinimoChange(stock: String) {
        _uiState.update { it.copy(stockMinimo = stock, stockMinimoError = null) }
    }
    
    fun onCodigoBarrasChange(codigo: String) {
        _uiState.update { it.copy(codigoBarras = codigo) }
    }

    fun saveProduct() {
        val currentState = _uiState.value
        val nameValid = currentState.nombre.isNotBlank()
        val parsedPrice = currentState.precio.toDoubleOrNull()
        val priceValid = parsedPrice != null && parsedPrice >= 0
        val parsedStock = currentState.stockActual.toIntOrNull()
        val stockValid = parsedStock != null && parsedStock >= 0
        val parsedStockMinimo = currentState.stockMinimo.toIntOrNull()
        val stockMinimoValid = parsedStockMinimo != null && parsedStockMinimo >= 0
        
        val catValid = currentState.categoriasDisponibles.contains(currentState.categoria) || currentState.categoriasDisponibles.isEmpty()

        if (!nameValid || !priceValid || !stockValid || !stockMinimoValid || !catValid) {
            _uiState.update {
                it.copy(
                    nameError = if (nameValid) null else "El nombre no puede estar vacío",
                    priceError = if (priceValid) null else "Precio inválido o negativo",
                    stockError = if (stockValid) null else "Stock inválido o negativo",
                    stockMinimoError = if (stockMinimoValid) null else "Stock mínimo inválido o negativo",
                    categoryError = if (catValid) null else "Categoría no válida"
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, saveError = null) }
            val product = Producto(
                id = productId?.toIntOrNull() ?: 0,
                nombre = currentState.nombre,
                categoria = currentState.categoria,
                descripcion = currentState.descripcion,
                precio = parsedPrice ?: 0.0,
                stockActual = parsedStock ?: 0,
                stockMinimo = parsedStockMinimo ?: 0,
                codigoBarras = currentState.codigoBarras
            )

            // Con Supabase upsert lanza una excepción con el mensaje ya traducido.
            val result = try {
                Result.success(productRepository.upsert(product))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
            result.onSuccess {
                _uiState.update { it.copy(isSaving = false) }
                _navigateBack.emit(Unit)
            }.onFailure { error ->
                _uiState.update {
                    it.copy(isSaving = false, saveError = error.message ?: "No se pudo guardar el producto.")
                }
            }
        }
    }
}
