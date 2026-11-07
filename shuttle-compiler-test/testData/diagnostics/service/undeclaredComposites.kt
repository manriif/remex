// RUN_PIPELINE_TILL: FRONTEND

package test

import shuttle.adapter.Mapper
import shuttle.annotation.Composite
import shuttle.annotation.Function
import shuttle.annotation.FunctionInput
import shuttle.annotation.FunctionOutput
import shuttle.annotation.Service

enum class Status { Ok }

object StatusMapper : Mapper<Status, Int> {

    override fun map(value: Status): Int = 0

    override fun unmap(transfer: Int): Status = Status.Ok
}

@FunctionInput
class Check(val status: Status)

@FunctionInput
class Nested(val check: Check?)

@FunctionOutput
class Report(val status: Status)

// Declares the composite, so the twins of the module map it.
@Service(
    id = "test.StatusService",
    functions = [Function("checkStatus", Check::class, Int::class)],
    composites = [Composite(Status::class, StatusMapper::class)]
)
interface StatusService

// Depends on the service declaring it.
@Service(
    id = "test.DependentService",
    functions = [Function("checkStatus", Nested::class, Report::class)],
    dependencies = [StatusService::class]
)
interface DependentService

// Uses it without declaring it, in an input nested below a nullable model and in an output.
<!UNDECLARED_COMPOSITE, UNDECLARED_COMPOSITE!>@Service(
    id = "test.UndeclaredService",
    functions = [
        Function("checkNested", Nested::class, Int::class),
        Function("report", Int::class, Report::class)
    ]
)<!>
interface UndeclaredService
