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
package com.vrem.wifianalyzer.wifi.timegraph

import com.vrem.wifianalyzer.wifi.graphutils.MAX_NOT_SEEN_COUNT
import com.vrem.wifianalyzer.wifi.model.WiFiDetail
import com.vrem.wifianalyzer.wifi.model.WiFiIdentifier

private data class NotSeenEntry(
    val wiFiDetail: WiFiDetail,
    val count: Int,
)

internal class TimeGraphCache {
    private val notSeen: MutableMap<WiFiIdentifier, NotSeenEntry> = mutableMapOf()

    fun active(): Set<WiFiDetail> =
        notSeen.values
            .filter { it.count <= MAX_NOT_SEEN_COUNT }
            .mapTo(mutableSetOf()) { it.wiFiDetail }

    fun clear() {
        notSeen.entries.removeAll { it.value.count > MAX_NOT_SEEN_COUNT }
    }

    fun add(wiFiDetail: WiFiDetail) {
        val id = wiFiDetail.wiFiIdentifier
        val current = notSeen[id]?.count ?: 0
        notSeen[id] = NotSeenEntry(wiFiDetail, current + 1)
    }

    fun reset(wiFiDetail: WiFiDetail) {
        val id = wiFiDetail.wiFiIdentifier
        if (id in notSeen) {
            notSeen[id] = NotSeenEntry(wiFiDetail, 0)
        }
    }

    fun reset() = notSeen.clear()

    val wiFiDetails: Set<WiFiDetail> get() = notSeen.values.mapTo(mutableSetOf()) { it.wiFiDetail }
}
