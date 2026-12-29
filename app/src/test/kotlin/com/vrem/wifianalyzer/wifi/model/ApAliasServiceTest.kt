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

import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import com.vrem.util.EMPTY
import com.vrem.wifianalyzer.settings.SettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.assertj.core.api.Assertions.assertThat
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.junit.MockitoJUnitRunner
import org.mockito.kotlin.verify
import org.mockito.kotlin.verifyNoMoreInteractions
import org.mockito.kotlin.whenever

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(MockitoJUnitRunner::class)
class ApAliasServiceTest {
    @Mock
    private lateinit var settingsRepository: SettingsRepository

    private val testDispatcher = StandardTestDispatcher()
    private val testScope = TestScope(testDispatcher)
    private val preferencesFlow = MutableStateFlow<Preferences>(emptyPreferences())
    private lateinit var fixture: ApAliasService

    private val bssid = "00:11:22:33:44:55"
    private val key = "00:11:22:33:44:55"
    private val alias = "Living Room"

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        whenever(settingsRepository.preferencesFlow).thenReturn(preferencesFlow)
        fixture = ApAliasService(settingsRepository, testScope)
        testScope.advanceUntilIdle()
    }

    @After
    fun tearDown() {
        verify(settingsRepository).preferencesFlow
        verifyNoMoreInteractions(settingsRepository)
        Dispatchers.resetMain()
    }

    @Test
    fun getAliasWithBlankBssidReturnsEmpty() {
        val result = fixture.getAlias("   ")

        assertThat(result).isEqualTo(String.EMPTY)
    }

    @Test
    fun getAliasIsCaseInsensitive() =
        runTest(testDispatcher) {
            fixture.saveAlias("aa:bb:cc:dd:ee:ff", alias)
            testScheduler.advanceUntilIdle()

            assertThat(fixture.getAlias("AA:BB:CC:DD:EE:FF")).isEqualTo(alias)
            verify(settingsRepository).saveAlias("AA:BB:CC:DD:EE:FF", alias)
        }

    @Test
    fun loadsAliasesFromPreferencesFlowAndIgnoresOtherKeysAndNonStrings() {
        preferencesFlow.value =
            mutablePreferencesOf(
                stringPreferencesKey("ap_alias_AA:BB:CC:DD:EE:01") to "Office",
                booleanPreferencesKey("ap_alias_AA:BB:CC:DD:EE:02") to true,
                stringPreferencesKey("other_key") to "Ignored",
            )
        testScope.advanceUntilIdle()

        assertThat(fixture.getAlias("aa:bb:cc:dd:ee:01")).isEqualTo("Office")
        assertThat(fixture.getAlias("aa:bb:cc:dd:ee:02")).isEmpty()
    }

    @Test
    fun preferencesFlowUpdateReplacesStaleAliases() {
        preferencesFlow.value =
            mutablePreferencesOf(
                stringPreferencesKey("ap_alias_AA:BB:CC:DD:EE:01") to "Old",
            )
        testScope.advanceUntilIdle()
        assertThat(fixture.getAlias("AA:BB:CC:DD:EE:01")).isEqualTo("Old")

        preferencesFlow.value =
            mutablePreferencesOf(
                stringPreferencesKey("ap_alias_AA:BB:CC:DD:EE:02") to "New",
            )
        testScope.advanceUntilIdle()

        assertThat(fixture.getAlias("AA:BB:CC:DD:EE:01")).isEmpty()
        assertThat(fixture.getAlias("AA:BB:CC:DD:EE:02")).isEqualTo("New")
    }

    @Test
    fun saveAliasWithBlankBssidDoesNothing() =
        runTest(testDispatcher) {
            fixture.saveAlias("   ", alias)
            testScheduler.advanceUntilIdle()
        }

    @Test
    fun saveAliasAndGetAlias() =
        runTest(testDispatcher) {
            fixture.saveAlias(bssid, "  $alias  ")
            testScheduler.advanceUntilIdle()

            val result = fixture.getAlias(bssid)

            assertThat(result).isEqualTo(alias)
            verify(settingsRepository).saveAlias(key, alias)
        }

    @Test
    fun saveAliasRemovesAliasWhenEmpty() =
        runTest(testDispatcher) {
            fixture.saveAlias(bssid, "   ")
            testScheduler.advanceUntilIdle()

            verify(settingsRepository).saveAlias(key, "")
        }

    @Test
    fun removeAliasWithBlankBssidDoesNothing() =
        runTest(testDispatcher) {
            fixture.removeAlias("")
            testScheduler.advanceUntilIdle()
        }

    @Test
    fun removeAliasRemovesFromRepository() =
        runTest(testDispatcher) {
            fixture.saveAlias(bssid, alias)
            testScheduler.advanceUntilIdle()
            fixture.removeAlias(bssid)
            testScheduler.advanceUntilIdle()

            assertThat(fixture.getAlias(bssid)).isEmpty()
            verify(settingsRepository).saveAlias(key, alias)
            verify(settingsRepository).saveAlias(key, "")
        }
}
