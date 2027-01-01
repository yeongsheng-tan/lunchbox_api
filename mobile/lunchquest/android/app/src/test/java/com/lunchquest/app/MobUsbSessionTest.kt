package com.lunchquest.app

import java.util.Collections
import java.util.concurrent.CountDownLatch
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException
import java.util.concurrent.atomic.AtomicInteger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/**
 * MobUsbSession against a fake connection that behaves like usbfs behind
 * `UsbDeviceConnection`: a queued read stays with the kernel until the device
 * sends into it or it is cancelled, and only then does `requestWait` hand it
 * back, to whichever thread asks.
 */
class MobUsbSessionTest {

    private val owner = 1L
    private val caller = 2L

    private inner class FakeRead : MobUsbRead {
        @Volatile var received = 0
        @Volatile var closed = false

        override fun queue(): Boolean {
            if (closed) violations += "queued after close"
            if (port.refuseQueue) return false
            port.pending.put(this)
            return true
        }

        override fun cancel() {
            port.cancelling.incrementAndGet()
            port.cancelGate?.await()
            if (port.loseOnCancel) return
            if (port.pending.remove(this)) port.finished.put(this)
        }

        override fun take(into: ByteArray): Int = received.also { received = 0 }

        override fun close() {
            if (this in port.pending && !port.closed.get()) port.closedWithKernel.incrementAndGet()
            closed = true
        }
    }

    private inner class FakePort : MobUsbPort {
        val reads: MutableList<FakeRead> = Collections.synchronizedList(mutableListOf())
        val pending = LinkedBlockingQueue<FakeRead>()
        val finished = LinkedBlockingQueue<FakeRead>()
        val log: MutableList<String> = Collections.synchronizedList(mutableListOf())
        val waiting = AtomicInteger()
        val mostWaiting = AtomicInteger()
        val closedWithKernel = AtomicInteger()
        val closed = java.util.concurrent.atomic.AtomicBoolean(false)
        @Volatile var refuseQueue = false
        @Volatile var awaitFails = false
        @Volatile var awaitThrows = false
        @Volatile var loseOnCancel = false
        @Volatile var gate: CountDownLatch? = null
        @Volatile var cancelGate: CountDownLatch? = null
        val cancelling = AtomicInteger()

        override fun newRead(size: Int): MobUsbRead = FakeRead().also { reads += it }

        override fun awaitRead(timeoutMs: Long): MobUsbRead? {
            mostWaiting.accumulateAndGet(waiting.incrementAndGet(), ::maxOf)
            try {
                if (awaitThrows) throw IllegalStateException("requestWait failed")
                if (awaitFails) return null
                return finished.poll(timeoutMs, TimeUnit.MILLISECONDS) ?: throw TimeoutException()
            } finally {
                waiting.decrementAndGet()
            }
        }

        override fun bulkOut(bytes: ByteArray, timeoutMs: Int): Int {
            log += "write ${bytes.size}"
            awaitGate()
            return bytes.size
        }

        override fun control(
            requestType: Int, request: Int, value: Int, index: Int,
            buffer: ByteArray, length: Int, timeoutMs: Int
        ): Int {
            log += "control $request"
            awaitGate()
            return if (requestType and 0x80 != 0) length else 0
        }

        override fun close() {
            log += "close"
            closed.set(true)
        }

        // Like the native transfer it stands for, ignores interrupts.
        private fun awaitGate() {
            val latch = gate ?: return
            var interrupted = false
            while (true) {
                try {
                    latch.await()
                    break
                } catch (_: InterruptedException) {
                    interrupted = true
                }
            }
            if (interrupted) Thread.currentThread().interrupt()
        }

        /** The device sends `n` bytes, finishing the oldest queued read. */
        fun send(n: Int) {
            val read = pending.poll(5, TimeUnit.SECONDS) ?: error("no read queued")
            read.received = n
            finished.put(read)
        }
    }

    private class Recorder : MobUsbEvents {
        val events = LinkedBlockingQueue<String>()

        override fun data(pid: Long, bytes: ByteArray, count: Int) = events.put("data $pid $count")
        override fun writeComplete(pid: Long, bytes: Int) = events.put("write_complete $pid $bytes")
        override fun controlComplete(pid: Long, bytes: ByteArray, count: Int) =
            events.put("control_complete $pid $count")
        override fun event(pid: Long, tag: String, reason: String) = events.put("$tag $pid $reason")

        fun next(): String = events.poll(5, TimeUnit.SECONDS) ?: error("no event")

        /** Nothing more arrives in `ms`. */
        fun quiet(ms: Long = 200) = assertNull(events.poll(ms, TimeUnit.MILLISECONDS))
    }

    private val violations: MutableList<String> = Collections.synchronizedList(mutableListOf())
    private val port = FakePort()
    private val events = Recorder()
    private val ended = AtomicInteger()
    private val session = MobUsbSession("1", owner, port, events, onEnd = { ended.incrementAndGet() })

    private fun eventually(what: String, condition: () -> Boolean) {
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5)
        while (!condition()) {
            if (System.nanoTime() > deadline) fail("never: $what")
            Thread.sleep(5)
        }
    }

    private fun allReadsQueued() =
        eventually("all reads queued") { port.pending.size == MobUsbSession.QUEUED_READS }

    private fun assertReadsClosed() {
        assertEquals(MobUsbSession.QUEUED_READS, port.reads.size)
        assertTrue("every read closed", port.reads.all { it.closed })
        assertEquals("reads closed while the kernel had them", 0, port.closedWithKernel.get())
        assertEquals(emptyList<String>(), violations)
    }

    @Test
    fun concurrentStartsRunOneReadLoop() {
        val go = CountDownLatch(1)
        val accepted = AtomicInteger()
        val starters = List(8) {
            Thread {
                go.await()
                if (session.startReading(caller, 64)) accepted.incrementAndGet()
            }.apply { start() }
        }
        go.countDown()
        starters.forEach { it.join() }
        assertEquals(8, accepted.get())

        allReadsQueued()
        port.send(3)
        assertEquals("data $caller 3", events.next())
        session.stopReading()

        assertEquals("one loop's reads", MobUsbSession.QUEUED_READS, port.reads.size)
        assertEquals("one thread waiting at a time", 1, port.mostWaiting.get())
        assertReadsClosed()
    }

    @Test
    fun startingAgainAfterAStopWaitsForTheOldLoop() {
        session.startReading(caller, 64)
        allReadsQueued()
        session.stopReading()
        session.startReading(caller, 64)
        eventually("second loop queued") { port.reads.size == 2 * MobUsbSession.QUEUED_READS }
        allReadsQueued()
        session.stopReading()
        assertEquals(1, port.mostWaiting.get())
        assertTrue(port.reads.all { it.closed })
    }

    @Test
    fun aLoopStartedDuringAStopIsStoppedBeforeItReturns() {
        session.startReading(caller, 64)
        allReadsQueued()
        port.cancelGate = CountDownLatch(1)
        val stopper = Thread { session.stopReading() }.apply { start() }
        eventually("stop under way") { port.cancelling.get() > 0 }

        assertTrue(session.startReading(caller, 64))
        port.cancelGate!!.countDown()
        stopper.join(5000)

        assertFalse("stopReading returned", stopper.isAlive)
        assertEquals("no read left with the kernel", 0, port.pending.size)
        assertTrue(port.reads.all { it.closed })
        events.quiet()
    }

    @Test
    fun stopReadingDeliversWhatTheReadsHoldThenNothing() {
        session.startReading(caller, 64)
        allReadsQueued()
        repeat(3) { port.send(5) }
        repeat(3) { assertEquals("data $caller 5", events.next()) }
        allReadsQueued()
        // Bytes the kernel has gathered into reads that haven't finished.
        port.pending.forEach { it.received = 4 }

        session.stopReading()

        val held = List(MobUsbSession.QUEUED_READS) { events.events.poll() }
        assertTrue(held.toString(), held.all { it == "data $caller 4" })
        events.quiet()
        assertReadsClosed()
        assertFalse("stopping reads leaves the connection open", port.closed.get())
    }

    @Test
    fun closeWaitsForTheTransfersBeforeItInOrder() {
        port.gate = CountDownLatch(1)
        session.startReading(caller, 64)
        allReadsQueued()
        assertTrue(session.write(caller, ByteArray(10), 1000))
        assertTrue(session.write(caller, ByteArray(20), 1000))
        assertTrue(session.control(caller, 0x21, 0x66, 0, 0, ByteArray(0), 0, 1000))
        assertTrue(session.control(owner, 0xA1, 0x01, 0, 0, ByteArray(0), 4, 1000))
        session.close()
        assertFalse("closing takes no more calls", session.write(caller, ByteArray(1), 1000))
        assertFalse(session.startReading(caller, 64))

        port.gate!!.countDown()

        assertEquals("write_complete $caller 10", events.next())
        assertEquals("write_complete $caller 20", events.next())
        assertEquals("control_complete $caller 0", events.next())
        assertEquals("control_complete $owner 4", events.next())
        assertEquals("closed $owner ok", events.next())
        events.quiet()
        assertEquals(listOf("write 10", "write 20", "control 102", "control 1", "close"), port.log)
        assertReadsClosed()
        assertEquals(1, ended.get())
    }

    @Test
    fun disconnectDropsWaitingTransfersAndComesLast() {
        port.gate = CountDownLatch(1)
        session.startReading(caller, 64)
        allReadsQueued()
        session.write(caller, ByteArray(1), 1000)
        eventually("first write running") { port.log.size == 1 }
        session.write(caller, ByteArray(2), 1000)
        session.control(caller, 0x21, 0x66, 0, 0, ByteArray(0), 0, 1000)

        session.disconnect("detached")
        assertFalse(session.write(caller, ByteArray(3), 1000))
        session.close()
        session.disconnect("io_error")
        port.gate!!.countDown()

        assertEquals("write_complete $caller 1", events.next())
        assertEquals("disconnected $owner detached", events.next())
        events.quiet()
        assertEquals(listOf("write 1", "close"), port.log)
        assertReadsClosed()
        assertEquals(1, ended.get())
    }

    @Test
    fun failedWaitEndsTheSessionWithEveryReadClosed() {
        port.awaitFails = true
        session.startReading(caller, 64)
        assertEquals("disconnected $owner io_error", events.next())
        events.quiet()
        assertTrue(port.closed.get())
        assertTrue(port.reads.all { it.closed })
    }

    @Test
    fun throwingWaitEndsTheSessionWithEveryReadClosed() {
        port.awaitThrows = true
        session.startReading(caller, 64)
        assertEquals("disconnected $owner io_error", events.next())
        events.quiet()
        assertTrue(port.closed.get())
        assertTrue(port.reads.all { it.closed })
    }

    @Test
    fun refusedReadsEndTheSessionWithEveryReadClosed() {
        port.refuseQueue = true
        session.startReading(caller, 64)
        assertEquals("disconnected $owner io_error", events.next())
        assertTrue(port.closed.get())
        assertReadsClosed()
    }

    @Test
    fun readsThatNeverComeBackEndTheSession() {
        session.startReading(caller, 64)
        allReadsQueued()
        port.loseOnCancel = true
        session.stopReading()
        assertEquals("disconnected $owner io_error", events.next())
        assertTrue(port.closed.get())
        assertTrue(port.reads.all { it.closed })
        assertEquals("reads closed before the connection", 0, port.closedWithKernel.get())
    }

    @Test
    fun writesThatWouldWaitForeverAreRefused() {
        assertTrue(session.write(caller, ByteArray(1), 0))
        assertEquals("error $caller invalid_timeout", events.next())
        assertTrue(session.write(caller, ByteArray(1), 60_001))
        assertEquals("error $caller invalid_timeout", events.next())
        assertEquals(emptyList<String>(), port.log)
    }

    @Test
    fun emptyReadsDoNotEndTheSession() {
        session.startReading(caller, 64)
        repeat(3 * MobUsbSession.QUEUED_READS) { port.send(0) }
        port.send(7)
        assertEquals("data $caller 7", events.next())
        session.stopReading()
        events.quiet()
        assertFalse(port.closed.get())
    }

    @Test
    fun invalidControlTransferAnswersWithoutReachingTheDevice() {
        assertTrue(session.control(caller, 0x80, 0x06, 0x0100, 0, ByteArray(0), 0, 1000))
        assertEquals("error $caller invalid_control_transfer", events.next())
        assertTrue(session.control(caller, 0x40, 0x01, 0, 0, ByteArray(4097), 0, 1000))
        assertEquals("error $caller payload_too_large", events.next())
        assertEquals(emptyList<String>(), port.log)
    }

    @Test
    fun controlProblemMatchesMobVendorUsb() {
        fun problem(
            type: Int, value: Int = 0, index: Int = 0, data: Int = 0, length: Int = 0,
            timeout: Int = 1000, request: Int = 1
        ) = MobUsbSession.controlProblem(type, request, value, index, data, length, timeout)

        assertNull(problem(0x21))
        assertNull(problem(0x21, value = 0xFFFF, index = 0xFFFF, data = 4096, timeout = 60_000))
        assertNull(problem(0xA1, length = 1, timeout = 1))
        assertNull(problem(0xC0, length = 4096))

        val invalid = "invalid_control_transfer"
        assertEquals(invalid, problem(0x100))
        assertEquals(invalid, problem(0x21, request = 256))
        assertEquals(invalid, problem(0x21, value = -1))
        assertEquals(invalid, problem(0x21, index = 0x10000))
        assertEquals(invalid, problem(0x21, timeout = 0))
        assertEquals(invalid, problem(0x21, timeout = 60_001))
        assertEquals(invalid, problem(0x80))
        assertEquals(invalid, problem(0x80, length = 4097))
        assertEquals(invalid, problem(0x80, length = 2, data = 1))
        assertEquals(invalid, problem(0x00, length = 2))
        assertEquals(invalid, problem(0x00, length = 2, data = 5000))
        assertEquals("payload_too_large", problem(0x40, data = 4097))
    }

    @Test
    fun readSizeIsWholePacketsWithinTheCap() {
        assertEquals(512, MobUsbSession.readSize(1, 512))
        assertEquals(1024, MobUsbSession.readSize(513, 512))
        assertEquals(MobUsbSession.MAX_READ_BYTES, MobUsbSession.readSize(1 shl 20, 512))
        assertEquals(64, MobUsbSession.readSize(0, 64))
    }
}
