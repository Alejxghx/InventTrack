package com.inventtrack.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.inventtrack.data.model.Producto
import com.inventtrack.di.AppViewModelProvider
import com.inventtrack.ui.products.ProductoInfo
import com.inventtrack.ui.products.ProductListUiState
import com.inventtrack.ui.products.ProductListViewModel

@Composable
fun ProductListRoute(
    onNavigateToAdd: () -> Unit,
    onNavigateToEdit: (Int) -> Unit,
    viewModel: ProductListViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    ProductListScreen(
        uiState = uiState,
        onQueryChange = viewModel::onQueryChange,
        onCategoryChange = viewModel::onCategoryChange,
        onSoloStockBajoChange = viewModel::onSoloStockBajoChange,
        onPorVencerChange = viewModel::onPorVencerChange,
        onOrdenChange = viewModel::onOrdenChange,
        onNavigateToAdd = onNavigateToAdd,
        onNavigateToEdit = onNavigateToEdit,
        onDeleteRequest = viewModel::onDeleteRequest,
        onConfirmDelete = viewModel::confirmDelete,
        onDismissDelete = { viewModel.onDeleteRequest(null) }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductListScreen(
    uiState: ProductListUiState,
    onQueryChange: (String) -> Unit,
    onCategoryChange: (String) -> Unit,
    onSoloStockBajoChange: (Boolean) -> Unit,
    onPorVencerChange: (Boolean) -> Unit,
    onOrdenChange: (String) -> Unit,
    onNavigateToAdd: () -> Unit,
    onNavigateToEdit: (Int) -> Unit,
    onDeleteRequest: (ProductoInfo) -> Unit,
    onConfirmDelete: () -> Unit,
    onDismissDelete: () -> Unit
) {
    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = onNavigateToAdd) {
                Icon(Icons.Default.Add, contentDescription = "Agregar producto")
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
        ) {
            OutlinedTextField(
                value = uiState.query,
                onValueChange = onQueryChange,
                label = { Text("Buscar producto (nombre o código)") },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(8.dp))

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(uiState.categorias) { categoria ->
                    FilterChip(
                        selected = uiState.categoriaSeleccionada == categoria,
                        onClick = { onCategoryChange(categoria) },
                        label = { Text(categoria) }
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = uiState.soloStockBajo,
                    onClick = { onSoloStockBajoChange(!uiState.soloStockBajo) },
                    label = { Text("Solo stock bajo") }
                )
                FilterChip(
                    selected = uiState.porVencer,
                    onClick = { onPorVencerChange(!uiState.porVencer) },
                    label = { Text("Por vencer") }
                )
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            var expandedOrder by remember { mutableStateOf(false) }
            ExposedDropdownMenuBox(
                expanded = expandedOrder,
                onExpandedChange = { expandedOrder = !expandedOrder }
            ) {
                OutlinedTextField(
                    value = "Orden: ${uiState.orden}",
                    onValueChange = {},
                    readOnly = true,
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedOrder) },
                    colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().menuAnchor()
                )
                ExposedDropdownMenu(
                    expanded = expandedOrder,
                    onDismissRequest = { expandedOrder = false }
                ) {
                    listOf("Nombre", "Stock", "Precio").forEach { ord ->
                        DropdownMenuItem(
                            text = { Text(ord) },
                            onClick = {
                                onOrdenChange(ord)
                                expandedOrder = false
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (uiState.isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(uiState.productos) { info ->
                        ProductCard(
                            info = info,
                            onEdit = { onNavigateToEdit(info.producto.id) },
                            onDelete = { onDeleteRequest(info) }
                        )
                    }
                }
            }
        }
    }

    uiState.productoAEliminar?.let { info ->
        val actionText = if (info.tieneMovimientos) "Archivar" else "Eliminar"
        AlertDialog(
            onDismissRequest = onDismissDelete,
            title = { Text("$actionText producto") },
            text = { Text("¿Estás seguro de que deseas $actionText ${info.producto.nombre}?") },
            confirmButton = {
                TextButton(onClick = onConfirmDelete) {
                    Text(actionText)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissDelete) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
fun ProductCard(info: ProductoInfo, onEdit: () -> Unit, onDelete: () -> Unit) {
    val producto = info.producto
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = producto.nombre, style = MaterialTheme.typography.titleMedium)
                Text(text = producto.categoria, style = MaterialTheme.typography.bodyMedium)
                Text(text = "Existencias: ${producto.stockActual} unidades", style = MaterialTheme.typography.bodyMedium)
                if (info.cobertura != null) {
                    Text(text = "Alcanza para ~${info.cobertura} días", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    StatusChip(stockActual = producto.stockActual, stockMinimo = producto.stockMinimo)
                    if (info.lotesPorVencer) {
                        Surface(
                            color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.1f),
                            shape = MaterialTheme.shapes.small
                        ) {
                            Text(
                                text = "Lotes por vencer",
                                color = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }
            Row {
                IconButton(onClick = onEdit) { 
                    Icon(Icons.Default.Edit, contentDescription = "Editar producto")
                }
                IconButton(onClick = onDelete) { 
                    Icon(if (info.tieneMovimientos) Icons.Default.Archive else Icons.Default.Delete, contentDescription = "Eliminar o archivar producto")
                }
            }
        }
    }
}

@Composable
fun StatusChip(stockActual: Int, stockMinimo: Int) {
    val esStockBajo = stockActual <= stockMinimo
    val color = if (esStockBajo) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    val texto = if (esStockBajo) "Stock Bajo" else "Stock Normal"
    
    Surface(
        color = color.copy(alpha = 0.1f),
        shape = MaterialTheme.shapes.small
    ) {
        Text(
            text = texto,
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall
        )
    }
}
