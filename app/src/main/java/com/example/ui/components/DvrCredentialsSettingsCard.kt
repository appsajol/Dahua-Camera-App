package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.OutlinedButton
import androidx.tv.material3.OutlinedButtonDefaults
import androidx.tv.material3.Surface
import com.example.ui.CredentialSaveStatus
import com.example.ui.theme.TvBorderSubtle
import com.example.ui.theme.TvErrorCrimson
import com.example.ui.theme.TvLiveEmerald
import com.example.ui.theme.TvOnPrimary
import com.example.ui.theme.TvPrimary
import com.example.ui.theme.TvSurface
import com.example.ui.theme.TvSurfaceElevated
import com.example.ui.theme.TvSurfaceVariant
import com.example.ui.theme.TvTextMuted
import com.example.ui.theme.TvTextPrimary
import com.example.ui.theme.TvTextSecondary

private enum class CredentialVaultAction {
    EDIT,
    DELETE
}

internal fun verifyDvrCredentialPassword(enteredPassword: String, savedPassword: String): Boolean {
    return if (savedPassword.isEmpty()) {
        enteredPassword.isEmpty()
    } else {
        enteredPassword == savedPassword
    }
}

@Composable
fun DvrCredentialsSettingsCard(
    initialHost: String,
    initialPort: String,
    initialUsername: String,
    initialPassword: String,
    saveStatus: CredentialSaveStatus?,
    onSaveCredentials: (host: String, port: String, username: String, password: String) -> Unit,
    onClearCredentials: () -> Unit,
    onDismissStatus: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasSavedCredentials = initialHost.isNotBlank()

    var host by remember(initialHost) { mutableStateOf(initialHost) }
    var port by remember(initialPort) { mutableStateOf(initialPort) }
    var username by remember(initialUsername) { mutableStateOf(initialUsername) }
    var password by remember(initialPassword) { mutableStateOf(initialPassword) }
    var passwordVisible by remember { mutableStateOf(false) }

    var isUnlockedForEdit by remember(hasSavedCredentials) { mutableStateOf(false) }
    var pendingAuthAction by remember { mutableStateOf<CredentialVaultAction?>(null) }
    var verifyPasswordInput by remember { mutableStateOf("") }
    var verifyPasswordVisible by remember { mutableStateOf(false) }
    var verifyPasswordError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(saveStatus) {
        if (saveStatus is CredentialSaveStatus.Saved && initialHost.isNotBlank()) {
            isUnlockedForEdit = false
        }
    }

    val focusManager = LocalFocusManager.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(TvSurface)
            .border(1.dp, TvBorderSubtle.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Dahua DVR Credentials",
                    style = MaterialTheme.typography.titleMedium,
                    color = TvPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = if (hasSavedCredentials && !isUnlockedForEdit) {
                        "Locked in Android Keystore AES-256 encrypted storage"
                    } else {
                        "Saved securely in DataStore with Android Keystore AES-256 encryption"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TvTextSecondary
                )
            }

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(TvLiveEmerald.copy(alpha = 0.16f))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = "Encrypted storage",
                    tint = TvLiveEmerald,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = if (hasSavedCredentials && !isUnlockedForEdit) "Locked" else "Encrypted",
                    style = MaterialTheme.typography.labelSmall,
                    color = TvLiveEmerald,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        if (hasSavedCredentials && !isUnlockedForEdit) {
            // Compact encrypted vault summary (hides form fields & prevents auto-keyboard)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(TvSurfaceElevated)
                    .border(1.dp, TvBorderSubtle.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "DVR: $initialHost:$initialPort",
                    style = MaterialTheme.typography.titleSmall,
                    color = TvTextPrimary,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "Username: $initialUsername  •  Password: ••••••••",
                    style = MaterialTheme.typography.bodySmall,
                    color = TvTextSecondary
                )
                Text(
                    text = "DVR password verification required to Edit or Delete",
                    style = MaterialTheme.typography.labelSmall,
                    color = TvTextMuted
                )
            }

            CredentialStatusBanner(saveStatus = saveStatus)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = {
                        onDismissStatus()
                        verifyPasswordInput = ""
                        verifyPasswordVisible = false
                        verifyPasswordError = null
                        pendingAuthAction = CredentialVaultAction.EDIT
                    },
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("settings_edit_credentials_button"),
                    shape = ButtonDefaults.shape(shape = RoundedCornerShape(12.dp)),
                    colors = ButtonDefaults.colors(
                        containerColor = TvPrimary,
                        contentColor = TvOnPrimary,
                        focusedContainerColor = Color(0xFF7DD3FC),
                        focusedContentColor = TvOnPrimary
                    ),
                    border = ButtonDefaults.border(
                        focusedBorder = Border(BorderStroke(2.5.dp, Color.White), shape = RoundedCornerShape(12.dp))
                    ),
                    scale = ButtonDefaults.scale(focusedScale = 1.02f),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Edit",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = {
                        onDismissStatus()
                        verifyPasswordInput = ""
                        verifyPasswordVisible = false
                        verifyPasswordError = null
                        pendingAuthAction = CredentialVaultAction.DELETE
                    },
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("settings_delete_credentials_button"),
                    shape = OutlinedButtonDefaults.shape(shape = RoundedCornerShape(12.dp)),
                    colors = OutlinedButtonDefaults.colors(
                        containerColor = TvSurfaceElevated,
                        contentColor = TvErrorCrimson,
                        focusedContainerColor = TvErrorCrimson,
                        focusedContentColor = Color.White
                    ),
                    border = OutlinedButtonDefaults.border(
                        border = Border(BorderStroke(1.dp, TvErrorCrimson.copy(alpha = 0.55f)), shape = RoundedCornerShape(12.dp)),
                        focusedBorder = Border(BorderStroke(2.5.dp, Color.White), shape = RoundedCornerShape(12.dp))
                    ),
                    scale = OutlinedButtonDefaults.scale(focusedScale = 1.02f),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Delete",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        } else {
            // Initial setup OR unlocked after password verification
            TvSettingsCredentialField(
                label = "DVR IP Address / Domain",
                value = host,
                onValueChange = {
                    host = it
                    onDismissStatus()
                },
                placeholder = "e.g. 192.168.1.108 or cam.ddns.net",
                icon = Icons.Rounded.Router,
                keyboardType = KeyboardType.Uri,
                imeAction = ImeAction.Next,
                onImeNext = { focusManager.moveFocus(FocusDirection.Down) },
                modifier = Modifier.testTag("settings_dvr_ip_input")
            )

            TvSettingsCredentialField(
                label = "Port",
                value = port,
                onValueChange = { filtered ->
                    port = filtered.filter { it.isDigit() }.take(5)
                    onDismissStatus()
                },
                placeholder = "37777 (or 554 for RTSP)",
                icon = Icons.Rounded.Dns,
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Next,
                onImeNext = { focusManager.moveFocus(FocusDirection.Down) },
                modifier = Modifier.testTag("settings_dvr_port_input")
            )

            TvSettingsCredentialField(
                label = "Username",
                value = username,
                onValueChange = {
                    username = it
                    onDismissStatus()
                },
                placeholder = "admin",
                icon = Icons.Rounded.Person,
                keyboardType = KeyboardType.Text,
                imeAction = ImeAction.Next,
                onImeNext = { focusManager.moveFocus(FocusDirection.Down) },
                modifier = Modifier.testTag("settings_dvr_username_input")
            )

            TvSettingsCredentialField(
                label = "Password",
                value = password,
                onValueChange = {
                    password = it
                    onDismissStatus()
                },
                placeholder = "Enter DVR password",
                icon = Icons.Rounded.Key,
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done,
                onImeDone = { onSaveCredentials(host, port, username, password) },
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                trailingAction = {
                    Surface(
                        onClick = { passwordVisible = !passwordVisible },
                        modifier = Modifier.minimumInteractiveComponentSize(),
                        shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(8.dp)),
                        colors = ClickableSurfaceDefaults.colors(
                            containerColor = TvSurfaceVariant,
                            contentColor = TvTextPrimary,
                            focusedContainerColor = TvPrimary,
                            focusedContentColor = TvOnPrimary
                        ),
                        border = ClickableSurfaceDefaults.border(
                            focusedBorder = Border(BorderStroke(2.dp, Color.White), shape = RoundedCornerShape(8.dp))
                        )
                    ) {
                        Box(
                            modifier = Modifier.padding(10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (passwordVisible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                contentDescription = if (passwordVisible) "Hide password" else "Show password",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                modifier = Modifier.testTag("settings_dvr_password_input")
            )

            CredentialStatusBanner(saveStatus = saveStatus)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = { onSaveCredentials(host, port, username, password) },
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("settings_save_credentials_button"),
                    shape = ButtonDefaults.shape(shape = RoundedCornerShape(12.dp)),
                    colors = ButtonDefaults.colors(
                        containerColor = TvPrimary,
                        contentColor = TvOnPrimary,
                        focusedContainerColor = Color(0xFF7DD3FC),
                        focusedContentColor = TvOnPrimary
                    ),
                    border = ButtonDefaults.border(
                        focusedBorder = Border(BorderStroke(2.5.dp, Color.White), shape = RoundedCornerShape(12.dp))
                    ),
                    scale = ButtonDefaults.scale(focusedScale = 1.02f),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Save,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isUnlockedForEdit) "Save & Lock" else "Save Credentials",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (isUnlockedForEdit) {
                    OutlinedButton(
                        onClick = {
                            host = initialHost
                            port = initialPort
                            username = initialUsername
                            password = initialPassword
                            passwordVisible = false
                            isUnlockedForEdit = false
                            onDismissStatus()
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("settings_cancel_edit_credentials_button"),
                        shape = OutlinedButtonDefaults.shape(shape = RoundedCornerShape(12.dp)),
                        colors = OutlinedButtonDefaults.colors(
                            containerColor = TvSurfaceElevated,
                            contentColor = TvTextPrimary,
                            focusedContainerColor = TvSurfaceVariant,
                            focusedContentColor = Color.White
                        ),
                        border = OutlinedButtonDefaults.border(
                            border = Border(BorderStroke(1.dp, TvBorderSubtle), shape = RoundedCornerShape(12.dp)),
                            focusedBorder = Border(BorderStroke(2.5.dp, Color.White), shape = RoundedCornerShape(12.dp))
                        ),
                        scale = OutlinedButtonDefaults.scale(focusedScale = 1.02f),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Cancel",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }

    val currentAction = pendingAuthAction
    if (currentAction != null) {
        val isDeleteAction = currentAction == CredentialVaultAction.DELETE
        val handleConfirmAuth: () -> Unit = {
            if (verifyDvrCredentialPassword(verifyPasswordInput, initialPassword)) {
                pendingAuthAction = null
                verifyPasswordInput = ""
                verifyPasswordError = null
                if (isDeleteAction) {
                    host = ""
                    password = ""
                    isUnlockedForEdit = false
                    onClearCredentials()
                } else {
                    host = initialHost
                    port = initialPort
                    username = initialUsername
                    password = initialPassword
                    passwordVisible = false
                    isUnlockedForEdit = true
                    onDismissStatus()
                }
            } else {
                verifyPasswordError = "Incorrect DVR password. Please try again."
            }
        }

        AlertDialog(
            onDismissRequest = {
                pendingAuthAction = null
                verifyPasswordInput = ""
                verifyPasswordError = null
            },
            containerColor = TvSurface,
            titleContentColor = TvTextPrimary,
            textContentColor = TvTextSecondary,
            icon = {
                Icon(
                    imageVector = if (isDeleteAction) Icons.Rounded.DeleteOutline else Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = if (isDeleteAction) TvErrorCrimson else TvPrimary
                )
            },
            title = {
                Text(
                    text = if (isDeleteAction) {
                        "Verify DVR Password to Delete"
                    } else {
                        "Verify DVR Password to Edit"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (initialPassword.isEmpty()) {
                            if (isDeleteAction) {
                                "No DVR password was set on this saved entry. Confirm to permanently delete saved DVR credentials."
                            } else {
                                "No DVR password was set on this saved entry. Confirm to unlock and edit credentials."
                            }
                        } else if (isDeleteAction) {
                            "Enter your current DVR password to permanently remove saved credentials from encrypted storage."
                        } else {
                            "Enter your current DVR password to unlock and edit saved credentials."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TvTextSecondary
                    )

                    if (initialPassword.isNotEmpty()) {
                        TvSettingsCredentialField(
                            label = "Current DVR Password",
                            value = verifyPasswordInput,
                            onValueChange = {
                                verifyPasswordInput = it
                                verifyPasswordError = null
                            },
                            placeholder = "Enter DVR password",
                            icon = Icons.Rounded.Key,
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done,
                            onImeDone = handleConfirmAuth,
                            visualTransformation = if (verifyPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingAction = {
                                Surface(
                                    onClick = { verifyPasswordVisible = !verifyPasswordVisible },
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                    shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(8.dp)),
                                    colors = ClickableSurfaceDefaults.colors(
                                        containerColor = TvSurfaceVariant,
                                        contentColor = TvTextPrimary,
                                        focusedContainerColor = TvPrimary,
                                        focusedContentColor = TvOnPrimary
                                    ),
                                    border = ClickableSurfaceDefaults.border(
                                        focusedBorder = Border(BorderStroke(2.dp, Color.White), shape = RoundedCornerShape(8.dp))
                                    )
                                ) {
                                    Box(
                                        modifier = Modifier.padding(8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (verifyPasswordVisible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                            contentDescription = if (verifyPasswordVisible) "Hide password" else "Show password",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            },
                            modifier = Modifier.testTag("settings_verify_dvr_password_input")
                        )
                    }

                    if (verifyPasswordError != null) {
                        Text(
                            text = verifyPasswordError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = TvErrorCrimson
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = handleConfirmAuth,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("settings_verify_confirm_button"),
                    shape = ButtonDefaults.shape(shape = RoundedCornerShape(10.dp)),
                    colors = ButtonDefaults.colors(
                        containerColor = if (isDeleteAction) TvErrorCrimson else TvPrimary,
                        contentColor = if (isDeleteAction) Color.White else TvOnPrimary,
                        focusedContainerColor = if (isDeleteAction) Color(0xFFFB7185) else Color(0xFF7DD3FC),
                        focusedContentColor = if (isDeleteAction) Color.White else TvOnPrimary
                    ),
                    border = ButtonDefaults.border(
                        focusedBorder = Border(BorderStroke(2.dp, Color.White), shape = RoundedCornerShape(10.dp))
                    )
                ) {
                    Text(
                        text = if (isDeleteAction) "Verify & Delete" else "Unlock & Edit",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = {
                        pendingAuthAction = null
                        verifyPasswordInput = ""
                        verifyPasswordError = null
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("settings_verify_cancel_button"),
                    shape = OutlinedButtonDefaults.shape(shape = RoundedCornerShape(10.dp)),
                    colors = OutlinedButtonDefaults.colors(
                        containerColor = TvSurfaceElevated,
                        contentColor = TvTextPrimary,
                        focusedContainerColor = TvSurfaceVariant,
                        focusedContentColor = Color.White
                    ),
                    border = OutlinedButtonDefaults.border(
                        border = Border(BorderStroke(1.dp, TvBorderSubtle), shape = RoundedCornerShape(10.dp)),
                        focusedBorder = Border(BorderStroke(2.dp, Color.White), shape = RoundedCornerShape(10.dp))
                    )
                ) {
                    Text(
                        text = "Cancel",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        )
    }
}

@Composable
private fun CredentialStatusBanner(saveStatus: CredentialSaveStatus?) {
    AnimatedVisibility(visible = saveStatus != null) {
        when (saveStatus) {
            is CredentialSaveStatus.Saved -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(TvLiveEmerald.copy(alpha = 0.16f))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = TvLiveEmerald,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = saveStatus.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = TvTextPrimary
                    )
                }
            }

            is CredentialSaveStatus.Error -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(TvErrorCrimson.copy(alpha = 0.16f))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = TvErrorCrimson,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = saveStatus.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = TvTextPrimary
                    )
                }
            }

            null -> Unit
        }
    }
}

@Composable
private fun TvSettingsCredentialField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    icon: ImageVector,
    keyboardType: KeyboardType,
    imeAction: ImeAction,
    onImeNext: () -> Unit = {},
    onImeDone: () -> Unit = {},
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailingAction: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val fieldFocusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    var isFocused by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (isFocused) TvSurfaceVariant else TvSurfaceElevated)
            .border(
                width = if (isFocused) 2.5.dp else 1.dp,
                color = if (isFocused) TvPrimary else TvBorderSubtle,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                runCatching { fieldFocusRequester.requestFocus() }
            }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (isFocused) TvPrimary else TvTextSecondary
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isFocused) TvPrimary else TvTextSecondary,
                modifier = Modifier.size(18.dp)
            )

            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TvTextMuted
                    )
                }

                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        fontFamily = MaterialTheme.typography.bodyLarge.fontFamily,
                        fontSize = 15.sp,
                        color = TvTextPrimary
                    ),
                    cursorBrush = SolidColor(TvPrimary),
                    visualTransformation = visualTransformation,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = keyboardType,
                        imeAction = imeAction
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { onImeNext() },
                        onDone = { onImeDone() }
                    ),
                    modifier = modifier
                        .fillMaxWidth()
                        .focusRequester(fieldFocusRequester)
                        .onFocusChanged { isFocused = it.isFocused }
                        .onPreviewKeyEvent { keyEvent ->
                            if (keyEvent.type == KeyEventType.KeyDown) {
                                when (keyEvent.key) {
                                    Key.DirectionDown -> {
                                        focusManager.moveFocus(FocusDirection.Down)
                                        true
                                    }
                                    Key.DirectionUp -> {
                                        focusManager.moveFocus(FocusDirection.Up)
                                        true
                                    }
                                    else -> false
                                }
                            } else {
                                false
                            }
                        }
                )
            }

            if (trailingAction != null) {
                trailingAction()
            }
        }
    }
}
