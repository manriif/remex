package shuttle.collection

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.fold
import shuttle.annotation.ClientEnvironment
import shuttle.annotation.ClientService
import shuttle.annotation.Function
import shuttle.annotation.FunctionInput
import shuttle.annotation.ProgramInput
import shuttle.annotation.ProgramOutput
import shuttle.annotation.ServerEnvironment
import shuttle.annotation.ServerService
import shuttle.annotation.Service

// Functions take flows, so the server handles each element as it arrives.
@FunctionInput
class Numbers(val values: Flow<Int>)

@Service(
    id = "test.CollectionService",
    functions = [Function("sum", Numbers::class, Int::class, suspend = true)]
)
interface CollectionService

// Plain collections, as an existing app model has them. Programs read them as flows.
@ProgramInput
class Point(val x: Int, val y: Int)

@ProgramInput
class Batch(
    val values: List<Int>,
    val names: Set<String>,
    val words: Array<String>,
    val points: List<Point>
)

@ProgramOutput
class Total(val sum: Int, val count: Int, val area: Int)

///////////////////////////////////////////////////////////////////////////
// Server
///////////////////////////////////////////////////////////////////////////

@ServerService(CollectionService::class)
class CollectionServerService {

    override suspend fun sum(values: Flow<Int>): Int = values.fold(0) { sum, value ->
        sum + value
    }
}

@ServerEnvironment(CollectionServerService::class)
interface CollectionServerEnvironment

///////////////////////////////////////////////////////////////////////////
// Client
///////////////////////////////////////////////////////////////////////////

@ClientService(CollectionService::class)
abstract class CollectionClientService

@ClientEnvironment(CollectionClientService::class)
interface CollectionClientEnvironment
