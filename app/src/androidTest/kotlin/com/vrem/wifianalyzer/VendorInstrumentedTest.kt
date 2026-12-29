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
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTextInput
import androidx.test.espresso.Espresso.closeSoftKeyboard

class VendorInstrumentedTest(
    private val composeTestRule: ComposeContentTestRule,
) : Runnable {
    override fun run() {
        composeTestRule.selectDrawerItem("Vendors")
        composeTestRule.onNodeWithText("00:0C:41 CISCO").assertIsDisplayed().performTextInput("CISCO")
        closeSoftKeyboard()
        composeTestRule.waitUntil(WAIT_TIMEOUT_MS) {
            composeTestRule
                .onAllNodesWithText("CISCO LINKSYS LLC", substring = true)
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeTestRule.onNodeWithText("CISCO LINKSYS LLC", substring = true).assertIsDisplayed()
        composeTestRule.returnToHome()
    }
}
