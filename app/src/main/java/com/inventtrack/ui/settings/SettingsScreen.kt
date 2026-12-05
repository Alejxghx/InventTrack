package com.inventtrack.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.inventtrack.di.AppViewModelProvider
import com.inventtrack.ui.components.ObserveAsEvents
import com.inventtrack.ui.components.ScreenContent
import com.inventtrack.ui.theme.AvailableGreen
import com.inventtrack.ui.theme.CriticalRed
import com.inventtrack.ui.theme.SecondaryTeal
import com.inventtrack.ui.theme.Shapes
import com.inventtrack.ui.theme.SurfaceLight

@Composable
fun SettingsRoute(
    onCategoriesClick: () -> Unit,
    onHistoryClick: () -> Unit,
    onAnalyticsClick: () -> Unit,
    onLoggedOut: () -> Unit,
    viewModel: SettingsViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    ObserveAsEvents(viewModel.events) { event ->
        when (event) {
            SettingsEvent.LoggedOut -> onLoggedOut()
        }
    }

    SettingsScreen(
        uiState = uiState,
        darkTheme = uiState.darkTheme ?: isSystemInDarkTheme(),
        onDarkThemeChange = viewModel::onDarkThemeChange,
        onNotificationsChange = viewModel::onNotificationsChange,
        onLocalSaveChange = viewModel::onLocalSaveChange,
        onOpenDialog = viewModel::openDialog,
        onDismissDialog = viewModel::dismissDialog,
        onDialogInputChange = viewModel::onDialogInputChange,
        onSaveProfile = viewModel::saveProfile,
        onChangePassword = viewModel::changePassword,
        onLogoutConfirm = viewModel::logout,
        onCategoriesClick = onCategoriesClick,
        onHistoryClick = onHistoryClick,
        onAnalyticsClick = onAnalyticsClick
    )
}

@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    darkTheme: Boolean,
    onDarkThemeChange: (Boolean) -> Unit,
    onNotificationsChange: (Boolean) -> Unit,
    onLocalSaveChange: (Boolean) -> Unit,
    onOpenDialog: (SettingsDialog) -> Unit,
    onDismissDialog: () -> Unit,
    onDialogInputChange: () -> Unit,
    onSaveProfile: (name: String, email: String) -> Unit,
    onChangePassword: (current: String, new: String, confirm: String) -> Unit,
    onLogoutConfirm: () -> Unit,
    onCategoriesClick: () -> Unit,
    onHistoryClick: () -> Unit,
    onAnalyticsClick: () -> Unit
) {
    ScreenContent("Configuración") {
        ProfileCard(
            userName = uiState.userName,
            userEmail = uiState.userEmail,
            onEditClick = { onOpenDialog(SettingsDialog.EDIT_PROFILE) }
        )

        Text("Preferencias", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        ElevatedCard(modifier = Modifier.fillMaxWidth(), shape = Shapes.medium) {
            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                SettingsSwitchRow(
                    icon = Icons.Default.DarkMode,
                    title = "Modo oscuro",
                    subtitle = "Aplica el tema oscuro a toda la aplicación",
                    checked = darkTheme,
                    onCheckedChange = onDarkThemeChange
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                SettingsSwitchRow(
                    icon = Icons.Default.Notifications,
                    title = "Notificaciones",
                    subtitle = "Recibe alertas de stock bajo y movimientos",
                    checked = uiState.notificationsEnabled,
                    onCheckedChange = onNotificationsChange
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                SettingsSwitchRow(
                    icon = Icons.Default.CloudOff,
                    title = "Modo sin conexión (caché)",
                    subtitle = "Mantén tus datos guardados en este dispositivo",
                    checked = uiState.localSaveEnabled,
                    onCheckedChange = onLocalSaveChange
                )
            }
        }

        Text("Cuenta", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        ElevatedCard(modifier = Modifier.fillMaxWidth(), shape = Shapes.medium) {
            Column {
                SettingsActionRow(
                    icon = Icons.Default.Lock,
                    title = "Cambiar contraseña",
                    subtitle = "Actualiza tu contraseña de acceso",
                    onClick = { onOpenDialog(SettingsDialog.CHANGE_PASSWORD) }
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                SettingsActionRow(
                    icon = Icons.Default.Edit,
                    title = "Editar perfil",
                    subtitle = "Modifica tu nombre y correo electrónico",
                    onClick = { onOpenDialog(SettingsDialog.EDIT_PROFILE) }
                )
            }
        }

        Text("Más opciones", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        ElevatedCard(modifier = Modifier.fillMaxWidth(), shape = Shapes.medium) {
            Column {
                SettingsActionRow(
                    icon = Icons.Default.Category,
                    title = "Categorías",
                    subtitle = "Organiza los productos por categorías",
                    onClick = onCategoriesClick
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                SettingsActionRow(
                    icon = Icons.Default.History,
                    title = "Historial",
                    subtitle = "Consulta los movimientos registrados",
                    onClick = onHistoryClick
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                SettingsActionRow(
                    icon = Icons.Default.Analytics,
                    title = "Análisis y estadísticas",
                    subtitle = "Revisa el rendimiento de tu inventario",
                    onClick = onAnalyticsClick
                )
            }
        }

        OutlinedButton(
            onClick = { onOpenDialog(SettingsDialog.LOGOUT) },
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = Shapes.medium,
            border = BorderStroke(1.dp, CriticalRed.copy(alpha = 0.6f)),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = CriticalRed)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Logout,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Cerrar sesión", fontWeight = FontWeight.Bold)
        }
    }

    when (uiState.dialog) {
        SettingsDialog.CHANGE_PASSWORD -> ChangePasswordDialog(
            passwordChanged = uiState.passwordChanged,
            error = uiState.passwordError,
            isSaving = uiState.isSaving,
            onInputChange = onDialogInputChange,
            onSubmit = onChangePassword,
            onDismiss = onDismissDialog
        )

        SettingsDialog.EDIT_PROFILE -> EditProfileDialog(
            initialName = uiState.userName,
            initialEmail = uiState.userEmail,
            error = uiState.profileError,
            isSaving = uiState.isSaving,
            onInputChange = onDialogInputChange,
            onSave = onSaveProfile,
            onDismiss = onDismissDialog
        )

        SettingsDialog.LOGOUT -> AlertDialog(
            onDismissRequest = onDismissDialog,
            icon = {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Logout,
                    contentDescription = null,
                    tint = CriticalRed
                )
            },
            title = { Text("Cerrar sesión") },
            text = { Text("¿Seguro que deseas cerrar sesión? Tendrás que iniciar sesión nuevamente para acceder a tu inventario.") },
            confirmButton = {
                Button(
                    onClick = onLogoutConfirm,
                    colors = ButtonDefaults.buttonColors(containerColor = CriticalRed)
                ) {
                    Text("Cerrar sesión")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissDialog) {
                    Text("Cancelar")
                }
            }
        )

        null -> Unit
    }
}

@Composable
private fun ProfileCard(
    userName: String,
    userEmail: String,
    onEditClick: () -> Unit
) {
    ElevatedCard(modifier = Modifier.fillMaxWidth(), shape = Shapes.medium) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val initials = userName.trim()
                .split(" ")
                .mapNotNull { it.firstOrNull()?.toString() }
                .take(2)
                .joinToString("")
                .uppercase()
                .ifEmpty { "U" }

            Surface(
                shape = CircleShape,
                color = SecondaryTeal.copy(alpha = 0.15f),
                modifier = Modifier.size(52.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = initials,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = SecondaryTeal
                    )
                }
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = userName.ifEmpty { "Usuario" },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = userEmail.ifEmpty { "correo@ejemplo.com" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            IconButton(onClick = onEditClick) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "Editar perfil",
                    tint = SecondaryTeal
                )
            }
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = SecondaryTeal,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(text = title, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                Spacer(modifier = Modifier.height(2.dp))
                Text(text = subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = SurfaceLight, checkedTrackColor = SecondaryTeal)
        )
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = SecondaryTeal,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(text = title, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                Spacer(modifier = Modifier.height(2.dp))
                Text(text = subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ChangePasswordDialog(
    passwordChanged: Boolean,
    error: String?,
    isSaving: Boolean,
    onInputChange: () -> Unit,
    onSubmit: (String, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var currentPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var currentVisible by remember { mutableStateOf(false) }
    var newVisible by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Cambiar contraseña") },
        text = {
            if (passwordChanged) {
                Text("¡Contraseña actualizada correctamente!")
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = currentPassword,
                        onValueChange = { currentPassword = it; onInputChange() },
                        label = { Text("Contraseña actual") },
                        singleLine = true,
                        visualTransformation = if (currentVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { currentVisible = !currentVisible }) {
                                Icon(
                                    imageVector = if (currentVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = null
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = newPassword,
                        onValueChange = { newPassword = it; onInputChange() },
                        label = { Text("Nueva contraseña (mínimo 8 caracteres)") },
                        singleLine = true,
                        visualTransformation = if (newVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { newVisible = !newVisible }) {
                                Icon(
                                    imageVector = if (newVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = null
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = confirmPassword,
                        onValueChange = { confirmPassword = it; onInputChange() },
                        label = { Text("Confirmar nueva contraseña") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )

                    error?.let {
                        Text(text = it, color = CriticalRed, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        },
        confirmButton = {
            if (passwordChanged) {
                Button(onClick = onDismiss, colors = ButtonDefaults.buttonColors(containerColor = SecondaryTeal)) {
                    Text("Aceptar")
                }
            } else {
                Button(
                    onClick = { onSubmit(currentPassword, newPassword, confirmPassword) },
                    enabled = !isSaving,
                    colors = ButtonDefaults.buttonColors(containerColor = SecondaryTeal)
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = SurfaceLight)
                    } else {
                        Text("Actualizar")
                    }
                }
            }
        },
        dismissButton = {
            if (!passwordChanged) {
                TextButton(onClick = onDismiss) {
                    Text("Cancelar")
                }
            }
        }
    )
}

@Composable
private fun EditProfileDialog(
    initialName: String,
    initialEmail: String,
    error: String?,
    isSaving: Boolean,
    onInputChange: () -> Unit,
    onSave: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var email by remember { mutableStateOf(initialEmail) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Editar perfil") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; onInputChange() },
                    label = { Text("Nombre completo") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it; onInputChange() },
                    label = { Text("Correo electrónico") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth()
                )

                error?.let {
                    Text(text = it, color = CriticalRed, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, email) },
                enabled = !isSaving,
                colors = ButtonDefaults.buttonColors(containerColor = SecondaryTeal)
            ) {
                if (isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = SurfaceLight)
                } else {
                    Text("Guardar")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}
