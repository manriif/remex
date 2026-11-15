@file:Suppress("FunctionName", "PropertyName")

package shuttle.client.dsl.reference

import shuttle.client.compiler.reference.ReferenceInternal
import shuttle.client.compiler.reference.referenceToString
import shuttle.client.fault.Catchable
import shuttle.reference.BooleanReference
import shuttle.reference.OptionalReference
import shuttle.reference.StringReference

// Any throwable a program holds, like Kotlin's Throwable: its message and cause, tested and
// narrowed to a fault, thrown again or passed as a cause.
public abstract class ThrowableReference internal constructor() :
    ReferenceInternal<ThrowableReference> {

    public abstract val Message: OptionalReference<StringReference>

    public abstract val Cause: OptionalReference<ThrowableReference>

    // Like Kotlin's is: whether it is the fault or one of its descendants.
    public abstract infix fun Is(fault: Catchable<*, *>): BooleanReference

    // Like Kotlin's as: the throwable read as the fault. It fails with a ClassCastException when
    // it is not.
    public abstract fun <T> As(fault: Catchable<*, T>): FaultReference<T>

    // Like Kotlin's as?: absent when it is not the fault.
    public abstract fun <T> AsOrNull(fault: Catchable<*, T>): OptionalReference<FaultReference<T>>

    final override fun toString(): String = referenceToString()
}

// A throwable of a known fault, like a caught exception of a known class, which gives its data.
public abstract class FaultReference<T> internal constructor() : ThrowableReference() {

    public abstract val data: T
}
