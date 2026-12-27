package dev.busung.s25uroot

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SuProbeTest {

    @Test
    fun waitsForTheProcessBeforeReadingItsOutput() {
        val process = FakeProcess(completes = true, exitCode = 0, output = "uid=0(root) gid=0(root)")

        assertTrue(readSuProbeResult(process, timeoutSeconds = 1) == true)
        assertTrue(process.waited)
        assertTrue(process.outputWasReadAfterWait)
    }

    @Test
    fun aProcessThatMissesItsDeadlineDoesNotReadThePipe() {
        val process = FakeProcess(completes = false, exitCode = 0, output = "uid=0(root)")

        assertNull(readSuProbeResult(process, timeoutSeconds = 1))
        assertTrue(process.waited)
        assertFalse(process.outputWasReadAfterWait)
    }

    private class FakeProcess(
        private val completes: Boolean,
        private val exitCode: Int,
        private val output: String,
    ) : Process() {
        var waited = false
            private set
        var outputWasReadAfterWait = false
            private set
        private var alive = true

        override fun getOutputStream(): OutputStream = ByteArrayOutputStream()

        override fun getInputStream(): InputStream {
            check(waited) { "the output pipe was read before the process wait" }
            outputWasReadAfterWait = true
            return ByteArrayInputStream(output.toByteArray())
        }

        override fun getErrorStream(): InputStream = ByteArrayInputStream(byteArrayOf())

        override fun waitFor(): Int {
            waited = true
            alive = false
            return exitCode
        }

        override fun waitFor(timeout: Long, unit: TimeUnit): Boolean {
            waited = true
            if (completes) alive = false
            return completes
        }

        override fun exitValue(): Int = exitCode

        override fun destroy() {
            alive = false
        }

        override fun destroyForcibly(): Process {
            alive = false
            return this
        }

        override fun isAlive(): Boolean = alive
    }
}
