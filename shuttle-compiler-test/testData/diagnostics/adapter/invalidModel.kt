// RUN_PIPELINE_TILL: FRONTEND

package test

import shuttle.annotation.Input

<!INVALID_MODEL!>@Input<!>
interface Interface

<!INVALID_MODEL!>@Input<!>
object Object

<!INVALID_MODEL!>@Input<!>
abstract class Abstract(val value: Int)

<!INVALID_MODEL!>@Input<!>
class Generic<T>(val value: Int)

<!INVALID_MODEL!>@Input<!>
class NoPrimaryConstructor {
    constructor(value: Int)
}

class Outer {

    <!INVALID_MODEL!>@Input<!>
    inner class Inner(val value: Int)
}
