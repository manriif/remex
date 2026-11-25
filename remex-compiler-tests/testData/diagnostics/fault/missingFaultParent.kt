// RUN_PIPELINE_TILL: FRONTEND

package test

import remex.annotation.Fault
import remex.stdlib.Exception
import remex.stdlib.IllegalStateException

@Fault
<!MISSING_FAULT_PARENT!>class Orphan<!>(val code: Int)

@Fault
class Child(val code: Int) : Exception("child")

@Fault
open class Refused(val code: Int) : IllegalStateException("refused")

open class Plain(code: Int) : Refused(code)

@Fault
<!UNANNOTATED_FAULT_SUPERCLASS!>class Hidden<!>(code: Int) : Plain(code)
