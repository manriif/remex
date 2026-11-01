// RUN_PIPELINE_TILL: FRONTEND

package test

import shuttle.annotation.Fault
import shuttle.fault.Exception

@Fault
open class Parent(val code: Int) : Exception("parent")

// A parameter passed to the parent is read through the inherited property.
@Fault
class Child(code: Int, val detail: String) : Parent(code)

@Fault
class Computed(<!NON_PROPERTY_PARAMETER!>value: Int<!>) : Parent(value * 2)

// A group of faults may be abstract.
@Fault
sealed class Group(message: String?) : Exception(message)
