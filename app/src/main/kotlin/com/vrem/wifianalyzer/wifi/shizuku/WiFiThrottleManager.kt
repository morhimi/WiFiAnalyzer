/*
 * WiFiAnalyzer
 * Copyright (C) 2015 - 2026 VREM Software Development <VREMSoftwareDevelopment@gmail.com>
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */
package com.vrem.wifianalyzer.wifi.shizuku

import android.content.ContentResolver
import android.content.Context
import com.vrem.wifianalyzer.settings.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton
import android.provider.Settings as AndroidSettings

internal const val SETTING_WIFI_SCAN_THROTTLE_ENABLED = "wifi_scan_throttle_enabled"
internal const val CMD_DISABLE_THROTTLE =
    "settings put global wifi_scan_throttle_enabled 0; cmd wifi set-scan-throttle-enabled disabled"
internal const val CMD_ENABLE_THROTTLE =
    "settings put global wifi_scan_throttle_enabled 1; cmd wifi set-scan-throttle-enabled enabled"

enum class ThrottleState {
    UNAVAILABLE,
    PERMISSION_REQUIRED,
    READY,
    ALREADY_DISABLED,
    ACTIVE,
    FAILED,
}

data class ThrottleStatus(
    val state: ThrottleState = ThrottleState.UNAVAILABLE,
    val provider: PrivilegeProvider = PrivilegeProvider.NONE,
    val systemThrottleEnabled: Boolean? = null,
    val verified: Boolean = false,
)

@Singleton
class WiFiThrottleManager
    @Inject
    constructor(
        private val settings: Settings,
        private val shizukuRunner: ShizukuRunner,
        private val contentResolver: ContentResolver,
        private val systemThrottleReader: (ContentResolver) -> Boolean = { cr ->
            runCatching {
                AndroidSettings.Global.getInt(cr, SETTING_WIFI_SCAN_THROTTLE_ENABLED, 1) == 1
            }.getOrDefault(true)
        },
    ) {
        @Volatile
        internal var wasThrottlingOriginallyEnabled: Boolean? = null
            private set

        @Volatile
        internal var throttledByApp: Boolean = false
            private set

        @Volatile
        internal var lastApplyFailed: Boolean = false
            private set

        private val _status = MutableStateFlow(ThrottleStatus())
        val status: StateFlow<ThrottleStatus> = _status.asStateFlow()

        fun isAvailable(): Boolean = shizukuRunner.isAvailable()

        fun hasPermission(): Boolean = shizukuRunner.hasPermission()

        fun provider(): PrivilegeProvider = shizukuRunner.provider()

        fun requestPermission() {
            shizukuRunner.requestPermission(SHIZUKU_REQUEST_CODE)
        }

        fun reconnect(context: Context) {
            shizukuRunner.reconnect(context)
            refreshStatus()
        }

        @Synchronized
        fun refreshStatus() {
            val available = shizukuRunner.isAvailable()
            if (!available) {
                _status.value =
                    ThrottleStatus(
                        state = ThrottleState.UNAVAILABLE,
                        provider = PrivilegeProvider.NONE,
                        systemThrottleEnabled = null,
                        verified = false,
                    )
                return
            }
            val activeProvider = shizukuRunner.provider()
            val granted = shizukuRunner.hasPermission()
            if (!granted) {
                _status.value =
                    ThrottleStatus(
                        state = ThrottleState.PERMISSION_REQUIRED,
                        provider = activeProvider,
                        systemThrottleEnabled = null,
                        verified = false,
                    )
                return
            }
            val throttleEnabled = systemThrottleReader(contentResolver)
            val state =
                when {
                    throttledByApp && !throttleEnabled -> ThrottleState.ACTIVE
                    lastApplyFailed && throttleEnabled -> ThrottleState.FAILED
                    !throttleEnabled && settings.shizukuThrottle() -> ThrottleState.ALREADY_DISABLED
                    else -> ThrottleState.READY
                }
            _status.value =
                ThrottleStatus(
                    state = state,
                    provider = activeProvider,
                    systemThrottleEnabled = throttleEnabled,
                    verified = state == ThrottleState.ACTIVE || state == ThrottleState.ALREADY_DISABLED,
                )
        }

        @Synchronized
        fun onAppStart() {
            if (!settings.shizukuThrottle()) {
                lastApplyFailed = false
                refreshStatus()
                return
            }
            if (!shizukuRunner.isAvailable()) {
                refreshStatus()
                return
            }
            if (!shizukuRunner.hasPermission()) {
                refreshStatus()
                shizukuRunner.requestPermission(SHIZUKU_REQUEST_CODE)
                return
            }
            if (throttledByApp) {
                refreshStatus()
                return
            }

            if (wasThrottlingOriginallyEnabled == null) {
                wasThrottlingOriginallyEnabled = systemThrottleReader(contentResolver)
            }

            if (wasThrottlingOriginallyEnabled == false) {
                lastApplyFailed = false
                refreshStatus()
                return
            }

            val executed = shizukuRunner.execute(CMD_DISABLE_THROTTLE)
            val stillEnabled = systemThrottleReader(contentResolver)
            if (executed && !stillEnabled) {
                throttledByApp = true
                lastApplyFailed = false
            } else {
                lastApplyFailed = true
            }
            refreshStatus()
        }

        @Synchronized
        fun onAppStop() {
            restoreThrottling()
            refreshStatus()
        }

        @Synchronized
        fun onAppExit() {
            restoreThrottling()
            wasThrottlingOriginallyEnabled = null
            lastApplyFailed = false
            refreshStatus()
        }

        @Synchronized
        fun onSettingChanged(enabled: Boolean) {
            if (enabled) {
                lastApplyFailed = false
                onAppStart()
            } else {
                restoreThrottling()
                wasThrottlingOriginallyEnabled = null
                lastApplyFailed = false
                refreshStatus()
            }
        }

        private fun restoreThrottling() {
            if (throttledByApp) {
                if (shizukuRunner.execute(CMD_ENABLE_THROTTLE)) {
                    throttledByApp = false
                }
            }
        }

        companion object {
            const val SHIZUKU_REQUEST_CODE = 4201
        }
    }
