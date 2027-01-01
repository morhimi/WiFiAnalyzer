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
package com.vrem.wifianalyzer.wifi.shizuku

import android.os.Binder
import android.os.Bundle
import android.os.Process
import com.hamondev.shevery.api.SheveryProvider

/**
 * The library answers "requestBinder" for any caller. Only this app and the Shevery server
 * (root or shell) have a reason to call the provider, so every other caller is refused.
 */
class GuardedSheveryProvider : SheveryProvider() {
    override fun call(
        method: String,
        arg: String?,
        extras: Bundle?,
    ): Bundle? {
        enforceCallingUid(Binder.getCallingUid(), Process.myUid())
        return super.call(method, arg, extras)
    }
}
