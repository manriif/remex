package test

import shuttle.adapter.Mapper
import shuttle.annotation.ClientService
import shuttle.annotation.Composite
import shuttle.annotation.Function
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

@FunctionInput
class Query(val name: String, val range: Range?)

@FunctionOutput
class Window(val start: Int, val end: Int?)

@FunctionOutput
class Found(val name: String, val window: Window?)

@Service(
    id = "test.NullableService",
    functions = [Function("find", Query::class, Found::class)],
    composites = [Composite(Span::class, SpanMapper::class)]
)
interface NullableService

@ServerService(NullableService::class)
class NullableServerService {

    override fun find(name: String, range: Range?): Found = Found(name, null)
}

@ClientService(NullableService::class)
abstract class NullableClientService
