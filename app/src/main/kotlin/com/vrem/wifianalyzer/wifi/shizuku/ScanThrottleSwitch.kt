/*
 * WiFiAnalyzer
 * Copyright (C) 2015 - 2027 VREM Software Development <VREMSoftwareDevelopment@gmail.com>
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
import android.net.wifi.WifiManager
import android.os.Build
import android.provider.Settings
import androidx.annotation.RequiresApi
import com.vrem.util.buildMinVersionR

private const val SETTING_WIFI_SCAN_THROTTLE_ENABLED = "wifi_scan_throttle_enabled"

/**
 * Reads the system's scan throttling state and builds the shell command that changes it.
 *
 * Since Android 11 the Wi-Fi service keeps its own value and ignores the global setting,
 * so the setting must only be used on older versions.
 */
class ScanThrottleSwitch(
    private val contentResolver: ContentResolver,
    private val wifiManager: WifiManager,
    private val apkPath: String,
) {
    fun enabled(): Boolean =
        runCatching {
            if (buildMinVersionR()) {
                enabledR()
            } else {
                Settings.Global.getInt(contentResolver, SETTING_WIFI_SCAN_THROTTLE_ENABLED, 1) == 1
            }
        }.getOrDefault(true)

    fun command(enable: Boolean): String {
        val value = if (enable) WiFiScanThrottleCommand.ENABLE else WiFiScanThrottleCommand.DISABLE
        return if (buildMinVersionR()) {
            "CLASSPATH='$apkPath' app_process / ${WiFiScanThrottleCommand::class.java.name} $value"
        } else {
            "settings put global $SETTING_WIFI_SCAN_THROTTLE_ENABLED $value"
        }
    }

    @RequiresApi(Build.VERSION_CODES.R)
    private fun enabledR(): Boolean = wifiManager.isScanThrottleEnabled
}
