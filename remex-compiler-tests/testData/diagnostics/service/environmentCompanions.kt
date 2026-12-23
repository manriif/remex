// RUN_PIPELINE_TILL: FRONTEND

package test

import remex.annotation.ClientEnvironment
import remex.annotation.ClientService
import remex.annotation.ServerEnvironment
import remex.annotation.ServerService
import remex.annotation.Service
import remex.client.ClientEnvironmentFactory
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
