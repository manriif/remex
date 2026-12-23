// RUN_PIPELINE_TILL: FRONTEND

package test

import remex.annotation.Model

<!INVALID_MODEL!>@Model<!>
interface Interface

// An object is a model without fields.
@Model
object Object

<!INVALID_MODEL!>@Model<!>
abstract class Abstract(val value: Int)

<!INVALID_MODEL!>@Model<!>
class NoPrimaryConstructor {
    constructor(value: Int)
}

class Outer {

    <!INVALID_MODEL!>@Model<!>
    inner class Inner(val value: Int)
}
