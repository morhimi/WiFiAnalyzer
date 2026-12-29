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
package com.vrem.wifianalyzer.wifi.model

import org.assertj.core.api.Assertions.assertThat
import org.junit.Test

class WiFiDetailTest {
    private val frequency = 2435
    private val level = -40
    private val vendorName = "VendorName"
    private val wiFiSecurity = WiFiSecurity("WPA-WPA2")
    private val ssid = "xyzSSID"
    private val bssid = "xyzBSSID"
    private val wiFiSignal = WiFiSignal(frequency, frequency, WiFiWidth.MHZ_20, level)
    private val wiFiAdditional = WiFiAdditional(vendorName, WiFiConnection.EMPTY)
    private val wiFiIdentifier = WiFiIdentifier(ssid, bssid)
    private val same = WiFiDetail(WiFiIdentifier(ssid, bssid), wiFiSecurity, wiFiSignal, wiFiAdditional)
    private val other = WiFiDetail(WiFiIdentifier(ssid, bssid), WiFiSecurity("WPA-WPA3"))
    private val fixture = WiFiDetail(wiFiIdentifier, wiFiSecurity, wiFiSignal, wiFiAdditional)

    @Test
    fun wiFiDetail() {
        // validate
        assertThat(fixture.wiFiSignal).isEqualTo(wiFiSignal)
        assertThat(fixture.wiFiAdditional).isEqualTo(wiFiAdditional)
        assertThat(fixture.wiFiIdentifier).isEqualTo(wiFiIdentifier)
        assertThat(fixture.wiFiSecurity).isEqualTo(wiFiSecurity)
    }

    @Test
    fun equalsWithIdenticalFields() {
        // execute & validate
        assertThat(same).isEqualTo(fixture)
        assertThat(same).isNotSameAs(fixture)
    }

    @Test
    fun equalsReturnsFalseWhenSecurityOrSignalDiffers() {
        // execute & validate
        assertThat(other).isNotEqualTo(fixture)
        val differentSignal =
            fixture.copy(
                wiFiSignal = WiFiSignal(frequency, frequency, WiFiWidth.MHZ_20, level - 10),
            )
        assertThat(differentSignal).isNotEqualTo(fixture)
    }

    @Test
    fun equalsWithSelf() {
        // execute & validate
        assertThat(fixture).isEqualTo(fixture)
    }

    @Test
    fun equalsWithNull() {
        // execute & validate
        assertThat(fixture.equals(null)).isFalse()
    }

    @Test
    fun equalsWithDifferentClass() {
        // execute & validate
        assertThat(fixture.equals("not a WiFiDetail")).isFalse()
    }

    @Test
    fun equalsWithDifferentIdentifier() {
        // setup
        val different =
            WiFiDetail(
                WiFiIdentifier("otherSSID", "otherBSSID"),
                wiFiSecurity,
                wiFiSignal,
                wiFiAdditional,
            )
        // execute & validate
        assertThat(fixture).isNotEqualTo(different)
    }

    @Test
    fun hashCodeWithIdenticalFields() {
        // execute & validate
        assertThat(same.hashCode()).isEqualTo(fixture.hashCode())
        assertThat(other.hashCode()).isNotEqualTo(fixture.hashCode())
    }

    @Test
    fun compareTo() {
        // execute & validate
        assertThat(fixture.compareTo(other)).isEqualTo(0)
    }

    @Test
    fun wiFiDetailCopyConstructor() {
        // setup
        val expected = WiFiDetail(wiFiIdentifier, wiFiSecurity, wiFiSignal)
        // execute
        val actual = WiFiDetail(expected, expected.wiFiAdditional)
        // validate
        assertThat(actual).isEqualTo(expected)
        assertThat(actual.wiFiIdentifier).isEqualTo(expected.wiFiIdentifier)
        assertThat(actual.wiFiSecurity).isEqualTo(expected.wiFiSecurity)
        assertThat(actual.wiFiSecurity.security).isEqualTo(expected.wiFiSecurity.security)
        assertThat(actual.wiFiSecurity.securities).isEqualTo(expected.wiFiSecurity.securities)
        assertThat(actual.wiFiAdditional).isEqualTo(expected.wiFiAdditional)
        assertThat(actual.wiFiSignal).isEqualTo(expected.wiFiSignal)
    }

    @Test
    fun noChildrenReturnsTrueWhenChildrenIsEmpty() {
        val detail = WiFiDetail(wiFiIdentifier, wiFiSecurity, wiFiSignal, wiFiAdditional, listOf())
        assertThat(detail.noChildren).isTrue()
        assertThat(detail.hasChildren).isFalse()
    }

    @Test
    fun noChildrenReturnsFalseWhenChildrenIsNotEmpty() {
        val child = WiFiDetail(WiFiIdentifier("childSSID", "childBSSID"), wiFiSecurity, wiFiSignal, wiFiAdditional)
        val detail = WiFiDetail(wiFiIdentifier, wiFiSecurity, wiFiSignal, wiFiAdditional, listOf(child))
        assertThat(detail.noChildren).isFalse()
        assertThat(detail.hasChildren).isTrue()
    }

    @Test
    fun wiFiDetailChildrenCopyConstructor() {
        val child = WiFiDetail(WiFiIdentifier("childSSID", "childBSSID"), wiFiSecurity, wiFiSignal, wiFiAdditional)
        val copy = WiFiDetail(fixture, listOf(child))
        assertThat(copy.children).containsExactly(child)
        assertThat(copy.hasChildren).isTrue()
        assertThat(copy.wiFiIdentifier).isEqualTo(fixture.wiFiIdentifier)
    }
}
