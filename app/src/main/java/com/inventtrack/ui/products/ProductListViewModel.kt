package com.inventtrack.ui.products

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.inventtrack.data.model.Producto
import com.inventtrack.data.repository.CategoryRepository
import com.inventtrack.data.repository.LoteRepository
import com.inventtrack.data.repository.MovementRepository
import com.inventtrack.data.repository.ProductRepository
import com.inventtrack.domain.InventoryCalculations
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProductListUiState(
    val isLoading: Boolean = false,
    val productos: List<ProductoInfo> = emptyList(),
    val categorias: List<String> = emptyList(),
    val query: String = "",
    val categoriaSeleccionada: String = "Todos",
    val soloStockBajo: Boolean = false,
    val porVencer: Boolean = false,
    val orden: String = "Nombre",
    val productoAEliminar: ProductoInfo? = null
)

data class ProductoInfo(
    val producto: Producto,
    val tieneMovimientos: Boolean,
    val cobertura: Int?,
    val cantidadSugerida: Int,
    val lotesPorVencer: Boolean
)

class ProductListViewModel(
    private val productRepository: ProductRepository,
    private val categoryRepository: CategoryRepository,
    private val movementRepository: MovementRepository,
    private val loteRepository: LoteRepository
) : ViewModel() {

    private val _query = MutableStateFlow("")
    private val _categoriaSeleccionada = MutableStateFlow("Todos")
    private val _soloStockBajo = MutableStateFlow(false)
    private val _porVencer = MutableStateFlow(false)
    private val _orden = MutableStateFlow("Nombre")
    
    private val _productoAEliminar = MutableStateFlow<ProductoInfo?>(null)
    private val _isLoading = MutableStateFlow(false)

    private data class FilterState(
        val query: String,
        val categoriaSeleccionada: String,
        val soloStockBajo: Boolean,
        val porVencer: Boolean,
        val orden: String,
        val productoAEliminar: ProductoInfo?,
        val isLoading: Boolean
    )

    private val _filterState1 = combine(_query, _categoriaSeleccionada, _soloStockBajo, _porVencer) { q, cat, bajo, vencer -> 
        listOf(q, cat, bajo, vencer) 
    }
    private val _filterState2 = combine(_orden, _productoAEliminar, _isLoading) { ord, prod, loading -> 
        listOf(ord, prod, loading) 
    }

    private val _filterState = combine(_filterState1, _filterState2) { f1, f2 -> 
        FilterState(
            query = f1[0] as String,
            categoriaSeleccionada = f1[1] as String,
            soloStockBajo = f1[2] as Boolean,
            porVencer = f1[3] as Boolean,
            orden = f2[0] as String,
            productoAEliminar = f2[1] as ProductoInfo?,
            isLoading = f2[2] as Boolean
        )
    }

    val uiState: StateFlow<ProductListUiState> = combine(
        productRepository.observeProducts(),
        categoryRepository.observeCategories(),
        movementRepository.observeMovements(),
        loteRepository.observeProximosAVencer(30),
        _filterState
    ) { productos, categorias, movimientos, lotesVencer, filter ->
        
        val productInfos = productos.filter { it.activo }.map { prod ->
            val prodsLotesVencer = lotesVencer.any { it.productoId == prod.id && it.cantidad > 0 }
            ProductoInfo(
                producto = prod,
                tieneMovimientos = movimientos.any { it.productoId == prod.id },
                cobertura = InventoryCalculations.calcularCobertura(prod, movimientos),
                cantidadSugerida = InventoryCalculations.calcularCantidadSugerida(prod),
                lotesPorVencer = prodsLotesVencer
            )
        }

        var filteredProducts = productInfos.filter { info ->
            val p = info.producto
            (filter.categoriaSeleccionada == "Todos" || p.categoria == filter.categoriaSeleccionada) &&
            (p.nombre.contains(filter.query, ignoreCase = true) || p.codigoBarras?.contains(filter.query, ignoreCase = true) == true) &&
            (!filter.soloStockBajo || p.tieneStockBajo) &&
            (!filter.porVencer || info.lotesPorVencer)
        }
        
        filteredProducts = when (filter.orden) {
            "Stock" -> filteredProducts.sortedBy { it.producto.stockActual }
            "Precio" -> filteredProducts.sortedBy { it.producto.precio }
            else -> filteredProducts.sortedBy { it.producto.nombre }
        }

        val categoriesList = listOf("Todos") + categorias.map { it.nombre }

        ProductListUiState(
            isLoading = filter.isLoading,
            productos = filteredProducts,
            categorias = categoriesList,
            query = filter.query,
            categoriaSeleccionada = filter.categoriaSeleccionada,
            soloStockBajo = filter.soloStockBajo,
            porVencer = filter.porVencer,
            orden = filter.orden,
            productoAEliminar = filter.productoAEliminar
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ProductListUiState(isLoading = true)
    )

    fun onQueryChange(query: String) { _query.value = query }
    fun onCategoryChange(categoria: String) { _categoriaSeleccionada.value = categoria }
    fun onSoloStockBajoChange(bajo: Boolean) { _soloStockBajo.value = bajo }
    fun onPorVencerChange(vencer: Boolean) { _porVencer.value = vencer }
    fun onOrdenChange(orden: String) { _orden.value = orden }

    fun onDeleteRequest(producto: ProductoInfo?) { _productoAEliminar.value = producto }

    fun confirmDelete() {
        val info = _productoAEliminar.value ?: return
        viewModelScope.launch {
            _isLoading.update { true }
            if (info.tieneMovimientos) {
                productRepository.upsert(info.producto.copy(activo = false))
            } else {
                productRepository.delete(info.producto.id)
            }
            _productoAEliminar.value = null
            _isLoading.update { false }
        }
    }
}
