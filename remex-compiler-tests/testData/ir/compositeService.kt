package test

import remex.adapter.ArgumentsAdapter
import remex.adapter.BuiltinAdapters
import remex.adapter.CompositeAdapter
import remex.adapter.Mapper
import remex.annotation.ClientService
import remex.annotation.Composite
import remex.annotation.Model
import remex.annotation.RemexGeneratedApi
import remex.annotation.ServerService
import remex.annotation.Service
import remex.reference.IntReference

enum class Status(val code: Int) { Ok(0), Busy(5) }

object StatusMapper : Mapper<Status, Int> {

    override fun map(value: Status): Int = value.code

    override fun unmap(transfer: Int): Status = Status.entries.first { it.code == transfer }
}

class Span(val start: Long, val end: Long)

@Model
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

// What the API writer generates for the function that takes more than one plain value.
@OptIn(RemexGeneratedApi::class)
internal object CompositeClientServiceSignatures {

    val waitFord9844d34Input: ArgumentsAdapter = ArgumentsAdapter(
        CompositeAdapter<Span, SpanMapper, SpanParts, SpanParts.Reference>(SpanMapper, SpanParts),
        CompositeAdapter<Status, StatusMapper, Int, IntReference>(StatusMapper, BuiltinAdapters.Int)
    )
}
