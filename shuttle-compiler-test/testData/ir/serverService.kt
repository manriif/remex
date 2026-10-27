package test

import shuttle.annotation.Fault
import shuttle.annotation.Function
import shuttle.annotation.FunctionInput
import shuttle.annotation.FunctionOutput
import shuttle.annotation.ServerService
import shuttle.annotation.Service
import shuttle.model.ThrowableModel
import shuttle.server.service.ServerServiceFactory

@FunctionInput
class Range(val start: Int, val end: Int)

@FunctionInput
class Query(val text: String, val range: Range, val limit: Int?)

@FunctionOutput
class Page(val items: Int, val last: Boolean)

@Service(
    id = "test.TestService",
    functions = [
        Function("ping", Unit::class, Unit::class),
        Function("twice", Int::class, Int::class),
        Function("search", Query::class, Page::class, suspend = true)
    ],
    faults = [Fault("failure", ThrowableModel::class)]
)
interface TestService

@ServerService(TestService::class)
class TestServerService {

    fun ping() {}

    fun twice(value: Int): Int = value * 2

    suspend fun search(text: String, range: Range, limit: Int?): Page =
        Page(range.end - range.start, limit == null)

    fun failure(throwable: Throwable): ThrowableModel? =
        (throwable as? IllegalStateException)?.let { ThrowableModel(it.message) }
}

fun factory(): ServerServiceFactory<TestServerService> = TestServerService
