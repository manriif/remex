// RUN_PIPELINE_TILL: FRONTEND

package test

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import shuttle.annotation.Blocking
import shuttle.annotation.ServerService
import shuttle.annotation.Service

@Service(id = "test.BlockingService")
interface BlockingService {

    fun read(): Int

    suspend fun wait(): Int

    fun values(): Flow<Int>
}

// A suspend function and a flow choose their own context.
@ServerService(BlockingService::class)
class BlockingServerService {

    @Blocking
    override fun read(): Int = 1

    <!BLOCKING_SUSPEND!>@Blocking<!>
    override suspend fun wait(): Int = 2

    <!BLOCKING_FLOW!>@Blocking<!>
    override fun values(): Flow<Int> = flowOf(3)
}

// Written first, an annotation the plugin does not register is read safely.
@Blocking
@ServerService(BlockingService::class)
class FirstBlockingServerService {

    override fun read(): Int = 1

    override suspend fun wait(): Int = 2

    override fun values(): Flow<Int> = flowOf(3)
}
