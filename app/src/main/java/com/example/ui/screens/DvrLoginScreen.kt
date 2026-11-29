package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Hd
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Sd
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WifiFind
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Surface
import com.example.R
import com.example.data.AddDeviceMode
import com.example.data.ConnectionUiState
import com.example.data.DiscoveredLanDevice
import com.example.data.DvrConnectionConfig
import com.example.data.LanScanState
import com.example.ui.LoginFormState
import com.example.ui.components.LiveStatusBadge
import com.example.ui.components.TvActionChip
import com.example.ui.components.TvPrimaryButton
import com.example.ui.theme.TvBackground
import com.example.ui.theme.TvBorderSubtle
import com.example.ui.theme.TvErrorCrimson
import com.example.ui.theme.TvLiveEmerald
import com.example.ui.theme.TvPrimary
import com.example.ui.theme.TvPrimaryContainer
import com.example.ui.theme.TvSurface
import com.example.ui.theme.TvSurfaceElevated
import com.example.ui.theme.TvSurfaceVariant
import com.example.ui.theme.TvTextMuted
import com.example.ui.theme.TvTextPrimary
import com.example.ui.theme.TvTextSecondary

@Composable
fun DvrLoginScreen(
    formState: LoginFormState,
    savedProfiles: List<DvrConnectionConfig>,
    connectionState: ConnectionUiState,
    lanScanState: LanScanState = LanScanState(),
    onHostChange: (String) -> Unit,
    onDevicePortChange: (String) -> Unit,
    onRtspPortChange: (String) -> Unit,
    onHttpPortChange: (String) -> Unit,
    onUsernameChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onLabelChange: (String) -> Unit,
    onToggleAddMode: () -> Unit,
    onCycleChannels: () -> Unit,
    onToggleForceTcp: () -> Unit,
    onToggleMainStream: () -> Unit,
    onToggleSaveProfile: () -> Unit,
    onSelectProfile: (DvrConnectionConfig) -> Unit,
    onConnectWithProfile: (DvrConnectionConfig) -> Unit,
    onDeleteProfile: (String) -> Unit,
    onStartLanScan: () -> Unit = {},
    onStopLanScan: () -> Unit = {},
    onSelectDiscoveredDevice: (DiscoveredLanDevice) -> Unit = {},
    onConnectClick: () -> Unit,
    onSaveOfflineClick: () -> Unit = {},
    onOpenSettings: () -> Unit,
    canGoBack: Boolean = false,
    onBackClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val addressFocusRequester = remember { FocusRequester() }
    var showSavedDevicesSheet by remember { mutableStateOf(false) }
    var pendingProfileAuth by remember { mutableStateOf<Pair<DvrConnectionConfig, Boolean>?>(null) } // Boolean: true = delete, false = edit
    var verifyPasswordInput by remember { mutableStateOf("") }
    var verifyPasswordVisible by remember { mutableStateOf(false) }
    var verifyPasswordError by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        onDispose { onStopLanScan() }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(TvBackground)
    ) {
        val isCompactMobile = maxWidth < 680.dp

        LaunchedEffect(isCompactMobile, savedProfiles.isEmpty()) {
            if (!isCompactMobile && savedProfiles.isEmpty()) {
                runCatching { addressFocusRequester.requestFocus() }
            }
        }

        if (isCompactMobile) {
            // Mobile Portrait Layout modeled cleanly after Dahua Add Device screen
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .verticalScroll(rememberScrollState())
            ) {
                // Top Bar: <   Add Device   Save
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                when {
                                    canGoBack -> onBackClick()
                                    savedProfiles.isNotEmpty() -> showSavedDevicesSheet = !showSavedDevicesSheet
                                    else -> onOpenSettings()
                                }
                            },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                contentDescription = when {
                                    canGoBack -> "Back to My Device"
                                    savedProfiles.isNotEmpty() -> "Saved Devices"
                                    else -> "Settings"
                                },
                                tint = TvTextPrimary,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }

                    Text(
                        text = "Add Device",
                        style = MaterialTheme.typography.titleLarge,
                        color = TvTextPrimary,
                        fontWeight = FontWeight.Medium
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = "Settings",
                                tint = TvTextSecondary,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        val isConnecting = connectionState is ConnectionUiState.Connecting
                        Text(
                            text = if (isConnecting) "Saving..." else "Save",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (isConnecting) TvTextMuted else TvPrimary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(enabled = !isConnecting, onClick = onConnectClick)
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .testTag("connect_button")
                        )
                    }
                }

                // Expandable Saved Devices Drawer on Mobile
                AnimatedVisibility(visible = showSavedDevicesSheet && savedProfiles.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Saved Devices (Tap to connect, hold to edit)",
                            style = MaterialTheme.typography.labelMedium,
                            color = TvTextSecondary
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(end = 8.dp)
                        ) {
                            items(savedProfiles, key = { it.id }) { profile ->
                                Box(modifier = Modifier.width(240.dp)) {
                                    SavedDvrProfileCard(
                                        profile = profile,
                                        onConnect = { onConnectWithProfile(profile) },
                                        onEdit = {
                                            verifyPasswordInput = ""
                                            verifyPasswordVisible = false
                                            verifyPasswordError = null
                                            pendingProfileAuth = profile to false
                                        },
                                        onDelete = {
                                            verifyPasswordInput = ""
                                            verifyPasswordVisible = false
                                            verifyPasswordError = null
                                            pendingProfileAuth = profile to true
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                AddDeviceFormContent(
                    formState = formState,
                    connectionState = connectionState,
                    lanScanState = lanScanState,
                    addressFocusRequester = addressFocusRequester,
                    onHostChange = onHostChange,
                    onDevicePortChange = onDevicePortChange,
                    onRtspPortChange = onRtspPortChange,
                    onHttpPortChange = onHttpPortChange,
                    onUsernameChange = onUsernameChange,
                    onPasswordChange = onPasswordChange,
                    onLabelChange = onLabelChange,
                    onToggleAddMode = onToggleAddMode,
                    onCycleChannels = onCycleChannels,
                    onToggleForceTcp = onToggleForceTcp,
                    onToggleMainStream = onToggleMainStream,
                    onToggleSaveProfile = onToggleSaveProfile,
                    onStartLanScan = onStartLanScan,
                    onStopLanScan = onStopLanScan,
                    onSelectDiscoveredDevice = onSelectDiscoveredDevice,
                    onConnectClick = onConnectClick,
                    onSaveOfflineClick = onSaveOfflineClick,
                    showBottomConnectButton = false,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )

                // Quick Saved Devices pill bar at bottom if collapsed
                if (savedProfiles.isNotEmpty() && !showSavedDevicesSheet) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Quick Connect Saved DVRs",
                            style = MaterialTheme.typography.labelMedium,
                            color = TvTextSecondary
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(savedProfiles, key = { it.id }) { profile ->
                                TvActionChip(
                                    label = profile.displayTitle,
                                    icon = Icons.Rounded.Router,
                                    onClick = { onConnectWithProfile(profile) }
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // Android TV & Tablet Two-Pane Layout
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 36.dp, vertical = 22.dp),
                horizontalArrangement = Arrangement.spacedBy(26.dp)
            ) {
                // Left Pane: Brand + Saved Devices
                Column(
                    modifier = Modifier
                        .weight(0.38f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(18.dp))
                        .background(TvSurface)
                        .padding(22.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_app_icon_fg),
                            contentDescription = stringResource(id = R.string.cd_app_logo),
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                        Column {
                            Text(
                                text = stringResource(id = R.string.app_name),
                                style = MaterialTheme.typography.headlineMedium,
                                color = TvTextPrimary
                            )
                            Text(
                                text = stringResource(id = R.string.app_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = TvPrimary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LiveStatusBadge(label = "LAN / VPN / DDNS", isLive = true)
                        LiveStatusBadge(label = "TV & Mobile", isLive = true)
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Text(
                        text = "Saved Devices",
                        style = MaterialTheme.typography.titleMedium,
                        color = TvTextPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    if (savedProfiles.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(TvSurfaceElevated.copy(alpha = 0.6f))
                                .padding(18.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Router,
                                    contentDescription = null,
                                    tint = TvPrimary,
                                    modifier = Modifier.size(32.dp)
                                )
                                Text(
                                    text = "No saved devices yet",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TvTextPrimary
                                )
                                Text(
                                    text = "Add your Dahua DVR IP or domain on the right and press Save to keep it here for 1-click access.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TvTextSecondary
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(vertical = 4.dp)
                        ) {
                            items(savedProfiles, key = { it.id }) { profile ->
                                SavedDvrProfileCard(
                                    profile = profile,
                                    onConnect = { onConnectWithProfile(profile) },
                                    onEdit = {
                                        verifyPasswordInput = ""
                                        verifyPasswordVisible = false
                                        verifyPasswordError = null
                                        pendingProfileAuth = profile to false
                                    },
                                    onDelete = {
                                        verifyPasswordInput = ""
                                        verifyPasswordVisible = false
                                        verifyPasswordError = null
                                        pendingProfileAuth = profile to true
                                    }
                                )
                            }
                        }
                    }
                }

                // Right Pane: Clean Dahua Add Device Form
                Column(
                    modifier = Modifier
                        .weight(0.62f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(18.dp))
                        .background(TvSurface.copy(alpha = 0.72f))
                        .padding(22.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Add Device",
                                style = MaterialTheme.typography.headlineSmall,
                                color = TvTextPrimary
                            )
                            Text(
                                text = "D-pad Up/Down to navigate rows • Press OK to edit or Save",
                                style = MaterialTheme.typography.bodySmall,
                                color = TvTextSecondary
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (canGoBack) {
                                TvActionChip(
                                    label = "Back",
                                    icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                    onClick = onBackClick,
                                    modifier = Modifier.testTag("back_to_grid_button")
                                )
                            }
                            TvActionChip(
                                label = "Settings",
                                icon = Icons.Rounded.Settings,
                                onClick = onOpenSettings,
                                modifier = Modifier.testTag("settings_button")
                            )
                            TvPrimaryButton(
                                text = if (connectionState is ConnectionUiState.Connecting) "Saving..." else "Save",
                                enabled = connectionState !is ConnectionUiState.Connecting,
                                onClick = onConnectClick
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    AddDeviceFormContent(
                        formState = formState,
                        connectionState = connectionState,
                        lanScanState = lanScanState,
                        addressFocusRequester = addressFocusRequester,
                        onHostChange = onHostChange,
                        onDevicePortChange = onDevicePortChange,
                        onRtspPortChange = onRtspPortChange,
                        onHttpPortChange = onHttpPortChange,
                        onUsernameChange = onUsernameChange,
                        onPasswordChange = onPasswordChange,
                        onLabelChange = onLabelChange,
                        onToggleAddMode = onToggleAddMode,
                        onCycleChannels = onCycleChannels,
                        onToggleForceTcp = onToggleForceTcp,
                        onToggleMainStream = onToggleMainStream,
                        onToggleSaveProfile = onToggleSaveProfile,
                        onStartLanScan = onStartLanScan,
                        onStopLanScan = onStopLanScan,
                        onSelectDiscoveredDevice = onSelectDiscoveredDevice,
                        onConnectClick = onConnectClick,
                        onSaveOfflineClick = onSaveOfflineClick,
                        showBottomConnectButton = true
                    )
                }
            }
        }

        val currentAuth = pendingProfileAuth
        if (currentAuth != null) {
            val (targetProfile, isDeleteAction) = currentAuth
            val handleVerify: () -> Unit = {
                if (com.example.ui.components.verifyDvrCredentialPassword(verifyPasswordInput, targetProfile.password)) {
                    pendingProfileAuth = null
                    verifyPasswordInput = ""
                    verifyPasswordError = null
                    if (isDeleteAction) {
                        onDeleteProfile(targetProfile.id)
                    } else {
                        onSelectProfile(targetProfile)
                        showSavedDevicesSheet = false
                    }
                } else {
                    verifyPasswordError = "Incorrect DVR password. Please try again."
                }
            }

            AlertDialog(
                onDismissRequest = {
                    pendingProfileAuth = null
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
                            text = if (targetProfile.password.isEmpty()) {
                                if (isDeleteAction) {
                                    "Confirm deletion of ${targetProfile.displayTitle}?"
                                } else {
                                    "Confirm unlocking ${targetProfile.displayTitle} for editing?"
                                }
                            } else if (isDeleteAction) {
                                "Enter the DVR password for ${targetProfile.displayTitle} to remove it permanently."
                            } else {
                                "Enter the DVR password for ${targetProfile.displayTitle} to load and edit its settings."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TvTextSecondary
                        )

                        if (targetProfile.password.isNotEmpty()) {
                            AddDeviceTextRow(
                                label = "Password",
                                value = verifyPasswordInput,
                                onValueChange = {
                                    verifyPasswordInput = it
                                    verifyPasswordError = null
                                },
                                placeholder = "Enter DVR password",
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Done,
                                onImeDone = handleVerify,
                                visualTransformation = if (verifyPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                trailingContent = {
                                    IconButton(
                                        onClick = { verifyPasswordVisible = !verifyPasswordVisible },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            imageVector = if (verifyPasswordVisible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                            contentDescription = if (verifyPasswordVisible) "Hide password" else "Show password",
                                            tint = TvTextSecondary
                                        )
                                    }
                                },
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(TvSurfaceElevated)
                                    .testTag("saved_profile_verify_password_input")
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
                    TvActionChip(
                        label = if (isDeleteAction) "Verify & Delete" else "Unlock & Edit",
                        icon = if (isDeleteAction) Icons.Rounded.DeleteOutline else Icons.Rounded.Edit,
                        selected = !isDeleteAction,
                        highlightAmber = isDeleteAction,
                        onClick = handleVerify,
                        modifier = Modifier.testTag("saved_profile_verify_confirm_button")
                    )
                },
                dismissButton = {
                    TvActionChip(
                        label = "Cancel",
                        icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        onClick = {
                            pendingProfileAuth = null
                            verifyPasswordInput = ""
                            verifyPasswordError = null
                        },
                        modifier = Modifier.testTag("saved_profile_verify_cancel_button")
                    )
                }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddDeviceFormContent(
    formState: LoginFormState,
    connectionState: ConnectionUiState,
    lanScanState: LanScanState,
    addressFocusRequester: FocusRequester,
    onHostChange: (String) -> Unit,
    onDevicePortChange: (String) -> Unit,
    onRtspPortChange: (String) -> Unit,
    onHttpPortChange: (String) -> Unit,
    onUsernameChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onLabelChange: (String) -> Unit,
    onToggleAddMode: () -> Unit,
    onCycleChannels: () -> Unit,
    onToggleForceTcp: () -> Unit,
    onToggleMainStream: () -> Unit,
    onToggleSaveProfile: () -> Unit,
    onStartLanScan: () -> Unit,
    onStopLanScan: () -> Unit,
    onSelectDiscoveredDevice: (DiscoveredLanDevice) -> Unit,
    onConnectClick: () -> Unit,
    onSaveOfflineClick: () -> Unit,
    showBottomConnectButton: Boolean,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    var passwordVisible by remember { mutableStateOf(false) }
    var showStreamOptions by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Scan Local Network Card (auto-discover Dahua NVR/DVR & RTSP devices on Wi-Fi/LAN)
        LocalNetworkScanSection(
            lanScanState = lanScanState,
            selectedHost = formState.host,
            onStartScan = onStartLanScan,
            onStopScan = onStopLanScan,
            onSelectDevice = onSelectDiscoveredDevice
        )

        // Add Mode Card (matches screenshot top row)
        Surface(
            onClick = onToggleAddMode,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("add_mode_row"),
            shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(10.dp)),
            colors = ClickableSurfaceDefaults.colors(
                containerColor = TvSurface,
                contentColor = TvTextPrimary,
                focusedContainerColor = TvSurfaceElevated,
                focusedContentColor = Color.White
            ),
            border = ClickableSurfaceDefaults.border(
                border = Border(BorderStroke(1.dp, TvBorderSubtle.copy(alpha = 0.45f)), shape = RoundedCornerShape(10.dp)),
                focusedBorder = Border(BorderStroke(2.5.dp, TvPrimary), shape = RoundedCornerShape(10.dp))
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Add Mode",
                    style = MaterialTheme.typography.titleMedium,
                    color = TvTextPrimary
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = formState.addMode.label,
                        style = MaterialTheme.typography.bodyLarge,
                        color = TvTextSecondary
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "Change add mode",
                        tint = TvTextSecondary
                    )
                }
            }
        }

        // Grouped 5-Row Card: Address, Port, Name, Username, Device Password
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(TvSurface)
                .border(1.dp, TvBorderSubtle.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
        ) {
            AddDeviceTextRow(
                label = "Address",
                value = formState.host,
                onValueChange = onHostChange,
                placeholder = "192.168.1.108 or ddns",
                keyboardType = KeyboardType.Uri,
                imeAction = ImeAction.Next,
                onImeNext = { focusManager.moveFocus(FocusDirection.Down) },
                modifier = Modifier
                    .focusRequester(addressFocusRequester)
                    .testTag("ip_input")
            )

            RowDivider()

            AddDeviceTextRow(
                label = "Port",
                value = formState.devicePort,
                onValueChange = onDevicePortChange,
                placeholder = formState.addMode.defaultPort.toString(),
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Next,
                onImeNext = { focusManager.moveFocus(FocusDirection.Down) },
                modifier = Modifier.testTag("port_input")
            )

            RowDivider()

            AddDeviceTextRow(
                label = "Name",
                value = formState.label,
                onValueChange = onLabelChange,
                placeholder = "Optional device name",
                keyboardType = KeyboardType.Text,
                imeAction = ImeAction.Next,
                onImeNext = { focusManager.moveFocus(FocusDirection.Down) },
                modifier = Modifier.testTag("label_input")
            )

            RowDivider()

            AddDeviceTextRow(
                label = "Username",
                value = formState.username,
                onValueChange = onUsernameChange,
                placeholder = "admin",
                keyboardType = KeyboardType.Text,
                imeAction = ImeAction.Next,
                onImeNext = { focusManager.moveFocus(FocusDirection.Down) },
                modifier = Modifier.testTag("username_input")
            )

            RowDivider()

            AddDeviceTextRow(
                label = "Device Password",
                value = formState.password,
                onValueChange = onPasswordChange,
                placeholder = "Enter password",
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done,
                onImeDone = onConnectClick,
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                trailingContent = {
                    IconButton(
                        onClick = { passwordVisible = !passwordVisible },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = if (passwordVisible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                            contentDescription = if (passwordVisible) "Hide password" else "Show password",
                            tint = TvTextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                },
                modifier = Modifier.testTag("password_input")
            )
        }

        // Info Notice Row (matches blue (!) notice below form in screenshot)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = null,
                tint = TvPrimary,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(18.dp)
            )
            Text(
                text = if (formState.addMode == AddDeviceMode.IP_DOMAIN) {
                    "Local/IP devices use RTSP (${formState.rtspPort.ifBlank { "554" }}) for live video and HTTP (${formState.httpPort.ifBlank { "80" }}) for channel names, PTZ, and motion alerts across networks."
                } else {
                    "RTSP Direct connects straight to rtsp://address:${formState.devicePort.ifBlank { "554" }} across LAN, VPN, or port-forwarded WAN networks."
                },
                style = MaterialTheme.typography.bodySmall,
                color = TvTextSecondary,
                lineHeight = 18.sp
            )
        }

        // Expandable Stream & Cross-Network Ports Row
        Surface(
            onClick = { showStreamOptions = !showStreamOptions },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("stream_options_toggle"),
            shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(10.dp)),
            colors = ClickableSurfaceDefaults.colors(
                containerColor = TvSurface,
                contentColor = TvTextPrimary,
                focusedContainerColor = TvSurfaceElevated,
                focusedContentColor = Color.White
            ),
            border = ClickableSurfaceDefaults.border(
                border = Border(BorderStroke(1.dp, TvBorderSubtle.copy(alpha = 0.45f)), shape = RoundedCornerShape(10.dp)),
                focusedBorder = Border(BorderStroke(2.5.dp, TvPrimary), shape = RoundedCornerShape(10.dp))
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = TvPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Stream & Network Options",
                        style = MaterialTheme.typography.titleSmall,
                        color = TvTextPrimary
                    )
                }
                Icon(
                    imageVector = if (showStreamOptions) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = TvTextSecondary
                )
            }
        }

        AnimatedVisibility(visible = showStreamOptions) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(TvSurface)
                    .border(1.dp, TvBorderSubtle.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                    .padding(bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (formState.addMode == AddDeviceMode.IP_DOMAIN) {
                    AddDeviceTextRow(
                        label = "RTSP Stream Port",
                        value = formState.rtspPort,
                        onValueChange = onRtspPortChange,
                        placeholder = "554",
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Next,
                        onImeNext = { focusManager.moveFocus(FocusDirection.Down) },
                        modifier = Modifier.testTag("rtsp_port_input")
                    )
                    RowDivider()
                }

                AddDeviceTextRow(
                    label = "HTTP CGI Port",
                    value = formState.httpPort,
                    onValueChange = onHttpPortChange,
                    placeholder = "80",
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done,
                    onImeDone = onConnectClick,
                    modifier = Modifier.testTag("http_port_input")
                )

                RowDivider()

                FlowRow(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TvActionChip(
                        label = if (formState.forceRtpTcp) "RTP / TCP (WAN)" else "RTP / UDP (LAN)",
                        icon = Icons.Rounded.Security,
                        selected = formState.forceRtpTcp,
                        onClick = onToggleForceTcp
                    )

                    val channelLabel = if (formState.channelCountOverride == 0) {
                        "Channels: Auto"
                    } else {
                        "Channels: ${formState.channelCountOverride} CH"
                    }
                    TvActionChip(
                        label = channelLabel,
                        icon = Icons.Rounded.GridView,
                        selected = formState.channelCountOverride > 0,
                        onClick = onCycleChannels
                    )

                    TvActionChip(
                        label = if (formState.preferMainStream) "Main (HD)" else "Sub (Fast)",
                        icon = if (formState.preferMainStream) Icons.Rounded.Hd else Icons.Rounded.Sd,
                        selected = formState.preferMainStream,
                        onClick = onToggleMainStream
                    )

                    TvActionChip(
                        label = if (formState.saveProfile) "Save: On" else "Save: Off",
                        icon = if (formState.saveProfile) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        selected = formState.saveProfile,
                        onClick = onToggleSaveProfile
                    )
                }
            }
        }

        ConnectionErrorAndStatus(
            connectionState = connectionState,
            onRetryClick = onConnectClick,
            onSaveOfflineClick = onSaveOfflineClick
        )

        if (showBottomConnectButton) {
            TvPrimaryButton(
                text = if (connectionState is ConnectionUiState.Connecting) "Connecting..." else "Save & Connect",
                enabled = connectionState !is ConnectionUiState.Connecting,
                onClick = onConnectClick,
                modifier = Modifier.testTag("connect_button")
            )
        }
    }
}

@Composable
private fun LocalNetworkScanSection(
    lanScanState: LanScanState,
    selectedHost: String,
    onStartScan: () -> Unit,
    onStopScan: () -> Unit,
    onSelectDevice: (DiscoveredLanDevice) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(TvSurface)
            .border(1.dp, TvBorderSubtle.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
    ) {
        Surface(
            onClick = {
                if (lanScanState.isScanning) onStopScan() else onStartScan()
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("scan_lan_button"),
            shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(10.dp)),
            colors = ClickableSurfaceDefaults.colors(
                containerColor = TvSurface,
                contentColor = TvTextPrimary,
                focusedContainerColor = TvSurfaceElevated,
                focusedContentColor = Color.White
            ),
            border = ClickableSurfaceDefaults.border(
                focusedBorder = Border(BorderStroke(2.5.dp, TvPrimary), shape = RoundedCornerShape(10.dp))
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(TvPrimaryContainer.copy(alpha = 0.7f)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (lanScanState.isScanning) {
                            CircularProgressIndicator(
                                color = TvPrimary,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.WifiFind,
                                contentDescription = null,
                                tint = TvPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (lanScanState.isScanning) "Scanning Local Network..." else "Scan Local Network",
                            style = MaterialTheme.typography.titleMedium,
                            color = TvTextPrimary
                        )
                        Text(
                            text = lanScanState.scannedSubnet?.let { subnet ->
                                "Find Dahua NVR/DVR on $subnet"
                            } ?: "Auto-discover NVR / DVR connected to your Wi-Fi/LAN",
                            style = MaterialTheme.typography.bodySmall,
                            color = TvTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (lanScanState.isScanning) TvErrorCrimson.copy(alpha = 0.16f)
                            else TvPrimaryContainer.copy(alpha = 0.85f)
                        )
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = if (lanScanState.isScanning) "Stop" else "Scan",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (lanScanState.isScanning) TvErrorCrimson else TvPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = lanScanState.isScanning || lanScanState.statusMessage != null || lanScanState.devices.isNotEmpty()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (lanScanState.isScanning) {
                    LinearProgressIndicator(
                        progress = { lanScanState.progressFraction.coerceIn(0.05f, 1f) },
                        color = TvPrimary,
                        trackColor = TvSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                }

                if (!lanScanState.statusMessage.isNullOrBlank()) {
                    Text(
                        text = lanScanState.statusMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (lanScanState.devices.isNotEmpty()) TvLiveEmerald else TvTextSecondary
                    )
                }

                lanScanState.devices.forEach { device ->
                    val isSelected = selectedHost.trim() == device.ip
                    Surface(
                        onClick = { onSelectDevice(device) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("discovered_device_${device.ip}"),
                        shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(10.dp)),
                        colors = ClickableSurfaceDefaults.colors(
                            containerColor = if (isSelected) TvPrimaryContainer.copy(alpha = 0.55f) else TvSurfaceElevated,
                            contentColor = TvTextPrimary,
                            focusedContainerColor = TvSurfaceVariant,
                            focusedContentColor = Color.White
                        ),
                        border = ClickableSurfaceDefaults.border(
                            border = Border(
                                BorderStroke(1.dp, if (isSelected) TvPrimary else TvBorderSubtle),
                                shape = RoundedCornerShape(10.dp)
                            ),
                            focusedBorder = Border(BorderStroke(2.5.dp, TvPrimary), shape = RoundedCornerShape(10.dp))
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Router,
                                    contentDescription = null,
                                    tint = if (device.supportsDahuaTcp) TvLiveEmerald else TvPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = device.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TvTextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${device.ip}:${device.devicePort} • ${device.discoveryMethod}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TvTextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Text(
                                text = if (isSelected) "Selected" else "Use",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isSelected) TvLiveEmerald else TvPrimary,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(start = 8.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RowDivider() {
    HorizontalDivider(
        thickness = 0.75.dp,
        color = TvBorderSubtle.copy(alpha = 0.6f),
        modifier = Modifier.padding(start = 16.dp)
    )
}

@Composable
private fun AddDeviceTextRow(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    keyboardType: KeyboardType,
    imeAction: ImeAction,
    onImeNext: () -> Unit = {},
    onImeDone: () -> Unit = {},
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailingContent: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val fieldFocusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    var isFocused by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isFocused) {
                    Modifier
                        .background(TvSurfaceElevated)
                        .border(1.5.dp, TvPrimary)
                } else {
                    Modifier
                }
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                runCatching { fieldFocusRequester.requestFocus() }
            }
            .padding(horizontal = 16.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            color = if (isFocused) TvPrimary else TvTextPrimary,
            maxLines = 1
        )

        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterEnd
        ) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyLarge,
                    color = TvTextMuted,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(
                    fontFamily = MaterialTheme.typography.bodyLarge.fontFamily,
                    fontSize = 16.sp,
                    color = TvTextPrimary,
                    textAlign = TextAlign.End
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

        if (trailingContent != null) {
            trailingContent()
        }
    }
}

@Composable
private fun ConnectionErrorAndStatus(
    connectionState: ConnectionUiState,
    onRetryClick: () -> Unit,
    onSaveOfflineClick: () -> Unit
) {
    when (connectionState) {
        is ConnectionUiState.Error -> {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(TvErrorCrimson.copy(alpha = 0.16f))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = TvErrorCrimson,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = connectionState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TvTextPrimary,
                            fontWeight = FontWeight.Medium
                        )
                        if (!connectionState.detail.isNullOrBlank()) {
                            Text(
                                text = connectionState.detail,
                                style = MaterialTheme.typography.labelSmall,
                                color = TvTextSecondary
                            )
                        }
                    }
                }

                if (connectionState.canSaveOffline) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TvActionChip(
                            label = "Retry",
                            icon = Icons.Rounded.Refresh,
                            onClick = onRetryClick,
                            modifier = Modifier.testTag("retry_connect_button")
                        )
                        TvActionChip(
                            label = "Save Offline",
                            icon = Icons.Rounded.Bookmark,
                            selected = true,
                            onClick = onSaveOfflineClick,
                            modifier = Modifier.testTag("save_offline_button")
                        )
                    }
                }
            }
        }

        is ConnectionUiState.Connecting -> {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
            ) {
                CircularProgressIndicator(
                    color = TvPrimary,
                    strokeWidth = 2.5.dp,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = connectionState.stage,
                    style = MaterialTheme.typography.bodySmall,
                    color = TvPrimary
                )
            }
        }

        else -> Unit
    }
}

@Composable
private fun SavedDvrProfileCard(
    profile: DvrConnectionConfig,
    onConnect: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            onClick = onConnect,
            onLongClick = onEdit,
            modifier = Modifier.weight(1f),
            shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(12.dp)),
            colors = ClickableSurfaceDefaults.colors(
                containerColor = TvSurfaceElevated,
                contentColor = TvTextPrimary,
                focusedContainerColor = TvSurfaceVariant,
                focusedContentColor = Color.White
            ),
            border = ClickableSurfaceDefaults.border(
                border = Border(BorderStroke(1.dp, TvBorderSubtle), shape = RoundedCornerShape(12.dp)),
                focusedBorder = Border(BorderStroke(2.5.dp, TvPrimary), shape = RoundedCornerShape(12.dp))
            ),
            scale = ClickableSurfaceDefaults.scale(focusedScale = 1.02f)
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                Text(
                    text = profile.displayTitle,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${profile.host}:${profile.devicePort} • ${profile.username}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TvTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Surface(
            onClick = onEdit,
            modifier = Modifier.minimumInteractiveComponentSize(),
            shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(12.dp)),
            colors = ClickableSurfaceDefaults.colors(
                containerColor = TvSurfaceElevated,
                contentColor = TvTextSecondary,
                focusedContainerColor = TvPrimary,
                focusedContentColor = Color(0xFF041B29)
            ),
            border = ClickableSurfaceDefaults.border(
                focusedBorder = Border(BorderStroke(2.dp, Color.White), shape = RoundedCornerShape(12.dp))
            )
        ) {
            Box(
                modifier = Modifier.padding(12.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = "Edit saved DVR ${profile.displayTitle}",
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Surface(
            onClick = onDelete,
            modifier = Modifier.minimumInteractiveComponentSize(),
            shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(12.dp)),
            colors = ClickableSurfaceDefaults.colors(
                containerColor = TvSurfaceElevated,
                contentColor = TvTextSecondary,
                focusedContainerColor = TvErrorCrimson,
                focusedContentColor = Color.White
            ),
            border = ClickableSurfaceDefaults.border(
                focusedBorder = Border(BorderStroke(2.dp, Color.White), shape = RoundedCornerShape(12.dp))
            )
        ) {
            Box(
                modifier = Modifier.padding(12.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete saved DVR ${profile.displayTitle}",
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
