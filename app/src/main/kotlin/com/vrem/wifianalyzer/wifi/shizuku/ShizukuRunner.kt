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

import android.content.Context
import android.content.pm.PackageManager
import com.hamondev.shevery.api.SheveryApiConstants
import com.hamondev.shevery.api.SheveryPrivilege
import com.vrem.util.waitForCompat
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

private const val PROCESS_TIMEOUT_SECONDS = 5L
private const val PROCESS_TIMEOUT_MS = PROCESS_TIMEOUT_SECONDS * 1000L

enum class PrivilegeProvider {
    NONE,
    SHEVERY,
    SHIZUKU,
}

interface ShizukuRunner {
    fun isAvailable(): Boolean

    fun provider(): PrivilegeProvider = if (isAvailable()) PrivilegeProvider.SHIZUKU else PrivilegeProvider.NONE

    fun hasPermission(): Boolean

    fun requestPermission(requestCode: Int)

    fun reconnect(context: Context) {}

    fun execute(command: String): Boolean
}

internal val defaultBinderPinger: () -> Boolean = {
    runCatching { SheveryPrivilege.pingBinder() }.getOrDefault(false)
}

internal val defaultProviderReader: () -> PrivilegeProvider = {
    runCatching {
        val snapshot = SheveryPrivilege.snapshot()
        when {
            !snapshot.isReady -> PrivilegeProvider.NONE
            snapshot.legacy -> PrivilegeProvider.SHIZUKU
            else -> PrivilegeProvider.SHEVERY
        }
    }.getOrDefault(PrivilegeProvider.NONE)
}

internal val defaultPermissionChecker: () -> Int = {
    runCatching { SheveryPrivilege.checkSelfPermission() }.getOrDefault(PackageManager.PERMISSION_DENIED)
}

internal val defaultPermissionRequester: (Int) -> Unit = { requestCode ->
    runCatching { SheveryPrivilege.requestPermission(requestCode) }
}

internal val defaultReconnector: (Context) -> Unit = { context ->
    runCatching { SheveryPrivilege.connectAsync(context) }
}

internal val defaultFastExecutor: (Array<String>) -> Boolean? = { args ->
    runCatching {
        if (!SheveryPrivilege.hasCapability(SheveryApiConstants.CAP_SHELL_EXEC)) {
            null
        } else {
            val result = SheveryPrivilege.execFast(args, null, null, PROCESS_TIMEOUT_MS)
            !result.timedOut && result.exitCode == 0
        }
    }.getOrNull()
}

internal val defaultProcessLauncher: (Array<String>) -> Process? = { args ->
    runCatching { SheveryPrivilege.newProcess(args, null, null) }.getOrNull()
}

@Singleton
class DefaultShizukuRunner
    internal constructor(
        private val binderPinger: () -> Boolean = defaultBinderPinger,
        private val providerReader: () -> PrivilegeProvider = defaultProviderReader,
        private val permissionChecker: () -> Int = defaultPermissionChecker,
        private val permissionRequester: (Int) -> Unit = defaultPermissionRequester,
        private val reconnector: (Context) -> Unit = defaultReconnector,
        private val fastExecutor: (Array<String>) -> Boolean? = defaultFastExecutor,
        private val processLauncher: (Array<String>) -> Process? = defaultProcessLauncher,
    ) : ShizukuRunner {
        @Inject
        constructor() : this(
            binderPinger = defaultBinderPinger,
            providerReader = defaultProviderReader,
            permissionChecker = defaultPermissionChecker,
            permissionRequester = defaultPermissionRequester,
            reconnector = defaultReconnector,
            fastExecutor = defaultFastExecutor,
            processLauncher = defaultProcessLauncher,
        )

        override fun isAvailable(): Boolean = binderPinger()

        override fun provider(): PrivilegeProvider =
            if (!isAvailable()) {
                PrivilegeProvider.NONE
            } else {
                providerReader()
            }

        override fun hasPermission(): Boolean =
            if (!isAvailable()) {
                false
            } else {
                permissionChecker() == PackageManager.PERMISSION_GRANTED
            }

        override fun requestPermission(requestCode: Int) {
            if (isAvailable() && !hasPermission()) {
                permissionRequester(requestCode)
            }
        }

        override fun reconnect(context: Context) {
            reconnector(context)
        }

        override fun execute(command: String): Boolean =
            runCatching {
                if (!hasPermission()) return false
                val args = arrayOf("sh", "-c", command)
                fastExecutor(args)?.let { return it }
                val process = processLauncher(args) ?: return false
                try {
                    process.outputStream.close()
                    process.inputStream.use { it.readBytes() }
                    process.errorStream.use { it.readBytes() }
                    process.waitForCompat(PROCESS_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                } finally {
                    process.destroy()
                }
            }.getOrDefault(false)
    }
