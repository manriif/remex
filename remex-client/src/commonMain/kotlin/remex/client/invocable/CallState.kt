package remex.client.invocable

import kotlin.jvm.JvmInline

/**
 * The state of a [Call], which goes from [Queued] to [Running], then to [Executed] or [Failed].
 *
 * @param T the type of the output of the call
 */
public sealed interface CallState<out T> {

    /**
     * The call waits to be sent to the server.
     */
    public data object Queued : CallState<Nothing>

    /**
     * The call reached the server, which runs it.
     */
    public data object Running : CallState<Nothing>

    /**
     * The call ended, with its output or its failure.
     */
    public sealed interface Completed<out T> : CallState<T>

    /**
     * The call gave its output, [value].
     */
    @JvmInline
    public value class Executed<T>(public val value: T) : Completed<T>

    /**
     * The call failed with [cause], like a fault of a service, or a `CancellationException` when
     * it was cancelled.
     */
    @JvmInline
    public value class Failed(public val cause: Throwable) : Completed<Nothing>
}
