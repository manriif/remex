// RUN_PIPELINE_TILL: FRONTEND

package test

import shuttle.adapter.Mapper
import shuttle.annotation.Composite
import shuttle.annotation.Service

sealed class Code(val value: Int) {

    sealed class Failure(value: Int) : Code(value)

    data object Busy : Failure(5)

    data object Ok : Code(0)
}

object CodeMapper : Mapper<Code, Int> {

    override fun map(value: Code): Int = value.value

    override fun unmap(transfer: Int): Code = if (transfer == 0) Code.Ok else Code.Busy
}

object FailureMapper : Mapper<Code.Failure, Int> {

    override fun map(value: Code.Failure): Int = value.value

    override fun unmap(transfer: Int): Code.Failure = Code.Busy
}

// A subtype crosses through the composite of its supertype, without a declaration.
@Service(id = "test.CodeService", composites = [Composite(Code::class, CodeMapper::class)])
interface CodeService {

    fun last(): Code.Failure

    fun describe(failure: Code.Failure): String
}

// Its own composite would map it apart from its supertype.
@Service(
    id = "test.FailureService",
    composites = [
        Composite(Code::class, CodeMapper::class),
        <!COMPOSITE_SUBTYPE!>Composite(Code.Failure::class, FailureMapper::class)<!>
    ]
)
interface FailureService
