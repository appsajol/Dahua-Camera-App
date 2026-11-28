package com.example.service

import com.example.data.MotionAlertEvent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

object MotionMonitorBus {

    private val _isMonitoring = MutableStateFlow(false)
    val isMonitoring: StateFlow<Boolean> = _isMonitoring.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _activeMotionChannels = MutableStateFlow<Set<Int>>(emptySet())
    val activeMotionChannels: StateFlow<Set<Int>> = _activeMotionChannels.asStateFlow()

    private val _latestAlert = MutableStateFlow<MotionAlertEvent?>(null)
    val latestAlert: StateFlow<MotionAlertEvent?> = _latestAlert.asStateFlow()

    private val _recentAlerts = MutableStateFlow<List<MotionAlertEvent>>(emptyList())
    val recentAlerts: StateFlow<List<MotionAlertEvent>> = _recentAlerts.asStateFlow()

    fun setMonitoringState(running: Boolean, status: String? = null) {
        _isMonitoring.value = running
        _statusMessage.value = status
        if (!running) {
            _activeMotionChannels.value = emptySet()
        }
    }

    fun updateActiveChannels(channels: Set<Int>) {
        _activeMotionChannels.value = channels
    }

    fun emitAlert(event: MotionAlertEvent) {
        _latestAlert.value = event
        _recentAlerts.update { current ->
            (listOf(event) + current).take(50)
        }
    }

    fun clearLatestAlert() {
        _latestAlert.value = null
    }

    fun clearRecentAlerts() {
        _recentAlerts.value = emptyList()
    }
}
