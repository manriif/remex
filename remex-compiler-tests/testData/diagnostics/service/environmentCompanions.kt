// RUN_PIPELINE_TILL: FRONTEND

package test

import remex.annotation.ClientEnvironment
import remex.annotation.ClientService
import remex.annotation.RemexGeneratedApi
import remex.annotation.ServerEnvironment
import remex.annotation.ServerService
import remex.annotation.Service
import remex.client.ClientEnvironmentFactory
import remex.client.service.ClientStubFactory
import remex.server.ServerEnvironmentDefinition

@Service(id = "test.CompanionService")
interface CompanionService {

    fun twice(value: Int): Int
}

@ServerService(CompanionService::class)
class CompanionServerService {

    override fun twice(value: Int): Int = value * 2
}

@ClientService(CompanionService::class)
class CompanionClientService

// An environment may declare its own companion, which receives the generated invoke.
@ServerEnvironment(CompanionServerService::class)
interface CompanionServerEnvironment {

    companion object
}

@ClientEnvironment(CompanionClientService::class)
interface CompanionClientEnvironment {

    companion object
}

fun server(): ServerEnvironmentDefinition<Unit> =
    CompanionServerEnvironment { CompanionServerService() }

fun client(): ClientEnvironmentFactory<CompanionClientEnvironment> = CompanionClientEnvironment()

// A client service may declare its own companion too, which receives the generated factory.
@ClientService(CompanionService::class)
class FactoryClientService {

    companion object
}

@OptIn(RemexGeneratedApi::class)
fun factory(): ClientStubFactory<FactoryClientService, FactoryClientService.Stub> =
    FactoryClientService
