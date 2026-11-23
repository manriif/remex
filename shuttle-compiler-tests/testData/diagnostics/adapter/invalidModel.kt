// RUN_PIPELINE_TILL: FRONTEND

package test

import shuttle.annotation.FunctionInput

<!INVALID_MODEL!>@FunctionInput<!>
interface Interface

// An object is a model without fields.
@FunctionInput
object Object

<!INVALID_MODEL!>@FunctionInput<!>
abstract class Abstract(val value: Int)

<!UNSUPPORTED_GENERIC_MODEL!>@FunctionInput<!>
class Generic<T>(val value: Int)

<!INVALID_MODEL!>@FunctionInput<!>
class NoPrimaryConstructor {
    constructor(value: Int)
}

class Outer {

    <!INVALID_MODEL!>@FunctionInput<!>
    inner class Inner(val value: Int)
}
