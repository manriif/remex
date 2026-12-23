// RUN_PIPELINE_TILL: FRONTEND

package test

import kotlinx.coroutines.flow.Flow
import remex.adapter.Adapter
import remex.annotation.Model
import remex.annotation.RemexGeneratedApi
import remex.annotation.TypeArgumentAdapter
import remex.client.adapter.adapter
import remex.client.adapter.collector
import remex.client.adapter.flow
import remex.client.dsl.BlockScope
import remex.handle.ServerHandle
import remex.reference.FlowReference
import remex.reference.IntReference
import remex.reference.Reference

interface Volume

@Model
class Step(val index: Int)

@Model
class Flows(val steps: Flow<Step>)

@Model
class Found(val volume: ServerHandle<Volume>)

@Model
class Listener(val report: suspend (Int) -> Unit)

@Model
class Wrapped(val flows: List<Flows?>)

// Stands for the program function of `fun <T> keep(value: T): T`, which the API generation
// writes.
@OptIn(RemexGeneratedApi::class)
fun <T, TReference : Reference> BlockScope<*>.Keep(
    @TypeArgumentAdapter t: Adapter<T, TReference>,
    value: TReference
): TReference = value

// Every adapter has the same type, so the plugin checks the ones that a place cannot take.
fun BlockScope<Unit>.adapters(
    step: Step.Reference,
    flows: Flows.Reference,
    found: Found.Reference,
    listener: Listener.Reference,
    wrapped: Wrapped.Reference,
    stream: FlowReference<IntReference>
) {
    // A collection crosses whole, so no element is a flow or a collector. A model that holds one
    // is an element like another.
    val steps by MutableListOf(Step)
    val held by MutableListOf(Flows)
    val handles by MutableSetOf(Found)
    val streams by MutableListOf(<!UNSUPPORTED_ELEMENT!>Step.flow<!>)
    val sinks by MutableSetOf(<!UNSUPPORTED_ELEMENT!>Int.adapter.collector<!>)
    val arrays by ArrayOf(<!UNSUPPORTED_ELEMENT!>Int.adapter.flow<!>)
    val built by BuildList(<!UNSUPPORTED_ELEMENT!>Int.adapter.flow<!>) { }
    val entries by MutableMapOf(String.adapter, <!UNSUPPORTED_ELEMENT!>Int.adapter.flow<!>)
    val keys by EmptyMap(<!UNSUPPORTED_ELEMENT!>Int.adapter.flow<!>, Int.adapter)
    val empty by EmptyList(<!UNSUPPORTED_ELEMENT!>Int.adapter.collector<!>)
    val none by EmptySet(<!UNSUPPORTED_ELEMENT!>Step.flow<!>)

    // A value of a type parameter crosses as plain data, at any depth.
    val kept by Keep(Step, step)
    val number by Keep(Int.adapter.nullable, Literal(5))
    val streamed by Keep(<!UNSUPPORTED_TYPE_ARGUMENT!>Flows<!>, flows)
    val handled by Keep(<!UNSUPPORTED_TYPE_ARGUMENT!>Found<!>, found)
    val called by Keep(<!UNSUPPORTED_TYPE_ARGUMENT!>Listener<!>, listener)
    val nested by Keep(<!UNSUPPORTED_TYPE_ARGUMENT!>Wrapped<!>, wrapped)
    val flow by Keep(<!UNSUPPORTED_TYPE_ARGUMENT!>Int.adapter.flow<!>, stream)

    Echo(steps.ToString() + held.ToString() + handles.ToString() + streams.ToString())
    Echo(sinks.ToString() + arrays.ToString() + built.ToString() + entries.ToString())
    Echo(keys.ToString() + empty.ToString() + none.ToString() + kept.ToString())
    Echo(number.ToString() + streamed.ToString() + handled.ToString() + called.ToString())
    Echo(nested.ToString() + flow.ToString())
}
