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

// A fault travels as plain values, those of its nested models included, at any depth.
@Fault
class Leaked(val connection: <!UNSUPPORTED_FAULT_FIELD!>ResourceHandle<Connection><!>) : Exception("leaked")

@Fault
class NestedLeak(val opened: <!UNSUPPORTED_FAULT_FIELD!>Opened<!>) : Exception("nested")

@Fault
class ListLeak(val connections: <!UNSUPPORTED_FAULT_FIELD!>List<ResourceHandle<Connection>><!>) : Exception("list")

@Fault
class MapLeak(val connections: <!UNSUPPORTED_FAULT_FIELD!>Map<String, ResourceHandle<Connection>><!>) : Exception("map")

@Fault
class SealedLeak(val shape: <!UNSUPPORTED_FAULT_FIELD!>Shape<!>) : Exception("sealed")

@Fault
class DeepSealedLeak(val shapes: <!UNSUPPORTED_FAULT_FIELD!>Map<String, List<Shape>><!>) : Exception("deep")

@Fault
class Listed(val codes: <!UNSUPPORTED_FAULT_FIELD!>List<Int><!>) : Exception("listed")

// Builtins, byte arrays, nullable values and models of them are plain values.
@Fault
class Plain(val code: Int, val data: ByteArray, val note: String?, val at: Point) : Exception("plain")
