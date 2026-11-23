// RUN_PIPELINE_TILL: FRONTEND

package test

import shuttle.annotation.Fault
import shuttle.stdlib.Exception

@Fault
open class Parent(val code: Int) : Exception("parent")

// A parameter passed to the parent is read through the inherited property.
@Fault
class Child(code: Int, val detail: String) : Parent(code)

// Passed by name too.
@Fault
class Named(code: Int, val detail: String) : Parent(code = code)

// A parameter may be narrower than the inherited property it is read back through.
@Fault
class Narrower(message: String) : Exception(message)

@Fault
class Computed(<!NON_PROPERTY_PARAMETER!>value: Int<!>) : Parent(value * 2)

// The name matches, but the parent receives another value.
@Fault
class Doubled(<!NON_PROPERTY_PARAMETER!>code: Int<!>) : Parent(code * 2)

@Fault
class Ignored(<!NON_PROPERTY_PARAMETER!>message: String?<!>) : Exception("fixed")

// The parameter must fill the parent parameter of its name.
@Fault
class Renamed(<!NON_PROPERTY_PARAMETER!>description: String<!>) : Exception(description)

// A group of faults may be abstract.
@Fault
sealed class Group(message: String?) : Exception(message)
