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

import android.content.Context
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.assertj.core.api.Assertions.assertThat
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mockito.mock
import org.mockito.kotlin.any
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [android.os.Build.VERSION_CODES.BAKLAVA])
class ShizukuRunnerTest {
    private var mockAvailable: Boolean = false
    private var mockProvider: PrivilegeProvider = PrivilegeProvider.NONE
    private var mockPermission: Int = PackageManager.PERMISSION_DENIED
    private var requestedPermissionCode: Int? = null
    private var reconnectedContext: Context? = null
    private var mockFastResult: Boolean? = null
    private var capturedFastArgs: Array<String>? = null
    private var capturedArgs: Array<String>? = null
    private var mockProcess: Process? = null
    private var mockProcessThrows: Boolean = false
    private lateinit var fixture: DefaultShizukuRunner

    @Before
    fun setUp() {
        mockAvailable = false
        mockProvider = PrivilegeProvider.NONE
        mockPermission = PackageManager.PERMISSION_DENIED
        requestedPermissionCode = null
        reconnectedContext = null
        mockFastResult = null
        capturedFastArgs = null
        capturedArgs = null
        mockProcess = mock(Process::class.java)
        whenever(mockProcess!!.inputStream).thenReturn(java.io.ByteArrayInputStream(byteArrayOf()))
        whenever(mockProcess!!.errorStream).thenReturn(java.io.ByteArrayInputStream(byteArrayOf()))
        whenever(mockProcess!!.outputStream).thenReturn(java.io.ByteArrayOutputStream())
        mockProcessThrows = false
        fixture =
            DefaultShizukuRunner(
                binderPinger = { mockAvailable },
                providerReader = { mockProvider },
                permissionChecker = { mockPermission },
                permissionRequester = { code -> requestedPermissionCode = code },
                reconnector = { context -> reconnectedContext = context },
                fastExecutor = { args ->
                    capturedFastArgs = args
                    mockFastResult
                },
                processLauncher = { args ->
                    capturedArgs = args
                    if (mockProcessThrows) throw RuntimeException("Process failed")
                    mockProcess
                },
            )
    }

    @Test
    fun isAvailableReturnsFalseWhenBinderPingerReturnsFalse() {
        mockAvailable = false

        assertThat(fixture.isAvailable()).isFalse()
    }

    @Test
    fun isAvailableReturnsTrueWhenBinderPingerReturnsTrue() {
        mockAvailable = true

        assertThat(fixture.isAvailable()).isTrue()
    }

    @Test
    fun providerReturnsNoneWhenNotAvailable() {
        mockAvailable = false
        mockProvider = PrivilegeProvider.SHEVERY

        assertThat(fixture.provider()).isEqualTo(PrivilegeProvider.NONE)
    }

    @Test
    fun providerReturnsDetectedBackendWhenAvailable() {
        mockAvailable = true
        mockProvider = PrivilegeProvider.SHEVERY

        assertThat(fixture.provider()).isEqualTo(PrivilegeProvider.SHEVERY)

        mockProvider = PrivilegeProvider.SHIZUKU
        assertThat(fixture.provider()).isEqualTo(PrivilegeProvider.SHIZUKU)
    }

    @Test
    fun hasPermissionReturnsFalseWhenNotAvailable() {
        mockAvailable = false
        mockPermission = PackageManager.PERMISSION_GRANTED

        assertThat(fixture.hasPermission()).isFalse()
    }

    @Test
    fun hasPermissionReturnsFalseWhenPermissionDenied() {
        mockAvailable = true
        mockPermission = PackageManager.PERMISSION_DENIED

        assertThat(fixture.hasPermission()).isFalse()
    }

    @Test
    fun hasPermissionReturnsTrueWhenPermissionGranted() {
        mockAvailable = true
        mockPermission = PackageManager.PERMISSION_GRANTED

        assertThat(fixture.hasPermission()).isTrue()
    }

    @Test
    fun requestPermissionDoesNothingWhenNotAvailable() {
        mockAvailable = false
        mockPermission = PackageManager.PERMISSION_DENIED

        fixture.requestPermission(123)

        assertThat(requestedPermissionCode).isNull()
    }

    @Test
    fun requestPermissionDoesNothingWhenAlreadyHasPermission() {
        mockAvailable = true
        mockPermission = PackageManager.PERMISSION_GRANTED

        fixture.requestPermission(123)

        assertThat(requestedPermissionCode).isNull()
    }

    @Test
    fun requestPermissionCallsRequesterWhenAvailableAndNoPermission() {
        mockAvailable = true
        mockPermission = PackageManager.PERMISSION_DENIED

        fixture.requestPermission(123)

        assertThat(requestedPermissionCode).isEqualTo(123)
    }

    @Test
    fun reconnectDelegatesToReconnector() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        fixture.reconnect(context)

        assertThat(reconnectedContext).isSameAs(context)
    }

    @Test
    fun executeReturnsFalseWhenNoPermission() {
        mockAvailable = false

        assertThat(fixture.execute("cmd")).isFalse()
    }

    @Test
    fun executePrefersFastExecutorWhenAvailable() {
        mockAvailable = true
        mockPermission = PackageManager.PERMISSION_GRANTED
        mockFastResult = true

        assertThat(fixture.execute("settings put global test 0")).isTrue()
        assertThat(capturedFastArgs).containsExactly("sh", "-c", "settings put global test 0")
        assertThat(capturedArgs).isNull()
    }

    @Test
    fun executeReturnsFalseWhenFastExecutorReturnsFalseWithoutFallback() {
        mockAvailable = true
        mockPermission = PackageManager.PERMISSION_GRANTED
        mockFastResult = false

        assertThat(fixture.execute("settings put global test 0")).isFalse()
        assertThat(capturedArgs).isNull()
    }

    @Test
    fun executeFallsBackToProcessLauncherWhenFastExecutorReturnsNull() {
        mockAvailable = true
        mockPermission = PackageManager.PERMISSION_GRANTED
        mockFastResult = null
        whenever(mockProcess!!.waitFor(any(), any())).thenReturn(true)
        whenever(mockProcess!!.exitValue()).thenReturn(0)

        assertThat(fixture.execute("settings put global test 0")).isTrue()
        assertThat(capturedArgs).containsExactly("sh", "-c", "settings put global test 0")
    }

    @Test
    fun executeReturnsFalseWhenProcessExitsNonZero() {
        mockAvailable = true
        mockPermission = PackageManager.PERMISSION_GRANTED
        whenever(mockProcess!!.waitFor(any(), any())).thenReturn(true)
        whenever(mockProcess!!.exitValue()).thenReturn(1)

        assertThat(fixture.execute("settings put global test 0")).isFalse()
    }

    @Test
    fun executeReturnsFalseAndDestroysForciblyWhenProcessTimesOut() {
        mockAvailable = true
        mockPermission = PackageManager.PERMISSION_GRANTED
        whenever(mockProcess!!.waitFor(any(), any())).thenReturn(false)

        assertThat(fixture.execute("settings put global test 0")).isFalse()
        verify(mockProcess!!).destroyForcibly()
        verify(mockProcess!!).destroy()
    }

    @Test
    fun executeReturnsFalseWhenProcessLauncherReturnsNull() {
        mockAvailable = true
        mockPermission = PackageManager.PERMISSION_GRANTED
        mockProcess = null

        assertThat(fixture.execute("settings put global test 0")).isFalse()
    }

    @Test
    fun executeReturnsFalseWhenProcessLauncherThrows() {
        mockAvailable = true
        mockPermission = PackageManager.PERMISSION_GRANTED
        mockProcessThrows = true

        assertThat(fixture.execute("settings put global test 0")).isFalse()
    }

    @Test
    fun defaultConstructorInitializesAndGracefullyHandlesUnavailable() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val runner = DefaultShizukuRunner()
        assertThat(runner.isAvailable()).isFalse()
        assertThat(runner.provider()).isEqualTo(PrivilegeProvider.NONE)
        assertThat(runner.hasPermission()).isFalse()
        runner.requestPermission(123)
        runner.reconnect(context)
        assertThat(runner.execute("settings put global test 0")).isFalse()
    }

    @Test
    fun defaultDelegatesRunSafelyWhenServiceNotRunning() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertThat(defaultBinderPinger()).isFalse()
        assertThat(defaultProviderReader()).isEqualTo(PrivilegeProvider.NONE)
        assertThat(defaultPermissionChecker()).isEqualTo(PackageManager.PERMISSION_DENIED)
        defaultPermissionRequester(123)
        defaultReconnector(context)
        assertThat(defaultFastExecutor(arrayOf("cmd"))).isNull()
        assertThat(defaultProcessLauncher(arrayOf("cmd"))).isNull()
    }

    @Test
    fun interfaceDefaultMethodsBehaveCorrectly() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val minimalRunner =
            object : ShizukuRunner {
                override fun isAvailable(): Boolean = mockAvailable

                override fun hasPermission(): Boolean = false

                override fun requestPermission(requestCode: Int) {}

                override fun execute(command: String): Boolean = false
            }

        mockAvailable = false
        assertThat(minimalRunner.provider()).isEqualTo(PrivilegeProvider.NONE)
        mockAvailable = true
        assertThat(minimalRunner.provider()).isEqualTo(PrivilegeProvider.SHIZUKU)
        minimalRunner.reconnect(context)
    }
}
