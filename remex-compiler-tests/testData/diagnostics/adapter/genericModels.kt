// RUN_PIPELINE_TILL: FRONTEND

package test

import remex.annotation.Defaulted
import remex.annotation.Fault
import remex.annotation.Model
import remex.client.adapter.adapter
import remex.client.dsl.BlockScope
import remex.reference.ClientCallbackReference
import remex.reference.FlowCollectorReference
import remex.reference.IntReference
import remex.reference.OptionalReference
import remex.reference.StringReference

// A generic model is adapted by an instance of its adapter class, built from the adapters of its
// type arguments.
@Model
class Page<T>(val items: List<T>, val next: String?)

@Model
class Box<T>(val value: T)

@Model
class Pair2<A, B>(val first: A, val second: List<B>)

// Its defaults read earlier fields, values of a type parameter too.
@Model
@Defaulted
class Filter<T>(val value: T, val limit: Int = 1, val other: T = value)

// A nullable type parameter is laid out like a nullable value of its argument.
@Model
class Optional<T>(val value: T?)

// The twin takes the adapter of each type argument first, which types its callbacks. A callback
// or a collector takes only its exact type: the client reads its values with the layout of its
// declaration, and a nullable model has a presence that a model lacks.
@Model
@Defaulted
class Request<T>(val value: T, val check: suspend (T) -> Boolean, val other: T? = null)

fun BlockScope<Unit>.requests(
    value: IntReference,
    check: ClientCallbackReference<suspend (Int) -> Boolean>,
    text: ClientCallbackReference<suspend (String) -> Boolean>,
    nullable: ClientCallbackReference<suspend (Int?) -> Boolean>,
    sink: FlowCollectorReference<OptionalReference<StringReference>>
) {
    val ints = Int.adapter.nullable
    val valid = Request.Reference(Int.adapter, value, check, Null)
    val wrong = Request.Reference(Int.adapter, value, <!ARGUMENT_TYPE_MISMATCH!>text<!>, Null)
    val loose = Request.Reference(Int.adapter, value, <!ARGUMENT_TYPE_MISMATCH!>nullable<!>, Null)
    val widened = Request.Reference(ints, value, <!ARGUMENT_TYPE_MISMATCH!>check<!>, Null)
    val strings: FlowCollectorReference<StringReference> = <!INITIALIZER_TYPE_MISMATCH!>sink<!>

    Echo(valid.ToString() + wrong.ToString() + loose.ToString() + widened.ToString())
    Echo(strings.ToString())
}

// A bound or a kind without generic support is reported.
<!UNSUPPORTED_GENERIC_MODEL!>@Model<!>
class Bounded<T : CharSequence>(val value: T)

<!UNSUPPORTED_GENERIC_MODEL!>@Fault<!>
class GenericFault<T>(val value: T) : remex.<!UNRESOLVED_REFERENCE!>fault<!>.Throwable(null)
