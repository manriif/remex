package test

import remex.annotation.ClientService
import remex.annotation.Fault
import remex.annotation.Service
import remex.client.service.ServiceContainer
import remex.stdlib.IllegalStateException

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
