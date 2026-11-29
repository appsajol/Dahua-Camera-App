package com.example.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import coil.ImageLoader
import com.example.data.AddDeviceMode
import com.example.data.AppSettings
import com.example.data.CameraLightMode
import com.example.data.CameraWhistleSchedule
import com.example.data.ChannelFilterTab
import com.example.data.ConnectionUiState
import com.example.data.DahuaDvrRepository
import com.example.data.DashboardTab
import com.example.data.DiscoveredLanDevice
import com.example.data.DvrConnectionConfig
import com.example.data.DvrPreferencesStore
import com.example.data.DvrSession
import com.example.data.DvrUnreachableException
import com.example.data.GridLayoutMode
import com.example.data.LanScanState
import com.example.data.LocalNetworkScanner
import com.example.data.MotionAlertEvent
import com.example.data.MotionDetectionCategory
import com.example.data.PtzCommand
import com.example.data.QuadSplitCount
import com.example.data.StreamQuality
import com.example.data.VideoScaleMode
import com.example.service.DahuaMotionPollingService
import com.example.service.MotionMonitorBus
import com.example.ui.audio.EmergencyWhistlePlayer
import com.example.ui.audio.SystemVolumeController
import com.example.ui.audio.SystemVolumeState
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

data class LoginFormState(
    val id: String = java.util.UUID.randomUUID().toString(),
    val addMode: AddDeviceMode = AddDeviceMode.IP_DOMAIN,
    val label: String = "",
    val host: String = "",
    val devicePort: String = "37777",
    val rtspPort: String = "554",
    val httpPort: String = "80",
    val username: String = "admin",
    val password: String = "",
    val channelCountOverride: Int = 0, // 0 = Auto
    val forceRtpTcp: Boolean = true,
    val preferMainStream: Boolean = false,
    val saveProfile: Boolean = true
)

sealed interface CredentialSaveStatus {
    data class Saved(val message: String) : CredentialSaveStatus
    data class Error(val message: String) : CredentialSaveStatus
}

class DvrViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = DahuaDvrRepository()
    private val preferencesStore = DvrPreferencesStore(application.applicationContext)
    private val systemVolumeController = SystemVolumeController(application.applicationContext)

    private val _formState = MutableStateFlow(LoginFormState())
    val formState: StateFlow<LoginFormState> = _formState.asStateFlow()

    val savedProfiles: StateFlow<List<DvrConnectionConfig>> = preferencesStore.savedProfiles
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val appSettings: StateFlow<AppSettings> = preferencesStore.appSettings
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    val systemVolumeState: StateFlow<SystemVolumeState> = systemVolumeController.volumeState

    private val _activeSession = MutableStateFlow<DvrSession?>(null)
    val activeSession: StateFlow<DvrSession?> = _activeSession.asStateFlow()

    private val _connectionState = MutableStateFlow<ConnectionUiState>(ConnectionUiState.Idle)
    val connectionState: StateFlow<ConnectionUiState> = _connectionState.asStateFlow()

    private val _lanScanState = MutableStateFlow(LanScanState())
    val lanScanState: StateFlow<LanScanState> = _lanScanState.asStateFlow()

    private var lanScanJob: Job? = null

    private val _gridLayoutMode = MutableStateFlow(GridLayoutMode.CHANNEL_GRID)
    val gridLayoutMode: StateFlow<GridLayoutMode> = _gridLayoutMode.asStateFlow()

    private val _quadSplitCount = MutableStateFlow(QuadSplitCount.FOUR)
    val quadSplitCount: StateFlow<QuadSplitCount> = _quadSplitCount.asStateFlow()

    private val _videoScaleMode = MutableStateFlow(VideoScaleMode.FIT)
    val videoScaleMode: StateFlow<VideoScaleMode> = _videoScaleMode.asStateFlow()

    private val _globalQuality = MutableStateFlow(StreamQuality.SUB)
    val globalQuality: StateFlow<StreamQuality> = _globalQuality.asStateFlow()

    private val _forceRtpTcpLive = MutableStateFlow(true)
    val forceRtpTcpLive: StateFlow<Boolean> = _forceRtpTcpLive.asStateFlow()

    private val _quadPageIndex = MutableStateFlow(0)
    val quadPageIndex: StateFlow<Int> = _quadPageIndex.asStateFlow()

    private val _quadAudioChannel = MutableStateFlow<Int?>(null)
    val quadAudioChannel: StateFlow<Int?> = _quadAudioChannel.asStateFlow()

    private val _snapshotRefreshTick = MutableStateFlow(System.currentTimeMillis())
    val snapshotRefreshTick: StateFlow<Long> = _snapshotRefreshTick.asStateFlow()

    private val _dashboardTab = MutableStateFlow(DashboardTab.HOME)
    val dashboardTab: StateFlow<DashboardTab> = _dashboardTab.asStateFlow()

    private val _channelFilterTab = MutableStateFlow(ChannelFilterTab.ALL)
    val channelFilterTab: StateFlow<ChannelFilterTab> = _channelFilterTab.asStateFlow()

    private val _credentialSaveStatus = MutableStateFlow<CredentialSaveStatus?>(null)
    val credentialSaveStatus: StateFlow<CredentialSaveStatus?> = _credentialSaveStatus.asStateFlow()

    private val _cameraLightOnChannels = MutableStateFlow<Set<Int>>(emptySet())
    val cameraLightOnChannels: StateFlow<Set<Int>> = _cameraLightOnChannels.asStateFlow()

    private val _lightCommandChannels = MutableStateFlow<Set<Int>>(emptySet())
    val lightCommandChannels: StateFlow<Set<Int>> = _lightCommandChannels.asStateFlow()

    val isMotionMonitoring: StateFlow<Boolean> = MotionMonitorBus.isMonitoring
    val motionStatusMessage: StateFlow<String?> = MotionMonitorBus.statusMessage
    val activeMotionChannels: StateFlow<Set<Int>> = MotionMonitorBus.activeMotionChannels
    val latestMotionAlert: StateFlow<MotionAlertEvent?> = MotionMonitorBus.latestAlert
    val recentMotionAlerts: StateFlow<List<MotionAlertEvent>> = MotionMonitorBus.recentAlerts
    val isWhistlePlaying: StateFlow<Boolean> = EmergencyWhistlePlayer.isPlaying

    private var cachedSnapshotLoader: Pair<String, ImageLoader>? = null

    init {
        viewModelScope.launch {
            val savedSettings = preferencesStore.appSettings.first()
            _cameraLightOnChannels.value = savedSettings.perCameraLightModes
                .filterValues { it == CameraLightMode.WHITE_LED_ON }
                .keys
            val last = preferencesStore.lastConfig.first()
            if (last != null && last.host.isNotBlank()) {
                applyConfigToForm(last)
                _globalQuality.value = if (last.preferMainStream) StreamQuality.MAIN else StreamQuality.SUB
                _forceRtpTcpLive.value = last.forceRtpTcp
                // Show saved DVR grid immediately on launch, then upgrade to live in background
                val offlineSession = repository.buildOfflineSession(last)
                _activeSession.value = offlineSession
                if (savedSettings.autoStartMotionPolling && (last.addMode == AddDeviceMode.IP_DOMAIN || savedSettings.emergencyWhistleEnabled)) {
                    startMotionMonitoring(offlineSession, savedSettings)
                }
                val appContext = getApplication<Application>().applicationContext
                repository.connect(last, appContext).onSuccess { liveSession ->
                    _activeSession.value = liveSession
                    _connectionState.value = ConnectionUiState.Connected(liveSession)
                    _snapshotRefreshTick.value = System.currentTimeMillis()
                    if (savedSettings.autoStartMotionPolling && (liveSession.httpApiAvailable || liveSession.config.addMode == AddDeviceMode.IP_DOMAIN)) {
                        startMotionMonitoring(liveSession, savedSettings)
                    }
                }
            }
        }
    }

    override fun onCleared() {
        lanScanJob?.cancel()
        systemVolumeController.release()
        super.onCleared()
    }

    fun updateHost(value: String) = _formState.update { it.copy(host = value) }
    fun updateDevicePort(value: String) = _formState.update { it.copy(devicePort = value.filter { ch -> ch.isDigit() }.take(5)) }
    fun updateRtspPort(value: String) = _formState.update { it.copy(rtspPort = value.filter { ch -> ch.isDigit() }.take(5)) }
    fun updateHttpPort(value: String) = _formState.update { it.copy(httpPort = value.filter { ch -> ch.isDigit() }.take(5)) }
    fun updateUsername(value: String) = _formState.update { it.copy(username = value) }
    fun updatePassword(value: String) = _formState.update { it.copy(password = value) }
    fun updateLabel(value: String) = _formState.update { it.copy(label = value) }

    fun toggleAddMode() {
        _formState.update { current ->
            val nextMode = if (current.addMode == AddDeviceMode.IP_DOMAIN) {
                AddDeviceMode.RTSP_DIRECT
            } else {
                AddDeviceMode.IP_DOMAIN
            }
            val updatedPort = if (current.devicePort == current.addMode.defaultPort.toString() || current.devicePort.isBlank()) {
                nextMode.defaultPort.toString()
            } else {
                current.devicePort
            }
            current.copy(addMode = nextMode, devicePort = updatedPort)
        }
    }

    fun cycleChannelCountOverride() {
        val options = listOf(0, 4, 8, 16, 32)
        _formState.update { current ->
            val nextIdx = (options.indexOf(current.channelCountOverride) + 1) % options.size
            current.copy(channelCountOverride = options[nextIdx])
        }
    }

    fun toggleForceRtpTcpForm() = _formState.update { it.copy(forceRtpTcp = !it.forceRtpTcp) }
    fun togglePreferMainStreamForm() = _formState.update { it.copy(preferMainStream = !it.preferMainStream) }
    fun toggleSaveProfile() = _formState.update { it.copy(saveProfile = !it.saveProfile) }

    fun clearError() {
        if (_connectionState.value is ConnectionUiState.Error) {
            _connectionState.value = ConnectionUiState.Idle
        }
    }

    fun applyConfigToForm(config: DvrConnectionConfig) {
        _formState.value = LoginFormState(
            id = config.id,
            addMode = config.addMode,
            label = config.label,
            host = config.host,
            devicePort = config.devicePort.toString(),
            rtspPort = config.rtspPort.toString(),
            httpPort = config.httpPort.toString(),
            username = config.username,
            password = config.password,
            channelCountOverride = config.channelCountOverride,
            forceRtpTcp = config.forceRtpTcp,
            preferMainStream = config.preferMainStream,
            saveProfile = true
        )
        clearError()
    }

    fun connectWithProfile(config: DvrConnectionConfig, onConnected: () -> Unit) {
        applyConfigToForm(config)
        connect(onConnected)
    }

    fun switchToSavedProfile(config: DvrConnectionConfig) {
        applyConfigToForm(config)
        _globalQuality.value = if (config.preferMainStream) StreamQuality.MAIN else StreamQuality.SUB
        _forceRtpTcpLive.value = config.forceRtpTcp
        _quadPageIndex.value = 0
        _quadAudioChannel.value = null
        val offlineSession = repository.buildOfflineSession(config)
        _activeSession.value = offlineSession
        _snapshotRefreshTick.value = System.currentTimeMillis()

        val appContext = getApplication<Application>().applicationContext
        viewModelScope.launch {
            preferencesStore.saveLastConfigOnly(config)
            repository.connect(config, appContext).onSuccess { liveSession ->
                _activeSession.value = liveSession
                _connectionState.value = ConnectionUiState.Connected(liveSession)
                _snapshotRefreshTick.value = System.currentTimeMillis()
                if (appSettings.value.autoStartMotionPolling && (liveSession.httpApiAvailable || liveSession.config.addMode == AddDeviceMode.IP_DOMAIN)) {
                    startMotionMonitoring(liveSession)
                }
            }
        }
    }

    fun deleteSavedProfile(profileId: String) {
        viewModelScope.launch {
            preferencesStore.deleteProfile(profileId)
        }
    }

    private fun buildConfigFromForm(current: LoginFormState = _formState.value): DvrConnectionConfig {
        val devicePortInt = current.devicePort.toIntOrNull() ?: -1
        val rtspPortInt = current.rtspPort.toIntOrNull() ?: 554
        val httpPortInt = current.httpPort.toIntOrNull() ?: 80

        return DvrConnectionConfig(
            id = current.id,
            addMode = current.addMode,
            label = current.label.trim(),
            host = current.host.trim(),
            devicePort = devicePortInt,
            rtspPort = rtspPortInt,
            httpPort = httpPortInt,
            username = current.username.trim(),
            password = current.password,
            channelCountOverride = current.channelCountOverride,
            forceRtpTcp = current.forceRtpTcp,
            preferMainStream = current.preferMainStream
        )
    }

    fun connect(onConnected: () -> Unit) {
        val current = _formState.value
        val config = buildConfigFromForm(current)
        val appContext = getApplication<Application>().applicationContext

        viewModelScope.launch {
            _connectionState.value = ConnectionUiState.Connecting("Probing DVR HTTP CGI & RTSP handshake...")
            val result = repository.connect(config, appContext)
            result.fold(
                onSuccess = { session ->
                    _globalQuality.value = if (config.preferMainStream) StreamQuality.MAIN else StreamQuality.SUB
                    _forceRtpTcpLive.value = config.forceRtpTcp
                    _quadPageIndex.value = 0
                    _quadAudioChannel.value = null
                    if (current.saveProfile) {
                        preferencesStore.saveProfile(config)
                    } else {
                        preferencesStore.saveLastConfigOnly(config)
                    }
                    _activeSession.value = session
                    _connectionState.value = ConnectionUiState.Connected(session)
                    _snapshotRefreshTick.value = System.currentTimeMillis()
                    if (appSettings.value.autoStartMotionPolling && (session.httpApiAvailable || session.config.addMode == AddDeviceMode.IP_DOMAIN)) {
                        startMotionMonitoring(session)
                    }
                    onConnected()
                },
                onFailure = { error ->
                    _connectionState.value = ConnectionUiState.Error(
                        message = error.message ?: "Unable to connect to DVR",
                        detail = "Host: ${config.host}:${config.devicePort} (RTSP ${config.effectiveRtspPort} • HTTP ${config.httpPort})",
                        canSaveOffline = error is DvrUnreachableException
                    )
                }
            )
        }
    }

    fun saveOfflineAndOpen(onConnected: () -> Unit) {
        val current = _formState.value
        val config = buildConfigFromForm(current)
        if (config.host.isBlank() || config.devicePort !in 1..65535) return

        viewModelScope.launch {
            _globalQuality.value = if (config.preferMainStream) StreamQuality.MAIN else StreamQuality.SUB
            _forceRtpTcpLive.value = config.forceRtpTcp
            _quadPageIndex.value = 0
            _quadAudioChannel.value = null
            if (current.saveProfile) {
                preferencesStore.saveProfile(config)
            } else {
                preferencesStore.saveLastConfigOnly(config)
            }
            val offlineSession = repository.buildOfflineSession(config)
            _activeSession.value = offlineSession
            _connectionState.value = ConnectionUiState.Connected(offlineSession)
            _snapshotRefreshTick.value = System.currentTimeMillis()
            onConnected()
        }
    }

    fun prepareAddDeviceScreen() {
        clearError()
        if (_connectionState.value is ConnectionUiState.Connected) {
            _connectionState.value = ConnectionUiState.Idle
        }
    }

    fun startLocalNetworkScan() {
        lanScanJob?.cancel()
        val appContext = getApplication<Application>().applicationContext
        lanScanJob = viewModelScope.launch {
            LocalNetworkScanner.scanLocalNetwork(appContext).collect { state ->
                _lanScanState.value = state
            }
        }
    }

    fun stopLocalNetworkScan() {
        lanScanJob?.cancel()
        lanScanJob = null
        _lanScanState.update { it.copy(isScanning = false) }
    }

    fun selectDiscoveredLanDevice(device: DiscoveredLanDevice) {
        val mode = if (device.supportsDahuaTcp) AddDeviceMode.IP_DOMAIN else AddDeviceMode.RTSP_DIRECT
        _formState.update { current ->
            current.copy(
                id = java.util.UUID.randomUUID().toString(),
                addMode = mode,
                host = device.ip,
                devicePort = device.devicePort.toString(),
                rtspPort = device.rtspPort.toString(),
                httpPort = device.httpPort.toString(),
                label = if (current.label.isBlank()) device.label else current.label
            )
        }
        clearError()
    }

    fun disconnect() {
        stopMotionMonitoring()
        _cameraLightOnChannels.value = emptySet()
        _quadAudioChannel.value = null
        _activeSession.value = null
        _connectionState.value = ConnectionUiState.Idle
    }

    fun startMotionMonitoring(
        sessionOverride: DvrSession? = null,
        settingsOverride: AppSettings? = null
    ) {
        val session = sessionOverride ?: _activeSession.value ?: return
        val channelMap = session.channels.associate { it.channelNumber to it.name }
        val settings = settingsOverride ?: appSettings.value
        DahuaMotionPollingService.start(
            context = getApplication<Application>().applicationContext,
            config = session.config,
            channelNames = channelMap,
            pushNotificationsEnabled = settings.pushNotificationsEnabled,
            toastAlertsEnabled = settings.toastAlertsEnabled,
            pollIntervalSeconds = settings.pollIntervalSeconds,
            alertCooldownSeconds = settings.alertCooldownSeconds,
            filterBriefGeneralMotion = settings.filterBriefGeneralMotion,
            detectHuman = settings.detectHuman,
            detectVehicle = settings.detectVehicle,
            detectAnimal = settings.detectAnimal,
            detectGeneralMotion = settings.detectGeneralMotion,
            mutedMotionChannels = settings.mutedMotionChannels,
            emergencyWhistleEnabled = settings.emergencyWhistleEnabled,
            whistleSchedules = settings.perCameraWhistleSchedules,
            lightModes = settings.perCameraLightModes
        )
    }

    fun stopMotionMonitoring() {
        DahuaMotionPollingService.stop(getApplication<Application>().applicationContext)
    }

    fun toggleMotionMonitoring() {
        if (isMotionMonitoring.value) {
            stopMotionMonitoring()
        } else {
            startMotionMonitoring()
        }
    }

    fun ensureMotionMonitoringActiveIfAutoEnabled() {
        val session = _activeSession.value ?: return
        val settings = appSettings.value
        if (!isMotionMonitoring.value &&
            (settings.autoStartMotionPolling || settings.emergencyWhistleEnabled) &&
            session.config.host.isNotBlank() &&
            (session.httpApiAvailable || session.config.addMode == AddDeviceMode.IP_DOMAIN)
        ) {
            startMotionMonitoring(session, settings)
        }
    }

    fun dismissLatestMotionAlert() {
        MotionMonitorBus.clearLatestAlert()
    }

    fun clearMotionAlertHistory() {
        MotionMonitorBus.clearRecentAlerts()
    }

    fun setDashboardTab(tab: DashboardTab) {
        _dashboardTab.value = tab
    }

    fun setChannelFilterTab(tab: ChannelFilterTab) {
        _channelFilterTab.value = tab
    }

    fun toggleFavoriteChannel(channelNumber: Int) {
        viewModelScope.launch {
            preferencesStore.updateAppSettings { current ->
                val updated = if (channelNumber in current.favoriteChannels) {
                    current.favoriteChannels - channelNumber
                } else {
                    current.favoriteChannels + channelNumber
                }
                current.copy(favoriteChannels = updated)
            }
        }
    }

    fun clearCredentialSaveStatus() {
        _credentialSaveStatus.value = null
    }

    fun saveCredentialsFromSettings(
        host: String,
        portText: String,
        username: String,
        password: String
    ) {
        val cleanHost = host.trim()
        val portInt = portText.trim().toIntOrNull() ?: -1
        val cleanUser = username.trim()

        when {
            cleanHost.isEmpty() -> {
                _credentialSaveStatus.value = CredentialSaveStatus.Error("Enter a valid Dahua DVR IP address or domain.")
                return
            }
            portInt !in 1..65535 -> {
                _credentialSaveStatus.value = CredentialSaveStatus.Error("Port must be between 1 and 65535.")
                return
            }
            cleanUser.isEmpty() -> {
                _credentialSaveStatus.value = CredentialSaveStatus.Error("Enter a DVR username.")
                return
            }
        }

        val current = _formState.value
        val updatedForm = current.copy(
            host = cleanHost,
            devicePort = portInt.toString(),
            username = cleanUser,
            password = password,
            saveProfile = true
        )
        _formState.value = updatedForm
        val config = buildConfigFromForm(updatedForm)

        val appContext = getApplication<Application>().applicationContext
        viewModelScope.launch {
            runCatching {
                preferencesStore.saveProfile(config)
            }.onSuccess {
                val offlineSession = repository.buildOfflineSession(config)
                _activeSession.value = offlineSession
                _snapshotRefreshTick.value = System.currentTimeMillis()
                _credentialSaveStatus.value = CredentialSaveStatus.Saved(
                    "Encrypted & saved for $cleanHost:$portInt. Syncing channels..."
                )
                repository.connect(config, appContext).onSuccess { liveSession ->
                    _activeSession.value = liveSession
                    _connectionState.value = ConnectionUiState.Connected(liveSession)
                    _snapshotRefreshTick.value = System.currentTimeMillis()
                    if (appSettings.value.autoStartMotionPolling && (liveSession.httpApiAvailable || liveSession.config.addMode == AddDeviceMode.IP_DOMAIN)) {
                        startMotionMonitoring(liveSession)
                    }
                }
            }.onFailure { err ->
                _credentialSaveStatus.value = CredentialSaveStatus.Error(
                    err.message ?: "Unable to save encrypted credentials to DataStore."
                )
            }
        }
    }

    fun clearSavedCredentials() {
        stopMotionMonitoring()
        viewModelScope.launch {
            preferencesStore.clearStoredCredentials()
            _activeSession.value = null
            _connectionState.value = ConnectionUiState.Idle
            _formState.update { it.copy(host = "", password = "") }
            _credentialSaveStatus.value = CredentialSaveStatus.Saved(
                "Saved DVR credentials deleted from encrypted DataStore."
            )
        }
    }

    // --- Settings Controls ---

    fun setPushNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesStore.updateAppSettings { it.copy(pushNotificationsEnabled = enabled) }
            val updated = appSettings.value.copy(pushNotificationsEnabled = enabled)
            syncServiceSettings(updated)
            if (enabled && _activeSession.value != null && !isMotionMonitoring.value) {
                startMotionMonitoring(_activeSession.value)
            }
        }
    }

    fun setToastAlertsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesStore.updateAppSettings { it.copy(toastAlertsEnabled = enabled) }
            val updated = appSettings.value.copy(toastAlertsEnabled = enabled)
            syncServiceSettings(updated)
        }
    }

    fun setAutoStartMotionPolling(enabled: Boolean) {
        viewModelScope.launch {
            preferencesStore.updateAppSettings { it.copy(autoStartMotionPolling = enabled) }
            if (enabled && _activeSession.value != null && !isMotionMonitoring.value) {
                startMotionMonitoring(_activeSession.value)
            }
        }
    }

    fun setDetectHuman(enabled: Boolean) {
        viewModelScope.launch {
            preferencesStore.updateAppSettings { it.copy(detectHuman = enabled) }
            syncServiceSettings(appSettings.value.copy(detectHuman = enabled))
        }
    }

    fun setDetectVehicle(enabled: Boolean) {
        viewModelScope.launch {
            preferencesStore.updateAppSettings { it.copy(detectVehicle = enabled) }
            syncServiceSettings(appSettings.value.copy(detectVehicle = enabled))
        }
    }

    fun setDetectAnimal(enabled: Boolean) {
        viewModelScope.launch {
            preferencesStore.updateAppSettings { it.copy(detectAnimal = enabled) }
            syncServiceSettings(appSettings.value.copy(detectAnimal = enabled))
        }
    }

    fun setDetectGeneralMotion(enabled: Boolean) {
        viewModelScope.launch {
            preferencesStore.updateAppSettings { it.copy(detectGeneralMotion = enabled) }
            syncServiceSettings(appSettings.value.copy(detectGeneralMotion = enabled))
        }
    }

    fun setFilterBriefGeneralMotion(enabled: Boolean) {
        viewModelScope.launch {
            preferencesStore.updateAppSettings { it.copy(filterBriefGeneralMotion = enabled) }
            syncServiceSettings(appSettings.value.copy(filterBriefGeneralMotion = enabled))
        }
    }

    fun cycleAlertCooldown() {
        val options = listOf(15, 30, 60, 120, 300)
        viewModelScope.launch {
            var updatedSettings = appSettings.value
            preferencesStore.updateAppSettings { current ->
                val idx = options.indexOf(current.alertCooldownSeconds)
                val next = options[(idx + 1) % options.size]
                updatedSettings = current.copy(alertCooldownSeconds = next)
                updatedSettings
            }
            syncServiceSettings(updatedSettings)
        }
    }

    fun toggleMutedMotionChannel(channelNumber: Int) {
        viewModelScope.launch {
            var updatedSettings = appSettings.value
            preferencesStore.updateAppSettings { current ->
                val updatedMuted = if (channelNumber in current.mutedMotionChannels) {
                    current.mutedMotionChannels - channelNumber
                } else {
                    current.mutedMotionChannels + channelNumber
                }
                updatedSettings = current.copy(mutedMotionChannels = updatedMuted)
                updatedSettings
            }
            syncServiceSettings(updatedSettings)
        }
    }

    fun setEmergencyWhistleEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesStore.updateAppSettings { it.copy(emergencyWhistleEnabled = enabled) }
            val updated = appSettings.value.copy(emergencyWhistleEnabled = enabled)
            syncServiceSettings(updated)
            if (!enabled) {
                EmergencyWhistlePlayer.stopWhistle()
            } else if (_activeSession.value != null && !isMotionMonitoring.value) {
                startMotionMonitoring(_activeSession.value, updated)
            }
        }
    }

    fun setCameraWhistleEnabled(channelNumber: Int, enabled: Boolean) {
        viewModelScope.launch {
            var updatedSettings = appSettings.value
            preferencesStore.updateAppSettings { current ->
                val prev = current.whistleScheduleFor(channelNumber)
                val updatedMap = current.perCameraWhistleSchedules + (channelNumber to prev.copy(enabled = enabled))
                updatedSettings = current.copy(perCameraWhistleSchedules = updatedMap)
                updatedSettings
            }
            syncServiceSettings(updatedSettings)
        }
    }

    fun setCameraWhistleWindow(channelNumber: Int, startMinutes: Int, endMinutes: Int) {
        viewModelScope.launch {
            var updatedSettings = appSettings.value
            preferencesStore.updateAppSettings { current ->
                val prev = current.whistleScheduleFor(channelNumber)
                val updatedMap = current.perCameraWhistleSchedules + (
                    channelNumber to prev.copy(
                        enabled = true,
                        startMinutes = ((startMinutes % 1440) + 1440) % 1440,
                        endMinutes = ((endMinutes % 1440) + 1440) % 1440
                    )
                    )
                updatedSettings = current.copy(perCameraWhistleSchedules = updatedMap)
                updatedSettings
            }
            syncServiceSettings(updatedSettings)
        }
    }

    fun applyWhistleWindowToChannels(
        channelNumbers: List<Int>,
        startMinutes: Int,
        endMinutes: Int
    ) {
        viewModelScope.launch {
            var updatedSettings = appSettings.value
            preferencesStore.updateAppSettings { current ->
                val updatedMap = current.perCameraWhistleSchedules.toMutableMap()
                channelNumbers.forEach { ch ->
                    updatedMap[ch] = CameraWhistleSchedule(
                        enabled = true,
                        startMinutes = ((startMinutes % 1440) + 1440) % 1440,
                        endMinutes = ((endMinutes % 1440) + 1440) % 1440
                    )
                }
                updatedSettings = current.copy(
                    emergencyWhistleEnabled = true,
                    perCameraWhistleSchedules = updatedMap
                )
                updatedSettings
            }
            syncServiceSettings(updatedSettings)
        }
    }

    fun toggleTestEmergencyWhistle() {
        val appContext = getApplication<Application>().applicationContext
        if (EmergencyWhistlePlayer.isPlaying.value) {
            EmergencyWhistlePlayer.stopWhistle()
        } else {
            EmergencyWhistlePlayer.playEmergencyWhistle(appContext)
        }
    }

    fun stopEmergencyWhistle() {
        EmergencyWhistlePlayer.stopWhistle()
    }

    fun sendTestMotionAlert(): Boolean {
        val appContext = getApplication<Application>().applicationContext
        val firstChannel = _activeSession.value?.channels?.firstOrNull()
        val chNumber = firstChannel?.channelNumber ?: 1
        val chName = firstChannel?.name ?: "Camera 01"
        val deviceTitle = _activeSession.value?.config?.displayTitle ?: "CamDeck TV"

        MotionMonitorBus.emitAlert(
            MotionAlertEvent(
                channelNumber = chNumber,
                channelName = chName,
                detectionType = MotionDetectionCategory.HUMAN.label,
                timestampMs = System.currentTimeMillis()
            )
        )

        if (appSettings.value.toastAlertsEnabled) {
            android.widget.Toast.makeText(
                appContext,
                "Test Human Alert: CH ${chNumber.toString().padStart(2, '0')} ($chName)",
                android.widget.Toast.LENGTH_LONG
            ).show()
        }

        return if (appSettings.value.pushNotificationsEnabled) {
            DahuaMotionPollingService.postSystemMotionNotification(
                context = appContext,
                title = "Human Alert • $deviceTitle",
                text = "Test human notification on CH ${chNumber.toString().padStart(2, '0')} ($chName)"
            )
        } else {
            false
        }
    }

    fun cyclePollInterval() {
        val intervals = listOf(3, 5, 10, 15)
        viewModelScope.launch {
            var updatedSettings = appSettings.value
            preferencesStore.updateAppSettings { current ->
                val idx = intervals.indexOf(current.pollIntervalSeconds)
                val next = intervals[(idx + 1) % intervals.size]
                updatedSettings = current.copy(pollIntervalSeconds = next)
                updatedSettings
            }
            syncServiceSettings(updatedSettings)
        }
    }

    private fun syncServiceSettings(settings: AppSettings) {
        DahuaMotionPollingService.updateSettings(
            context = getApplication<Application>().applicationContext,
            pushNotificationsEnabled = settings.pushNotificationsEnabled,
            toastAlertsEnabled = settings.toastAlertsEnabled,
            pollIntervalSeconds = settings.pollIntervalSeconds,
            alertCooldownSeconds = settings.alertCooldownSeconds,
            filterBriefGeneralMotion = settings.filterBriefGeneralMotion,
            detectHuman = settings.detectHuman,
            detectVehicle = settings.detectVehicle,
            detectAnimal = settings.detectAnimal,
            detectGeneralMotion = settings.detectGeneralMotion,
            mutedMotionChannels = settings.mutedMotionChannels,
            emergencyWhistleEnabled = settings.emergencyWhistleEnabled,
            whistleSchedules = settings.perCameraWhistleSchedules,
            lightModes = settings.perCameraLightModes
        )
    }

    fun togglePinQuadMenu() {
        viewModelScope.launch {
            preferencesStore.updateAppSettings { it.copy(pinQuadMenu = !it.pinQuadMenu) }
        }
    }

    // --- Deep Volume Controls ---

    fun setMasterVolume(volume: Float) {
        val clamped = (volume.coerceIn(0f, 2f) * 20f).roundToInt() / 20f
        viewModelScope.launch {
            preferencesStore.updateAppSettings {
                it.copy(
                    masterVolume = clamped,
                    isMuted = if (clamped > 0f) false else it.isMuted
                )
            }
        }
    }

    fun setChannelVolume(channelNumber: Int, volume: Float) {
        val clamped = (volume.coerceIn(0f, 2f) * 20f).roundToInt() / 20f
        viewModelScope.launch {
            preferencesStore.updateAppSettings { current ->
                current.copy(
                    isMuted = if (clamped > 0f) false else current.isMuted,
                    perChannelVolume = current.perChannelVolume + (channelNumber to clamped)
                )
            }
        }
    }

    fun stepChannelVolume(channelNumber: Int?, delta: Float) {
        val currentVol = appSettings.value.effectiveVolumeFor(channelNumber)
        val next = (currentVol + delta).coerceIn(0f, 2f)
        if (channelNumber != null) {
            setChannelVolume(channelNumber, next)
        } else {
            setMasterVolume(next)
        }
    }

    fun resetChannelVolume(channelNumber: Int) {
        viewModelScope.launch {
            preferencesStore.updateAppSettings { current ->
                current.copy(
                    isMuted = false,
                    perChannelVolume = current.perChannelVolume - channelNumber
                )
            }
        }
    }

    fun toggleMute() {
        viewModelScope.launch {
            preferencesStore.updateAppSettings { it.copy(isMuted = !it.isMuted) }
        }
    }

    fun setQuadAudioChannel(channelNumber: Int?) {
        _quadAudioChannel.update { current ->
            if (current == channelNumber) null else channelNumber
        }
    }

    fun setSystemVolumeFraction(fraction: Float) {
        systemVolumeController.setVolumeFraction(fraction)
    }

    fun stepSystemVolume(up: Boolean) {
        if (up) systemVolumeController.stepUp() else systemVolumeController.stepDown()
    }

    fun toggleSystemMute() {
        systemVolumeController.toggleMute()
    }

    fun refreshSystemVolume() {
        systemVolumeController.refresh()
    }

    // --- Dashboard & Stream Controls ---

    fun toggleGridLayout() {
        _gridLayoutMode.update {
            if (it == GridLayoutMode.CHANNEL_GRID) GridLayoutMode.QUAD_LIVE else GridLayoutMode.CHANNEL_GRID
        }
    }

    fun toggleQuadSplitCount() {
        _quadSplitCount.update {
            if (it == QuadSplitCount.FOUR) QuadSplitCount.NINE else QuadSplitCount.FOUR
        }
        _quadPageIndex.value = 0
    }

    fun cycleVideoScaleMode() {
        val entries = VideoScaleMode.entries
        _videoScaleMode.update { current ->
            entries[(entries.indexOf(current) + 1) % entries.size]
        }
    }

    fun toggleGlobalQuality() {
        _globalQuality.update { if (it == StreamQuality.SUB) StreamQuality.MAIN else StreamQuality.SUB }
    }

    fun toggleForceRtpTcpLive() {
        _forceRtpTcpLive.update { !it }
    }

    fun nextQuadPage(totalChannels: Int) {
        val perPage = _quadSplitCount.value.tileCount
        val pageCount = ((totalChannels - 1).coerceAtLeast(0) / perPage) + 1
        if (pageCount > 1) {
            _quadPageIndex.update { (it + 1) % pageCount }
        }
    }

    fun prevQuadPage(totalChannels: Int) {
        val perPage = _quadSplitCount.value.tileCount
        val pageCount = ((totalChannels - 1).coerceAtLeast(0) / perPage) + 1
        if (pageCount > 1) {
            _quadPageIndex.update { if (it - 1 < 0) pageCount - 1 else it - 1 }
        }
    }

    fun refreshChannels() {
        val currentSession = _activeSession.value ?: return
        val appContext = getApplication<Application>().applicationContext
        viewModelScope.launch {
            _snapshotRefreshTick.value = System.currentTimeMillis()
            val refreshed = repository.refreshSession(currentSession, appContext)
            refreshed.onSuccess { updatedSession ->
                _activeSession.value = updatedSession
                _connectionState.value = ConnectionUiState.Connected(updatedSession)
                if (updatedSession.httpApiAvailable && appSettings.value.autoStartMotionPolling && !isMotionMonitoring.value) {
                    startMotionMonitoring(updatedSession)
                }
            }
        }
    }

    fun sendPtz(channelNumber: Int, command: PtzCommand, start: Boolean) {
        val session = _activeSession.value ?: return
        val appContext = getApplication<Application>().applicationContext
        viewModelScope.launch {
            repository.sendPtzCommand(session, channelNumber, command, start, appContext)
        }
    }

    fun toggleCameraLight(channelNumber: Int) {
        val currentMode = appSettings.value.lightModeFor(channelNumber)
        val isWhiteLedOn = channelNumber in _cameraLightOnChannels.value || currentMode == CameraLightMode.WHITE_LED_ON
        val targetMode = if (isWhiteLedOn) CameraLightMode.IR_NIGHT_VISION else CameraLightMode.WHITE_LED_ON
        setCameraLightMode(channelNumber, targetMode)
    }

    fun setCameraLightMode(channelNumber: Int, mode: CameraLightMode) {
        val appContext = getApplication<Application>().applicationContext
        val session = _activeSession.value
        val chLabel = "CH ${channelNumber.toString().padStart(2, '0')}"

        viewModelScope.launch {
            var updatedSettings = appSettings.value
            preferencesStore.updateAppSettings { current ->
                updatedSettings = current.copy(perCameraLightModes = current.perCameraLightModes + (channelNumber to mode))
                updatedSettings
            }
            syncServiceSettings(updatedSettings)
            if (mode == CameraLightMode.INTELLIGENT && session != null && !isMotionMonitoring.value) {
                startMotionMonitoring(session, updatedSettings)
            }
            _cameraLightOnChannels.update { current ->
                if (mode == CameraLightMode.WHITE_LED_ON) current + channelNumber else current - channelNumber
            }

            if (session == null || session.config.host.isBlank()) {
                android.widget.Toast.makeText(
                    appContext,
                    "$chLabel preset: ${mode.label} (connect DVR to apply)",
                    android.widget.Toast.LENGTH_SHORT
                ).show()
                return@launch
            }

            _lightCommandChannels.update { it + channelNumber }
            try {
                val success = repository.setCameraLightMode(session, channelNumber, mode, appContext)
                if (success) {
                    android.widget.Toast.makeText(
                        appContext,
                        "$chLabel → ${mode.label}",
                        android.widget.Toast.LENGTH_SHORT
                    ).show()
                } else {
                    android.widget.Toast.makeText(
                        appContext,
                        "$chLabel did not accept ${mode.shortLabel} CGI command (check HTTP port ${session.config.httpPort})",
                        android.widget.Toast.LENGTH_LONG
                    ).show()
                }
            } finally {
                _lightCommandChannels.update { it - channelNumber }
            }
        }
    }

    fun setAllCamerasLightMode(channelNumbers: List<Int>, mode: CameraLightMode) {
        if (channelNumbers.isEmpty()) return
        val appContext = getApplication<Application>().applicationContext
        val session = _activeSession.value

        viewModelScope.launch {
            var updatedSettings = appSettings.value
            preferencesStore.updateAppSettings { current ->
                val updatedMap = current.perCameraLightModes.toMutableMap()
                channelNumbers.forEach { ch -> updatedMap[ch] = mode }
                updatedSettings = current.copy(perCameraLightModes = updatedMap)
                updatedSettings
            }
            syncServiceSettings(updatedSettings)
            if (mode == CameraLightMode.INTELLIGENT && session != null && !isMotionMonitoring.value) {
                startMotionMonitoring(session, updatedSettings)
            }
            _cameraLightOnChannels.update { current ->
                if (mode == CameraLightMode.WHITE_LED_ON) {
                    current + channelNumbers
                } else {
                    current - channelNumbers.toSet()
                }
            }

            if (session == null || session.config.host.isBlank()) {
                android.widget.Toast.makeText(
                    appContext,
                    "All ${channelNumbers.size} cameras preset: ${mode.label}",
                    android.widget.Toast.LENGTH_SHORT
                ).show()
                return@launch
            }

            _lightCommandChannels.update { it + channelNumbers }
            try {
                val results = coroutineScope {
                    channelNumbers.map { ch ->
                        async { repository.setCameraLightMode(session, ch, mode, appContext) }
                    }.awaitAll()
                }
                val succeeded = results.count { it }
                val message = if (succeeded == channelNumbers.size) {
                    "All $succeeded cameras → ${mode.label}"
                } else {
                    "Updated $succeeded/${channelNumbers.size} cameras to ${mode.shortLabel}"
                }
                android.widget.Toast.makeText(
                    appContext,
                    message,
                    android.widget.Toast.LENGTH_SHORT
                ).show()
            } finally {
                _lightCommandChannels.update { it - channelNumbers.toSet() }
            }
        }
    }

    fun getAuthenticatedImageLoader(context: Context, session: DvrSession): ImageLoader {
        val key = "${session.config.host}:${session.config.httpPort}:${session.config.username}"
        val existing = cachedSnapshotLoader
        if (existing != null && existing.first == key) {
            return existing.second
        }
        val appContext = context.applicationContext
        val okHttp = repository.createAuthenticatedHttpClient(session.config, appContext)
        val loader = ImageLoader.Builder(appContext)
            .okHttpClient(okHttp)
            .memoryCache {
                coil.memory.MemoryCache.Builder(appContext)
                    .maxSizePercent(0.10)
                    .build()
            }
            .crossfade(false)
            .build()
        cachedSnapshotLoader = key to loader
        return loader
    }
}
