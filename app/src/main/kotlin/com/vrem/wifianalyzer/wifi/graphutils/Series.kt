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
package com.vrem.wifianalyzer.wifi.graphutils

import android.graphics.Color
import com.vrem.wifianalyzer.wifi.model.WiFiDetail
import com.vrem.wifianalyzer.wifi.model.WiFiIdentifier
import com.vrem.wifianalyzer.wifi.model.WiFiSecurity
import com.vrem.wifianalyzer.wifi.model.WiFiSignal
import com.vrem.wifianalyzer.wifi.model.WiFiWidth
import java.util.AbstractMap.SimpleEntry

private val TRANSPARENT_COLOR =
    GraphColor(
        Color.TRANSPARENT,
        Color.TRANSPARENT,
    )

typealias Coordinates = Pair<List<Double>, List<Double>>

typealias SeriesEntry = Map.Entry<WiFiDetail, SeriesData>

val PLACEHOLDER_DETAIL: WiFiDetail =
    WiFiDetail(
        wiFiIdentifier = WiFiIdentifier("__placeholder__", "__placeholder__"),
        wiFiSecurity = WiFiSecurity.EMPTY,
        wiFiSignal = WiFiSignal(0, 0, WiFiWidth.MHZ_20, MIN_Y),
    )

data class DataPoint(
    val x: Int,
    val y: Int,
) {
    val key: Long get() = x.toLong() shl 32 or (y.toLong() and 0xFFFFFFFFL)
}

class SeriesData(
    var wiFiDetail: WiFiDetail = PLACEHOLDER_DETAIL,
    dataPoints: List<DataPoint> = emptyList(),
    var graphColor: GraphColor = GraphColor(0, 0),
    var title: String = "",
    var connected: Boolean = false,
    var drawBackground: Boolean = false,
) {
    constructor(dataPoints: List<DataPoint>) : this(PLACEHOLDER_DETAIL, dataPoints)

    private val _dataPoints: ArrayDeque<DataPoint> = ArrayDeque(dataPoints)
    val dataPoints: List<DataPoint> get() = _dataPoints

    fun replaceAll(points: List<DataPoint>) {
        _dataPoints.clear()
        _dataPoints.addAll(points)
    }

    fun append(
        point: DataPoint,
        maxSize: Int,
    ) {
        _dataPoints.addLast(point)
        if (_dataPoints.size > maxSize) {
            _dataPoints.removeFirst()
        }
    }

    fun toCoordinates(): Coordinates {
        val xValues = ArrayList<Double>(dataPoints.size)
        val yValues = ArrayList<Double>(dataPoints.size)
        dataPoints.forEach { dataPoint ->
            xValues.add(dataPoint.x.toDouble())
            yValues.add(dataPoint.y.toDouble())
        }
        return xValues to yValues
    }
}

fun List<SeriesData>.toCoordinates(): List<Coordinates> = map { it.toCoordinates() }

class SeriesCache(
    placeholder: List<DataPoint>,
) {
    private val cache: MutableMap<WiFiIdentifier, SeriesEntry> =
        linkedMapOf(
            PLACEHOLDER_DETAIL.wiFiIdentifier to
                SimpleEntry(
                    PLACEHOLDER_DETAIL,
                    SeriesData(PLACEHOLDER_DETAIL, placeholder, TRANSPARENT_COLOR),
                ),
        )

    fun difference(series: Set<WiFiDetail>): List<WiFiDetail> {
        val seen = series.mapTo(mutableSetOf()) { it.wiFiIdentifier }
        return cache.entries
            .filterNot { it.key == PLACEHOLDER_DETAIL.wiFiIdentifier || it.key in seen }
            .map { it.value.key }
    }

    fun remove(series: List<WiFiDetail>): List<SeriesData> =
        series
            .filterNot { it.wiFiIdentifier == PLACEHOLDER_DETAIL.wiFiIdentifier }
            .mapNotNull { cache.remove(it.wiFiIdentifier)?.value }

    operator fun contains(wiFiDetail: WiFiDetail): Boolean = cache.containsKey(wiFiDetail.wiFiIdentifier)

    operator fun get(wiFiDetail: WiFiDetail): SeriesData? = cache[wiFiDetail.wiFiIdentifier]?.value

    fun put(
        wiFiDetail: WiFiDetail,
        seriesData: SeriesData,
    ): SeriesData? = cache.put(wiFiDetail.wiFiIdentifier, SimpleEntry(wiFiDetail, seriesData))?.value

    fun data(): List<SeriesData> = cache.values.map { it.value }

    fun populatedData(): List<SeriesData> = cache.values.map { it.value }.filter { it.dataPoints.isNotEmpty() }

    fun entries(): List<SeriesEntry> = cache.values.toList()

    fun populatedEntries(): List<SeriesEntry> = cache.values.filter { it.value.dataPoints.isNotEmpty() }
}
