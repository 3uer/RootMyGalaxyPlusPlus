package dev.busung.s25uroot

/**
 * A privacy-conscious snapshot of facts that can be collected without changing device state.
 *
 * Deliberately excludes Android ID, serial number, build fingerprint, ADB private-key material,
 * tokens, and payload contents. A report should help debug a problem without becoming a device
 * identity document.
 */
internal data class DiagnosticsFacts(
    val manufacturer: String,
    val model: String,
    val androidRelease: String,
    val sdk: Int,
    val kernelRelease: String,
    val abi: String,
    val pageSize: Long,
    /** null means the root probe could not reach a trustworthy answer. */
    val rootActive: Boolean?,
    val shizukuRequested: Boolean,
    val shizukuRunning: Boolean,
    val shizukuGranted: Boolean,
    val wirelessStateReadable: Boolean = true,
    val wirelessDebuggingEnabled: Boolean,
    val adbKeySaved: Boolean,
    val adbAuthState: String,
    val managerCount: Int,
    val warningCount: Int,
    val errorCount: Int,
)

internal enum class DiagnosticSeverity {
    Pass,
    Warning,
    Problem,
    Unknown,
}

internal data class DiagnosticCheck(
    val id: String,
    val title: String,
    val detail: String,
    val severity: DiagnosticSeverity,
)

internal data class DiagnosticsReport(
    val deviceSummary: String,
    val checks: List<DiagnosticCheck>,
) {
    val problemCount: Int get() = checks.count { it.severity == DiagnosticSeverity.Problem }
    val warningCount: Int get() = checks.count { it.severity == DiagnosticSeverity.Warning }
    val unknownCount: Int get() = checks.count { it.severity == DiagnosticSeverity.Unknown }

    /** Plain text suitable for the Android share sheet or clipboard. */
    fun asText(): String = buildString {
        appendLine("RootMyGalaxy++ diagnostics")
        appendLine(deviceSummary)
        appendLine("Checks:")
        checks.forEach { check ->
            appendLine("[${check.severity.name.uppercase()}] ${check.title}: ${check.detail}")
        }
        appendLine("Summary: $problemCount problem(s), $warningCount warning(s), $unknownCount unknown")
    }

    companion object {
        fun from(facts: DiagnosticsFacts): DiagnosticsReport {
            val device = listOf(facts.manufacturer, facts.model)
                .filter(String::isNotBlank)
                .joinToString(" ")
                .ifBlank { "Unknown device" }
            val android = facts.androidRelease.ifBlank { "unknown" }
            val kernel = facts.kernelRelease.ifBlank { "unknown" }
            val abi = facts.abi.ifBlank { "unknown" }

            val checks = listOf(
                DiagnosticCheck(
                    id = "device",
                    title = "Device",
                    detail = "$device · Android $android (API ${facts.sdk})",
                    severity = if (facts.manufacturer.isNotBlank() && facts.model.isNotBlank()) {
                        DiagnosticSeverity.Pass
                    } else {
                        DiagnosticSeverity.Unknown
                    },
                ),
                DiagnosticCheck(
                    id = "kernel",
                    title = "Kernel",
                    detail = kernel,
                    severity = if (facts.kernelRelease.isBlank()) {
                        DiagnosticSeverity.Unknown
                    } else {
                        DiagnosticSeverity.Pass
                    },
                ),
                DiagnosticCheck(
                    id = "native_abi",
                    title = "Native compatibility",
                    detail = "$abi · page size ${facts.pageSize} bytes",
                    severity = when {
                        facts.abi == "arm64-v8a" && facts.pageSize > 0L ->
                            DiagnosticSeverity.Pass
                        facts.abi.isBlank() || facts.pageSize <= 0L ->
                            DiagnosticSeverity.Unknown
                        else -> DiagnosticSeverity.Problem
                    },
                ),
                DiagnosticCheck(
                    id = "root",
                    title = "Temporary KernelSU root",
                    detail = when (facts.rootActive) {
                        true -> "Temporary root is active for this boot"
                        false -> "No active temporary root was detected in this boot"
                        null -> "The temporary root state could not be verified"
                    },
                    severity = when (facts.rootActive) {
                        true -> DiagnosticSeverity.Pass
                        false -> DiagnosticSeverity.Warning
                        null -> DiagnosticSeverity.Unknown
                    },
                ),
                DiagnosticCheck(
                    id = "shizuku",
                    title = "Shizuku",
                    detail = when {
                        facts.shizukuRunning && facts.shizukuGranted -> "Running and permission granted"
                        facts.shizukuRunning -> "Running, but this app has no permission"
                        facts.shizukuRequested -> "Selected as the transport, but the service is not running"
                        else -> "Not configured; Shizuku is an optional transport"
                    },
                    severity = when {
                        facts.shizukuRunning && facts.shizukuGranted -> DiagnosticSeverity.Pass
                        facts.shizukuRunning -> DiagnosticSeverity.Warning
                        facts.shizukuRequested -> DiagnosticSeverity.Warning
                        else -> DiagnosticSeverity.Pass
                    },
                ),
                DiagnosticCheck(
                    id = "wireless_adb",
                    title = "Wireless debugging",
                    detail = when {
                        !facts.wirelessStateReadable -> "Wireless debugging state could not be read"
                        !facts.adbKeySaved -> "No app pairing is configured; this optional transport is unused"
                        !facts.wirelessDebuggingEnabled -> "The saved app pairing cannot be tested while wireless debugging is off"
                        facts.adbAuthState.equals("Valid", ignoreCase = true) -> "Pairing verified"
                        else -> "Pairing is saved but has not been verified"
                    },
                    severity = when {
                        !facts.wirelessStateReadable -> DiagnosticSeverity.Unknown
                        !facts.adbKeySaved -> DiagnosticSeverity.Pass
                        !facts.wirelessDebuggingEnabled -> DiagnosticSeverity.Warning
                        facts.adbAuthState.equals("Valid", ignoreCase = true) -> DiagnosticSeverity.Pass
                        else -> DiagnosticSeverity.Unknown
                    },
                ),
                DiagnosticCheck(
                    id = "manager",
                    title = "KernelSU managers",
                    detail = when {
                        facts.managerCount < 0 -> "Installed manager apps could not be inspected"
                        else -> "${facts.managerCount} recognized manager app(s) installed"
                    },
                    severity = when {
                        facts.managerCount < 0 -> DiagnosticSeverity.Unknown
                        facts.managerCount > 0 -> DiagnosticSeverity.Pass
                        else -> DiagnosticSeverity.Warning
                    },
                ),
                DiagnosticCheck(
                    id = "app_logs",
                    title = "Recent app logs",
                    detail = "${facts.errorCount.coerceAtLeast(0)} error(s), ${facts.warningCount.coerceAtLeast(0)} warning(s)",
                    severity = when {
                        facts.errorCount > 0 -> DiagnosticSeverity.Problem
                        facts.warningCount > 0 -> DiagnosticSeverity.Warning
                        else -> DiagnosticSeverity.Pass
                    },
                ),
            )
            return DiagnosticsReport(
                deviceSummary = "$device · Android $android · kernel $kernel",
                checks = checks,
            )
        }
    }
}
