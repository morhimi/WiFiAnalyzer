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

import android.os.Build
import android.os.Process
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hamondev.shevery.api.SheveryApiConstants
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowBinder

private const val SHELL_UID = 2000
private const val OTHER_APP_UID = 10999

@RunWith(AndroidJUnit4::class)
@Config(sdk = [Build.VERSION_CODES.BAKLAVA])
class GuardedSheveryProviderTest {
    private val fixture = GuardedSheveryProvider()

    @After
    fun tearDown() {
        ShadowBinder.reset()
    }

    @Test
    fun otherAppIsRefused() {
        // Arrange
        ShadowBinder.setCallingUid(OTHER_APP_UID)
        // Act & Assert
        assertThatThrownBy { fixture.call(SheveryApiConstants.METHOD_REQUEST_BINDER, null, null) }
            .isInstanceOf(SecurityException::class.java)
    }

    @Test
    fun ownAppAndShellAreAllowed() {
        listOf(Process.myUid(), SHELL_UID).forEach { uid ->
            // Arrange
            ShadowBinder.setCallingUid(uid)
            // Act
            val actual = fixture.call(SheveryApiConstants.METHOD_REQUEST_BINDER, null, null)
            // Assert
            assertThat(actual).isNull()
        }
    }
}
