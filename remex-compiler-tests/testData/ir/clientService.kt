@file:OptIn(RemexGeneratedApi::class)

package test

import remex.annotation.ClientService
import remex.annotation.Inline
import remex.annotation.Service
import remex.annotation.RemexGeneratedApi
import remex.client.service.ClientServiceFactory
import remex.client.dsl.BlockScope
import remex.client.service.ServiceContainer
import remex.reference.IntReference

@Service(id = "test.TestService")
interface TestService {

    fun twice(value: Int): Int

    @Inline
    fun Int.orZero(fallback: () -> Int): Int
}

// The client service overrides its inline functions without the generated API.
@ClientService(TestService::class)
class TestClientService {

    context(provider: Provider)
    override fun <R> BlockScope<R>.orZero(
        receiver: IntReference,
        fallback: BlockScope<R>.() -> IntReference
    ): IntReference = fallback()
}

suspend fun direct(client: ServiceContainer<out TestClientService.Provider>): Int =
    client.services[TestClientService].`twice$72109b6f`(5)

fun factory(): ClientServiceFactory<TestClientService, TestClientService.Stub> =
    TestClientService

fun service(provider: TestClientService.Provider): TestClientService =
    provider[TestClientService].service
