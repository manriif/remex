package test

import shuttle.annotation.ClientService
import shuttle.annotation.Fault
import shuttle.annotation.Function
import shuttle.annotation.Service
import shuttle.client.invocable.Invocation
import shuttle.client.service.ServiceContainer
import shuttle.fault.IllegalStateException

@Fault
class Failure(message: String?) : IllegalStateException(message)

@Service(
    id = "test.LocalService",
    functions = [Function("twice", Int::class, Int::class)],
    faults = [Failure::class]
)
interface LocalService

@ClientService(LocalService::class)
abstract class LocalClientService {

    override fun failure(throwable: Throwable): Failure? = null

    override fun failure(model: Failure, cause: Throwable?): Throwable =
        kotlin.IllegalStateException(model.message)
}

fun direct(client: ServiceContainer<out LocalClientService.Provider>): Invocation<Int> =
    (client.services[LocalClientService] as LocalClientService.Impl).`twice$0`(2)
