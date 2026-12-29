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
import android.net.Uri
import androidx.lifecycle.ViewModel
import com.vrem.wifianalyzer.export.Export
import com.vrem.wifianalyzer.export.ExportFormat
import com.vrem.wifianalyzer.navigation.MAIN_NAVIGATION
import com.vrem.wifianalyzer.navigation.NavigationMenu
import com.vrem.wifianalyzer.settings.Settings
import com.vrem.wifianalyzer.settings.SettingsData
import com.vrem.wifianalyzer.wifi.band.WiFiBand
import com.vrem.wifianalyzer.wifi.filter.adapter.FiltersAdapter
import com.vrem.wifianalyzer.wifi.model.ApAliasService
import com.vrem.wifianalyzer.wifi.scanner.ScannerService
import com.vrem.wifianalyzer.wifi.shizuku.WiFiThrottleManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class MainViewModel
    @Inject
    constructor(
        val settings: Settings,
        val scannerService: ScannerService,
        val apAliasService: ApAliasService,
        val filtersAdapter: FiltersAdapter,
        val export: Export,
        val wiFiThrottleManager: WiFiThrottleManager,
    ) : ViewModel() {
        val settingsData: StateFlow<SettingsData> = settings.settingsData
        val isScanning: StateFlow<Boolean> = scannerService.runningFlow

        fun toggleScanning() {
            scannerService.toggle()
        }

        fun updateScan() {
            scannerService.update()
        }

        fun selectWiFiBand(wiFiBand: WiFiBand) {
            settings.wiFiBand(wiFiBand)
        }

        fun saveSelectedMenu(navigationMenu: NavigationMenu) {
            if (MAIN_NAVIGATION.contains(navigationMenu)) {
                settings.saveSelectedMenu(navigationMenu)
            }
        }

        fun saveAlias(
            bssid: String,
            alias: String,
        ) {
            apAliasService.saveAlias(bssid, alias)
            scannerService.update()
        }

        fun removeAlias(bssid: String) {
            apAliasService.removeAlias(bssid)
            scannerService.update()
        }

        fun exportFilename(
            context: Context,
            format: ExportFormat,
        ): String = export.filename(context, format)

        fun exportIntent(
            context: Context,
            format: ExportFormat = ExportFormat.CSV,
        ): Intent? {
            val wiFiDetails = scannerService.wiFiData().wiFiDetails
            if (wiFiDetails.isEmpty()) return null
            return export.export(context, wiFiDetails, format)
        }

        suspend fun saveExportToFile(
            context: Context,
            uri: Uri,
            format: ExportFormat,
        ): Boolean {
            val wiFiDetails = scannerService.wiFiData().wiFiDetails
            return withContext(Dispatchers.IO) {
                export.saveToUri(context, uri, wiFiDetails, format)
            }
        }
    }
