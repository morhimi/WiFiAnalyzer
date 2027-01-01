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
import android.content.Context
import android.net.wifi.WifiManager
import android.os.Build
import android.provider.Settings
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.assertj.core.api.Assertions.assertThat
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.kotlin.mock
import org.mockito.kotlin.verifyNoInteractions
import org.mockito.kotlin.whenever
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [Build.VERSION_CODES.BAKLAVA])
class ScanThrottleSwitchTest {
    private val wifiManager: WifiManager = mock()
    private lateinit var contentResolver: ContentResolver
    private lateinit var fixture: ScanThrottleSwitch

    @Before
    fun setUp() {
        contentResolver = ApplicationProvider.getApplicationContext<Context>().contentResolver
        fixture = ScanThrottleSwitch(contentResolver, wifiManager, "/data/app/base.apk")
    }

    @Test
    fun enabledTrustsWiFiServiceOverGlobalSetting() {
        globalSetting(0)
        whenever(wifiManager.isScanThrottleEnabled).thenReturn(true)

        assertThat(fixture.enabled()).isTrue()
    }

    @Test
    fun enabledIsFalseWhenWiFiServiceReportsDisabled() {
        globalSetting(1)
        whenever(wifiManager.isScanThrottleEnabled).thenReturn(false)

        assertThat(fixture.enabled()).isFalse()
    }

    @Test
    fun enabledIsTrueWhenWiFiServiceFails() {
        whenever(wifiManager.isScanThrottleEnabled).thenThrow(SecurityException("denied"))

        assertThat(fixture.enabled()).isTrue()
    }

    @Test
    @Config(sdk = [Build.VERSION_CODES.Q])
    fun enabledReadsGlobalSettingBeforeAndroid11() {
        globalSetting(0)

        assertThat(fixture.enabled()).isFalse()
        verifyNoInteractions(wifiManager)
    }

    @Test
    @Config(sdk = [Build.VERSION_CODES.Q])
    fun enabledDefaultsToTrueBeforeAndroid11() {
        assertThat(fixture.enabled()).isTrue()
    }

    @Test
    fun commandStartsWiFiScanThrottleCommandFromApk() {
        val expected =
            "CLASSPATH='/data/app/base.apk' app_process / " +
                "com.vrem.wifianalyzer.wifi.shizuku.WiFiScanThrottleCommand"

        assertThat(fixture.command(enable = false)).isEqualTo("$expected 0")
        assertThat(fixture.command(enable = true)).isEqualTo("$expected 1")
    }

    @Test
    @Config(sdk = [Build.VERSION_CODES.Q])
    fun commandWritesGlobalSettingBeforeAndroid11() {
        val expected = "settings put global wifi_scan_throttle_enabled"

        assertThat(fixture.command(enable = false)).isEqualTo("$expected 0")
        assertThat(fixture.command(enable = true)).isEqualTo("$expected 1")
    }

    private fun globalSetting(value: Int) {
        Settings.Global.putInt(contentResolver, "wifi_scan_throttle_enabled", value)
    }
}
