package com.lunchquest.app

import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException

/**
 * What [MobUsbSession] needs from an open USB interface. MobBridge implements
 * it over `UsbDeviceConnection`; the JVM unit tests fake it.
 */
interface MobUsbPort {
    /** A read of up to `size` bytes from the bulk IN endpoint, not queued yet; null if it can't be set up. */
    fun newRead(size: Int): MobUsbRead?

    /**
     * The next finished read, as `UsbDeviceConnection.requestWait(timeout)`:
     * throws [TimeoutException] when none finishes in time, null on error.
     */
    fun awaitRead(timeoutMs: Long): MobUsbRead?

    /** Bytes written to the bulk OUT endpoint, negative on failure. */
    fun bulkOut(bytes: ByteArray, timeoutMs: Int): Int

    /** Bytes moved by a control transfer, negative on failure. */
    fun control(
        requestType: Int, request: Int, value: Int, index: Int,
        buffer: ByteArray, length: Int, timeoutMs: Int
    ): Int

    /** Releases the interface and closes the connection. */
    fun close()
}

/** A read request and its buffer: a `UsbRequest`, on a device. */
interface MobUsbRead {
    /** Hands the read to the kernel; false if it refuses. */
    fun queue(): Boolean

    /** Asks the kernel to finish the read now. It still comes back through [MobUsbPort.awaitRead]. */
    fun cancel()

    /** Copies what the finished read received into `into` and returns the count. */
    fun take(into: ByteArray): Int

    fun close()
}

/** Where a session's results go: `pid`, the process the result is for. */
interface MobUsbEvents {
    fun data(pid: Long, bytes: ByteArray, count: Int)
    fun writeComplete(pid: Long, bytes: Int)
    fun controlComplete(pid: Long, bytes: ByteArray, count: Int)

    /** `{:peripheral, :vendor_usb, tag, session, reason}`: `error`, `closed`, `disconnected`. */
    fun event(pid: Long, tag: String, reason: String)
}

/**
 * One open device: its writes and control transfers, its read loop, and how
 * it ends.
 *
 *  - Writes and control transfers run one at a time, in the order called, on
 *    the session's own thread.
 *  - One read loop at most. It keeps [QUEUED_READS] reads with the kernel, so
 *    the device can always send and a pause in the middle of a transfer loses
 *    nothing. [startReading] while it runs does nothing.
 *  - [stopReading] returns once every read is back from the kernel, after
 *    their data has gone out: no data follows it.
 *  - [close] waits for the transfers called before it, then stops the reads
 *    and closes the connection. `closed` is the last event.
 *  - [disconnect] (the device is gone, or the reads can't go on) drops the
 *    transfers still waiting, lets the running one finish, stops the reads
 *    and closes the connection. `disconnected` is the last event.
 *
 * A read is only ever closed after the kernel has handed it back, or once the
 * session is ending and nothing will wait for reads again:
 * `UsbDeviceConnection.requestWait` hands out any finished read of the
 * connection, and one that comes back after it was closed crashes the app.
 *
 * Each result goes to the process that made the call; `closed` and
 * `disconnected` to [owner], the one that opened the session.
 *
 * @param onEnd called once, just before the last event.
 */
class MobUsbSession(
    private val label: String,
    private val owner: Long,
    private val port: MobUsbPort,
    private val events: MobUsbEvents,
    private val onEnd: () -> Unit = {},
    private val warn: (String, Throwable) -> Unit = { _, _ -> },
) {
    private enum class State { OPEN, CLOSING, ENDED }

    private val lock = Any()
    private var state = State.OPEN
    private var reader: Reader? = null
    // Reads the kernel never handed back: closed only after the connection.
    private val stranded = ArrayList<MobUsbRead>()

    private val outgoing: ExecutorService = Executors.newSingleThreadExecutor {
        Thread(it, "MobUsbWrite-$label").apply { isDaemon = true }
    }

    /**
     * Queues a bulk write, after checking its timeout as Mob.VendorUsb does.
     * False once the session is closing or ended.
     */
    fun write(pid: Long, bytes: ByteArray, timeoutMs: Int): Boolean {
        synchronized(lock) { if (state != State.OPEN) return false }
        if (timeoutMs !in 1..MAX_TIMEOUT_MS) {
            events.event(pid, "error", "invalid_timeout")
            return true
        }
        return enqueue { bulkOut(pid, bytes, timeoutMs) }
    }

    private fun bulkOut(pid: Long, bytes: ByteArray, timeoutMs: Int) {
        val written = try {
            port.bulkOut(bytes, timeoutMs)
        } catch (e: Exception) {
            warn("USB write on $label failed", e)
            events.event(pid, "error", "write_failed")
            return
        }
        if (written < 0) {
            events.event(pid, "error", "write_timeout")
        } else {
            events.writeComplete(pid, written)
        }
    }

    /**
     * Queues a control transfer, after checking it as Mob.VendorUsb does.
     * False once the session is closing or ended.
     */
    fun control(
        pid: Long, requestType: Int, request: Int, value: Int, index: Int,
        data: ByteArray, length: Int, timeoutMs: Int
    ): Boolean {
        synchronized(lock) { if (state != State.OPEN) return false }
        controlProblem(requestType, request, value, index, data.size, length, timeoutMs)?.let {
            events.event(pid, "error", it)
            return true
        }
        val receives = requestType and 0x80 != 0
        val buffer = if (receives) ByteArray(length) else data
        return enqueue {
            val count = try {
                port.control(requestType, request, value, index, buffer, buffer.size, timeoutMs)
            } catch (e: Exception) {
                warn("USB control transfer on $label failed", e)
                -1
            }
            if (count < 0) {
                events.event(pid, "error", "control_failed")
            } else {
                events.controlComplete(pid, buffer, if (receives) count else 0)
            }
        }
    }

    private fun enqueue(work: () -> Unit): Boolean = synchronized(lock) {
        if (state != State.OPEN) return false
        // Dropped, without a result, if the session ends before its turn.
        outgoing.execute { if (synchronized(lock) { state != State.ENDED }) work() }
        true
    }

    /**
     * Starts a read loop of `size`-byte reads for `pid`, unless one runs.
     * False once the session is closing or ended.
     */
    fun startReading(pid: Long, size: Int): Boolean = synchronized(lock) {
        if (state != State.OPEN) return false
        val current = reader
        // A stopped loop may still be winding down; the new one waits for it.
        if (current == null || current.stopping) {
            reader = Reader(pid, size, current).also { it.start() }
        }
        true
    }

    /**
     * Stops the read loop and returns once its reads are back and their data
     * delivered. A loop started while this waits is stopped too.
     */
    fun stopReading() {
        while (true) {
            val current = synchronized(lock) { reader?.also { it.stopping = true } } ?: return
            // Joins its predecessors too: each waits for the one before it.
            current.join()
            if (synchronized(lock) { reader === current }) return
        }
    }

    fun close() {
        synchronized(lock) {
            if (state != State.OPEN) return
            state = State.CLOSING
            outgoing.execute {
                stopReading()
                closePort()
                onEnd()
                events.event(owner, "closed", "ok")
            }
            outgoing.shutdown()
        }
    }

    /** Ends the session with `disconnected`. Nothing after a [close]. */
    fun disconnect(reason: String) {
        synchronized(lock) {
            if (state != State.OPEN) return
            state = State.ENDED
        }
        // Off the caller's thread: that is the main thread or the reader,
        // and this waits for both the running transfer and the reader.
        Thread({
            // The transfers still waiting see ENDED and drop out; the running
            // one finishes. Not interrupted: delivering its result must not fail.
            outgoing.shutdown()
            try {
                while (!outgoing.awaitTermination(1, TimeUnit.SECONDS)) continue
            } catch (_: InterruptedException) {
            }
            stopReading()
            closePort()
            onEnd()
            events.event(owner, "disconnected", reason)
        }, "MobUsbEnd-$label").apply { isDaemon = true }.start()
    }

    // After the reads have stopped. Closing the connection discards any read
    // still with the kernel, so the stranded ones can be closed after it.
    private fun closePort() {
        try {
            port.close()
        } catch (e: Exception) {
            warn("closing USB $label failed", e)
        }
        val reads = synchronized(lock) { stranded.toList().also { stranded.clear() } }
        for (read in reads) {
            try { read.close() } catch (e: Exception) { warn("closing a USB read failed", e) }
        }
    }

    private inner class Reader(
        private val pid: Long,
        private val size: Int,
        private val previous: Reader?
    ) : Thread("MobUsbRead-$label") {
        @Volatile var stopping = false

        private val bytes = ByteArray(size)
        private var queued = 0

        init { isDaemon = true }

        override fun run() {
            // Two loops can't wait at once: either could get the other's reads.
            previous?.join()
            val reads = ArrayList<MobUsbRead>(QUEUED_READS)
            var failed = false
            try {
                if (!stopping) {
                    repeat(QUEUED_READS) { port.newRead(size)?.let { reads += it } }
                    for (read in reads) if (read.queue()) queued += 1
                    failed = !read()
                }
            } catch (e: Exception) {
                warn("USB reads on $label failed", e)
                failed = true
            } finally {
                if (!drain(reads)) failed = true
            }
            // Reads that never came back leave the connection unusable for
            // reading; ending the session closes it, which frees them. The
            // state changes before this thread ends, so no loop starts after.
            if (failed) disconnect("io_error")
        }

        // False when the reads can't go on: none left with the kernel, or an
        // error. A detached device ends up here as well, as its reads stop
        // coming back and can't be queued again.
        private fun read(): Boolean {
            var empty = 0
            while (!stopping) {
                if (queued == 0) return false
                val read = try {
                    port.awaitRead(POLL_MS)
                } catch (_: TimeoutException) {
                    continue
                } ?: return false
                queued -= 1
                val count = read.take(bytes)
                if (count > 0) {
                    empty = 0
                    events.data(pid, bytes, count)
                } else if (++empty >= QUEUED_READS) {
                    // Empty reads are zero-length packets, or reads that failed
                    // (a stalled endpoint fails each one at once until it is
                    // cleared). Neither tells a detached device, which ends up
                    // with reads that can't be queued; this keeps a run of them
                    // from spinning, at about 100 reads a second.
                    Thread.sleep(EMPTY_PAUSE_MS)
                }
                if (!stopping && read.queue()) queued += 1
            }
            return true
        }

        // True when every read came back. Their data still goes out, before
        // stopReading returns.
        private fun drain(reads: List<MobUsbRead>): Boolean {
            try {
                for (read in reads) {
                    try { read.cancel() } catch (e: Exception) { warn("cancelling a USB read failed", e) }
                }
                while (queued > 0) {
                    val read = try {
                        port.awaitRead(DRAIN_MS)
                    } catch (_: TimeoutException) {
                        null
                    } ?: break
                    queued -= 1
                    val count = read.take(bytes)
                    if (count > 0) events.data(pid, bytes, count)
                }
            } catch (e: Exception) {
                warn("draining USB reads on $label failed", e)
            } finally {
                if (queued == 0) {
                    for (read in reads) {
                        try { read.close() } catch (e: Exception) { warn("closing a USB read failed", e) }
                    }
                } else {
                    synchronized(lock) { stranded += reads }
                }
            }
            return queued == 0
        }
    }

    companion object {
        const val QUEUED_READS = 16

        // The kernel needs one unbroken piece of memory per read, which
        // phones often don't have in larger sizes.
        const val MAX_READ_BYTES = 16 * 1024

        // A cap that holds on every phone: usbfs refuses a control transfer's
        // data stage over a memory page, and pages are 4 KiB or larger.
        const val MAX_CONTROL_BYTES = 4096

        // 0 means "wait for ever" to Android, which would hold up the queue.
        const val MAX_TIMEOUT_MS = 60_000

        // How long a stop waits, at most, for the read loop to notice it.
        private const val POLL_MS = 100L
        private const val DRAIN_MS = 500L
        private const val EMPTY_PAUSE_MS = 10L

        /** `chunkBytes` within 1..[MAX_READ_BYTES], rounded up to whole packets. */
        fun readSize(chunkBytes: Int, packetSize: Int): Int {
            val packet = packetSize.coerceAtLeast(1)
            return (chunkBytes.coerceIn(1, MAX_READ_BYTES) + packet - 1) / packet * packet
        }

        /**
         * Why a control transfer can't go out, or null when it can: the
         * checks of Mob.VendorUsb.control_transfer/5, in the same order, for
         * a direct :mob_nif call.
         */
        fun controlProblem(
            requestType: Int, request: Int, value: Int, index: Int,
            dataSize: Int, length: Int, timeoutMs: Int
        ): String? {
            val receives = requestType and 0x80 != 0
            return when {
                requestType !in 0..0xFF || request !in 0..0xFF -> "invalid_control_transfer"
                value !in 0..0xFFFF || index !in 0..0xFFFF -> "invalid_control_transfer"
                timeoutMs !in 1..MAX_TIMEOUT_MS -> "invalid_control_transfer"
                receives && (dataSize != 0 || length !in 1..MAX_CONTROL_BYTES) ->
                    "invalid_control_transfer"
                !receives && length != 0 -> "invalid_control_transfer"
                dataSize > MAX_CONTROL_BYTES -> "payload_too_large"
                else -> null
            }
        }
    }
}
