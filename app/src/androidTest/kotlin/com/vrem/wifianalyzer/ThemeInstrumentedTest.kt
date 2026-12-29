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

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo

class ThemeInstrumentedTest(
    private val composeTestRule: ComposeContentTestRule,
) : Runnable {
    override fun run() {
        composeTestRule.selectDrawerItem("Settings")
        listOf("Dark", "Light", "Black", "System").forEach { themeName ->
            composeTestRule
                .onNode(hasText("Theme") and hasClickAction())
                .performScrollTo()
                .performClick()
            composeTestRule.waitForIdle()
            composeTestRule
                .onNode(hasText(themeName) and hasAnyAncestor(isDialog()))
                .assertIsDisplayed()
                .performClick()
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithText(themeName).assertIsDisplayed()
        }
        composeTestRule.returnToHome()
    }
}
