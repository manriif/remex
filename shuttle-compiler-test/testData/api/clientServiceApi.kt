// RUN_PIPELINE_TILL: FRONTEND

package test

import shuttle.annotation.ClientService
import shuttle.annotation.Fault
import shuttle.annotation.Function
import shuttle.annotation.FunctionInput
import shuttle.annotation.FunctionOutput
import shuttle.annotation.Receiver
import shuttle.annotation.Service
import shuttle.model.ThrowableModel

@FunctionInput
@Receiver
class Range(val start: Int, val end: Int)

@FunctionInput
class Query(val text: String, val limit: Int?)

@FunctionOutput
class Page(val items: Int, val last: Boolean)

@Service(
    id = "test.ApiService",
    functions = [
        Function("ping", Unit::class, Unit::class),
        Function("twice", Int::class, Int::class),
        Function("size", Range::class, Int::class),
        Function("search", Query::class, Page::class, suspend = true)
    ],
    faults = [Fault("failure", ThrowableModel::class)]
)
interface ApiService

@ClientService(ApiService::class)
abstract class ApiClientService {

    fun failure(model: ThrowableModel, cause: Throwable?): Throwable = IllegalStateException(model.message, cause)
}
