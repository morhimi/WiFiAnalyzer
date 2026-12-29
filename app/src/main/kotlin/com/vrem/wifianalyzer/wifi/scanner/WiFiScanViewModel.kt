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
package com.vrem.wifianalyzer.wifi.scanner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vrem.wifianalyzer.permission.PermissionService
import com.vrem.wifianalyzer.settings.Settings
import com.vrem.wifianalyzer.settings.SettingsData
import com.vrem.wifianalyzer.wifi.accesspoint.AccessPointViewType
import com.vrem.wifianalyzer.wifi.accesspoint.ConnectionViewType
import com.vrem.wifianalyzer.wifi.band.WiFiBand
import com.vrem.wifianalyzer.wifi.band.WiFiChannel
import com.vrem.wifianalyzer.wifi.channelgraph.ChannelGraph
import com.vrem.wifianalyzer.wifi.graphutils.GraphAdapter
import com.vrem.wifianalyzer.wifi.manager.WiFiManagerWrapper
import com.vrem.wifianalyzer.wifi.model.ChannelAPCount
import com.vrem.wifianalyzer.wifi.model.ChannelRating
import com.vrem.wifianalyzer.wifi.model.SortBy
import com.vrem.wifianalyzer.wifi.model.WiFiData
import com.vrem.wifianalyzer.wifi.model.WiFiDetail
import com.vrem.wifianalyzer.wifi.predicate.makeAccessPointsPredicate
import com.vrem.wifianalyzer.wifi.predicate.predicate
import com.vrem.wifianalyzer.wifi.timegraph.TimeGraph
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AccessPointsUiState(
    val wiFiData: WiFiData = WiFiData.EMPTY,
    val wiFiDetails: List<WiFiDetail> = emptyList(),
    val viewType: AccessPointViewType = AccessPointViewType.COMPLETE,
    val wiFiBand: WiFiBand = WiFiBand.GHZ2,
    val wiFiBandAvailable: Boolean = true,
    val scanThrottleEnabled: Boolean = false,
    val permissionEnabled: Boolean = false,
    val isScanning: Boolean = false,
    val isRefreshing: Boolean = false,
    val connectionViewType: ConnectionViewType = ConnectionViewType.COMPACT,
)

data class ChannelRatingUiState(
    val wiFiData: WiFiData = WiFiData.EMPTY,
    val wiFiBand: WiFiBand = WiFiBand.GHZ2,
    val wiFiChannels: List<WiFiChannel> = emptyList(),
    val bestChannels: List<ChannelAPCount> = emptyList(),
    val channelRating: ChannelRating = ChannelRating(),
    val wiFiBandAvailable: Boolean = true,
    val scanThrottleEnabled: Boolean = false,
    val permissionEnabled: Boolean = false,
    val isScanning: Boolean = false,
    val isRefreshing: Boolean = false,
    val connectionViewType: ConnectionViewType = ConnectionViewType.COMPACT,
)

@HiltViewModel
class WiFiScanViewModel(
    val scannerService: ScannerService,
    val settings: Settings,
    private val wiFiManagerWrapper: WiFiManagerWrapper,
    private val permissionService: PermissionService,
    channelGraphAdapterFactory: ((List<WiFiDetail>) -> Unit) -> GraphAdapter,
    timeGraphAdapterFactory: ((List<WiFiDetail>) -> Unit) -> GraphAdapter,
) : ViewModel() {
    @Inject
    constructor(
        scannerService: ScannerService,
        settings: Settings,
        wiFiManagerWrapper: WiFiManagerWrapper,
        permissionService: PermissionService,
    ) : this(
        scannerService = scannerService,
        settings = settings,
        wiFiManagerWrapper = wiFiManagerWrapper,
        permissionService = permissionService,
        channelGraphAdapterFactory = { onShow ->
            GraphAdapter(WiFiBand.entries.map { ChannelGraph(it, onShowWiFiDetails = onShow) })
        },
        timeGraphAdapterFactory = { onShow ->
            GraphAdapter(WiFiBand.entries.map { TimeGraph(it, onShowWiFiDetails = onShow) })
        },
    )

    private var onShowChannelGraphDetails: (List<WiFiDetail>) -> Unit = {}
    private var onShowTimeGraphDetails: (List<WiFiDetail>) -> Unit = {}

    val channelGraphAdapter: GraphAdapter =
        channelGraphAdapterFactory { details -> onShowChannelGraphDetails(details) }

    val timeGraphAdapter: GraphAdapter =
        timeGraphAdapterFactory { details -> onShowTimeGraphDetails(details) }

    fun setOnShowChannelGraphDetails(listener: (List<WiFiDetail>) -> Unit) {
        onShowChannelGraphDetails = listener
    }

    fun setOnShowTimeGraphDetails(listener: (List<WiFiDetail>) -> Unit) {
        onShowTimeGraphDetails = listener
    }

    public override fun onCleared() {
        super.onCleared()
        channelGraphAdapter.destroy()
        timeGraphAdapter.destroy()
    }

    val wiFiData: StateFlow<WiFiData> = scannerService.wiFiDataFlow
    val isScanning: StateFlow<Boolean> = scannerService.runningFlow
    val settingsData: StateFlow<SettingsData> = settings.settingsData

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    val isScanThrottleEnabled: Boolean
        get() = wiFiManagerWrapper.isScanThrottleEnabled()

    val isPermissionEnabled: Boolean
        get() = permissionService.enabled()

    fun isBandAvailable(band: WiFiBand): Boolean = band.available(wiFiManagerWrapper)

    val accessPointsUiState: StateFlow<AccessPointsUiState> =
        combine(
            wiFiData,
            settingsData,
            isScanning,
            isRefreshing,
        ) { wiFiData, settingsData, isScanning, isRefreshing ->
            val wiFiDetails =
                wiFiData.wiFiDetails(
                    makeAccessPointsPredicate(settingsData),
                    settingsData.sortBy,
                    settingsData.groupBy,
                )
            val wiFiBand = settingsData.wiFiBand
            AccessPointsUiState(
                wiFiData = wiFiData,
                wiFiDetails = wiFiDetails,
                viewType = settingsData.accessPointView,
                wiFiBand = wiFiBand,
                wiFiBandAvailable = wiFiBand.available(wiFiManagerWrapper),
                scanThrottleEnabled = wiFiManagerWrapper.isScanThrottleEnabled(),
                permissionEnabled = permissionService.enabled(),
                isScanning = isScanning,
                isRefreshing = isRefreshing,
                connectionViewType = settingsData.connectionViewType,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = AccessPointsUiState(),
        )

    val channelRatingUiState: StateFlow<ChannelRatingUiState> =
        combine(
            wiFiData,
            settingsData,
            isScanning,
            isRefreshing,
        ) { wiFiData, settingsData, isScanning, isRefreshing ->
            val wiFiBand = settingsData.wiFiBand
            val countryCode = settingsData.countryCode
            val channelRating = ChannelRating()
            val wiFiChannels = wiFiBand.wiFiChannels.availableChannels(wiFiBand, countryCode)
            channelRating.wiFiDetails(
                wiFiData.wiFiDetails(
                    wiFiBand.predicate(),
                    SortBy.STRENGTH,
                ),
            )
            val bestChannels = channelRating.bestChannels(wiFiBand, wiFiChannels)

            ChannelRatingUiState(
                wiFiData = wiFiData,
                wiFiBand = wiFiBand,
                wiFiChannels = wiFiChannels,
                bestChannels = bestChannels,
                channelRating = channelRating,
                wiFiBandAvailable = wiFiBand.available(wiFiManagerWrapper),
                scanThrottleEnabled = wiFiManagerWrapper.isScanThrottleEnabled(),
                permissionEnabled = permissionService.enabled(),
                isScanning = isScanning,
                isRefreshing = isRefreshing,
                connectionViewType = settingsData.connectionViewType,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = ChannelRatingUiState(),
        )

    fun update() {
        scannerService.update()
    }

    fun refresh() {
        if (_isRefreshing.value) return
        viewModelScope.launch {
            _isRefreshing.value = true
            try {
                update()
            } finally {
                _isRefreshing.value = false
            }
        }
    }
}
