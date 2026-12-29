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
package com.vrem.wifianalyzer

import android.Manifest
import android.os.Build
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.LargeTest
import androidx.test.rule.GrantPermissionRule
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@LargeTest
@RunWith(AndroidJUnit4::class)
class MainInstrumentedTest {
    @get:Rule(order = 0)
    val grantPermissionRule: GrantPermissionRule =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            GrantPermissionRule.grant(
                Manifest.permission.ACCESS_COARSE_LOCATION,
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_WIFI_STATE,
                Manifest.permission.CHANGE_WIFI_STATE,
                Manifest.permission.NEARBY_WIFI_DEVICES,
            )
        } else {
            GrantPermissionRule.grant(
                Manifest.permission.ACCESS_COARSE_LOCATION,
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_WIFI_STATE,
                Manifest.permission.CHANGE_WIFI_STATE,
            )
        }

    @get:Rule(order = 1)
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun setUp() {
        composeTestRule.returnToHome()
        composeTestRule.resetFilters()
        composeTestRule.resetScannerState()
    }

    @Test
    fun navigation() {
        NavigationInstrumentedTest(composeTestRule).run()
    }

    @Test
    fun scanner() {
        ScannerInstrumentedTest(composeTestRule).run()
    }

    @Test
    fun filter() {
        FilterInstrumentedTest(composeTestRule).run()
    }

    @Test
    fun accessPoints() {
        AccessPointsInstrumentedTest(composeTestRule).run()
    }

    @Test
    fun channelRating() {
        ChannelRatingInstrumentedTest(composeTestRule).run()
    }

    @Test
    fun channelGraph() {
        ChannelGraphInstrumentedTest(composeTestRule).run()
    }

    @Test
    fun timeGraph() {
        TimeGraphInstrumentedTest(composeTestRule).run()
    }

    @Test
    fun connection() {
        ConnectionInstrumentedTest(composeTestRule).run()
    }

    @Test
    fun vendor() {
        VendorInstrumentedTest(composeTestRule).run()
    }

    @Test
    fun channelAvailable() {
        ChannelAvailableInstrumentedTest(composeTestRule).run()
    }

    @Test
    fun settings() {
        SettingsInstrumentedTest(composeTestRule).run()
    }

    @Test
    fun theme() {
        ThemeInstrumentedTest(composeTestRule).run()
    }
}
