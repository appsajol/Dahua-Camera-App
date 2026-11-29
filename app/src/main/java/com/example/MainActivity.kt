package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.data.MotionAlertEvent
import com.example.ui.DvrViewModel
import com.example.ui.components.TvActionChip
import com.example.ui.screens.ChannelDashboardScreen
import com.example.ui.screens.DvrLoginScreen
import com.example.ui.screens.LiveStreamScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.CamDeckTvTheme
import com.example.ui.theme.TvSurface
import com.example.ui.theme.TvTextPrimary
import com.example.ui.theme.TvTextSecondary
import com.example.ui.theme.TvWarningAmber
import kotlinx.coroutines.delay
import kotlinx.serialization.Serializable

@Serializable
data object LoginRoute

@Serializable
data object DashboardRoute

@Serializable
data class LivePlayerRoute(
    val channelNumber: Int,
    val startFullscreen: Boolean = false
)

@Serializable
data object SettingsRoute

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CamDeckTvTheme {
                CamDeckTvApp()
            }
        }
    }
}

@Composable
fun CamDeckTvApp(
    viewModel: DvrViewModel = viewModel()
) {
    val navController = rememberNavController()
    val context = LocalContext.current

    val formState by viewModel.formState.collectAsStateWithLifecycle()
    val savedProfiles by viewModel.savedProfiles.collectAsStateWithLifecycle()
    val appSettings by viewModel.appSettings.collectAsStateWithLifecycle()
    val systemVolume by viewModel.systemVolumeState.collectAsStateWithLifecycle()
    val activeSession by viewModel.activeSession.collectAsStateWithLifecycle()
    val connectionState by viewModel.connectionState.collectAsStateWithLifecycle()
    val lanScanState by viewModel.lanScanState.collectAsStateWithLifecycle()
    val gridLayoutMode by viewModel.gridLayoutMode.collectAsStateWithLifecycle()
    val quadSplitCount by viewModel.quadSplitCount.collectAsStateWithLifecycle()
    val videoScaleMode by viewModel.videoScaleMode.collectAsStateWithLifecycle()
    val globalQuality by viewModel.globalQuality.collectAsStateWithLifecycle()
    val forceRtpTcpLive by viewModel.forceRtpTcpLive.collectAsStateWithLifecycle()
    val quadPageIndex by viewModel.quadPageIndex.collectAsStateWithLifecycle()
    val quadAudioChannel by viewModel.quadAudioChannel.collectAsStateWithLifecycle()
    val snapshotRefreshTick by viewModel.snapshotRefreshTick.collectAsStateWithLifecycle()
    val dashboardTab by viewModel.dashboardTab.collectAsStateWithLifecycle()
    val channelFilterTab by viewModel.channelFilterTab.collectAsStateWithLifecycle()
    val isMotionMonitoring by viewModel.isMotionMonitoring.collectAsStateWithLifecycle()
    val motionStatusMessage by viewModel.motionStatusMessage.collectAsStateWithLifecycle()
    val activeMotionChannels by viewModel.activeMotionChannels.collectAsStateWithLifecycle()
    val latestMotionAlert by viewModel.latestMotionAlert.collectAsStateWithLifecycle()
    val recentMotionAlerts by viewModel.recentMotionAlerts.collectAsStateWithLifecycle()
    val cameraLightOnChannels by viewModel.cameraLightOnChannels.collectAsStateWithLifecycle()
    val lightCommandChannels by viewModel.lightCommandChannels.collectAsStateWithLifecycle()
    val isWhistlePlaying by viewModel.isWhistlePlaying.collectAsStateWithLifecycle()

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.ensureMotionMonitoringActiveIfAutoEnabled()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(latestMotionAlert) {
        if (latestMotionAlert != null) {
            delay(5000L)
            viewModel.dismissLatestMotionAlert()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = DashboardRoute,
            modifier = Modifier.fillMaxSize()
        ) {
            composable<LoginRoute> {
                DvrLoginScreen(
                    formState = formState,
                    savedProfiles = savedProfiles,
                    connectionState = connectionState,
                    lanScanState = lanScanState,
                    onHostChange = viewModel::updateHost,
                    onDevicePortChange = viewModel::updateDevicePort,
                    onRtspPortChange = viewModel::updateRtspPort,
                    onHttpPortChange = viewModel::updateHttpPort,
                    onUsernameChange = viewModel::updateUsername,
                    onPasswordChange = viewModel::updatePassword,
                    onLabelChange = viewModel::updateLabel,
                    onToggleAddMode = viewModel::toggleAddMode,
                    onCycleChannels = viewModel::cycleChannelCountOverride,
                    onToggleForceTcp = viewModel::toggleForceRtpTcpForm,
                    onToggleMainStream = viewModel::togglePreferMainStreamForm,
                    onToggleSaveProfile = viewModel::toggleSaveProfile,
                    onSelectProfile = viewModel::applyConfigToForm,
                    onConnectWithProfile = { profile ->
                        viewModel.stopLocalNetworkScan()
                        viewModel.connectWithProfile(profile) {
                            navController.navigate(DashboardRoute) {
                                popUpTo<DashboardRoute> { inclusive = true }
                                launchSingleTop = true
                            }
                        }
                    },
                    onDeleteProfile = viewModel::deleteSavedProfile,
                    onStartLanScan = viewModel::startLocalNetworkScan,
                    onStopLanScan = viewModel::stopLocalNetworkScan,
                    onSelectDiscoveredDevice = viewModel::selectDiscoveredLanDevice,
                    onConnectClick = {
                        viewModel.stopLocalNetworkScan()
                        viewModel.connect {
                            navController.navigate(DashboardRoute) {
                                popUpTo<DashboardRoute> { inclusive = true }
                                launchSingleTop = true
                            }
                        }
                    },
                    onSaveOfflineClick = {
                        viewModel.stopLocalNetworkScan()
                        viewModel.saveOfflineAndOpen {
                            navController.navigate(DashboardRoute) {
                                popUpTo<DashboardRoute> { inclusive = true }
                                launchSingleTop = true
                            }
                        }
                    },
                    onOpenSettings = {
                        viewModel.refreshSystemVolume()
                        navController.navigate(SettingsRoute) {
                            launchSingleTop = true
                        }
                    },
                    canGoBack = navController.previousBackStackEntry != null,
                    onBackClick = {
                        viewModel.stopLocalNetworkScan()
                        navController.popBackStack()
                    }
                )
            }

            composable<DashboardRoute> {
                val session = activeSession
                val imageLoader = remember(
                    session?.config?.host,
                    session?.config?.httpPort,
                    session?.config?.username
                ) {
                    session?.let { viewModel.getAuthenticatedImageLoader(context, it) }
                }
                ChannelDashboardScreen(
                    session = session,
                    savedProfiles = savedProfiles,
                    dashboardTab = dashboardTab,
                    channelFilterTab = channelFilterTab,
                    gridLayoutMode = gridLayoutMode,
                    quadSplitCount = quadSplitCount,
                    globalQuality = globalQuality,
                    forceRtpTcp = forceRtpTcpLive,
                    quadPageIndex = quadPageIndex,
                    quadAudioChannel = quadAudioChannel,
                    appSettings = appSettings,
                    systemVolume = systemVolume,
                    snapshotRefreshTick = snapshotRefreshTick,
                    snapshotImageLoader = imageLoader,
                    isMotionMonitoring = isMotionMonitoring,
                    motionStatusMessage = motionStatusMessage,
                    activeMotionChannels = activeMotionChannels,
                    recentMotionAlerts = recentMotionAlerts,
                    onSelectDashboardTab = viewModel::setDashboardTab,
                    onSelectChannelFilterTab = viewModel::setChannelFilterTab,
                    onToggleFavoriteChannel = viewModel::toggleFavoriteChannel,
                    onToggleMotionMonitoring = viewModel::toggleMotionMonitoring,
                    onTestNotification = viewModel::sendTestMotionAlert,
                    onClearMotionAlerts = viewModel::clearMotionAlertHistory,
                    onSetPushNotifications = viewModel::setPushNotificationsEnabled,
                    onSetToastAlerts = viewModel::setToastAlertsEnabled,
                    onSetDetectHuman = viewModel::setDetectHuman,
                    onSetDetectAnimal = viewModel::setDetectAnimal,
                    onSetDetectVehicle = viewModel::setDetectVehicle,
                    onSetDetectGeneralMotion = viewModel::setDetectGeneralMotion,
                    onSetFilterBriefGeneralMotion = viewModel::setFilterBriefGeneralMotion,
                    onCycleAlertCooldown = viewModel::cycleAlertCooldown,
                    onStepMasterVolume = { delta -> viewModel.stepChannelVolume(null, delta) },
                    onToggleMasterMute = viewModel::toggleMute,
                    onSelectQuadAudioChannel = viewModel::setQuadAudioChannel,
                    onAddDevice = {
                        viewModel.prepareAddDeviceScreen()
                        navController.navigate(LoginRoute) {
                            launchSingleTop = true
                        }
                    },
                    onSwitchProfile = viewModel::switchToSavedProfile,
                    onOpenSettings = {
                        viewModel.refreshSystemVolume()
                        navController.navigate(SettingsRoute) {
                            launchSingleTop = true
                        }
                    },
                    onOpenChannel = { channelNumber ->
                        navController.navigate(LivePlayerRoute(channelNumber, startFullscreen = false)) {
                            launchSingleTop = true
                        }
                    },
                    onOpenChannelFullscreen = { channelNumber ->
                        navController.navigate(LivePlayerRoute(channelNumber, startFullscreen = true)) {
                            launchSingleTop = true
                        }
                    },
                    onToggleGridLayout = viewModel::toggleGridLayout,
                    onToggleQuadSplitCount = viewModel::toggleQuadSplitCount,
                    onToggleQuality = viewModel::toggleGlobalQuality,
                    onPrevQuadPage = { viewModel.prevQuadPage(session?.channels?.size ?: 0) },
                    onNextQuadPage = { viewModel.nextQuadPage(session?.channels?.size ?: 0) },
                    onTogglePinQuadMenu = viewModel::togglePinQuadMenu,
                    onRefresh = viewModel::refreshChannels,
                    onDisconnect = {
                        viewModel.disconnect()
                    }
                )
            }

            composable<LivePlayerRoute> { backStackEntry ->
                val route = backStackEntry.toRoute<LivePlayerRoute>()
                val session = activeSession
                if (session == null) {
                    LaunchedEffect(Unit) {
                        navController.popBackStack(DashboardRoute, inclusive = false)
                    }
                } else {
                    LiveStreamScreen(
                        session = session,
                        initialChannelNumber = route.channelNumber,
                        initialQuality = globalQuality,
                        forceRtpTcp = forceRtpTcpLive,
                        videoScaleMode = videoScaleMode,
                        startFullscreen = route.startFullscreen,
                        cameraLightOnChannels = cameraLightOnChannels,
                        appSettings = appSettings,
                        systemVolume = systemVolume,
                        onSetChannelVolume = viewModel::setChannelVolume,
                        onStepChannelVolume = viewModel::stepChannelVolume,
                        onResetChannelVolume = viewModel::resetChannelVolume,
                        onToggleMute = viewModel::toggleMute,
                        onSetSystemVolumeFraction = viewModel::setSystemVolumeFraction,
                        onStepSystemVolume = viewModel::stepSystemVolume,
                        onToggleSystemMute = viewModel::toggleSystemMute,
                        onToggleTransport = viewModel::toggleForceRtpTcpLive,
                        onCycleVideoScaleMode = viewModel::cycleVideoScaleMode,
                        onToggleCameraLight = viewModel::toggleCameraLight,
                        onSendPtz = viewModel::sendPtz,
                        onOpenSettings = {
                            viewModel.refreshSystemVolume()
                            navController.navigate(SettingsRoute) {
                                launchSingleTop = true
                            }
                        },
                        onBack = { navController.popBackStack() }
                    )
                }
            }

            composable<SettingsRoute> {
                SettingsScreen(
                    settings = appSettings,
                    activeChannels = activeSession?.channels.orEmpty(),
                    fallbackChannelCount = formState.channelCountOverride.takeIf { it > 0 } ?: 4,
                    systemVolume = systemVolume,
                    isMotionMonitoringActive = isMotionMonitoring,
                    motionStatusMessage = motionStatusMessage,
                    isWhistlePlaying = isWhistlePlaying,
                    lightCommandChannels = lightCommandChannels,
                    onSetPushNotifications = viewModel::setPushNotificationsEnabled,
                    onSetToastAlerts = viewModel::setToastAlertsEnabled,
                    onSetDetectHuman = viewModel::setDetectHuman,
                    onSetDetectAnimal = viewModel::setDetectAnimal,
                    onSetDetectVehicle = viewModel::setDetectVehicle,
                    onSetDetectGeneralMotion = viewModel::setDetectGeneralMotion,
                    onSetFilterBriefGeneralMotion = viewModel::setFilterBriefGeneralMotion,
                    onCycleAlertCooldown = viewModel::cycleAlertCooldown,
                    onToggleMutedMotionChannel = viewModel::toggleMutedMotionChannel,
                    onSetEmergencyWhistleEnabled = viewModel::setEmergencyWhistleEnabled,
                    onSetCameraWhistleEnabled = viewModel::setCameraWhistleEnabled,
                    onSetCameraWhistleWindow = viewModel::setCameraWhistleWindow,
                    onApplyWhistleWindowToAll = viewModel::applyWhistleWindowToChannels,
                    onToggleTestWhistle = viewModel::toggleTestEmergencyWhistle,
                    onSetCameraLightMode = viewModel::setCameraLightMode,
                    onSetAllCamerasLightMode = viewModel::setAllCamerasLightMode,
                    onSetAutoStartPolling = viewModel::setAutoStartMotionPolling,
                    onCyclePollInterval = viewModel::cyclePollInterval,
                    onTestNotification = viewModel::sendTestMotionAlert,
                    onMasterVolumeChange = viewModel::setMasterVolume,
                    onStepMasterVolume = { delta -> viewModel.stepChannelVolume(null, delta) },
                    onToggleMasterMute = viewModel::toggleMute,
                    onSystemVolumeFractionChange = viewModel::setSystemVolumeFraction,
                    onStepSystemVolume = viewModel::stepSystemVolume,
                    onToggleSystemMute = viewModel::toggleSystemMute,
                    onBack = {
                        navController.popBackStack()
                    }
                )
            }
        }

        // In-app motion toast banner respecting safe insets and toastAlertsEnabled
        AnimatedVisibility(
            visible = (latestMotionAlert != null && appSettings.toastAlertsEnabled) || isWhistlePlaying,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(end = 24.dp, bottom = 20.dp)
        ) {
            val alert = latestMotionAlert
            if (alert != null) {
                MotionToastBanner(
                    alert = alert,
                    isWhistlePlaying = isWhistlePlaying,
                    onStopWhistle = viewModel::stopEmergencyWhistle
                )
            } else if (isWhistlePlaying) {
                TvActionChip(
                    label = "Stop Emergency Whistle",
                    icon = Icons.Rounded.StopCircle,
                    highlightAmber = true,
                    onClick = viewModel::stopEmergencyWhistle
                )
            }
        }
    }
}

@Composable
private fun MotionToastBanner(
    alert: MotionAlertEvent,
    isWhistlePlaying: Boolean,
    onStopWhistle: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(TvSurface.copy(alpha = 0.96f))
            .border(1.5.dp, TvWarningAmber, RoundedCornerShape(14.dp))
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(TvWarningAmber.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.NotificationsActive,
                contentDescription = null,
                tint = TvWarningAmber,
                modifier = Modifier.size(22.dp)
            )
        }
        Column {
            Text(
                text = "${alert.detectionType} Detected",
                style = MaterialTheme.typography.labelLarge,
                color = TvWarningAmber,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "CH ${alert.channelNumber.toString().padStart(2, '0')} • ${alert.channelName}",
                style = MaterialTheme.typography.bodyMedium,
                color = TvTextPrimary
            )
            Text(
                text = if (isWhistlePlaying) "Emergency whistle sounding" else "Live DVR event alert",
                style = MaterialTheme.typography.labelSmall,
                color = TvTextSecondary
            )
        }
        if (isWhistlePlaying) {
            TvActionChip(
                label = "Stop",
                icon = Icons.Rounded.StopCircle,
                highlightAmber = true,
                onClick = onStopWhistle
            )
        }
    }
}
