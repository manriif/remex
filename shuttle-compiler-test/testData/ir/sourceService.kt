package test

import shuttle.annotation.ClientService
import shuttle.annotation.Fault
import shuttle.annotation.Function
import shuttle.annotation.Service
import shuttle.client.invocable.Invocation
import shuttle.client.service.ServiceContainer
import shuttle.model.ThrowableModel

@Service(
    id = "test.LocalService",
    functions = [Function("twice", Int::class, Int::class)],
    faults = [Fault("failure", ThrowableModel::class)]
)
interface LocalService

@ClientService(LocalService::class)
abstract class LocalClientService {

    fun failure(model: ThrowableModel, cause: Throwable?): Throwable = IllegalStateException(model.message)
}

fun direct(client: ServiceContainer<out LocalClientService.Provider>): Invocation<Int> =
    (client.services[LocalClientService] as LocalClientService.Impl).`twice$0`(2)
