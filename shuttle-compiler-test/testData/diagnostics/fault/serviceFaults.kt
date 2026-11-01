// RUN_PIPELINE_TILL: FRONTEND

package test

import shuttle.annotation.Fault
import shuttle.annotation.Service
import shuttle.fault.Exception

class Plain(val code: Int)

@Fault
open class Parent(val code: Int) : Exception("parent")

@Fault
class Child(code: Int) : Parent(code)

<!NOT_A_FAULT!>@Service(id = "test.NotAFault", faults = [Plain::class])<!>
interface NotAFaultService

<!FAULT_PARENT_NOT_LISTED!>@Service(id = "test.Unlisted", faults = [Child::class])<!>
interface UnlistedParentService

@Service(id = "test.Valid", faults = [Parent::class, Child::class])
interface ValidService
