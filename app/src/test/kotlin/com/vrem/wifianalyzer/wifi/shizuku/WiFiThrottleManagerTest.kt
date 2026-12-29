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
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.vrem.wifianalyzer.settings.Settings
import org.assertj.core.api.Assertions.assertThat
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.times
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [android.os.Build.VERSION_CODES.BAKLAVA])
class WiFiThrottleManagerTest {
    private val settings: Settings = mock()
    private val shizukuRunner: ShizukuRunner = mock()
    private lateinit var context: Context
    private lateinit var contentResolver: ContentResolver
    private var mockSystemThrottleEnabled: Boolean = true
    private lateinit var fixture: WiFiThrottleManager

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        contentResolver = context.contentResolver
        whenever(shizukuRunner.provider()).thenReturn(PrivilegeProvider.SHIZUKU)
        fixture =
            WiFiThrottleManager(
                settings = settings,
                shizukuRunner = shizukuRunner,
                contentResolver = contentResolver,
                systemThrottleReader = { mockSystemThrottleEnabled },
            )
    }

    @Test
    fun isAvailableDelegatesToRunner() {
        whenever(shizukuRunner.isAvailable()).thenReturn(true)

        assertThat(fixture.isAvailable()).isTrue()
        verify(shizukuRunner).isAvailable()
    }

    @Test
    fun hasPermissionDelegatesToRunner() {
        whenever(shizukuRunner.hasPermission()).thenReturn(true)

        assertThat(fixture.hasPermission()).isTrue()
        verify(shizukuRunner).hasPermission()
    }

    @Test
    fun providerDelegatesToRunner() {
        whenever(shizukuRunner.provider()).thenReturn(PrivilegeProvider.SHEVERY)

        assertThat(fixture.provider()).isEqualTo(PrivilegeProvider.SHEVERY)
        verify(shizukuRunner).provider()
    }

    @Test
    fun requestPermissionDelegatesToRunner() {
        fixture.requestPermission()

        verify(shizukuRunner).requestPermission(WiFiThrottleManager.SHIZUKU_REQUEST_CODE)
    }

    @Test
    fun reconnectDelegatesAndRefreshesStatus() {
        whenever(shizukuRunner.isAvailable()).thenReturn(true)
        whenever(shizukuRunner.provider()).thenReturn(PrivilegeProvider.SHEVERY)
        whenever(shizukuRunner.hasPermission()).thenReturn(true)
        whenever(settings.shizukuThrottle()).thenReturn(false)

        fixture.reconnect(context)

        verify(shizukuRunner).reconnect(context)
        assertThat(fixture.status.value).isEqualTo(
            ThrottleStatus(
                state = ThrottleState.READY,
                provider = PrivilegeProvider.SHEVERY,
                systemThrottleEnabled = true,
                verified = false,
            ),
        )
    }

    @Test
    fun onAppStartWhenSettingDisabledSetsReadyStatusWhenGranted() {
        whenever(settings.shizukuThrottle()).thenReturn(false)
        whenever(shizukuRunner.isAvailable()).thenReturn(true)
        whenever(shizukuRunner.hasPermission()).thenReturn(true)

        fixture.onAppStart()

        assertThat(fixture.wasThrottlingOriginallyEnabled).isNull()
        assertThat(fixture.throttledByApp).isFalse()
        assertThat(fixture.status.value.state).isEqualTo(ThrottleState.READY)
        assertThat(fixture.status.value.verified).isFalse()
        verify(shizukuRunner, never()).execute(any())
    }

    @Test
    fun onAppStartWhenServiceNotAvailableSetsUnavailableStatus() {
        whenever(settings.shizukuThrottle()).thenReturn(true)
        whenever(shizukuRunner.isAvailable()).thenReturn(false)

        fixture.onAppStart()

        assertThat(fixture.wasThrottlingOriginallyEnabled).isNull()
        assertThat(fixture.throttledByApp).isFalse()
        assertThat(fixture.status.value).isEqualTo(
            ThrottleStatus(
                state = ThrottleState.UNAVAILABLE,
                provider = PrivilegeProvider.NONE,
                systemThrottleEnabled = null,
                verified = false,
            ),
        )
        verify(shizukuRunner, never()).execute(any())
    }

    @Test
    fun onAppStartWhenNoPermissionRequestsPermissionAndSetsPermissionRequired() {
        whenever(settings.shizukuThrottle()).thenReturn(true)
        whenever(shizukuRunner.isAvailable()).thenReturn(true)
        whenever(shizukuRunner.provider()).thenReturn(PrivilegeProvider.SHEVERY)
        whenever(shizukuRunner.hasPermission()).thenReturn(false)

        fixture.onAppStart()

        assertThat(fixture.wasThrottlingOriginallyEnabled).isNull()
        assertThat(fixture.throttledByApp).isFalse()
        assertThat(fixture.status.value).isEqualTo(
            ThrottleStatus(
                state = ThrottleState.PERMISSION_REQUIRED,
                provider = PrivilegeProvider.SHEVERY,
                systemThrottleEnabled = null,
                verified = false,
            ),
        )
        verify(shizukuRunner).requestPermission(WiFiThrottleManager.SHIZUKU_REQUEST_CODE)
        verify(shizukuRunner, never()).execute(any())
    }

    @Test
    fun onAppStartWhenOriginallyEnabledAndVerifiedDisablingSetsActiveStatus() {
        whenever(settings.shizukuThrottle()).thenReturn(true)
        whenever(shizukuRunner.isAvailable()).thenReturn(true)
        whenever(shizukuRunner.provider()).thenReturn(PrivilegeProvider.SHEVERY)
        whenever(shizukuRunner.hasPermission()).thenReturn(true)
        whenever(shizukuRunner.execute(CMD_DISABLE_THROTTLE)).thenAnswer {
            mockSystemThrottleEnabled = false
            true
        }
        mockSystemThrottleEnabled = true

        fixture.onAppStart()

        assertThat(fixture.wasThrottlingOriginallyEnabled).isTrue()
        assertThat(fixture.throttledByApp).isTrue()
        assertThat(fixture.lastApplyFailed).isFalse()
        assertThat(fixture.status.value).isEqualTo(
            ThrottleStatus(
                state = ThrottleState.ACTIVE,
                provider = PrivilegeProvider.SHEVERY,
                systemThrottleEnabled = false,
                verified = true,
            ),
        )
        verify(shizukuRunner).execute(CMD_DISABLE_THROTTLE)
    }

    @Test
    fun onAppStartWhenCommandReturnsTrueButSystemStillThrottledSetsFailedStatus() {
        whenever(settings.shizukuThrottle()).thenReturn(true)
        whenever(shizukuRunner.isAvailable()).thenReturn(true)
        whenever(shizukuRunner.hasPermission()).thenReturn(true)
        whenever(shizukuRunner.execute(CMD_DISABLE_THROTTLE)).thenReturn(true)
        mockSystemThrottleEnabled = true

        fixture.onAppStart()

        assertThat(fixture.throttledByApp).isFalse()
        assertThat(fixture.lastApplyFailed).isTrue()
        assertThat(fixture.status.value).isEqualTo(
            ThrottleStatus(
                state = ThrottleState.FAILED,
                provider = PrivilegeProvider.SHIZUKU,
                systemThrottleEnabled = true,
                verified = false,
            ),
        )
    }

    @Test
    fun onAppStartWhenAlreadyThrottledByAppDoesNotReExecute() {
        whenever(settings.shizukuThrottle()).thenReturn(true)
        whenever(shizukuRunner.isAvailable()).thenReturn(true)
        whenever(shizukuRunner.hasPermission()).thenReturn(true)
        whenever(shizukuRunner.execute(CMD_DISABLE_THROTTLE)).thenAnswer {
            mockSystemThrottleEnabled = false
            true
        }
        mockSystemThrottleEnabled = true

        fixture.onAppStart()
        fixture.onAppStart()

        verify(shizukuRunner, times(1)).execute(CMD_DISABLE_THROTTLE)
        assertThat(fixture.status.value.state).isEqualTo(ThrottleState.ACTIVE)
    }

    @Test
    fun onAppStartWhenExecuteFailsSetsFailedStatus() {
        whenever(settings.shizukuThrottle()).thenReturn(true)
        whenever(shizukuRunner.isAvailable()).thenReturn(true)
        whenever(shizukuRunner.hasPermission()).thenReturn(true)
        whenever(shizukuRunner.execute(CMD_DISABLE_THROTTLE)).thenReturn(false)
        mockSystemThrottleEnabled = true

        fixture.onAppStart()

        assertThat(fixture.wasThrottlingOriginallyEnabled).isTrue()
        assertThat(fixture.throttledByApp).isFalse()
        assertThat(fixture.lastApplyFailed).isTrue()
        assertThat(fixture.status.value.state).isEqualTo(ThrottleState.FAILED)
    }

    @Test
    fun onAppStartWhenOriginallyDisabledSetsAlreadyDisabledStatus() {
        whenever(settings.shizukuThrottle()).thenReturn(true)
        whenever(shizukuRunner.isAvailable()).thenReturn(true)
        whenever(shizukuRunner.hasPermission()).thenReturn(true)
        mockSystemThrottleEnabled = false

        fixture.onAppStart()

        assertThat(fixture.wasThrottlingOriginallyEnabled).isFalse()
        assertThat(fixture.throttledByApp).isFalse()
        assertThat(fixture.status.value.state).isEqualTo(ThrottleState.ALREADY_DISABLED)
        assertThat(fixture.status.value.verified).isTrue()
        verify(shizukuRunner, never()).execute(any())
    }

    @Test
    fun onAppStopWhenThrottledByAppRestoresThrottling() {
        whenever(settings.shizukuThrottle()).thenReturn(true)
        whenever(shizukuRunner.isAvailable()).thenReturn(true)
        whenever(shizukuRunner.hasPermission()).thenReturn(true)
        whenever(shizukuRunner.execute(CMD_DISABLE_THROTTLE)).thenAnswer {
            mockSystemThrottleEnabled = false
            true
        }
        whenever(shizukuRunner.execute(CMD_ENABLE_THROTTLE)).thenAnswer {
            mockSystemThrottleEnabled = true
            true
        }
        mockSystemThrottleEnabled = true

        fixture.onAppStart()
        fixture.onAppStop()

        assertThat(fixture.throttledByApp).isFalse()
        verify(shizukuRunner).execute(CMD_DISABLE_THROTTLE)
        verify(shizukuRunner).execute(CMD_ENABLE_THROTTLE)
    }

    @Test
    fun onAppStopWhenRestoreFailsKeepsThrottledByApp() {
        whenever(settings.shizukuThrottle()).thenReturn(true)
        whenever(shizukuRunner.isAvailable()).thenReturn(true)
        whenever(shizukuRunner.hasPermission()).thenReturn(true)
        whenever(shizukuRunner.execute(CMD_DISABLE_THROTTLE)).thenAnswer {
            mockSystemThrottleEnabled = false
            true
        }
        whenever(shizukuRunner.execute(CMD_ENABLE_THROTTLE)).thenReturn(false)
        mockSystemThrottleEnabled = true

        fixture.onAppStart()
        fixture.onAppStop()

        assertThat(fixture.throttledByApp).isTrue()
        verify(shizukuRunner).execute(CMD_DISABLE_THROTTLE)
        verify(shizukuRunner).execute(CMD_ENABLE_THROTTLE)
    }

    @Test
    fun onAppExitWhenThrottledByAppRestoresThrottlingAndResetsState() {
        whenever(settings.shizukuThrottle()).thenReturn(true)
        whenever(shizukuRunner.isAvailable()).thenReturn(true)
        whenever(shizukuRunner.hasPermission()).thenReturn(true)
        whenever(shizukuRunner.execute(CMD_DISABLE_THROTTLE)).thenAnswer {
            mockSystemThrottleEnabled = false
            true
        }
        whenever(shizukuRunner.execute(CMD_ENABLE_THROTTLE)).thenAnswer {
            mockSystemThrottleEnabled = true
            true
        }
        mockSystemThrottleEnabled = true

        fixture.onAppStart()
        fixture.onAppExit()

        assertThat(fixture.throttledByApp).isFalse()
        assertThat(fixture.wasThrottlingOriginallyEnabled).isNull()
        assertThat(fixture.lastApplyFailed).isFalse()
        verify(shizukuRunner).execute(CMD_DISABLE_THROTTLE)
        verify(shizukuRunner).execute(CMD_ENABLE_THROTTLE)
    }

    @Test
    fun onSettingChangedFalseRestoresThrottlingAndResetsState() {
        whenever(settings.shizukuThrottle()).thenReturn(true)
        whenever(shizukuRunner.isAvailable()).thenReturn(true)
        whenever(shizukuRunner.hasPermission()).thenReturn(true)
        whenever(shizukuRunner.execute(CMD_DISABLE_THROTTLE)).thenAnswer {
            mockSystemThrottleEnabled = false
            true
        }
        whenever(shizukuRunner.execute(CMD_ENABLE_THROTTLE)).thenAnswer {
            mockSystemThrottleEnabled = true
            true
        }
        mockSystemThrottleEnabled = true

        fixture.onAppStart()
        fixture.onSettingChanged(false)

        assertThat(fixture.throttledByApp).isFalse()
        assertThat(fixture.wasThrottlingOriginallyEnabled).isNull()
        assertThat(fixture.lastApplyFailed).isFalse()
        verify(shizukuRunner).execute(CMD_DISABLE_THROTTLE)
        verify(shizukuRunner).execute(CMD_ENABLE_THROTTLE)
    }

    @Test
    fun defaultConstructorInitializesWithDefaultSystemThrottleReader() {
        whenever(settings.shizukuThrottle()).thenReturn(true)
        whenever(shizukuRunner.isAvailable()).thenReturn(true)
        whenever(shizukuRunner.hasPermission()).thenReturn(true)
        whenever(shizukuRunner.execute(CMD_DISABLE_THROTTLE)).thenReturn(true)

        val manager = WiFiThrottleManager(settings, shizukuRunner, contentResolver)
        assertThat(manager.wasThrottlingOriginallyEnabled).isNull()
        assertThat(manager.throttledByApp).isFalse()

        manager.onAppStart()

        assertThat(manager.wasThrottlingOriginallyEnabled).isTrue()
        assertThat(manager.lastApplyFailed).isTrue()
        assertThat(manager.status.value.state).isEqualTo(ThrottleState.FAILED)
    }

    @Test
    fun refreshStatusReportsReadyWhenSettingDisabledEvenIfSystemThrottleDisabled() {
        whenever(shizukuRunner.isAvailable()).thenReturn(true)
        whenever(shizukuRunner.provider()).thenReturn(PrivilegeProvider.SHEVERY)
        whenever(shizukuRunner.hasPermission()).thenReturn(true)
        whenever(settings.shizukuThrottle()).thenReturn(false)
        mockSystemThrottleEnabled = false

        fixture.refreshStatus()

        assertThat(fixture.status.value).isEqualTo(
            ThrottleStatus(
                state = ThrottleState.READY,
                provider = PrivilegeProvider.SHEVERY,
                systemThrottleEnabled = false,
                verified = false,
            ),
        )
    }

    @Test
    fun refreshStatusReportsAlreadyDisabledWhenSettingEnabledAndSystemThrottleOff() {
        whenever(shizukuRunner.isAvailable()).thenReturn(true)
        whenever(shizukuRunner.provider()).thenReturn(PrivilegeProvider.SHIZUKU)
        whenever(shizukuRunner.hasPermission()).thenReturn(true)
        whenever(settings.shizukuThrottle()).thenReturn(true)
        mockSystemThrottleEnabled = false

        fixture.refreshStatus()

        assertThat(fixture.status.value).isEqualTo(
            ThrottleStatus(
                state = ThrottleState.ALREADY_DISABLED,
                provider = PrivilegeProvider.SHIZUKU,
                systemThrottleEnabled = false,
                verified = true,
            ),
        )
    }

    @Test
    fun onSettingChangedTrueClearsLastFailureAndRetries() {
        whenever(settings.shizukuThrottle()).thenReturn(true)
        whenever(shizukuRunner.isAvailable()).thenReturn(true)
        whenever(shizukuRunner.hasPermission()).thenReturn(true)
        whenever(shizukuRunner.execute(CMD_DISABLE_THROTTLE))
            .thenReturn(false)
            .thenAnswer {
                mockSystemThrottleEnabled = false
                true
            }
        mockSystemThrottleEnabled = true

        fixture.onAppStart()
        assertThat(fixture.status.value.state).isEqualTo(ThrottleState.FAILED)

        fixture.onSettingChanged(true)
        assertThat(fixture.status.value.state).isEqualTo(ThrottleState.ACTIVE)
        assertThat(fixture.lastApplyFailed).isFalse()
        assertThat(fixture.throttledByApp).isTrue()
        verify(shizukuRunner, times(2)).execute(CMD_DISABLE_THROTTLE)
    }

    @Test
    fun onAppStopWhenNotThrottledRefreshesStatusWithoutExecuting() {
        whenever(shizukuRunner.isAvailable()).thenReturn(false)

        fixture.onAppStop()

        assertThat(fixture.status.value.state).isEqualTo(ThrottleState.UNAVAILABLE)
        verify(shizukuRunner, never()).execute(any())
    }
}
