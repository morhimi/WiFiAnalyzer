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
package com.vrem.wifianalyzer.compose

import android.os.Build
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.core.view.WindowCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.assertj.core.api.Assertions.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [Build.VERSION_CODES.BAKLAVA])
class SystemBarsTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    @Config(qualifiers = "notnight")
    fun darkThemeUsesLightIconsWhenSystemIsLight() {
        composeTestRule.setContent { SystemBarsEffect(darkTheme = true) }

        assertDarkIcons(false)
    }

    @Test
    @Config(qualifiers = "night")
    fun lightThemeUsesDarkIconsWhenSystemIsDark() {
        composeTestRule.setContent { SystemBarsEffect(darkTheme = false) }

        assertDarkIcons(true)
    }

    @Test
    fun iconsFollowThemeChange() {
        var darkTheme by mutableStateOf(true)
        composeTestRule.setContent { SystemBarsEffect(darkTheme = darkTheme) }
        assertDarkIcons(false)

        darkTheme = false

        assertDarkIcons(true)
    }

    private fun assertDarkIcons(expected: Boolean) {
        composeTestRule.runOnIdle {
            val window = composeTestRule.activity.window
            val controller = WindowCompat.getInsetsController(window, window.decorView)
            assertThat(controller.isAppearanceLightStatusBars).isEqualTo(expected)
            assertThat(controller.isAppearanceLightNavigationBars).isEqualTo(expected)
        }
    }
}
