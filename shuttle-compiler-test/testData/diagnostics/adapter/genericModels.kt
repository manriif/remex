// RUN_PIPELINE_TILL: FRONTEND

package test

import shuttle.annotation.Fault
import shuttle.annotation.FunctionOutput
import shuttle.annotation.FunctionTransfer
import shuttle.annotation.ProgramInput

// A generic model is adapted by an instance of its adapter class, built from the adapters of its
// type arguments.
@FunctionOutput
class Page<T>(val items: List<T>, val next: String?)

@FunctionTransfer
class Box<T>(val value: T)

@ProgramInput
class Pair2<A, B>(val first: A, val second: List<B>)

// A nullable type parameter is not supported yet.
@FunctionOutput
class Optional<T>(val value: <!UNSUPPORTED_TYPE!>T?<!>)

// A bound, a second annotation or a kind without generic support is reported.
<!UNSUPPORTED_GENERIC_MODEL!>@FunctionOutput<!>
class Bounded<T : CharSequence>(val value: T)

<!UNSUPPORTED_GENERIC_MODEL!>@FunctionOutput<!>
<!UNSUPPORTED_GENERIC_MODEL!>@ProgramInput<!>
class Twice<T>(val value: T)

<!UNSUPPORTED_GENERIC_MODEL!>@Fault<!>
class GenericFault<T>(val value: T) : shuttle.<!UNRESOLVED_REFERENCE!>fault<!>.Throwable(null)
