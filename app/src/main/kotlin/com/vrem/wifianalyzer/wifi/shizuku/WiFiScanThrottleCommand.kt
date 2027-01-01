/*
 * WiFiAnalyzer
 * Copyright (C) 2015 - 2027 VREM Software Development <VREMSoftwareDevelopment@gmail.com>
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
package com.vrem.wifianalyzer.wifi.shizuku

import android.os.IBinder
import androidx.annotation.Keep

/**
 * Runs outside the app, started by `app_process` with the shell identity that Shizuku or Shevery provides.
 *
 * Android has no shell command for this switch, and apps aren't allowed to call it themselves.
 * `@Keep` is required: the class is only ever started by name.
 */
@Keep
object WiFiScanThrottleCommand {
    internal const val ENABLE = "1"
    internal const val DISABLE = "0"

    @JvmStatic
    fun main(args: Array<String>) {
        apply(wifiService(), parse(args))
    }

    internal fun parse(args: Array<String>): Boolean =
        when (args.singleOrNull()) {
            ENABLE -> true
            DISABLE -> false
            else -> throw IllegalArgumentException("Expected $ENABLE or $DISABLE")
        }

    internal fun apply(
        wifiService: Any,
        enabled: Boolean,
    ) {
        wifiService.javaClass
            .getMethod("setScanThrottleEnabled", Boolean::class.javaPrimitiveType)
            .invoke(wifiService, enabled)
    }

    private fun wifiService(): Any {
        val binder =
            Class
                .forName("android.os.ServiceManager")
                .getMethod("getService", String::class.java)
                .invoke(null, "wifi")
        return checkNotNull(
            Class
                .forName("android.net.wifi.IWifiManager\$Stub")
                .getMethod("asInterface", IBinder::class.java)
                .invoke(null, binder),
        )
    }
}
