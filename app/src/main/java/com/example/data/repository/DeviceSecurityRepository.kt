package com.example.data.repository

import com.example.data.model.ActiveThreatItem
import com.example.domain.DeviceSecurityScanner
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Repository managing on-device security audit states.
 * Fully local and autonomous with zero cloud dependence.
 * Architecture is prepared for future MongoDB / REST cloud sync when backend is deployed.
 */
class DeviceSecurityRepository(private val scanner: DeviceSecurityScanner) {

    private val _currentAudit = MutableStateFlow<ActiveThreatItem?>(null)
    val currentAudit: StateFlow<ActiveThreatItem?> = _currentAudit.asStateFlow()

    fun runScan(): ActiveThreatItem {
        val result = scanner.generateRealTimeThreatReport()
        _currentAudit.value = result
        return result
    }
}
