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

import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick

internal const val WAIT_TIMEOUT_MS = 10_000L

internal fun ComposeContentTestRule.waitForComposeRoot() {
    waitUntil(WAIT_TIMEOUT_MS) {
        runCatching {
            onAllNodesWithContentDescription("Open navigation drawer").fetchSemanticsNodes().isNotEmpty() ||
                onAllNodesWithText("Location Permission Required").fetchSemanticsNodes().isNotEmpty()
        }.getOrDefault(false)
    }
}

internal fun ComposeContentTestRule.openDrawer() {
    waitForComposeRoot()
    onNodeWithContentDescription("Open navigation drawer").performClick()
    waitForIdle()
}

internal fun ComposeContentTestRule.selectDrawerItem(label: String) {
    openDrawer()
    waitUntil(WAIT_TIMEOUT_MS) {
        runCatching {
            onAllNodesWithText(label).fetchSemanticsNodes().isNotEmpty()
        }.getOrDefault(false)
    }
    onAllNodesWithText(label).onLast().performClick()
    waitForIdle()
}

internal fun ComposeContentTestRule.selectBottomNav(label: String) {
    waitForComposeRoot()
    onAllNodes(hasText(label) and hasClickAction()).onFirst().performClick()
    waitForIdle()
}

internal fun ComposeContentTestRule.returnToHome() {
    waitForComposeRoot()
    dismissPermissionRationaleIfShown()
    selectBottomNav("Access Points")
}

internal fun ComposeContentTestRule.dismissPermissionRationaleIfShown() {
    if (runCatching {
            onAllNodesWithText("Location Permission Required").fetchSemanticsNodes().isNotEmpty()
        }.getOrDefault(false)
    ) {
        val okNodes = onAllNodesWithText("OK").fetchSemanticsNodes()
        if (okNodes.isNotEmpty()) {
            onAllNodesWithText("OK").onFirst().performClick()
            waitForIdle()
        }
    }
}

internal fun ComposeContentTestRule.resetFilters() {
    waitForComposeRoot()
    val filterButtons = onAllNodesWithContentDescription("Filter").fetchSemanticsNodes()
    if (filterButtons.isNotEmpty()) {
        onAllNodesWithContentDescription("Filter").onFirst().performClick()
        waitForIdle()
        if (onAllNodesWithText("Reset").fetchSemanticsNodes().isNotEmpty()) {
            onNodeWithText("Reset").performClick()
            waitForIdle()
        }
        if (onAllNodesWithText("Apply").fetchSemanticsNodes().isNotEmpty()) {
            onNodeWithText("Apply").performClick()
            waitForIdle()
        } else if (onAllNodesWithText("Close").fetchSemanticsNodes().isNotEmpty()) {
            onNodeWithText("Close").performClick()
            waitForIdle()
        }
    }
}

internal fun ComposeContentTestRule.resetScannerState() {
    waitForComposeRoot()
    val playNodes = onAllNodesWithContentDescription("Play").fetchSemanticsNodes()
    if (playNodes.isNotEmpty()) {
        onAllNodesWithContentDescription("Play").onFirst().performClick()
        waitForIdle()
    }
}
