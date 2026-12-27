package dev.busung.s25uroot

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Collects the app's existing passive readings into one report.
 *
 * This deliberately does not enable wireless debugging, request permissions, start Shizuku,
 * invoke a root shell, inspect private identifiers, or modify boot/root state. A diagnostic run
 * must be observational only.
 */
internal object DiagnosticsCollector {
    suspend fun collect(context: Context): DiagnosticsReport = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val device = DeviceSnapshot.current()
        val wireless = runCatching {
            WirelessAdbDiagnostics.passiveSnapshot(appContext)
        }.getOrNull()

        // A full root probe can start a shell process, so it stays on this IO dispatcher. An
        // exception is represented as unknown, never as a claim that root is absent.
        val rootActive = runCatching { RootStatusProbe.isActive() }.getOrNull()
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
