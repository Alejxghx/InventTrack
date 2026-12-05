package com.inventtrack.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import com.inventtrack.di.AppViewModelProvider
import com.inventtrack.ui.products.ProductFormUiState
import com.inventtrack.ui.products.ProductFormViewModel
import java.time.LocalDate
import java.time.temporal.ChronoUnit

@Composable
fun ProductFormRoute(
    onNavigateBack: () -> Unit,
    viewModel: ProductFormViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.navigateBack.collect {
            onNavigateBack()
        }
    }

    ProductFormScreen(
        uiState = uiState,
        onNombreChange = viewModel::onNombreChange,
        onCategoriaChange = viewModel::onCategoriaChange,
        onDescripcionChange = viewModel::onDescripcionChange,
        onPrecioChange = viewModel::onPrecioChange,
        onStockActualChange = viewModel::onStockActualChange,
        onStockMinimoChange = viewModel::onStockMinimoChange,
        onCodigoBarrasChange = viewModel::onCodigoBarrasChange,
        onSaveProduct = viewModel::saveProduct,
        onNavigateBack = onNavigateBack
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductFormScreen(
    uiState: ProductFormUiState,
    onNombreChange: (String) -> Unit,
    onCategoriaChange: (String) -> Unit,
    onDescripcionChange: (String) -> Unit,
    onPrecioChange: (String) -> Unit,
    onStockActualChange: (String) -> Unit,
    onStockMinimoChange: (String) -> Unit,
    onCodigoBarrasChange: (String) -> Unit,
    onSaveProduct: () -> Unit,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    var expandedCategory by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (uiState.isEditing) "Editar Producto" else "Nuevo Producto") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            OutlinedTextField(
                value = uiState.nombre,
                onValueChange = onNombreChange,
                label = { Text("Nombre del producto") },
                isError = uiState.nameError != null,
                supportingText = { uiState.nameError?.let { Text(it) } },
                modifier = Modifier.fillMaxWidth()
            )

            ExposedDropdownMenuBox(
                expanded = expandedCategory,
                onExpandedChange = { expandedCategory = !expandedCategory }
            ) {
                OutlinedTextField(
                    value = uiState.categoria,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Categoría") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedCategory) },
                    colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                    isError = uiState.categoryError != null,
                    supportingText = { uiState.categoryError?.let { Text(it) } },
                    modifier = Modifier.fillMaxWidth().menuAnchor()
                )
                ExposedDropdownMenu(
                    expanded = expandedCategory,
                    onDismissRequest = { expandedCategory = false }
                ) {
                    uiState.categoriasDisponibles.forEach { cat ->
                        DropdownMenuItem(
                            text = { Text(cat) },
                            onClick = {
                                onCategoriaChange(cat)
                                expandedCategory = false
                            }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = uiState.descripcion,
                onValueChange = onDescripcionChange,
                label = { Text("Descripción") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3
            )

            OutlinedTextField(
                value = uiState.precio,
                onValueChange = onPrecioChange,
                label = { Text("Precio unitario") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                isError = uiState.priceError != null,
                supportingText = { uiState.priceError?.let { Text(it) } },
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                OutlinedTextField(
                    value = uiState.stockActual,
                    onValueChange = onStockActualChange,
                    label = { Text("Stock actual") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = uiState.stockError != null,
                    supportingText = { uiState.stockError?.let { Text(it) } },
                    readOnly = uiState.isEditing,
                    modifier = Modifier.weight(1f)
                )

                OutlinedTextField(
                    value = uiState.stockMinimo,
                    onValueChange = onStockMinimoChange,
                    label = { Text("Stock mínimo") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = uiState.stockMinimoError != null,
                    supportingText = { uiState.stockMinimoError?.let { Text(it) } },
                    modifier = Modifier.weight(1f)
                )
            }
            
            OutlinedTextField(
                value = uiState.codigoBarras ?: "",
                onValueChange = onCodigoBarrasChange,
                label = { Text("Código de barras") },
                modifier = Modifier.fillMaxWidth(),
                trailingIcon = {
                    IconButton(onClick = {
                        val scanner = GmsBarcodeScanning.getClient(context)
                        scanner.startScan()
                            .addOnSuccessListener { barcode ->
                                barcode.rawValue?.let { onCodigoBarrasChange(it) }
                            }
                    }) {
                        Icon(Icons.Default.QrCodeScanner, contentDescription = "Escanear")
                    }
                }
            )
            
            if (uiState.isEditing && uiState.lotes.isNotEmpty()) {
                Text("Lotes", style = MaterialTheme.typography.titleMedium)
                uiState.lotes.forEach { lote ->
                    val diasRestantes = ChronoUnit.DAYS.between(LocalDate.now(), lote.fechaVencimiento)
                    val color = when {
                        diasRestantes < 0 -> MaterialTheme.colorScheme.error
                        diasRestantes <= 30 -> MaterialTheme.colorScheme.tertiary
                        else -> MaterialTheme.colorScheme.primary
                    }
                    SuggestionChip(
                        onClick = { },
                        label = { Text("${lote.numeroLote} - Vence: ${lote.fechaVencimiento} (Cant: ${lote.cantidad})") },
                        colors = SuggestionChipDefaults.suggestionChipColors(containerColor = color.copy(alpha = 0.2f))
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            uiState.saveError?.let { Text(it, color = MaterialTheme.colorScheme.error) }

            Button(
                onClick = onSaveProduct,
                modifier = Modifier.fillMaxWidth(),
                enabled = !uiState.isSaving
            ) {
                if (uiState.isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp))
                } else {
                    Text("Guardar Producto")
                }
            }
        }
    }
}
