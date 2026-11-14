// RUN_PIPELINE_TILL: FRONTEND

package test

import shuttle.annotation.Fault
import shuttle.annotation.Service
import shuttle.stdlib.Exception

class Plain(val code: Int)

@Fault
open class Parent(val code: Int) : Exception("parent")

@Fault
class Child(code: Int) : Parent(code)

@Service(id = "test.NotAFault", faults = [<!NOT_A_FAULT!>Plain::class<!>])
interface NotAFaultService

@Service(id = "test.Unlisted", faults = [<!FAULT_PARENT_NOT_LISTED!>Child::class<!>])
interface UnlistedParentService

@Service(id = "test.Valid", faults = [Parent::class, Child::class])
interface ValidService

object Card {

    @Fault
    class Refused : Exception("card")
}

object Bank {

    @Fault
    class Refused : Exception("bank")
}

// A fault is named after its class, so two classes of the same name clash.
@Service(id = "test.Refusals", faults = [Card.Refused::class, <!DUPLICATE_FAULT_NAME!>Bank.Refused::class<!>])
interface RefusalService
