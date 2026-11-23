package test

import shuttle.adapter.Mapper
import shuttle.annotation.ClientService
import shuttle.annotation.Composite
import shuttle.annotation.FunctionInput
import shuttle.annotation.FunctionOutput
import shuttle.annotation.FunctionTransfer
import shuttle.annotation.ServerService
import shuttle.annotation.Service

class Span(val start: Long, val end: Long)

@FunctionTransfer
class SpanParts(val start: Long, val end: Long)

object SpanMapper : Mapper<Span, SpanParts> {

    override fun map(value: Span): SpanParts = SpanParts(value.start, value.end)

    override fun unmap(transfer: SpanParts): Span = Span(transfer.start, transfer.end)
}

// A nullable model with a nullable leaf, a nested nullable model and a composite.
@FunctionInput
class Limit(val value: Int)

@FunctionInput
class Range(val start: Int, val end: Int?, val limit: Limit?, val span: Span)

@FunctionOutput
class Window(val start: Int, val end: Int?)

@FunctionOutput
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

// What the API writer generates for the inputs crossing through models.
internal object NullableClientServiceSignatures {

    @FunctionInput
    class Find16388a8bInput(val name: String, val range: Range?)
}
