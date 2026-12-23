package test

import remex.adapter.ArgumentsAdapter
import remex.adapter.Mapper
import remex.adapter.OptionalAdapter
import remex.annotation.ClientService
import remex.annotation.Composite
import remex.annotation.Model
import remex.annotation.RemexGeneratedApi
import remex.annotation.ServerService
import remex.annotation.Service
import remex.client.adapter.adapter

class Span(val start: Long, val end: Long)

@Model
class SpanParts(val start: Long, val end: Long)

object SpanMapper : Mapper<Span, SpanParts> {

    override fun map(value: Span): SpanParts = SpanParts(value.start, value.end)

    override fun unmap(transfer: SpanParts): Span = Span(transfer.start, transfer.end)
}

// A nullable model with a nullable leaf, a nested nullable model and a composite.
@Model
class Limit(val value: Int)

@Model
class Range(val start: Int, val end: Int?, val limit: Limit?, val span: Span)

@Model
class Window(val start: Int, val end: Int?)

@Model
class Found(val name: String, val window: Window?)

@Service(
    id = "test.NullableService",
    composites = [Composite(Span::class, SpanMapper::class)]
)
interface NullableService {

    fun find(name: String, range: Range?): Found
}

@ServerService(NullableService::class)
class NullableServerService {

    override fun find(name: String, range: Range?): Found = Found(name, null)
}

@ClientService(NullableService::class)
class NullableClientService

// What the API writer generates for the function that takes more than one plain value.
@OptIn(RemexGeneratedApi::class)
internal object NullableClientServiceSignatures {

    val find16388a8bInput: ArgumentsAdapter =
        ArgumentsAdapter(String.adapter, OptionalAdapter(Range))
}
