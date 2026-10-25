package shuttle.utils.closeable

import kotlin.concurrent.atomics.AtomicBoolean

/**
 * Thread-safe [CloseableScope].
 */
public open class AtomicCloseableScope : CloseableScope() {

    private val _closed: AtomicBoolean = AtomicBoolean(false)

    final override val closed: Boolean
        get() = _closed.load()

    final override fun close() {
        if (_closed.compareAndSet(expectedValue = false, newValue = true)) {
            onClose()
        }
    }
}