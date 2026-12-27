package dev.busung.s25uroot

import android.util.Log
import java.util.concurrent.TimeUnit

/**
 * Asks KernelSU itself whether root is live, by running `su`.
 *
 * [NativeProbe] reads `/sys/module/kernelsu` and `/proc/modules`, and Samsung's SELinux policy denies
 * both to app domains once the modules are loaded and the system has locked down - so a device with
 * root working perfectly can still be told, in the app's own words, that KernelSU is not installed.
 * That answer is worse than no answer: it is what makes a boot automation decide a rooted boot needs
 * rooting again.
 *
 * The app is the KernelSU manager the payload crowns, and KernelSU's own compatibility layer is what
 * answers `su` for the callers it allows. So a shell that answers `uid=0` is KernelSU saying it is
 * live, which is a direct answer rather than an inference from files a policy may hide.
 *
 * Absence is reported as absence, never as success: an app that is not the granted manager cannot run
 * `su` at all, and that is indistinguishable from a device with no root - which is the safe way round,
 * because the caller's plusplus step is an install that needs the same allowance anyway.
 */
internal fun isRootSuProbeResult(exitCode: Int, output: String): Boolean =
    exitCode == 0 && Regex("(?:^|\\s)uid=0(?:\\(|\\s|$)").containsMatchIn(output)

/**
 * Waits for the process before draining its output, so a blocked pipe cannot bypass the timeout.
 * Null means the process did not finish in the allotted time.
 */
internal fun readSuProbeResult(process: Process, timeoutSeconds: Long): Boolean? {
    if (!process.waitFor(timeoutSeconds, TimeUnit.SECONDS)) return null
    val output = process.inputStream.bufferedReader().use { it.readText() }
    return isRootSuProbeResult(process.exitValue(), output)
}

internal object SuProbe {

    /** Why the last probe answered no, for the log and for the app's own diagnostics. */
    internal enum class Failure { NONE, DENIED, ABSENT, ERROR }

    @Volatile
    var lastFailure: Failure = Failure.NONE
        private set

    /**
     * Runs `su -c id`, off the main thread.
     *
     * A denied or absent `su` is the expected outcome on a device without root, so nothing here
     * throws: the probe reports false and records why, and the caller decides what that means.
     */
    fun isActive(): Boolean {
        lastFailure = Failure.NONE
        return try {
            val process = ProcessBuilder("su", "-c", "id")
                .redirectErrorStream(true)
                .start()
            try {
                val rooted = readSuProbeResult(process, PROBE_TIMEOUT_SECONDS)
                if (rooted == null) {
                    process.destroyForcibly()
                    lastFailure = Failure.ERROR
                    return false
                }
                Log.d(TAG, "su probe: exit=${process.exitValue()} rooted=$rooted")
                if (!rooted) lastFailure = Failure.DENIED
                rooted
            } finally {
                if (process.isAlive) process.destroyForcibly()
                runCatching { process.inputStream.close() }
            }
        } catch (error: Throwable) {
            // A refused start is how a non-manager app sees this: KernelSU's layer only answers
            // callers it allows, and everyone else gets ENOENT or EACCES from the exec itself.
            Log.d(TAG, "su probe unavailable: ${error.javaClass.simpleName}")
            lastFailure = Failure.ABSENT
            false
        }
    }

    private const val TAG = "RootMyGalaxySu"
    private const val PROBE_TIMEOUT_SECONDS = 3L
}
