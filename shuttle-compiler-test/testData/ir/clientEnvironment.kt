package test

import shuttle.annotation.ClientEnvironment
import shuttle.client.ClientEnvironmentFactory
import shuttle.client.ShuttleClient
import shuttle.client.dsl.BlockScope
import shuttle.client.dsl.reference.IntReference
import shuttle.client.invocable.Invocation
import shuttle.client.service.IntClientService
import shuttle.client.service.countOneBits
import shuttle.client.service.dsl.CountOneBits

@ClientEnvironment(IntClientService::class)
interface TestEnvironment

fun factory(): ClientEnvironmentFactory<TestEnvironment> = TestEnvironment

fun direct(client: ShuttleClient<TestEnvironment>, value: Int): Invocation<Int> = client.countOneBits(value)

context(environment: TestEnvironment, scope: BlockScope<*>)
fun program(value: IntReference): IntReference = value.CountOneBits()
