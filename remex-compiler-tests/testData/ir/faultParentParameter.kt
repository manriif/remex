package test

import remex.annotation.Fault
import remex.stdlib.Exception
import remex.stdlib.RuntimeException

// The message is read back through the inherited property, which is nullable.
@Fault
class Rejected(val code: Int, message: String) : RuntimeException(message)

@Fault
open class Parent(val code: Int) : Exception("parent")

// A named argument passes the parameter too.
@Fault
class Named(code: Int) : Parent(code = code)
