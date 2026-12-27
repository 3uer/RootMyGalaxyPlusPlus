package dev.busung.s25uroot

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val ROOT_DIAGNOSTIC_TIMEOUT_MILLIS = 8_000L

/** Recognizes a root shell reached through an already-authorized Shizuku connection. */
internal fun isRootDiagnosticAnswer(result: ShizukuController.ShellResult?): Boolean =
    result != null &&
        result.exitCode == 0 &&
        Regex("(?:^|\\s)uid=0(?:\\(|\\s|$)").containsMatchIn(result.output)

/**
 * Collects passive readings into one report. It does not enable wireless debugging, request
 * permissions, start Shizuku, invoke exploits, inspect private identifiers, or modify device state.
 */
internal object DiagnosticsCollector {
    suspend fun collect(context: Context): DiagnosticsReport = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val device = DeviceSnapshot.current()
        val wireless = runCatching {
            WirelessAdbDiagnostics.passiveSnapshot(appContext)
        }.getOrNull()

        // KernelSU can be active even when this app has not been approved for its own su client.
        // If Shizuku is already running and already authorized, its shell can verify that session.
        val rootActive = runCatching {
            if (RootStatusProbe.isActive()) {
                true
            } else if (ShizukuController.isRunning() && ShizukuController.isGranted()) {
                val direct = ShizukuController.shell("id", ROOT_DIAGNOSTIC_TIMEOUT_MILLIS)
                if (isRootDiagnosticAnswer(direct)) {
                    true
                } else {
                    val elevated = ShizukuController.shell("su -c id", ROOT_DIAGNOSTIC_TIMEOUT_MILLIS)
                    isRootDiagnosticAnswer(elevated)
                }
            } else {
                false
            }
        }.getOrNull()

        val managers = runCatching {
            KernelSuManager.installedManagers(appContext).size
        }.getOrNull() ?: -1

        runCatching { AppLog.reload() }
        val entries = AppLog.log.value

        DiagnosticsReport.from(
            DiagnosticsFacts(
                manufacturer = device.manufacturer,
                model = device.model,
                androidRelease = device.androidRelease,
                sdk = device.sdk,
                kernelRelease = device.kernelRelease,
                abi = device.abi,
                pageSize = device.pageSize,
                rootActive = rootActive,
                shizukuRequested = AppPreferences.shizukuMode(appContext),
                shizukuRunning = runCatching { ShizukuController.isRunning() }.getOrDefault(false),
                shizukuGranted = runCatching { ShizukuController.isGranted() }.getOrDefault(false),
                wirelessStateReadable = wireless != null,
                wirelessDebuggingEnabled = wireless?.wirelessDebuggingEnabled ?: false,
                adbKeySaved = wireless?.keyPresent ?: false,
                adbAuthState = wireless?.authState?.name ?: "Unknown",
                managerCount = managers,
                warningCount = entries.count { it.level == AppLogLevel.Warn },
                errorCount = entries.count { it.level == AppLogLevel.Error },
            ),
        )
    }
}
