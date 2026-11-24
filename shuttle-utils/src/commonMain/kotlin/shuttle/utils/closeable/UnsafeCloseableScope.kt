package shuttle.utils.closeable

/**
 * A [CloseableScope] that only one thread uses.
 */
public open class UnsafeCloseableScope : CloseableScope() {

    final override var closed: Boolean = false
        private set

    final override fun close() {
        if (!closed) {
            closed = true
            onClose()
        }
    }
}