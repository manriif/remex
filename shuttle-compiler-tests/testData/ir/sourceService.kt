package test

import shuttle.annotation.ClientService
import shuttle.annotation.Fault
import shuttle.annotation.Service
import shuttle.client.service.ServiceContainer
import shuttle.stdlib.IllegalStateException

@Fault
class Failure(message: String?) : IllegalStateException(message)

@Service(
    id = "test.LocalService",
    faults = [Failure::class]
)
interface LocalService {

    fun twice(value: Int): Int
}

@ClientService(LocalService::class)
class LocalClientService {

    override fun failure(throwable: Throwable): Failure? = null

    override fun failure(model: Failure, cause: Throwable?): Throwable =
        kotlin.IllegalStateException(model.message)
}

suspend fun direct(client: ServiceContainer<out LocalClientService.Provider>): Int =
    client.services[LocalClientService].`twice$72109b6f`(2)
