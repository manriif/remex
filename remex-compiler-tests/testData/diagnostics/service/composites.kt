// RUN_PIPELINE_TILL: FRONTEND

package test

import remex.adapter.Mapper
import remex.annotation.Composite
import remex.annotation.Service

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

// The transfer is neither a builtin nor a @Model model.
object PlainMapper : Mapper<Status, Plain> {

    override fun map(value: Status): Plain = Plain(0)

    override fun unmap(transfer: Plain): Status = Status.Ok
}

@Service(id = "test.ClassMapperService", composites = [<!INVALID_MAPPER!>Composite(Status::class, ClassMapper::class)<!>])
interface ClassMapperService

@Service(id = "test.PlainMapperService", composites = [<!INVALID_MAPPER!>Composite(Status::class, PlainMapper::class)<!>])
interface PlainMapperService

// A builtin crosses as it is.
object TextMapper : Mapper<String, Int> {

    override fun map(value: String): Int = value.length

    override fun unmap(transfer: Int): String = transfer.toString()
}

@Service(id = "test.BuiltinService", composites = [<!BUILTIN_COMPOSITE!>Composite(String::class, TextMapper::class)<!>])
interface BuiltinService
