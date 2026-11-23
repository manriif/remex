package test

import shuttle.adapter.Mapper
import shuttle.annotation.ClientService
import shuttle.annotation.Composite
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

@Service(
    id = "test.CompositeService",
    composites = [
        Composite(Status::class, StatusMapper::class),
        Composite(Span::class, SpanMapper::class)
    ]
)
interface CompositeService {

    fun waitFor(span: Span, status: Status): Status

    fun Status.label(): String
}

// Both sides hold the composites themselves.
@ServerService(CompositeService::class)
class CompositeServerService {

    override fun waitFor(span: Span, status: Status): Status = status

    override fun label(receiver: Status): String = receiver.name
}

@ClientService(CompositeService::class)
class CompositeClientService

// What the API writer generates for the inputs crossing through models.
internal object CompositeClientServiceSignatures {

    @FunctionInput
    class WaitFord9844d34Input(val span: Span, val status: Status)
}
