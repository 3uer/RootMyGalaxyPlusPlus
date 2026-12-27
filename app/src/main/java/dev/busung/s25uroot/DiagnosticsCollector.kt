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
 * Resolves the three distinct outcomes of a passive root check.
 * A denied app-level su grant is unknown, not proof that temporary root is absent.
 */
internal fun rootDiagnosticState(
    appProbeActive: Boolean,
    appSuFailure: SuProbe.Failure,
    shizukuReady: Boolean,
    shizukuDirect: ShizukuController.ShellResult?,
    shizukuElevated: ShizukuController.ShellResult?,
): Boolean? = when {
    appProbeActive -> true
    isRootDiagnosticAnswer(shizukuDirect) || isRootDiagnosticAnswer(shizukuElevated) -> true
    shizukuReady && (shizukuDirect != null || shizukuElevated != null) -> false
    shizukuReady -> null
    appSuFailure == SuProbe.Failure.DENIED -> null
    else -> false
}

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
            val appProbeActive = RootStatusProbe.isActive()
            val shizukuReady = ShizukuController.isRunning() && ShizukuController.isGranted()
            val direct = if (!appProbeActive && shizukuReady) {
                ShizukuController.shell("id", ROOT_DIAGNOSTIC_TIMEOUT_MILLIS)
            } else {
                null
            }
            val elevated = if (!appProbeActive && shizukuReady && !isRootDiagnosticAnswer(direct)) {
                ShizukuController.shell("su -c id", ROOT_DIAGNOSTIC_TIMEOUT_MILLIS)
            } else {
                null
            }
            rootDiagnosticState(
                appProbeActive = appProbeActive,
                appSuFailure = SuProbe.lastFailure,
                shizukuReady = shizukuReady,
                shizukuDirect = direct,
                shizukuElevated = elevated,
            )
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
