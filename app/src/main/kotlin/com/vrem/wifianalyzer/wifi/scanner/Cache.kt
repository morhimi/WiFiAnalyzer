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

import android.net.wifi.ScanResult
import android.net.wifi.WifiInfo
import com.vrem.util.EMPTY
import com.vrem.util.ssid
import com.vrem.wifianalyzer.settings.Settings

internal class CacheResult(
    val scanResult: ScanResult,
    val average: Int,
)

internal data class CacheKey(
    val bssid: String,
    val ssid: String,
)

internal class Cache(
    private val settings: Settings,
) {
    private val scanResults: ArrayDeque<List<ScanResult>> = ArrayDeque(MAXIMUM)

    @Volatile
    var wifiInfo: WifiInfo? = null

    @Volatile
    var wiFiIpAddress: String = String.EMPTY

    @Synchronized
    fun scanResults(): List<CacheResult> =
        combineCache()
            .groupingBy { CacheKey(it.BSSID, it.ssid()) }
            .aggregate { _, accumulator: CacheResult?, element, first ->
                CacheResult(element, calculate(first, element, accumulator))
            }.values
            .toList()

    @Synchronized
    fun add(scanResults: List<ScanResult>) {
        val size = size()
        while (this.scanResults.size >= size) {
            this.scanResults.removeLastOrNull()
        }
        val validScanResults = scanResults.filter { it.level < 0 }
        this.scanResults.addFirst(validScanResults)
    }

    @Synchronized
    fun first(): List<ScanResult> = scanResults.first()

    @Synchronized
    fun last(): List<ScanResult> = scanResults.last()

    fun size(): Int =
        if (settings.cacheOff()) {
            MINIMUM
        } else {
            with(settings.scanSpeed()) {
                when {
                    this < 2 -> MAXIMUM
                    this < 5 -> MAXIMUM - 1
                    this < 10 -> MAXIMUM - 2
                    else -> MINIMUM
                }
            }
        }

    private fun calculate(
        first: Boolean,
        element: ScanResult,
        accumulator: CacheResult?,
    ): Int {
        val average: Int = if (first) element.level else (accumulator!!.average + element.level) / DENOMINATOR
        return average.coerceIn(LEVEL_MINIMUM, LEVEL_MAXIMUM)
    }

    private fun combineCache(): List<ScanResult> = scanResults.flatten().sortedWith(comparator())

    private fun comparator(): Comparator<ScanResult> =
        compareBy<ScanResult> {
            it.BSSID
        }.thenBy { it.ssid() }.thenBy { it.level }

    companion object {
        private const val MINIMUM: Int = 1
        private const val MAXIMUM: Int = 4
        private const val LEVEL_MINIMUM: Int = -100
        private const val LEVEL_MAXIMUM: Int = -1
        private const val DENOMINATOR: Int = 2
    }
}
