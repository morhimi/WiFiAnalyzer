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
package com.vrem.wifianalyzer.settings

import android.os.Build
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.vrem.wifianalyzer.compose.WiFiAnalyzerTheme
import com.vrem.wifianalyzer.wifi.shizuku.PrivilegeProvider
import com.vrem.wifianalyzer.wifi.shizuku.ThrottleState
import com.vrem.wifianalyzer.wifi.shizuku.ThrottleStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [Build.VERSION_CODES.BAKLAVA])
class SettingsScreenTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private val settingsRepository: SettingsRepository = mock()
    private val settingsDataFlow = MutableStateFlow(SettingsData())
    private lateinit var settings: Settings

    @Before
    fun setUp() {
        whenever(settingsRepository.settingsData).thenReturn(settingsDataFlow)
        settings = Settings(settingsRepository)
    }

    @Test
    fun displaysAllCategoriesAndSettings() {
        composeTestRule.setContent {
            WiFiAnalyzerTheme {
                SettingsScreen(settings = settings)
            }
        }

        composeTestRule.onNode(hasText("Scan Interval") and hasClickAction()).assertExists()
        composeTestRule.onNode(hasText("Sort Access Points By") and hasClickAction()).assertExists()
        composeTestRule.onNode(hasText("Group Access Points By") and hasClickAction()).assertExists()
        composeTestRule.onNode(hasText("Connection Display") and hasClickAction()).assertExists()
        composeTestRule.onNode(hasText("Access Point Display") and hasClickAction()).assertExists()
        composeTestRule.onNode(hasText("Graph Maximum Signal Strength") and hasClickAction()).assertExists()
        composeTestRule.onNode(hasText("Theme") and hasClickAction()).assertExists()
        composeTestRule.onNode(hasText("Dynamic color") and hasClickAction()).assertExists()
        composeTestRule.onNode(hasText("Keep screen on") and hasClickAction()).assertExists()
        composeTestRule.onNode(hasText("Country") and hasClickAction()).assertExists()
        composeTestRule.onNode(hasText("Language") and hasClickAction()).assertExists()
        composeTestRule.onNode(hasText("Reset") and hasClickAction()).assertExists()
        composeTestRule.onNode(hasText("Cache off") and hasClickAction()).assertExists()
    }

    @Test
    fun clickingScanSpeedOpensDialog() {
        composeTestRule.setContent {
            WiFiAnalyzerTheme {
                SettingsScreen(settings = settings)
            }
        }

        composeTestRule.onNode(hasText("Scan Interval") and hasClickAction()).performClick()
        composeTestRule.onNodeWithText("10 seconds").assertExists()
    }

    @Test
    fun clickingCountryOpensDialogWithSearchPlaceholder() {
        composeTestRule.setContent {
            WiFiAnalyzerTheme {
                SettingsScreen(settings = settings)
            }
        }

        composeTestRule
            .onNode(hasText("Country") and hasClickAction())
            .performScrollTo()
            .performClick()

        composeTestRule.onNodeWithText("Search").assertExists()
    }

    @Test
    fun clickingResetOpensConfirmationDialogAndTriggersReset() =
        runTest {
            composeTestRule.setContent {
                WiFiAnalyzerTheme {
                    SettingsScreen(settings = settings)
                }
            }

            composeTestRule
                .onNode(hasText("Reset") and hasClickAction())
                .performScrollTo()
                .performClick()
            composeTestRule.waitForIdle()
            composeTestRule
                .onNode(hasText("Your access point names are kept.", substring = true) and hasAnyAncestor(isDialog()))
                .assertExists()
            composeTestRule
                .onNode(hasText("Reset") and hasClickAction() and hasAnyAncestor(isDialog()))
                .performClick()
            composeTestRule.waitForIdle()

            verify(settingsRepository).resetToDefaults()
        }

    @Test
    fun clickingDynamicColorTogglesSetting() =
        runTest {
            composeTestRule.setContent {
                WiFiAnalyzerTheme {
                    SettingsScreen(settings = settings)
                }
            }

            composeTestRule
                .onNode(hasText("Dynamic color") and hasClickAction())
                .performScrollTo()
                .performClick()
            composeTestRule.waitForIdle()

            verify(settingsRepository).updateDynamicColor(false)
        }

    @Test
    fun privilegeStatusIndicatorDisplaysActiveSheveryState() {
        composeTestRule.setContent {
            WiFiAnalyzerTheme {
                PrivilegeStatusIndicator(
                    status =
                        ThrottleStatus(
                            state = ThrottleState.ACTIVE,
                            provider = PrivilegeProvider.SHEVERY,
                            systemThrottleEnabled = false,
                            verified = true,
                        ),
                    onClick = {},
                )
            }
        }

        composeTestRule.onNodeWithText("Active via Shevery").assertExists()
        composeTestRule.onNodeWithText("Verified: system scan throttling is disabled").assertExists()
    }

    @Test
    fun privilegeStatusIndicatorDisplaysPermissionRequiredAndInvokesClick() {
        var clicked = false
        composeTestRule.setContent {
            WiFiAnalyzerTheme {
                PrivilegeStatusIndicator(
                    status =
                        ThrottleStatus(
                            state = ThrottleState.PERMISSION_REQUIRED,
                            provider = PrivilegeProvider.SHIZUKU,
                        ),
                    onClick = { clicked = true },
                )
            }
        }

        composeTestRule.onNodeWithText("Permission required (Shizuku)").assertExists()
        composeTestRule.onNodeWithText("Tap to grant permission").performClick()
        assert(clicked)
    }

    @Test
    fun privilegeStatusIndicatorDisplaysAlreadyDisabledState() {
        composeTestRule.setContent {
            WiFiAnalyzerTheme {
                PrivilegeStatusIndicator(
                    status =
                        ThrottleStatus(
                            state = ThrottleState.ALREADY_DISABLED,
                            provider = PrivilegeProvider.SHEVERY,
                            systemThrottleEnabled = false,
                            verified = true,
                        ),
                    onClick = {},
                )
            }
        }

        composeTestRule.onNodeWithText("Granted via Shevery (Already off)").assertExists()
        composeTestRule.onNodeWithText("System scan throttling is already disabled").assertExists()
    }

    @Test
    fun privilegeStatusIndicatorDisplaysReadyState() {
        composeTestRule.setContent {
            WiFiAnalyzerTheme {
                PrivilegeStatusIndicator(
                    status =
                        ThrottleStatus(
                            state = ThrottleState.READY,
                            provider = PrivilegeProvider.SHIZUKU,
                            systemThrottleEnabled = true,
                            verified = false,
                        ),
                    onClick = {},
                )
            }
        }

        composeTestRule.onNodeWithText("Permission granted via Shizuku").assertExists()
        composeTestRule.onNodeWithText("Ready — enable the toggle above to lift throttling").assertExists()
    }

    @Test
    fun privilegeStatusIndicatorDisplaysFailedStillEnabledAndErrorVariants() {
        composeTestRule.setContent {
            WiFiAnalyzerTheme {
                PrivilegeStatusIndicator(
                    status =
                        ThrottleStatus(
                            state = ThrottleState.FAILED,
                            provider = PrivilegeProvider.NONE,
                            systemThrottleEnabled = true,
                            verified = false,
                        ),
                    onClick = {},
                )
            }
        }

        composeTestRule.onNodeWithText("Verification failed (Shizuku / Shevery)").assertExists()
        composeTestRule
            .onNodeWithText("Command ran, but system throttling is still enabled. Tap to retry.")
            .assertExists()
    }

    @Test
    fun privilegeStatusIndicatorDisplaysFailedCommandErrorVariant() {
        composeTestRule.setContent {
            WiFiAnalyzerTheme {
                PrivilegeStatusIndicator(
                    status =
                        ThrottleStatus(
                            state = ThrottleState.FAILED,
                            provider = PrivilegeProvider.SHEVERY,
                            systemThrottleEnabled = false,
                            verified = false,
                        ),
                    onClick = {},
                )
            }
        }

        composeTestRule.onNodeWithText("Verification failed (Shevery)").assertExists()
        composeTestRule.onNodeWithText("Failed to apply command. Tap to retry.").assertExists()
    }

    @Test
    fun privilegeStatusIndicatorDisplaysUnavailableAndInvokesReconnectClick() {
        var clicked = false
        composeTestRule.setContent {
            WiFiAnalyzerTheme {
                PrivilegeStatusIndicator(
                    status = ThrottleStatus(state = ThrottleState.UNAVAILABLE),
                    onClick = { clicked = true },
                )
            }
        }

        composeTestRule.onNodeWithText("Service not running").assertExists()
        composeTestRule.onNodeWithText("Start Shizuku or Shevery, then tap to recheck").performClick()
        assert(clicked)
    }
}
