package remex.client.invocable

import kotlin.jvm.JvmInline

/**
 * The state of a call.
 */
public sealed interface CallState<out T> {

    /**
     * The call is not sent to the server yet.
     */
    public data object Queued : CallState<Nothing>

    /**
     * The call reached the server, which runs it.
     */
    public data object Running : CallState<Nothing>

    /**
     * The call completed, with its output or its failure.
     */
    public sealed interface Completed<out T> : CallState<T>

    /**
     * The call gave its [value].
     */
    @JvmInline
    public value class Executed<T>(public val value: T) : Completed<T>

    /**
     * The call failed with [cause].
     */
    @JvmInline
    public value class Failed(public val cause: Throwable) : Completed<Nothing>
}