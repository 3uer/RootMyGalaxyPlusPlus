package dev.busung.s25uroot

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DiagnosticsReportTest {
    private fun facts(
        rootActive: Boolean? = true,
        shizukuRunning: Boolean = true,
        shizukuGranted: Boolean = true,
        wirelessDebuggingEnabled: Boolean = true,
        adbKeySaved: Boolean = true,
        managerCount: Int = 1,
        warningCount: Int = 0,
        errorCount: Int = 0,
        abi: String = "arm64-v8a",
        pageSize: Long = 4096L,
    ) = DiagnosticsFacts(
        manufacturer = "samsung",
        model = "SM-S938B",
        androidRelease = "17",
        sdk = 37,
        kernelRelease = "6.6.1",
        abi = abi,
        pageSize = pageSize,
        rootActive = rootActive,
        shizukuRequested = true,
        shizukuRunning = shizukuRunning,
        shizukuGranted = shizukuGranted,
        wirelessDebuggingEnabled = wirelessDebuggingEnabled,
        adbKeySaved = adbKeySaved,
        adbAuthState = "Valid",
        managerCount = managerCount,
        warningCount = warningCount,
        errorCount = errorCount,
    )

    @Test
    fun healthySnapshotHasNoProblemsOrWarnings() {
        val report = DiagnosticsReport.from(facts())
        assertEquals(0, report.problemCount)
        assertEquals(0, report.warningCount)
        assertEquals(0, report.unknownCount)
        assertEquals(8, report.checks.size)
    }

    @Test
    fun activeRootIsExplicitlyDescribedAsTemporaryForThisBoot() {
        val root = DiagnosticsReport.from(facts()).checks.single { it.id == "root" }
        assertEquals("Temporary KernelSU root", root.title)
        assertTrue(root.detail.contains("active for this boot"))
        assertEquals(DiagnosticSeverity.Pass, root.severity)
    }

    @Test
    fun shizukuRootAnswerRecognizesUidZero() {
        assertTrue(
            isRootDiagnosticAnswer(
                ShizukuController.ShellResult(0, "uid=0(root) gid=0(root) groups=0(root)"),
            ),
        )
    }

    @Test
    fun nonRootShizukuAnswerIsNotRoot() {
        assertEquals(
            false,
            isRootDiagnosticAnswer(
                ShizukuController.ShellResult(0, "uid=2000(shell) gid=2000(shell)"),
            ),
        )
    }

    @Test
    fun failedShizukuCommandIsNotRoot() {
        assertEquals(false, isRootDiagnosticAnswer(null))
        assertEquals(
            false,
            isRootDiagnosticAnswer(ShizukuController.ShellResult(1, "permission denied")),
        )
    }

    @Test
    fun deniedAppSuGrantIsUnknownWhenShizukuIsUnavailable() {
        assertEquals(
            null,
            rootDiagnosticState(
                appProbeActive = false,
                appSuFailure = SuProbe.Failure.DENIED,
                shizukuReady = false,
                shizukuDirect = null,
                shizukuElevated = null,
            ),
        )
    }

    @Test
    fun shizukuRootShellCanConfirmTemporaryRootWithoutAppSuGrant() {
        assertEquals(
            true,
            rootDiagnosticState(
                appProbeActive = false,
                appSuFailure = SuProbe.Failure.DENIED,
                shizukuReady = true,
                shizukuDirect = ShizukuController.ShellResult(0, "uid=2000(shell)"),
                shizukuElevated = ShizukuController.ShellResult(0, "uid=0(root)"),
            ),
        )
    }

    @Test
    fun unavailableShizukuProbeRemainsUnknown() {
        assertEquals(
            null,
            rootDiagnosticState(
                appProbeActive = false,
                appSuFailure = SuProbe.Failure.DENIED,
                shizukuReady = true,
                shizukuDirect = null,
                shizukuElevated = null,
            ),
        )
    }

    @Test
    fun deniedShizukuElevationIsUnknownRatherThanNoRoot() {
        assertEquals(
            null,
            rootDiagnosticState(
                appProbeActive = false,
                appSuFailure = SuProbe.Failure.DENIED,
                shizukuReady = true,
                shizukuDirect = ShizukuController.ShellResult(0, "uid=2000(shell)"),
                shizukuElevated = ShizukuController.ShellResult(1, "permission denied"),
            ),
        )
    }

    @Test
    fun unreadableRootIsUnknownRatherThanNotRooted() {
        val report = DiagnosticsReport.from(facts(rootActive = null))
        val root = report.checks.single { it.id == "root" }
        assertEquals(DiagnosticSeverity.Unknown, root.severity)
        assertTrue(root.detail.contains("could not be verified"))
    }

    @Test
    fun unsupportedAbiIsProblem() {
        val report = DiagnosticsReport.from(facts(abi = "armeabi-v7a"))
        assertEquals(
            DiagnosticSeverity.Problem,
            report.checks.single { it.id == "native_abi" }.severity,
        )
    }

    @Test
    fun logErrorsAreSurfacedAsProblems() {
        val report = DiagnosticsReport.from(facts(errorCount = 2, warningCount = 4))
        assertEquals(1, report.problemCount)
        assertEquals(
            DiagnosticSeverity.Problem,
            report.checks.single { it.id == "app_logs" }.severity,
        )
    }

    @Test
    fun reportDoesNotIncludeSensitiveBuildIdentifiers() {
        val report = DiagnosticsReport.from(facts())
        assertTrue(!report.asText().contains("fingerprint", ignoreCase = true))
        assertTrue(!report.asText().contains("serial", ignoreCase = true))
        assertTrue(!report.asText().contains("android_id", ignoreCase = true))
    }

    @Test
    fun failedManagerInspectionRemainsUnknown() {
        val report = DiagnosticsReport.from(facts(managerCount = -1))
        assertEquals(
            DiagnosticSeverity.Unknown,
            report.checks.single { it.id == "manager" }.severity,
        )
    }

    @Test
    fun savedButUnverifiedAdbKeyIsNotReportedAsHealthy() {
        val base = facts()
        val report = DiagnosticsReport.from(base.copy(adbAuthState = "SavedUnverified"))
        assertEquals(
            DiagnosticSeverity.Unknown,
            report.checks.single { it.id == "wireless_adb" }.severity,
        )
    }


    @Test
    fun failedWirelessProbeIsUnknownRatherThanDisabled() {
        val report = DiagnosticsReport.from(facts().copy(wirelessStateReadable = false))
        assertEquals(
            DiagnosticSeverity.Unknown,
            report.checks.single { it.id == "wireless_adb" }.severity,
        )
    }


    @Test
    fun unusedOptionalShizukuIsNotAWarning() {
        val report = DiagnosticsReport.from(
            facts(shizukuRunning = false).copy(shizukuRequested = false),
        )
        assertEquals(
            DiagnosticSeverity.Pass,
            report.checks.single { it.id == "shizuku" }.severity,
        )
    }

    @Test
    fun unconfiguredWirelessAdbIsNotAWarning() {
        val report = DiagnosticsReport.from(
            facts(wirelessDebuggingEnabled = false, adbKeySaved = false),
        )
        assertEquals(
            DiagnosticSeverity.Pass,
            report.checks.single { it.id == "wireless_adb" }.severity,
        )
    }

}
