package shuttle.client.invocable

import kotlin.jvm.JvmInline

public sealed interface InvocationState<out T> {

    public data object Queued : InvocationState<Nothing>

    public data object Running : InvocationState<Nothing>

    public sealed interface Completed<out T> : InvocationState<T>

    @JvmInline
    public value class Executed<T>(public val value: T) : Completed<T>

    @JvmInline
    public value class Failed(public val cause: Throwable) : Completed<Nothing>
}