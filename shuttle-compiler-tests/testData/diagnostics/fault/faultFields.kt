// RUN_PIPELINE_TILL: FRONTEND

package test

import shuttle.annotation.Fault
import shuttle.annotation.FunctionTransfer
import shuttle.resource.ResourceHandle
import shuttle.stdlib.Exception

interface Connection

@FunctionTransfer
class Opened(val connection: ResourceHandle<Connection>)

@FunctionTransfer
sealed class Shape {

    @FunctionTransfer
    class Circle(val radius: Int) : Shape()
}

@FunctionTransfer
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
