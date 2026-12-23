// RUN_PIPELINE_TILL: FRONTEND

package test

import kotlinx.coroutines.flow.Flow
import remex.annotation.Fault
import remex.annotation.Model
import remex.handle.ResourceHandle
import remex.handle.ServerHandle
import remex.stdlib.Exception

interface Connection

interface Volume

@Model
class Opened(val connection: ResourceHandle<Connection>)

@Model
sealed class Shape {

    @Model
    class Circle(val radius: Int) : Shape()
}

@Model
class Point(val x: Int, val y: Int)

// A fault outlives the call raising it, so it holds no resource, in its nested models neither, at
// any depth.
@Fault
class Leaked(val connection: <!RESOURCE_IN_FAULT!>ResourceHandle<Connection><!>) : Exception("leaked")

@Fault
class NestedLeak(val opened: <!RESOURCE_IN_FAULT!>Opened<!>) : Exception("nested")

@Fault
class ListLeak(val connections: <!RESOURCE_IN_FAULT!>List<ResourceHandle<Connection>><!>) : Exception("list")

@Fault
class MapLeak(val connections: <!RESOURCE_IN_FAULT!>Map<String, ResourceHandle<Connection>><!>) : Exception("map")

// Builtins, byte arrays, nullable values, models, sealed values and collections of them are values.
@Fault
class Plain(val code: Int, val data: ByteArray, val note: String?, val at: Point) : Exception("plain")

@Fault
class Shaped(val shape: Shape, val shapes: Map<String, List<Shape>>) : Exception("shaped")

@Fault
class Listed(val codes: List<Int>, val tags: Set<String>?) : Exception("listed")

// A fault crosses whole to the client, so it holds no stream, no callback and no server handle,
// in its nested models neither.
@Model
class Steps(val steps: Flow<Int>)

@Model
class Listener(val report: suspend (Int) -> Unit)

@Fault
class Streamed(val steps: <!UNSUPPORTED_FAULT_FIELD!>Flow<Int><!>) : Exception("streamed")

@Fault
class NestedStream(val steps: <!UNSUPPORTED_FAULT_FIELD!>Steps<!>) : Exception("nested")

@Fault
class Notified(val report: <!UNSUPPORTED_TYPE!>suspend (Int) -> Unit<!>) : Exception("notified")

@Fault
class Listened(val listener: <!UNSUPPORTED_FAULT_FIELD!>Listener<!>) : Exception("listened")

@Fault
class Kept(val volume: <!UNSUPPORTED_FAULT_FIELD!>ServerHandle<Volume><!>) : Exception("kept")
