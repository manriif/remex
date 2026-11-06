// RUN_PIPELINE_TILL: FRONTEND

package test

import shuttle.adapter.Mapper
import shuttle.annotation.Composite
import shuttle.annotation.Service

enum class Status { Ok }

class Plain(val code: Int)

object StatusMapper : Mapper<Status, Int> {

    override fun map(value: Status): Int = 0

    override fun unmap(transfer: Int): Status = Status.Ok
}

// Not an object.
class ClassMapper : Mapper<Status, Int> {

    override fun map(value: Status): Int = 0

    override fun unmap(transfer: Int): Status = Status.Ok
}

// The transfer is neither a builtin nor a @FunctionTransfer model.
object PlainMapper : Mapper<Status, Plain> {

    override fun map(value: Status): Plain = Plain(0)

    override fun unmap(transfer: Plain): Status = Status.Ok
}

<!INVALID_MAPPER!>@Service(id = "test.ClassMapperService", composites = [Composite(Status::class, ClassMapper::class)])<!>
interface ClassMapperService

<!INVALID_MAPPER!>@Service(id = "test.PlainMapperService", composites = [Composite(Status::class, PlainMapper::class)])<!>
interface PlainMapperService
