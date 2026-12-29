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
package com.vrem.wifianalyzer.compose

import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.vrem.wifianalyzer.export.Export
import com.vrem.wifianalyzer.export.ExportFormat
import com.vrem.wifianalyzer.navigation.NavigationMenu
import com.vrem.wifianalyzer.settings.Settings
import com.vrem.wifianalyzer.settings.SettingsData
import com.vrem.wifianalyzer.wifi.band.WiFiBand
import com.vrem.wifianalyzer.wifi.filter.adapter.FiltersAdapter
import com.vrem.wifianalyzer.wifi.model.ApAliasService
import com.vrem.wifianalyzer.wifi.model.WiFiData
import com.vrem.wifianalyzer.wifi.model.WiFiDetail
import com.vrem.wifianalyzer.wifi.model.WiFiIdentifier
import com.vrem.wifianalyzer.wifi.model.WiFiSignal
import com.vrem.wifianalyzer.wifi.model.WiFiWidth
import com.vrem.wifianalyzer.wifi.scanner.ScannerService
import com.vrem.wifianalyzer.wifi.shizuku.WiFiThrottleManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.assertj.core.api.Assertions.assertThat
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.kotlin.any
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.eq
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.verifyNoMoreInteractions
import org.mockito.kotlin.whenever
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [Build.VERSION_CODES.BAKLAVA])
class MainViewModelTest {
    private val settings: Settings = mock()
    private val scannerService: ScannerService = mock()
    private val apAliasService: ApAliasService = mock()
    private val filtersAdapter: FiltersAdapter = mock()
    private val export: Export = mock()
    private val wiFiThrottleManager: WiFiThrottleManager = mock()
    private val settingsDataFlow = MutableStateFlow(SettingsData())
    private val runningFlow = MutableStateFlow(false)
    private lateinit var fixture: MainViewModel

    @Before
    fun setUp() {
        whenever(settings.settingsData).thenReturn(settingsDataFlow)
        whenever(scannerService.runningFlow).thenReturn(runningFlow)
        fixture =
            MainViewModel(
                settings = settings,
                scannerService = scannerService,
                apAliasService = apAliasService,
                filtersAdapter = filtersAdapter,
                export = export,
                wiFiThrottleManager = wiFiThrottleManager,
            )
    }

    @After
    fun tearDown() {
        verify(settings).settingsData
        verify(scannerService).runningFlow
        verifyNoMoreInteractions(settings)
        verifyNoMoreInteractions(scannerService)
        verifyNoMoreInteractions(apAliasService)
        verifyNoMoreInteractions(filtersAdapter)
        verifyNoMoreInteractions(export)
        verifyNoMoreInteractions(wiFiThrottleManager)
    }

    @Test
    fun shouldExposeSettingsDataFlow() {
        assertThat(fixture.settingsData).isEqualTo(settingsDataFlow)
    }

    @Test
    fun shouldExposeIsScanningFlow() {
        assertThat(fixture.isScanning).isEqualTo(runningFlow)
    }

    @Test
    fun shouldExposeSettingsAndFiltersAdapter() {
        assertThat(fixture.settings).isEqualTo(settings)
        assertThat(fixture.filtersAdapter).isEqualTo(filtersAdapter)
    }

    @Test
    fun shouldToggleScanning() {
        // execute
        fixture.toggleScanning()

        // verify
        verify(scannerService).toggle()
    }

    @Test
    fun shouldUpdateScan() {
        // execute
        fixture.updateScan()

        // verify
        verify(scannerService).update()
    }

    @Test
    fun shouldSelectWiFiBand() {
        // execute
        fixture.selectWiFiBand(WiFiBand.GHZ5)

        // verify
        verify(settings).wiFiBand(WiFiBand.GHZ5)
    }

    @Test
    fun shouldSaveSelectedMenuWhenMainNavigation() {
        // execute
        fixture.saveSelectedMenu(NavigationMenu.CHANNEL_GRAPH)

        // verify
        verify(settings).saveSelectedMenu(NavigationMenu.CHANNEL_GRAPH)
    }

    @Test
    fun shouldNotSaveSelectedMenuWhenNotMainNavigation() {
        // execute
        fixture.saveSelectedMenu(NavigationMenu.SETTINGS)

        // verify
        verify(settings, never()).saveSelectedMenu(any())
    }

    @Test
    fun shouldReturnExportFilename() {
        // arrange
        val context = ApplicationProvider.getApplicationContext<Context>()
        doReturn("wifi.csv").whenever(export).filename(eq(context), eq(ExportFormat.CSV), any())

        // execute
        val actual = fixture.exportFilename(context, ExportFormat.CSV)

        // verify
        assertThat(actual).isEqualTo("wifi.csv")
        verify(export).filename(eq(context), eq(ExportFormat.CSV), any())
    }

    @Test
    fun shouldSaveAliasAndUpdateScanner() {
        // arrange
        val bssid = "00:11:22:33:44:55"
        val alias = "My Router"

        // execute
        fixture.saveAlias(bssid, alias)

        // verify
        verify(apAliasService).saveAlias(bssid, alias)
        verify(scannerService).update()
    }

    @Test
    fun shouldRemoveAliasAndUpdateScanner() {
        // arrange
        val bssid = "00:11:22:33:44:55"

        // execute
        fixture.removeAlias(bssid)

        // verify
        verify(apAliasService).removeAlias(bssid)
        verify(scannerService).update()
    }

    @Test
    fun shouldExportIntentWhenNoData() {
        // arrange
        val context = ApplicationProvider.getApplicationContext<Context>()
        doReturn(WiFiData.EMPTY).whenever(scannerService).wiFiData()

        // execute
        val actual = fixture.exportIntent(context)

        // verify
        assertThat(actual).isNull()
        verify(scannerService).wiFiData()
        verify(
            export,
            never(),
        ).export(
            any<Context>(),
            any<List<WiFiDetail>>(),
            any<com.vrem.wifianalyzer.export.ExportFormat>(),
            any<java.util.Date>(),
        )
    }

    @Test
    fun shouldExportIntentWhenDataAvailable() {
        // arrange
        val context = ApplicationProvider.getApplicationContext<Context>()
        val wiFiDetail =
            WiFiDetail(
                wiFiIdentifier = WiFiIdentifier("SSID", "00:11:22:33:44:55"),
                wiFiSignal = WiFiSignal(2412, 2412, WiFiWidth.MHZ_20, -50),
            )
        val wiFiData = WiFiData(listOf(wiFiDetail), com.vrem.wifianalyzer.wifi.model.WiFiConnection.EMPTY)
        val intent: Intent = mock()
        doReturn(wiFiData).whenever(scannerService).wiFiData()
        doReturn(
            intent,
        ).whenever(
            export,
        ).export(
            org.mockito.kotlin.eq(context),
            org.mockito.kotlin.eq(wiFiData.wiFiDetails),
            org.mockito.kotlin.eq(com.vrem.wifianalyzer.export.ExportFormat.CSV),
            any<java.util.Date>(),
        )

        // execute
        val actual = fixture.exportIntent(context)

        // verify
        assertThat(actual).isEqualTo(intent)
        verify(scannerService).wiFiData()
        verify(
            export,
        ).export(
            org.mockito.kotlin.eq(context),
            org.mockito.kotlin.eq(wiFiData.wiFiDetails),
            org.mockito.kotlin.eq(com.vrem.wifianalyzer.export.ExportFormat.CSV),
            any<java.util.Date>(),
        )
    }

    @Test
    fun shouldSaveExportToFileWhenNoDataReturnsFalse() =
        runTest {
            // arrange
            val context = ApplicationProvider.getApplicationContext<Context>()
            val uri = android.net.Uri.parse("content://test/file.csv")
            doReturn(WiFiData.EMPTY).whenever(scannerService).wiFiData()
            doReturn(false).whenever(export).saveToUri(
                context,
                uri,
                emptyList(),
                ExportFormat.CSV,
            )

            // execute
            val actual = fixture.saveExportToFile(context, uri, ExportFormat.CSV)

            // verify
            assertThat(actual).isFalse()
            verify(scannerService).wiFiData()
            verify(export).saveToUri(context, uri, emptyList(), ExportFormat.CSV)
        }

    @Test
    fun shouldSaveExportToFileSuccessfully() =
        runTest {
            // arrange
            val context = ApplicationProvider.getApplicationContext<Context>()
            val uri = android.net.Uri.parse("content://test/file.csv")
            val wiFiDetail =
                WiFiDetail(
                    wiFiIdentifier = WiFiIdentifier("SSID", "00:11:22:33:44:55"),
                    wiFiSignal = WiFiSignal(2412, 2412, WiFiWidth.MHZ_20, -50),
                )
            val wiFiData = WiFiData(listOf(wiFiDetail), com.vrem.wifianalyzer.wifi.model.WiFiConnection.EMPTY)
            doReturn(wiFiData).whenever(scannerService).wiFiData()
            doReturn(true).whenever(export).saveToUri(
                context,
                uri,
                wiFiData.wiFiDetails,
                ExportFormat.CSV,
            )

            // execute
            val actual = fixture.saveExportToFile(context, uri, ExportFormat.CSV)

            // verify
            assertThat(actual).isTrue()
            verify(scannerService).wiFiData()
            verify(export).saveToUri(context, uri, wiFiData.wiFiDetails, ExportFormat.CSV)
        }
}
