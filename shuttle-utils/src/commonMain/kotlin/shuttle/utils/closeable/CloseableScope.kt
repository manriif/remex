package shuttle.utils.closeable

/**
 * Helper for object implementing [AutoCloseable].
 */
public abstract class CloseableScope : AutoCloseable {

    /**
     * Whether the scope is closed.
     */
    public abstract val closed: Boolean

    /**
     * Notifies about scope closing.
     */
    protected open fun onClose(): Unit = Unit

    /**
     * Throws [IllegalStateException] if [closed] is `true`.
     */
    protected inline fun ensureNotClosed(lazyMessage: () -> String = { "Scope is closed" }) {
        check(!closed, lazyMessage)
    }

    /**
     * Returns [block]'s result or throws [IllegalStateException] if [closed] is `true`.
     */
    @IgnorableReturnValue
    public inline fun <R> notClosed(
        lazyMessage: () -> String = { "Scope is closed" },
        block: () -> R
    ): R {
        check(!closed, lazyMessage)
        return block()
    }
}