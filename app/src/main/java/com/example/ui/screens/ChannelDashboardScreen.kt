package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Hd
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Sd
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Surface
import coil.ImageLoader
import coil.compose.AsyncImagePainter
import coil.compose.SubcomposeAsyncImage
import coil.compose.SubcomposeAsyncImageContent
import coil.request.ImageRequest
import com.example.R
import com.example.data.AppSettings
import com.example.data.CameraChannel
import com.example.data.ChannelFilterTab
import com.example.data.DashboardTab
import com.example.data.DvrConnectionConfig
import com.example.data.DvrSession
import com.example.data.GridLayoutMode
import com.example.data.MotionAlertEvent
import com.example.data.QuadSplitCount
import com.example.data.StreamQuality
import com.example.data.VideoScaleMode
import com.example.ui.audio.SystemVolumeState
import com.example.ui.components.TvActionChip
import com.example.ui.components.TvPrimaryButton
import com.example.ui.player.RtspVideoSurface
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
import com.example.ui.theme.TvWarningAmber
import kotlinx.coroutines.delay

@Composable
fun ChannelDashboardScreen(
    session: DvrSession?,
    savedProfiles: List<DvrConnectionConfig>,
    dashboardTab: DashboardTab,
    channelFilterTab: ChannelFilterTab,
    gridLayoutMode: GridLayoutMode,
    quadSplitCount: QuadSplitCount,
    globalQuality: StreamQuality,
    forceRtpTcp: Boolean,
    quadPageIndex: Int,
    quadAudioChannel: Int?,
    appSettings: AppSettings,
    systemVolume: SystemVolumeState,
    snapshotRefreshTick: Long,
    snapshotImageLoader: ImageLoader?,
    isMotionMonitoring: Boolean,
    motionStatusMessage: String?,
    activeMotionChannels: Set<Int>,
    recentMotionAlerts: List<MotionAlertEvent>,
    onSelectDashboardTab: (DashboardTab) -> Unit,
    onSelectChannelFilterTab: (ChannelFilterTab) -> Unit,
    onToggleFavoriteChannel: (Int) -> Unit,
    onToggleMotionMonitoring: () -> Unit,
    onTestNotification: () -> Boolean,
    onClearMotionAlerts: () -> Unit,
    onSetPushNotifications: (Boolean) -> Unit,
    onSetToastAlerts: (Boolean) -> Unit,
    onSetDetectHuman: (Boolean) -> Unit = {},
    onSetDetectAnimal: (Boolean) -> Unit = {},
    onSetDetectVehicle: (Boolean) -> Unit = {},
    onSetDetectGeneralMotion: (Boolean) -> Unit = {},
    onSetFilterBriefGeneralMotion: (Boolean) -> Unit = {},
    onCycleAlertCooldown: () -> Unit = {},
    onStepMasterVolume: (Float) -> Unit,
    onToggleMasterMute: () -> Unit,
    onSelectQuadAudioChannel: (Int) -> Unit,
    onAddDevice: () -> Unit,
    onSwitchProfile: (DvrConnectionConfig) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenChannel: (Int) -> Unit,
    onOpenChannelFullscreen: (Int) -> Unit,
    onToggleGridLayout: () -> Unit,
    onToggleQuadSplitCount: () -> Unit,
    onToggleQuality: () -> Unit,
    onPrevQuadPage: () -> Unit,
    onNextQuadPage: () -> Unit,
    onTogglePinQuadMenu: () -> Unit = {},
    onRefresh: () -> Unit,
    onDisconnect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val activity = remember(context) { context.findDashboardActivity() }

    val isQuadActive = gridLayoutMode == GridLayoutMode.QUAD_LIVE &&
        dashboardTab == DashboardTab.HOME &&
        session != null &&
        session.channels.isNotEmpty()
    val isQuadMenuPinned = appSettings.pinQuadMenu
    var isQuadHudVisible by remember { mutableStateOf(true) }
    var quadInteractionTick by remember { mutableIntStateOf(0) }
    val isQuadImmersive = isQuadActive && !isQuadMenuPinned && !isQuadHudVisible

    LaunchedEffect(isQuadActive, isQuadMenuPinned) {
        isQuadHudVisible = true
        quadInteractionTick++
    }

    LaunchedEffect(isQuadActive, isQuadMenuPinned, isQuadHudVisible, quadInteractionTick) {
        if (isQuadActive && !isQuadMenuPinned && isQuadHudVisible) {
            delay(20_000L)
            isQuadHudVisible = false
        }
    }

    DisposableEffect(isQuadImmersive, view) {
        val window = activity?.window
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, view)
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            if (isQuadImmersive) {
                controller.hide(WindowInsetsCompat.Type.systemBars())
            } else {
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
        onDispose {
            val disposeWindow = activity?.window
            if (disposeWindow != null) {
                WindowCompat.getInsetsController(disposeWindow, view)
                    .show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    BackHandler(
        enabled = gridLayoutMode == GridLayoutMode.QUAD_LIVE || dashboardTab != DashboardTab.HOME
    ) {
        when {
            isQuadImmersive -> {
                quadInteractionTick++
                isQuadHudVisible = true
            }
            gridLayoutMode == GridLayoutMode.QUAD_LIVE -> onToggleGridLayout()
            dashboardTab != DashboardTab.HOME -> onSelectDashboardTab(DashboardTab.HOME)
        }
    }

    var hasPromptedNotificationPermission by rememberSaveable { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        onToggleMotionMonitoring()
    }

    val autoNotificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted && session != null && appSettings.pushNotificationsEnabled && !isMotionMonitoring) {
            onToggleMotionMonitoring()
        }
    }

    LaunchedEffect(session?.config?.host, appSettings.pushNotificationsEnabled) {
        if (session != null &&
            appSettings.pushNotificationsEnabled &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !hasPromptedNotificationPermission &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            hasPromptedNotificationPermission = true
            autoNotificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val firstItemFocusRequester = remember { FocusRequester() }

    val toggleMotionWithPermission: () -> Unit = {
        if (!isMotionMonitoring &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            onToggleMotionMonitoring()
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(if (isQuadImmersive) Color.Black else TvBackground)
            .onPreviewKeyEvent { event ->
                if (isQuadActive && !isQuadMenuPinned && event.type == KeyEventType.KeyDown) {
                    quadInteractionTick++
                    if (!isQuadHudVisible) {
                        isQuadHudVisible = true
                    }
                }
                false
            }
            .pointerInput(isQuadActive, isQuadMenuPinned) {
                if (isQuadActive && !isQuadMenuPinned) {
                    awaitPointerEventScope {
                        while (true) {
                            awaitPointerEvent(PointerEventPass.Initial)
                            quadInteractionTick++
                            if (!isQuadHudVisible) {
                                isQuadHudVisible = true
                            }
                        }
                    }
                }
            }
    ) {
        val isCompact = maxWidth < 740.dp
        val isPortraitCompact = maxWidth < 580.dp

        LaunchedEffect(session?.channels?.size, gridLayoutMode, dashboardTab, isCompact) {
            if (!isCompact && dashboardTab == DashboardTab.HOME) {
                runCatching { firstItemFocusRequester.requestFocus() }
            }
        }

        if (isCompact) {
            // Mobile-first layout matching user's "My Device" screenshot
            Scaffold(
                containerColor = if (isQuadImmersive) Color.Black else TvBackground,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = {
                    if (!isQuadImmersive) {
                        DashboardBottomBar(
                            selectedTab = dashboardTab,
                            hasUnreadAlerts = recentMotionAlerts.isNotEmpty() || activeMotionChannels.isNotEmpty(),
                            onSelectTab = onSelectDashboardTab,
                            onAddDevice = onAddDevice
                        )
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .then(
                            if (isQuadImmersive) Modifier
                            else Modifier
                                .windowInsetsPadding(WindowInsets.statusBars)
                                .padding(top = 6.dp)
                        )
                ) {
                    DashboardTabHost(
                        session = session,
                        savedProfiles = savedProfiles,
                        dashboardTab = dashboardTab,
                        channelFilterTab = channelFilterTab,
                        gridLayoutMode = gridLayoutMode,
                        quadSplitCount = quadSplitCount,
                        globalQuality = globalQuality,
                        forceRtpTcp = forceRtpTcp,
                        quadPageIndex = quadPageIndex,
                        quadAudioChannel = quadAudioChannel,
                        appSettings = appSettings,
                        systemVolume = systemVolume,
                        snapshotRefreshTick = snapshotRefreshTick,
                        snapshotImageLoader = snapshotImageLoader,
                        isMotionMonitoring = isMotionMonitoring,
                        motionStatusMessage = motionStatusMessage,
                        activeMotionChannels = activeMotionChannels,
                        recentMotionAlerts = recentMotionAlerts,
                        isCompact = true,
                        isPortraitCompact = isPortraitCompact,
                        isQuadImmersive = isQuadImmersive,
                        firstItemFocusRequester = firstItemFocusRequester,
                        onSelectDashboardTab = onSelectDashboardTab,
                        onSelectChannelFilterTab = onSelectChannelFilterTab,
                        onToggleFavoriteChannel = onToggleFavoriteChannel,
                        onToggleMotionMonitoring = toggleMotionWithPermission,
                        onTestNotification = onTestNotification,
                        onClearMotionAlerts = onClearMotionAlerts,
                        onSetPushNotifications = onSetPushNotifications,
                        onSetToastAlerts = onSetToastAlerts,
                        onSetDetectHuman = onSetDetectHuman,
                        onSetDetectAnimal = onSetDetectAnimal,
                        onSetDetectVehicle = onSetDetectVehicle,
                        onSetDetectGeneralMotion = onSetDetectGeneralMotion,
                        onSetFilterBriefGeneralMotion = onSetFilterBriefGeneralMotion,
                        onCycleAlertCooldown = onCycleAlertCooldown,
                        onStepMasterVolume = onStepMasterVolume,
                        onToggleMasterMute = onToggleMasterMute,
                        onSelectQuadAudioChannel = onSelectQuadAudioChannel,
                        onAddDevice = onAddDevice,
                        onSwitchProfile = onSwitchProfile,
                        onOpenSettings = onOpenSettings,
                        onOpenChannel = onOpenChannel,
                        onOpenChannelFullscreen = onOpenChannelFullscreen,
                        onToggleGridLayout = onToggleGridLayout,
                        onToggleQuadSplitCount = onToggleQuadSplitCount,
                        onToggleQuality = onToggleQuality,
                        onPrevQuadPage = onPrevQuadPage,
                        onNextQuadPage = onNextQuadPage,
                        onTogglePinQuadMenu = onTogglePinQuadMenu,
                        onRefresh = onRefresh,
                        onDisconnect = onDisconnect
                    )
                }
            }
        } else {
            // Android TV & Tablet Layout with D-pad NavigationRail + Wide Device Card
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (isQuadImmersive) Modifier
                        else Modifier
                            .windowInsetsPadding(WindowInsets.statusBars)
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    )
            ) {
                if (!isQuadImmersive) {
                    NavigationRail(
                        containerColor = TvSurface,
                        contentColor = TvTextPrimary,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(modifier = Modifier.height(16.dp))
                        DashboardTab.entries.forEach { tab ->
                            val selected = dashboardTab == tab
                            val icon = when (tab) {
                                DashboardTab.HOME -> if (selected) Icons.Rounded.Home else Icons.Outlined.Home
                                DashboardTab.EVENTS -> if (selected) Icons.Rounded.Notifications else Icons.Outlined.Notifications
                                DashboardTab.ME -> if (selected) Icons.Rounded.AccountCircle else Icons.Outlined.Person
                            }
                            NavigationRailItem(
                                selected = selected,
                                onClick = { onSelectDashboardTab(tab) },
                                icon = {
                                    Box {
                                        Icon(imageVector = icon, contentDescription = tab.label)
                                        if (tab == DashboardTab.EVENTS &&
                                            (recentMotionAlerts.isNotEmpty() || activeMotionChannels.isNotEmpty())
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .size(7.dp)
                                                    .clip(CircleShape)
                                                    .background(TvErrorCrimson)
                                            )
                                        }
                                    }
                                },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = TvPrimary,
                                    selectedTextColor = TvPrimary,
                                    indicatorColor = TvPrimaryContainer,
                                    unselectedIconColor = TvTextSecondary,
                                    unselectedTextColor = TvTextSecondary
                                )
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        NavigationRailItem(
                            selected = false,
                            onClick = onAddDevice,
                            icon = { Icon(Icons.Outlined.AddCircleOutline, contentDescription = "Add Device") },
                            label = { Text("Add Device") },
                            colors = NavigationRailItemDefaults.colors(
                                unselectedIconColor = TvPrimary,
                                unselectedTextColor = TvTextPrimary
                            ),
                            modifier = Modifier.testTag("rail_add_device_button")
                        )
                        NavigationRailItem(
                            selected = false,
                            onClick = onOpenSettings,
                            icon = { Icon(Icons.Rounded.Settings, contentDescription = "Settings") },
                            label = { Text("Settings") },
                            colors = NavigationRailItemDefaults.colors(
                                unselectedIconColor = TvTextSecondary,
                                unselectedTextColor = TvTextSecondary
                            ),
                            modifier = Modifier.testTag("rail_settings_button")
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(
                            horizontal = if (isQuadImmersive) 0.dp else 20.dp,
                            vertical = if (isQuadImmersive) 0.dp else 12.dp
                        )
                ) {
                    DashboardTabHost(
                        session = session,
                        savedProfiles = savedProfiles,
                        dashboardTab = dashboardTab,
                        channelFilterTab = channelFilterTab,
                        gridLayoutMode = gridLayoutMode,
                        quadSplitCount = quadSplitCount,
                        globalQuality = globalQuality,
                        forceRtpTcp = forceRtpTcp,
                        quadPageIndex = quadPageIndex,
                        quadAudioChannel = quadAudioChannel,
                        appSettings = appSettings,
                        systemVolume = systemVolume,
                        snapshotRefreshTick = snapshotRefreshTick,
                        snapshotImageLoader = snapshotImageLoader,
                        isMotionMonitoring = isMotionMonitoring,
                        motionStatusMessage = motionStatusMessage,
                        activeMotionChannels = activeMotionChannels,
                        recentMotionAlerts = recentMotionAlerts,
                        isCompact = false,
                        isPortraitCompact = false,
                        isQuadImmersive = isQuadImmersive,
                        firstItemFocusRequester = firstItemFocusRequester,
                        onSelectDashboardTab = onSelectDashboardTab,
                        onSelectChannelFilterTab = onSelectChannelFilterTab,
                        onToggleFavoriteChannel = onToggleFavoriteChannel,
                        onToggleMotionMonitoring = toggleMotionWithPermission,
                        onTestNotification = onTestNotification,
                        onClearMotionAlerts = onClearMotionAlerts,
                        onSetPushNotifications = onSetPushNotifications,
                        onSetToastAlerts = onSetToastAlerts,
                        onSetDetectHuman = onSetDetectHuman,
                        onSetDetectAnimal = onSetDetectAnimal,
                        onSetDetectVehicle = onSetDetectVehicle,
                        onSetDetectGeneralMotion = onSetDetectGeneralMotion,
                        onSetFilterBriefGeneralMotion = onSetFilterBriefGeneralMotion,
                        onCycleAlertCooldown = onCycleAlertCooldown,
                        onStepMasterVolume = onStepMasterVolume,
                        onToggleMasterMute = onToggleMasterMute,
                        onSelectQuadAudioChannel = onSelectQuadAudioChannel,
                        onAddDevice = onAddDevice,
                        onSwitchProfile = onSwitchProfile,
                        onOpenSettings = onOpenSettings,
                        onOpenChannel = onOpenChannel,
                        onOpenChannelFullscreen = onOpenChannelFullscreen,
                        onToggleGridLayout = onToggleGridLayout,
                        onToggleQuadSplitCount = onToggleQuadSplitCount,
                        onToggleQuality = onToggleQuality,
                        onPrevQuadPage = onPrevQuadPage,
                        onNextQuadPage = onNextQuadPage,
                        onTogglePinQuadMenu = onTogglePinQuadMenu,
                        onRefresh = onRefresh,
                        onDisconnect = onDisconnect
                    )
                }
            }
        }
    }
}

@Composable
private fun DashboardBottomBar(
    selectedTab: DashboardTab,
    hasUnreadAlerts: Boolean,
    onSelectTab: (DashboardTab) -> Unit,
    onAddDevice: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(TvSurface)
    ) {
        HorizontalDivider(thickness = 0.75.dp, color = TvBorderSubtle.copy(alpha = 0.5f))
        NavigationBar(
            containerColor = TvSurface,
            tonalElevation = 0.dp,
            windowInsets = WindowInsets.navigationBars
        ) {
            DashboardTab.entries.forEach { tab ->
                val selected = selectedTab == tab
                val icon = when (tab) {
                    DashboardTab.HOME -> if (selected) Icons.Rounded.Home else Icons.Outlined.Home
                    DashboardTab.EVENTS -> if (selected) Icons.Rounded.Notifications else Icons.Outlined.Notifications
                    DashboardTab.ME -> if (selected) Icons.Rounded.AccountCircle else Icons.Outlined.Person
                }
                NavigationBarItem(
                    selected = selected,
                    onClick = { onSelectTab(tab) },
                    icon = {
                        Box {
                            Icon(
                                imageVector = icon,
                                contentDescription = tab.label,
                                modifier = Modifier.size(24.dp)
                            )
                            if (tab == DashboardTab.EVENTS && hasUnreadAlerts) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(TvErrorCrimson)
                                )
                            }
                        }
                    },
                    label = {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = TvPrimary,
                        selectedTextColor = TvPrimary,
                        indicatorColor = Color.Transparent,
                        unselectedIconColor = TvTextSecondary,
                        unselectedTextColor = TvTextSecondary
                    ),
                    modifier = Modifier.testTag("bottom_tab_${tab.name.lowercase()}")
                )
            }

            NavigationBarItem(
                selected = false,
                onClick = onAddDevice,
                icon = {
                    Icon(
                        imageVector = Icons.Outlined.AddCircleOutline,
                        contentDescription = "Add Device",
                        modifier = Modifier.size(24.dp)
                    )
                },
                label = {
                    Text(
                        text = "Add Device",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    indicatorColor = Color.Transparent,
                    unselectedIconColor = TvPrimary,
                    unselectedTextColor = TvTextPrimary
                ),
                modifier = Modifier.testTag("bottom_add_device_button")
            )
        }
    }
}

@Composable
private fun DashboardTabHost(
    session: DvrSession?,
    savedProfiles: List<DvrConnectionConfig>,
    dashboardTab: DashboardTab,
    channelFilterTab: ChannelFilterTab,
    gridLayoutMode: GridLayoutMode,
    quadSplitCount: QuadSplitCount,
    globalQuality: StreamQuality,
    forceRtpTcp: Boolean,
    quadPageIndex: Int,
    quadAudioChannel: Int?,
    appSettings: AppSettings,
    systemVolume: SystemVolumeState,
    snapshotRefreshTick: Long,
    snapshotImageLoader: ImageLoader?,
    isMotionMonitoring: Boolean,
    motionStatusMessage: String?,
    activeMotionChannels: Set<Int>,
    recentMotionAlerts: List<MotionAlertEvent>,
    isCompact: Boolean,
    isPortraitCompact: Boolean,
    isQuadImmersive: Boolean,
    firstItemFocusRequester: FocusRequester,
    onSelectDashboardTab: (DashboardTab) -> Unit,
    onSelectChannelFilterTab: (ChannelFilterTab) -> Unit,
    onToggleFavoriteChannel: (Int) -> Unit,
    onToggleMotionMonitoring: () -> Unit,
    onTestNotification: () -> Boolean,
    onClearMotionAlerts: () -> Unit,
    onSetPushNotifications: (Boolean) -> Unit,
    onSetToastAlerts: (Boolean) -> Unit,
    onSetDetectHuman: (Boolean) -> Unit,
    onSetDetectAnimal: (Boolean) -> Unit,
    onSetDetectVehicle: (Boolean) -> Unit,
    onSetDetectGeneralMotion: (Boolean) -> Unit,
    onSetFilterBriefGeneralMotion: (Boolean) -> Unit,
    onCycleAlertCooldown: () -> Unit,
    onStepMasterVolume: (Float) -> Unit,
    onToggleMasterMute: () -> Unit,
    onSelectQuadAudioChannel: (Int) -> Unit,
    onAddDevice: () -> Unit,
    onSwitchProfile: (DvrConnectionConfig) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenChannel: (Int) -> Unit,
    onOpenChannelFullscreen: (Int) -> Unit,
    onToggleGridLayout: () -> Unit,
    onToggleQuadSplitCount: () -> Unit,
    onToggleQuality: () -> Unit,
    onPrevQuadPage: () -> Unit,
    onNextQuadPage: () -> Unit,
    onTogglePinQuadMenu: () -> Unit,
    onRefresh: () -> Unit,
    onDisconnect: () -> Unit
) {
    when (dashboardTab) {
        DashboardTab.HOME -> {
            HomeLiveTabContent(
                session = session,
                savedProfiles = savedProfiles,
                channelFilterTab = channelFilterTab,
                gridLayoutMode = gridLayoutMode,
                quadSplitCount = quadSplitCount,
                globalQuality = globalQuality,
                forceRtpTcp = forceRtpTcp,
                quadPageIndex = quadPageIndex,
                quadAudioChannel = quadAudioChannel,
                appSettings = appSettings,
                snapshotRefreshTick = snapshotRefreshTick,
                snapshotImageLoader = snapshotImageLoader,
                isMotionMonitoring = isMotionMonitoring,
                activeMotionChannels = activeMotionChannels,
                hasUnreadAlerts = recentMotionAlerts.isNotEmpty() || activeMotionChannels.isNotEmpty(),
                isCompact = isCompact,
                isPortraitCompact = isPortraitCompact,
                isQuadImmersive = isQuadImmersive,
                firstItemFocusRequester = firstItemFocusRequester,
                onSelectChannelFilterTab = onSelectChannelFilterTab,
                onToggleFavoriteChannel = onToggleFavoriteChannel,
                onToggleMotionMonitoring = onToggleMotionMonitoring,
                onOpenEventsTab = { onSelectDashboardTab(DashboardTab.EVENTS) },
                onSelectQuadAudioChannel = onSelectQuadAudioChannel,
                onAddDevice = onAddDevice,
                onSwitchProfile = onSwitchProfile,
                onOpenSettings = onOpenSettings,
                onOpenChannel = onOpenChannel,
                onOpenChannelFullscreen = onOpenChannelFullscreen,
                onToggleGridLayout = onToggleGridLayout,
                onToggleQuadSplitCount = onToggleQuadSplitCount,
                onToggleQuality = onToggleQuality,
                onPrevQuadPage = onPrevQuadPage,
                onNextQuadPage = onNextQuadPage,
                onTogglePinQuadMenu = onTogglePinQuadMenu,
                onRefresh = onRefresh,
                onDisconnect = onDisconnect
            )
        }

        DashboardTab.EVENTS -> {
            EventsTabContent(
                isMotionMonitoring = isMotionMonitoring,
                motionStatusMessage = motionStatusMessage,
                recentAlerts = recentMotionAlerts,
                appSettings = appSettings,
                onToggleMotionMonitoring = onToggleMotionMonitoring,
                onTestNotification = onTestNotification,
                onClearAlerts = onClearMotionAlerts,
                onSetDetectHuman = onSetDetectHuman,
                onSetDetectAnimal = onSetDetectAnimal,
                onSetDetectVehicle = onSetDetectVehicle,
                onSetDetectGeneralMotion = onSetDetectGeneralMotion,
                onSetFilterBriefGeneralMotion = onSetFilterBriefGeneralMotion,
                onCycleAlertCooldown = onCycleAlertCooldown,
                onOpenChannel = onOpenChannel,
                onOpenSettings = onOpenSettings
            )
        }

        DashboardTab.ME -> {
            MeTabContent(
                session = session,
                appSettings = appSettings,
                systemVolume = systemVolume,
                onSetPushNotifications = onSetPushNotifications,
                onSetToastAlerts = onSetToastAlerts,
                onStepMasterVolume = onStepMasterVolume,
                onToggleMasterMute = onToggleMasterMute,
                onAddDevice = onAddDevice,
                onOpenSettings = onOpenSettings,
                onDisconnect = onDisconnect
            )
        }
    }
}

@Composable
private fun HomeLiveTabContent(
    session: DvrSession?,
    savedProfiles: List<DvrConnectionConfig>,
    channelFilterTab: ChannelFilterTab,
    gridLayoutMode: GridLayoutMode,
    quadSplitCount: QuadSplitCount,
    globalQuality: StreamQuality,
    forceRtpTcp: Boolean,
    quadPageIndex: Int,
    quadAudioChannel: Int?,
    appSettings: AppSettings,
    snapshotRefreshTick: Long,
    snapshotImageLoader: ImageLoader?,
    isMotionMonitoring: Boolean,
    activeMotionChannels: Set<Int>,
    hasUnreadAlerts: Boolean,
    isCompact: Boolean,
    isPortraitCompact: Boolean,
    isQuadImmersive: Boolean,
    firstItemFocusRequester: FocusRequester,
    onSelectChannelFilterTab: (ChannelFilterTab) -> Unit,
    onToggleFavoriteChannel: (Int) -> Unit,
    onToggleMotionMonitoring: () -> Unit,
    onOpenEventsTab: () -> Unit,
    onSelectQuadAudioChannel: (Int) -> Unit,
    onAddDevice: () -> Unit,
    onSwitchProfile: (DvrConnectionConfig) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenChannel: (Int) -> Unit,
    onOpenChannelFullscreen: (Int) -> Unit,
    onToggleGridLayout: () -> Unit,
    onToggleQuadSplitCount: () -> Unit,
    onToggleQuality: () -> Unit,
    onPrevQuadPage: () -> Unit,
    onNextQuadPage: () -> Unit,
    onTogglePinQuadMenu: () -> Unit,
    onRefresh: () -> Unit,
    onDisconnect: () -> Unit
) {
    var showQuickOptionsMenu by remember { mutableStateOf(false) }
    var showDeviceMenu by remember { mutableStateOf(false) }
    var isDeviceExpanded by remember { mutableStateOf(false) }

    val allChannels = session?.channels.orEmpty()
    val filteredChannels = remember(allChannels, channelFilterTab, appSettings.favoriteChannels) {
        if (channelFilterTab == ChannelFilterTab.FAVORITES) {
            allChannels.filter { it.channelNumber in appSettings.favoriteChannels }
        } else {
            allChannels
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                horizontal = when {
                    isQuadImmersive -> 0.dp
                    isCompact -> 16.dp
                    else -> 12.dp
                }
            )
    ) {
        if (!isQuadImmersive) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // 1. Top Header: "My Device"  [Pin when Quad] [Alert Dot] [+]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "My Device",
                        style = if (isCompact) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.headlineMedium,
                        color = TvTextPrimary,
                        fontWeight = FontWeight.Medium
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (gridLayoutMode == GridLayoutMode.QUAD_LIVE) {
                            IconButton(
                                onClick = onTogglePinQuadMenu,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("top_pin_menu_button")
                            ) {
                                Icon(
                                    imageVector = if (appSettings.pinQuadMenu) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                                    contentDescription = if (appSettings.pinQuadMenu) {
                                        "Menu pinned — tap to allow auto-hide"
                                    } else {
                                        "Menu auto-hides in 20s — tap to pin"
                                    },
                                    tint = if (appSettings.pinQuadMenu) TvPrimary else TvTextSecondary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        IconButton(
                            onClick = onOpenEventsTab,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("header_events_button")
                        ) {
                            Box {
                                Icon(
                                    imageVector = Icons.Outlined.ChatBubbleOutline,
                                    contentDescription = "Motion Events",
                                    tint = TvTextPrimary,
                                    modifier = Modifier.size(23.dp)
                                )
                                if (hasUnreadAlerts) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(TvErrorCrimson)
                                    )
                                }
                            }
                        }

                        IconButton(
                            onClick = onAddDevice,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("add_device_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AddCircleOutline,
                                contentDescription = "Add Device",
                                tint = TvTextPrimary,
                                modifier = Modifier.size(25.dp)
                            )
                        }
                    }
                }

                // 2. Sub-Header Filter & Multi-Window Bar: All  Favorites    [> Multi-Window]  [=]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(22.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ChannelFilterTab.entries.forEach { tab ->
                    val selected = channelFilterTab == tab
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { onSelectChannelFilterTab(tab) }
                            .padding(horizontal = 4.dp, vertical = 4.dp)
                            .testTag("filter_tab_${tab.name.lowercase()}")
                    ) {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (selected) TvTextPrimary else TvTextMuted,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .width(18.dp)
                                .height(3.dp)
                                .clip(CircleShape)
                                .background(if (selected) TvPrimary else Color.Transparent)
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Multi-Window Pill
                val isQuad = gridLayoutMode == GridLayoutMode.QUAD_LIVE
                Surface(
                    onClick = onToggleGridLayout,
                    modifier = Modifier.testTag("toggle_grid_button"),
                    shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(50)),
                    colors = ClickableSurfaceDefaults.colors(
                        containerColor = if (isQuad) TvPrimaryContainer else TvSurfaceElevated,
                        contentColor = if (isQuad) TvPrimary else TvTextPrimary,
                        focusedContainerColor = TvPrimary,
                        focusedContentColor = Color(0xFF041B29)
                    ),
                    border = ClickableSurfaceDefaults.border(
                        border = Border(
                            BorderStroke(1.dp, if (isQuad) TvPrimary else TvBorderSubtle.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(50)
                        ),
                        focusedBorder = Border(BorderStroke(2.dp, Color.White), shape = RoundedCornerShape(50))
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Multi-Window",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                // Quick Stream/DVR Options Button + DropdownMenu
                Box {
                    IconButton(
                        onClick = { showQuickOptionsMenu = true },
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("quick_options_menu_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Menu,
                            contentDescription = "Stream & DVR Options",
                            tint = TvTextPrimary
                        )
                    }

                    DropdownMenu(
                        expanded = showQuickOptionsMenu,
                        onDismissRequest = { showQuickOptionsMenu = false },
                        modifier = Modifier.background(TvSurfaceElevated)
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = if (globalQuality == StreamQuality.MAIN) "Quality: Main (HD) → Switch to Sub" else "Quality: Sub (Fast) → Switch to HD",
                                    color = TvTextPrimary
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (globalQuality == StreamQuality.MAIN) Icons.Rounded.Hd else Icons.Rounded.Sd,
                                    contentDescription = null,
                                    tint = TvPrimary
                                )
                            },
                            onClick = {
                                showQuickOptionsMenu = false
                                onToggleQuality()
                            }
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = if (isMotionMonitoring) "Motion Polling: On → Pause" else "Motion Polling: Off → Start",
                                    color = TvTextPrimary
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (isMotionMonitoring) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                                    contentDescription = null,
                                    tint = if (isMotionMonitoring) TvLiveEmerald else TvTextSecondary
                                )
                            },
                            onClick = {
                                showQuickOptionsMenu = false
                                onToggleMotionMonitoring()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Refresh Snapshots & Channels", color = TvTextPrimary) },
                            leadingIcon = { Icon(Icons.Rounded.Refresh, contentDescription = null, tint = TvPrimary) },
                            onClick = {
                                showQuickOptionsMenu = false
                                onRefresh()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Audio & Notification Settings", color = TvTextPrimary) },
                            leadingIcon = { Icon(Icons.Rounded.Settings, contentDescription = null, tint = TvTextSecondary) },
                            onClick = {
                                showQuickOptionsMenu = false
                                onOpenSettings()
                            }
                        )
                    }
                }
            }
        }
            }
        }

        // 3. Content: Empty State OR Device Card Grid OR Multi-Window Live Streams
        val effectiveMode = if (session == null || session.channels.isEmpty()) GridLayoutMode.CHANNEL_GRID else gridLayoutMode
        when (effectiveMode) {
            GridLayoutMode.CHANNEL_GRID -> {
                val visibleLimit = if (isDeviceExpanded) filteredChannels.size else 4
                val visibleChannels = filteredChannels.take(visibleLimit)
                val remainingCount = (filteredChannels.size - visibleChannels.size).coerceAtLeast(0)
                val columnsCount = if (isCompact) 2 else 4

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    if (savedProfiles.size > 1 || (session == null && savedProfiles.isNotEmpty())) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(savedProfiles, key = { it.id }) { profile ->
                                val isActive = session?.config?.id == profile.id || session?.config?.host == profile.host
                                TvActionChip(
                                    label = profile.displayTitle,
                                    icon = Icons.Rounded.Router,
                                    selected = isActive,
                                    onClick = { onSwitchProfile(profile) }
                                )
                            }
                        }
                    }

                    if (session == null) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(TvSurface)
                                .border(1.dp, TvBorderSubtle.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                .padding(horizontal = 24.dp, vertical = 34.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(58.dp)
                                    .clip(CircleShape)
                                    .background(TvPrimaryContainer.copy(alpha = 0.7f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Videocam,
                                    contentDescription = null,
                                    tint = TvPrimary,
                                    modifier = Modifier.size(30.dp)
                                )
                            }

                            Text(
                                text = "No Camera Device Added",
                                style = MaterialTheme.typography.titleLarge,
                                color = TvTextPrimary,
                                textAlign = TextAlign.Center
                            )

                            Text(
                                text = "Tap the + button at the top right or click below to scan your local network and add your Dahua DVR or NVR.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TvTextSecondary,
                                textAlign = TextAlign.Center
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            TvPrimaryButton(
                                text = "Add / Scan Local NVR",
                                onClick = onAddDevice,
                                modifier = Modifier
                                    .focusRequester(firstItemFocusRequester)
                                    .testTag("empty_add_device_button")
                            )
                        }
                    } else {
                        // Device Card ("Home")
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(TvSurface)
                            .border(1.dp, TvBorderSubtle.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                    ) {
                        // Device Header Row: Home    (>)  [refresh]  [...]
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = session.config.displayTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TvTextPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                session.isOfflineFallback -> TvWarningAmber
                                                session.httpApiAvailable -> TvLiveEmerald
                                                else -> TvPrimary
                                            }
                                        )
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = onToggleGridLayout,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.PlayCircle,
                                        contentDescription = "Play All in Multi-Window",
                                        tint = TvTextPrimary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }

                                IconButton(
                                    onClick = onRefresh,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("refresh_channels_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = "Refresh Channels",
                                        tint = TvTextPrimary,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }

                                Box {
                                    IconButton(
                                        onClick = { showDeviceMenu = true },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.MoreHoriz,
                                            contentDescription = "Device Options",
                                            tint = TvTextPrimary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }

                                    DropdownMenu(
                                        expanded = showDeviceMenu,
                                        onDismissRequest = { showDeviceMenu = false },
                                        modifier = Modifier.background(TvSurfaceElevated)
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text("Multi-Window Live", color = TvTextPrimary) },
                                            leadingIcon = { Icon(Icons.Rounded.GridView, contentDescription = null, tint = TvPrimary) },
                                            onClick = {
                                                showDeviceMenu = false
                                                onToggleGridLayout()
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Add / Switch Device", color = TvTextPrimary) },
                                            leadingIcon = { Icon(Icons.Outlined.AddCircleOutline, contentDescription = null, tint = TvPrimary) },
                                            onClick = {
                                                showDeviceMenu = false
                                                onAddDevice()
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Settings & Deep Volume", color = TvTextPrimary) },
                                            leadingIcon = { Icon(Icons.Rounded.Settings, contentDescription = null, tint = TvTextSecondary) },
                                            onClick = {
                                                showDeviceMenu = false
                                                onOpenSettings()
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Disconnect DVR", color = TvErrorCrimson) },
                                            leadingIcon = { Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = TvErrorCrimson) },
                                            onClick = {
                                                showDeviceMenu = false
                                                onDisconnect()
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider(thickness = 0.75.dp, color = TvBorderSubtle.copy(alpha = 0.55f))

                        if (session.isOfflineFallback) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(TvWarningAmber.copy(alpha = 0.12f))
                                    .clickable(onClick = onRefresh)
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Saved offline • Tap Refresh when on DVR LAN/VPN",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TvWarningAmber,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "Refresh",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TvPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            HorizontalDivider(thickness = 0.75.dp, color = TvBorderSubtle.copy(alpha = 0.55f))
                        }

                        if (filteredChannels.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (channelFilterTab == ChannelFilterTab.FAVORITES) {
                                        "No favorite cameras yet. Tap ••• on any camera to add it to Favorites."
                                    } else {
                                        "No camera channels returned by DVR."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TvTextSecondary
                                )
                            }
                        } else {
                            // 2-Column (Mobile) or 4-Column (TV/Tablet) Thumbnail Grid inside Device Card
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                val rows = visibleChannels.chunked(columnsCount)
                                rows.forEachIndexed { rowIdx, rowChannels ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        rowChannels.forEachIndexed { colIdx, channel ->
                                            val isFirst = rowIdx == 0 && colIdx == 0
                                             ChannelThumbnailTile(
                                                 channel = channel,
                                                 isFavorite = channel.channelNumber in appSettings.favoriteChannels,
                                                 hasActiveMotion = channel.channelNumber in activeMotionChannels,
                                                 snapshotRefreshTick = snapshotRefreshTick,
                                                 snapshotImageLoader = snapshotImageLoader,
                                                 onClick = { onOpenChannel(channel.channelNumber) },
                                                 onDoubleTap = { onOpenChannelFullscreen(channel.channelNumber) },
                                                 onToggleFavorite = { onToggleFavoriteChannel(channel.channelNumber) },
                                                 onOpenSettings = onOpenSettings,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .then(
                                                        if (isFirst) Modifier.focusRequester(firstItemFocusRequester)
                                                        else Modifier
                                                    )
                                                    .testTag("channel_card_${channel.channelNumber}")
                                            )
                                        }
                                        repeat(columnsCount - rowChannels.size) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }

                        // "Show More (N) v" / "Show Less ^" Footer
                        if (filteredChannels.size > 4) {
                            HorizontalDivider(thickness = 0.75.dp, color = TvBorderSubtle.copy(alpha = 0.55f))
                            Surface(
                                onClick = { isDeviceExpanded = !isDeviceExpanded },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("show_more_channels_button"),
                                shape = ClickableSurfaceDefaults.shape(
                                    shape = RoundedCornerShape(bottomStart = 14.dp, bottomEnd = 14.dp)
                                ),
                                colors = ClickableSurfaceDefaults.colors(
                                    containerColor = TvSurface,
                                    contentColor = TvTextSecondary,
                                    focusedContainerColor = TvSurfaceElevated,
                                    focusedContentColor = Color.White
                                ),
                                border = ClickableSurfaceDefaults.border(
                                    focusedBorder = Border(
                                        BorderStroke(2.dp, TvPrimary),
                                        shape = RoundedCornerShape(bottomStart = 14.dp, bottomEnd = 14.dp)
                                    )
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 12.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isDeviceExpanded) "Show Less" else "Show More ($remainingCount)",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TvTextSecondary
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        imageVector = if (isDeviceExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = null,
                                        tint = TvTextSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                        }
                    }

                    // Tagline divider matching "Security at Fingertips"
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        HorizontalDivider(modifier = Modifier.weight(1f), color = TvBorderSubtle.copy(alpha = 0.5f))
                        Text(
                            text = "Security at Fingertips",
                            style = MaterialTheme.typography.labelMedium,
                            color = TvTextMuted,
                            fontSize = 12.sp
                        )
                        HorizontalDivider(modifier = Modifier.weight(1f), color = TvBorderSubtle.copy(alpha = 0.5f))
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                }
            }

            GridLayoutMode.QUAD_LIVE -> {
                val activeChannels = filteredChannels.ifEmpty { session?.channels.orEmpty() }
                QuadLiveView(
                    channels = activeChannels,
                    activeMotionChannels = activeMotionChannels,
                    quadSplitCount = quadSplitCount,
                    quadPageIndex = quadPageIndex,
                    quadAudioChannel = quadAudioChannel,
                    effectiveVolumeFor = { ch -> appSettings.effectiveVolumeFor(ch) },
                    quality = globalQuality,
                    forceRtpTcp = forceRtpTcp,
                    isPortraitCompact = isPortraitCompact,
                    isQuadImmersive = isQuadImmersive,
                    isMenuPinned = appSettings.pinQuadMenu,
                    firstTileFocusRequester = firstItemFocusRequester,
                    onOpenChannel = onOpenChannel,
                    onOpenChannelFullscreen = onOpenChannelFullscreen,
                    onToggleTileAudio = onSelectQuadAudioChannel,
                    onToggleQuadSplitCount = onToggleQuadSplitCount,
                    onTogglePinMenu = onTogglePinQuadMenu,
                    onPrevPage = onPrevQuadPage,
                    onNextPage = onNextQuadPage
                )
            }
        }
    }
}

@Composable
private fun ChannelThumbnailTile(
    channel: CameraChannel,
    isFavorite: Boolean,
    hasActiveMotion: Boolean,
    snapshotRefreshTick: Long,
    snapshotImageLoader: ImageLoader?,
    onClick: () -> Unit,
    onDoubleTap: () -> Unit,
    onToggleFavorite: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var isFocused by remember { mutableStateOf(false) }
    var showChannelMenu by remember { mutableStateOf(false) }

    val titleColor by animateColorAsState(
        targetValue = if (isFocused) TvPrimary else TvTextPrimary,
        label = "channel_tile_title_color"
    )

    Column(modifier = modifier) {
        Surface(
            onClick = onClick,
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { isFocused = it.isFocused },
            shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(10.dp)),
            colors = ClickableSurfaceDefaults.colors(
                containerColor = Color(0xFF070C16),
                contentColor = Color.White,
                focusedContainerColor = TvSurfaceElevated,
                focusedContentColor = Color.White
            ),
            border = ClickableSurfaceDefaults.border(
                border = Border(
                    BorderStroke(
                        width = if (hasActiveMotion) 2.dp else 0.75.dp,
                        color = if (hasActiveMotion) TvWarningAmber else TvBorderSubtle.copy(alpha = 0.5f)
                    ),
                    shape = RoundedCornerShape(10.dp)
                ),
                focusedBorder = Border(BorderStroke(2.5.dp, TvPrimary), shape = RoundedCornerShape(10.dp))
            ),
            scale = ClickableSurfaceDefaults.scale(focusedScale = 1.03f)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .pointerInput(channel.channelNumber) {
                        detectTapGestures(
                            onTap = { onClick() },
                            onDoubleTap = { onDoubleTap() }
                        )
                    }
            ) {
                if (!channel.snapshotUrl.isNullOrBlank() && snapshotImageLoader != null) {
                    val snapshotReq = remember(channel.snapshotUrl, snapshotRefreshTick) {
                        ImageRequest.Builder(context)
                            .data("${channel.snapshotUrl}&t=$snapshotRefreshTick")
                            .size(480, 270)
                            .allowRgb565(true)
                            .crossfade(false)
                            .build()
                    }
                    SubcomposeAsyncImage(
                        model = snapshotReq,
                        imageLoader = snapshotImageLoader,
                        contentDescription = stringResource(id = R.string.cd_snapshot_preview),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        when (painter.state) {
                            is AsyncImagePainter.State.Success -> SubcomposeAsyncImageContent()
                            else -> ChannelPlaceholderArtwork(isFocused = isFocused)
                        }
                    }
                } else {
                    ChannelPlaceholderArtwork(isFocused = isFocused)
                }

                // Centered Translucent Play Circle matching screenshot
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color(0x8A000000)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Stream ${channel.name}",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }

                if (hasActiveMotion) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(TvWarningAmber)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "MOTION",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF0B1220),
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        )
                    }
                }

                if (isFavorite) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .clip(CircleShape)
                            .background(Color(0x88000000))
                            .padding(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = "Favorite",
                            tint = TvWarningAmber,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }
        }

        // Footer row below thumbnail: Channel Name  ...
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 2.dp, top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = channel.name,
                style = MaterialTheme.typography.bodyMedium,
                color = titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            Box {
                IconButton(
                    onClick = { showChannelMenu = true },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreHoriz,
                        contentDescription = "Options for ${channel.name}",
                        tint = TvTextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                DropdownMenu(
                    expanded = showChannelMenu,
                    onDismissRequest = { showChannelMenu = false },
                    modifier = Modifier.background(TvSurfaceElevated)
                ) {
                    DropdownMenuItem(
                        text = { Text("Watch Live Feed", color = TvTextPrimary) },
                        leadingIcon = { Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = TvPrimary) },
                        onClick = {
                            showChannelMenu = false
                            onClick()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Watch Fullscreen", color = TvTextPrimary) },
                        leadingIcon = { Icon(Icons.Rounded.Fullscreen, contentDescription = null, tint = TvPrimary) },
                        onClick = {
                            showChannelMenu = false
                            onDoubleTap()
                        }
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = if (isFavorite) "Remove from Favorites" else "Add to Favorites",
                                color = TvTextPrimary
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                contentDescription = null,
                                tint = TvWarningAmber
                            )
                        },
                        onClick = {
                            showChannelMenu = false
                            onToggleFavorite()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Audio & Alert Settings", color = TvTextPrimary) },
                        leadingIcon = { Icon(Icons.Rounded.Settings, contentDescription = null, tint = TvTextSecondary) },
                        onClick = {
                            showChannelMenu = false
                            onOpenSettings()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ChannelPlaceholderArtwork(
    isFocused: Boolean
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        if (isFocused) TvPrimaryContainer.copy(alpha = 0.65f) else TvSurfaceVariant.copy(alpha = 0.55f),
                        Color(0xFF070C16)
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.Videocam,
            contentDescription = null,
            tint = if (isFocused) TvPrimary.copy(alpha = 0.65f) else TvTextSecondary.copy(alpha = 0.25f),
            modifier = Modifier.size(34.dp)
        )
    }
}

@Composable
private fun QuadLiveView(
    channels: List<CameraChannel>,
    activeMotionChannels: Set<Int>,
    quadSplitCount: QuadSplitCount,
    quadPageIndex: Int,
    quadAudioChannel: Int?,
    effectiveVolumeFor: (Int) -> Float,
    quality: StreamQuality,
    forceRtpTcp: Boolean,
    isPortraitCompact: Boolean,
    isQuadImmersive: Boolean,
    isMenuPinned: Boolean,
    firstTileFocusRequester: FocusRequester,
    onOpenChannel: (Int) -> Unit,
    onOpenChannelFullscreen: (Int) -> Unit,
    onToggleTileAudio: (Int) -> Unit,
    onToggleQuadSplitCount: () -> Unit,
    onTogglePinMenu: () -> Unit,
    onPrevPage: () -> Unit,
    onNextPage: () -> Unit
) {
    val perPage = quadSplitCount.tileCount
    val pageCount = ((channels.size - 1).coerceAtLeast(0) / perPage) + 1
    val safePage = quadPageIndex.coerceIn(0, pageCount - 1)
    val startIdx = safePage * perPage
    val visibleChannels = channels.drop(startIdx).take(perPage)
    val gridSpacing = if (isQuadImmersive) 4.dp else 10.dp

    Column(
        modifier = Modifier
            .fillMaxSize()
            .then(if (isQuadImmersive) Modifier.padding(4.dp) else Modifier)
    ) {
        if (!isQuadImmersive) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "CH ${startIdx + 1}–${startIdx + visibleChannels.size} • Double-tap: Fullscreen • ${if (isMenuPinned) "Menu Pinned" else "Auto-hide 20s"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TvTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                )

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TvActionChip(
                        label = if (isMenuPinned) "Pinned" else "Auto 20s",
                        icon = if (isMenuPinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                        selected = isMenuPinned,
                        onClick = onTogglePinMenu,
                        modifier = Modifier.testTag("quad_pin_menu_button")
                    )
                    TvActionChip(
                        label = quadSplitCount.label,
                        icon = Icons.Rounded.GridView,
                        selected = quadSplitCount == QuadSplitCount.NINE,
                        onClick = onToggleQuadSplitCount
                    )
                    if (pageCount > 1) {
                        TvActionChip(
                            label = "Prev",
                            icon = Icons.AutoMirrored.Rounded.ArrowBack,
                            onClick = onPrevPage
                        )
                        TvActionChip(
                            label = "Next (${safePage + 1}/$pageCount)",
                            icon = Icons.AutoMirrored.Rounded.ArrowForward,
                            onClick = onNextPage
                        )
                    }
                }
            }
        }

        if (isPortraitCompact) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(if (isQuadImmersive) 6.dp else 12.dp),
                contentPadding = PaddingValues(bottom = if (isQuadImmersive) 4.dp else 16.dp)
            ) {
                items(visibleChannels, key = { it.channelNumber }) { ch ->
                    QuadStreamTile(
                        channel = ch,
                        quality = quality,
                        hasActiveMotion = ch.channelNumber in activeMotionChannels,
                        isAudioActive = quadAudioChannel == ch.channelNumber,
                        volumeLevel = effectiveVolumeFor(ch.channelNumber),
                        forceRtpTcp = forceRtpTcp,
                        isImmersive = isQuadImmersive,
                        onClick = { onOpenChannel(ch.channelNumber) },
                        onDoubleTap = { onOpenChannelFullscreen(ch.channelNumber) },
                        onToggleAudio = { onToggleTileAudio(ch.channelNumber) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                    )
                }
            }
        } else {
            val cols = quadSplitCount.columns
            val rows = visibleChannels.chunked(cols)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(gridSpacing)
            ) {
                rows.forEachIndexed { rowIdx, rowChannels ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(gridSpacing)
                    ) {
                        rowChannels.forEachIndexed { colIdx, ch ->
                            val isFirst = rowIdx == 0 && colIdx == 0
                            QuadStreamTile(
                                channel = ch,
                                quality = quality,
                                hasActiveMotion = ch.channelNumber in activeMotionChannels,
                                isAudioActive = quadAudioChannel == ch.channelNumber,
                                volumeLevel = effectiveVolumeFor(ch.channelNumber),
                                forceRtpTcp = forceRtpTcp,
                                isImmersive = isQuadImmersive,
                                onClick = { onOpenChannel(ch.channelNumber) },
                                onDoubleTap = { onOpenChannelFullscreen(ch.channelNumber) },
                                onToggleAudio = { onToggleTileAudio(ch.channelNumber) },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .then(if (isFirst) Modifier.focusRequester(firstTileFocusRequester) else Modifier)
                            )
                        }
                        repeat(cols - rowChannels.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuadStreamTile(
    channel: CameraChannel,
    quality: StreamQuality,
    hasActiveMotion: Boolean,
    isAudioActive: Boolean,
    volumeLevel: Float,
    forceRtpTcp: Boolean,
    isImmersive: Boolean,
    onClick: () -> Unit,
    onDoubleTap: () -> Unit,
    onToggleAudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isFocused by remember { mutableStateOf(false) }
    val cornerShape = RoundedCornerShape(if (isImmersive) 6.dp else 14.dp)

    Surface(
        onClick = onClick,
        onLongClick = onToggleAudio,
        modifier = modifier.onFocusChanged { isFocused = it.isFocused },
        shape = ClickableSurfaceDefaults.shape(shape = cornerShape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Color.Black,
            contentColor = TvTextPrimary,
            focusedContainerColor = Color.Black,
            focusedContentColor = Color.White
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border(
                BorderStroke(if (hasActiveMotion) 2.dp else 1.dp, if (hasActiveMotion) TvWarningAmber else TvBorderSubtle),
                shape = cornerShape
            ),
            focusedBorder = Border(BorderStroke(3.dp, TvPrimary), shape = cornerShape)
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.0f)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(channel.channelNumber) {
                    detectTapGestures(
                        onTap = { onClick() },
                        onDoubleTap = { onDoubleTap() },
                        onLongPress = { onToggleAudio() }
                    )
                }
        ) {
            RtspVideoSurface(
                rtspUrl = channel.streamUrl(quality),
                forceRtpTcp = forceRtpTcp,
                muteAudio = !isAudioActive,
                volumeLevel = volumeLevel,
                scaleMode = VideoScaleMode.FILL,
                compactErrorOverlay = true,
                modifier = Modifier.fillMaxSize()
            )

            val topOverlayGradient = remember {
                Brush.verticalGradient(
                    colors = listOf(Color(0xB3000000), Color.Transparent)
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopStart)
                    .background(topOverlayGradient)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (isAudioActive) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                        contentDescription = if (isAudioActive) "Audio active" else "Audio muted",
                        tint = if (isAudioActive) TvLiveEmerald else TvTextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "CH ${channel.channelNumber.toString().padStart(2, '0')} • ${channel.name}",
                        style = MaterialTheme.typography.titleSmall,
                        color = if (isFocused) TvPrimary else Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (hasActiveMotion) {
                    Text(
                        text = "MOTION",
                        style = MaterialTheme.typography.labelSmall,
                        color = TvWarningAmber,
                        fontWeight = FontWeight.Bold
                    )
                } else if (isFocused) {
                    Text(
                        text = "OK: Fullscreen",
                        style = MaterialTheme.typography.labelSmall,
                        color = TvPrimary
                    )
                }
            }
        }
    }
}

private tailrec fun Context.findDashboardActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findDashboardActivity()
    else -> null
}
