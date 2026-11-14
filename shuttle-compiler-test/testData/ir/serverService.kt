@file:OptIn(ShuttleGeneratedApi::class)

package test

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.asFlow
import shuttle.annotation.Fault
import shuttle.annotation.FunctionInput
import shuttle.annotation.FunctionOutput
import shuttle.annotation.ServerService
import shuttle.annotation.Service
import shuttle.annotation.ShuttleGeneratedApi
import shuttle.server.service.ServerServiceFactory
import shuttle.stdlib.IllegalStateException

@FunctionInput
class Range(val start: Int, val end: Int)

@FunctionInput
class Query(val text: String, val range: Range, val limit: Int?)

@FunctionOutput
class Page(val items: Int, val last: Boolean)

@FunctionInput
class Pages(val pages: Flow<Range>, val sink: FlowCollector<Page>)

// Collected before the call, so the function needs no suspend.
@FunctionInput
class Batch(val ranges: List<Range>, val tags: Set<String>, val codes: Array<Int>)

// Below an absent model, the stream is never read.
@FunctionInput
class MaybePages(val pages: Pages?, val batch: Batch?)

@Fault
sealed class SearchFault(message: String?) : IllegalStateException(message)

@Fault
open class Failure(val code: Int) : SearchFault("Search failed")

@Fault
class Timeout(code: Int, val seconds: Long) : Failure(code)

@Service(
    id = "test.TestService",
    faults = [SearchFault::class, Failure::class, Timeout::class]
)
interface TestService {

    fun ping()

    fun twice(value: Int): Int

    suspend fun search(text: String, range: Range, limit: Int?): Page

    suspend fun paginate(pages: Flow<Range>, sink: FlowCollector<Page>)

    fun count(ranges: List<Range>, tags: Set<String>, codes: Array<Int>): Int

    suspend fun paginateIfAny(pages: Pages?, batch: Batch?)

    fun sizes(count: Int): Flow<Int>
}

@ServerService(TestService::class)
class TestServerService {

    override fun ping() {}

    override fun twice(value: Int): Int = value * 2

    override suspend fun search(text: String, range: Range, limit: Int?): Page =
        Page(range.end - range.start, limit == null)

    override suspend fun paginate(pages: Flow<Range>, sink: FlowCollector<Page>) {
        pages.collect { sink.emit(Page(it.end - it.start, false)) }
    }

    override fun count(ranges: List<Range>, tags: Set<String>, codes: Array<Int>): Int =
        ranges.size + tags.size + codes.size

    override suspend fun paginateIfAny(pages: Pages?, batch: Batch?) {
        pages?.let { paginate(it.pages, it.sink) }
    }

    override fun sizes(count: Int): Flow<Int> = (1..count).asFlow()

    override fun failure(throwable: Throwable): Failure? = when (throwable) {
        is kotlin.IllegalStateException -> Failure(1)
        is ArithmeticException -> Failure(2)
        else -> null
    }

    override fun timeout(throwable: Throwable): Timeout? = null

    override fun failure(model: Failure, cause: Throwable?): Throwable =
        kotlin.IllegalStateException(model.message, cause)

    override fun timeout(model: Timeout, cause: Throwable?): Throwable =
        kotlin.IllegalStateException(model.message, cause)
}

fun factory(): ServerServiceFactory<TestServerService> = TestServerService
