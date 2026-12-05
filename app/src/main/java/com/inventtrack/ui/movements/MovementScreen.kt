package com.inventtrack.ui.movements

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import com.inventtrack.data.model.TipoMovimiento
import com.inventtrack.di.AppViewModelProvider
import com.inventtrack.ui.components.LoadErrorBanner
import com.inventtrack.ui.components.ScreenContent
import java.time.*
import java.time.format.DateTimeFormatter

@Composable
fun MovementRoute(viewModel: MovementViewModel = viewModel(factory = AppViewModelProvider.Factory)) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    MovementScreen(
        uiState = uiState,
        onTipoChange = viewModel::onTipoChange,
        onProductoChange = viewModel::onProductoChange,
        onCantidadChange = viewModel::onCantidadChange,
        onFechaChange = viewModel::onFechaChange,
        onNotaChange = viewModel::onNotaChange,
        onScanBarcode = viewModel::onScanBarcode,
        onLoteSeleccionado = viewModel::onLoteSeleccionado,
        onCrearLoteChange = viewModel::onCrearLoteChange,
        onNuevoLoteNumeroChange = viewModel::onNuevoLoteNumeroChange,
        onNuevoLoteVencimientoChange = viewModel::onNuevoLoteVencimientoChange,
        onRegistrar = viewModel::registrar,
        onDismissConfirmation = viewModel::dismissConfirmation,
        onRetryLoad = viewModel::reintentarCarga
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MovementScreen(
    uiState: MovementUiState,
    onTipoChange: (TipoMovimiento) -> Unit,
    onProductoChange: (Int) -> Unit,
    onCantidadChange: (String) -> Unit,
    onFechaChange: (LocalDate) -> Unit,
    onNotaChange: (String) -> Unit,
    onScanBarcode: (String) -> Unit,
    onLoteSeleccionado: (String?) -> Unit,
    onCrearLoteChange: (Boolean) -> Unit,
    onNuevoLoteNumeroChange: (String) -> Unit,
    onNuevoLoteVencimientoChange: (LocalDate) -> Unit,
    onRegistrar: () -> Unit,
    onDismissConfirmation: () -> Unit,
    onRetryLoad: () -> Unit = {}
) {
    val context = LocalContext.current
    var menu by remember { mutableStateOf(false) }
    var calendar by rememberSaveable { mutableStateOf(false) }
    var lotesMenu by remember { mutableStateOf(false) }
    var calendarLote by rememberSaveable { mutableStateOf(false) }
    val formatter = remember { DateTimeFormatter.ofPattern("dd/MM/yyyy") }
    
    ScreenContent("Registrar movimiento") {
        if (uiState.isLoading) LinearProgressIndicator(Modifier.fillMaxWidth())
        uiState.loadError?.let { LoadErrorBanner(it, onRetryLoad, isRetrying = uiState.isRetrying) }
        
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            IconButton(onClick = {
                val scanner = GmsBarcodeScanning.getClient(context)
                scanner.startScan().addOnSuccessListener { barcode ->
                    barcode.rawValue?.let { onScanBarcode(it) }
                }
            }) {
                Icon(Icons.Default.QrCodeScanner, contentDescription = "Escanear producto")
            }
        }
        
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            TipoMovimiento.entries.forEachIndexed { index, tipo ->
                SegmentedButton(selected = uiState.tipo == tipo, onClick = { onTipoChange(tipo) },
                    enabled = !uiState.isSaving,
                    shape = SegmentedButtonDefaults.itemShape(index, 2)) {
                    Text(if (tipo == TipoMovimiento.ENTRADA) "Entrada" else "Salida")
                }
            }
        }
        
        ExposedDropdownMenuBox(expanded = menu, onExpandedChange = { if (!uiState.isSaving) menu = it }) {
            OutlinedTextField(value = uiState.producto?.nombre.orEmpty(), onValueChange = {}, readOnly = true,
                enabled = !uiState.isSaving,
                label = { Text("Producto") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(menu) },
                modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth())
            ExposedDropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                uiState.productos.forEach { product ->
                    DropdownMenuItem(text = { Text(product.nombre) }, onClick = { onProductoChange(product.id); menu = false })
                }
            }
        }
        
        if (!uiState.isLoading && uiState.productos.isEmpty()) Text("No hay productos disponibles.")
        uiState.producto?.let { Text("Existencias: ${it.stockActual} unidades") }
        
        if (uiState.producto != null) {
            if (uiState.tipo == TipoMovimiento.ENTRADA) {
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Checkbox(checked = uiState.crearLote, onCheckedChange = onCrearLoteChange)
                    Text("Crear nuevo lote")
                }
                
                if (uiState.crearLote) {
                    OutlinedTextField(value = uiState.nuevoLoteNumero, onValueChange = onNuevoLoteNumeroChange, label = { Text("Número de Lote") }, modifier = Modifier.fillMaxWidth())
                    OutlinedButton(onClick = { calendarLote = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("Vencimiento: ${uiState.nuevoLoteVencimiento?.format(formatter) ?: "Seleccionar"}")
                    }
                } else if (uiState.lotes.isNotEmpty()) {
                    ExposedDropdownMenuBox(expanded = lotesMenu, onExpandedChange = { lotesMenu = it }) {
                        val loteName = uiState.lotes.find { it.id == uiState.loteSeleccionado }?.numeroLote ?: "Seleccionar lote (opcional)"
                        OutlinedTextField(value = loteName, onValueChange = {}, readOnly = true, label = { Text("Lote existente") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(lotesMenu) },
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth())
                        ExposedDropdownMenu(expanded = lotesMenu, onDismissRequest = { lotesMenu = false }) {
                            DropdownMenuItem(text = { Text("Ninguno") }, onClick = { onLoteSeleccionado(null); lotesMenu = false })
                            uiState.lotes.forEach { lote ->
                                DropdownMenuItem(text = { Text("${lote.numeroLote} (Cant: ${lote.cantidad})") }, onClick = { onLoteSeleccionado(lote.id); lotesMenu = false })
                            }
                        }
                    }
                }
            } else if (uiState.tipo == TipoMovimiento.SALIDA && uiState.lotes.any { it.cantidad > 0 }) {
                ExposedDropdownMenuBox(expanded = lotesMenu, onExpandedChange = { lotesMenu = it }) {
                    val loteName = uiState.lotes.find { it.id == uiState.loteSeleccionado }?.numeroLote ?: "Seleccionar lote sugerido"
                    OutlinedTextField(value = loteName, onValueChange = {}, readOnly = true, label = { Text("Lote (Sugerencia FEFO)") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(lotesMenu) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth())
                    ExposedDropdownMenu(expanded = lotesMenu, onDismissRequest = { lotesMenu = false }) {
                        uiState.lotes.filter { it.cantidad > 0 }.sortedBy { it.fechaVencimiento }.forEach { lote ->
                            DropdownMenuItem(text = { Text("${lote.numeroLote} - Vence: ${lote.fechaVencimiento.format(formatter)} (Cant: ${lote.cantidad})") }, 
                                onClick = { onLoteSeleccionado(lote.id); lotesMenu = false })
                        }
                    }
                }
            }
        }

        OutlinedTextField(value = uiState.cantidad, onValueChange = onCantidadChange, enabled = !uiState.isSaving,
            label = { Text("Cantidad") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth())
        OutlinedButton(onClick = { calendar = true }, enabled = !uiState.isSaving, modifier = Modifier.fillMaxWidth()) {
            Text("Fecha: ${uiState.fecha.format(formatter)} · Cambiar")
        }
        OutlinedTextField(value = uiState.nota, onValueChange = onNotaChange, enabled = !uiState.isSaving, label = { Text("Observación (opcional)") },
            minLines = 3, modifier = Modifier.fillMaxWidth())
        uiState.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        Button(onClick = onRegistrar, enabled = !uiState.isSaving && !uiState.isLoading && uiState.productos.isNotEmpty(),
            modifier = Modifier.fillMaxWidth()) {
            if (uiState.isSaving) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
            else Text("Confirmar movimiento")
        }
    }
    
    uiState.confirmacion?.let { message ->
        AlertDialog(onDismissRequest = onDismissConfirmation, title = { Text("Movimiento registrado") },
            text = { Text(message) }, confirmButton = { TextButton(onClick = onDismissConfirmation) { Text("Aceptar") } })
    }
    
    if (calendar) {
        val state = rememberDatePickerState(initialSelectedDateMillis = uiState.fecha.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
        DatePickerDialog(onDismissRequest = { calendar = false }, confirmButton = {
            TextButton(onClick = {
                state.selectedDateMillis?.let { onFechaChange(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) }
                calendar = false
            }) { Text("Aceptar") }
        }, dismissButton = { TextButton(onClick = { calendar = false }) { Text("Cancelar") } }) { DatePicker(state) }
    }
    
    if (calendarLote) {
        val initialDate = uiState.nuevoLoteVencimiento ?: LocalDate.now()
        val state = rememberDatePickerState(initialSelectedDateMillis = initialDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
        DatePickerDialog(onDismissRequest = { calendarLote = false }, confirmButton = {
            TextButton(onClick = {
                state.selectedDateMillis?.let { onNuevoLoteVencimientoChange(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) }
                calendarLote = false
            }) { Text("Aceptar") }
        }, dismissButton = { TextButton(onClick = { calendarLote = false }) { Text("Cancelar") } }) { DatePicker(state) }
    }
}
