package shuttle.client.invocable

import kotlin.jvm.JvmInline

public sealed interface CallState<out T> {

    public data object Queued : CallState<Nothing>

    public data object Running : CallState<Nothing>

    public sealed interface Completed<out T> : CallState<T>

    @JvmInline
    public value class Executed<T>(public val value: T) : Completed<T>

    @JvmInline
    public value class Failed(public val cause: Throwable) : Completed<Nothing>
}