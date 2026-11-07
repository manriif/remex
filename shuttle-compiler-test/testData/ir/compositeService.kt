package test

import shuttle.adapter.Mapper
import shuttle.annotation.ClientService
import shuttle.annotation.Composite
import shuttle.annotation.Function
import shuttle.annotation.FunctionInput
import shuttle.annotation.FunctionTransfer
import shuttle.annotation.ServerService
import shuttle.annotation.Service

enum class Status(val code: Int) { Ok(0), Busy(5) }

object StatusMapper : Mapper<Status, Int> {

    override fun map(value: Status): Int = value.code

    override fun unmap(transfer: Int): Status = Status.entries.first { it.code == transfer }
}

class Span(val start: Long, val end: Long)

@FunctionTransfer
class SpanParts(val start: Long, val end: Long)

object SpanMapper : Mapper<Span, SpanParts> {

    override fun map(value: Span): SpanParts = SpanParts(value.start, value.end)

    override fun unmap(transfer: SpanParts): Span = Span(transfer.start, transfer.end)
}

@FunctionInput
class Wait(val span: Span, val status: Status)

@Service(
    id = "test.CompositeService",
    functions = [Function("waitFor", Wait::class, Status::class)],
    extensions = [Function("label", Status::class, String::class)],
    composites = [
        Composite(Status::class, StatusMapper::class),
        Composite(Span::class, SpanMapper::class)
    ]
)
interface CompositeService

// Both sides hold the composites themselves.
@ServerService(CompositeService::class)
class CompositeServerService {

    override fun waitFor(span: Span, status: Status): Status = status

    override fun label(value: Status): String = value.name
}

@ClientService(CompositeService::class)
abstract class CompositeClientService
