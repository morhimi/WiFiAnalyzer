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

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.Test

class WiFiScanThrottleCommandTest {
    @Test
    fun parseAcceptsEnableAndDisable() {
        assertThat(WiFiScanThrottleCommand.parse(arrayOf("1"))).isTrue()
        assertThat(WiFiScanThrottleCommand.parse(arrayOf("0"))).isFalse()
    }

    @Test
    fun parseRejectsAnythingElse() {
        listOf(arrayOf(), arrayOf("2"), arrayOf("0", "1")).forEach { args ->
            assertThatThrownBy { WiFiScanThrottleCommand.parse(args) }
                .isInstanceOf(IllegalArgumentException::class.java)
        }
    }

    @Test
    fun applyPassesValueToWiFiService() {
        val service = FakeWiFiService()

        WiFiScanThrottleCommand.apply(service, false)
        WiFiScanThrottleCommand.apply(service, true)

        assertThat(service.values).containsExactly(false, true)
    }

    @Test
    fun applyFailsWhenMethodIsMissing() {
        assertThatThrownBy { WiFiScanThrottleCommand.apply(Any(), false) }
            .isInstanceOf(NoSuchMethodException::class.java)
    }

    class FakeWiFiService {
        val values = mutableListOf<Boolean>()

        @Suppress("unused")
        fun setScanThrottleEnabled(enabled: Boolean) {
            values.add(enabled)
        }
    }
}
