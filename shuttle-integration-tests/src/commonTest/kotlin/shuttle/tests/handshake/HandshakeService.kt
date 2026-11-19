package shuttle.tests.handshake

import shuttle.annotation.ClientEnvironment
import shuttle.annotation.ClientService
import shuttle.annotation.Fault
import shuttle.annotation.ServerEnvironment
import shuttle.annotation.ServerService
import shuttle.annotation.Service
import shuttle.stdlib.IllegalStateException

// A service as the client knows it, then servers that changed it in ways the handshake refuses.
// Its faults are abstract groups, so neither side writes matchers.

///////////////////////////////////////////////////////////////////////////
// Client
///////////////////////////////////////////////////////////////////////////

@Fault
sealed class Group(message: String?) : IllegalStateException(message)

@Fault
sealed class Other(message: String?) : IllegalStateException(message)

@Service(id = "test.HandshakeService", faults = [Group::class, Other::class])
interface HandshakeService {

    fun echo(value: Int): Int
}

@ClientService(HandshakeService::class)
class HandshakeClientService

@ClientEnvironment(HandshakeClientService::class)
interface HandshakeClientEnvironment

///////////////////////////////////////////////////////////////////////////
// Retyped function
///////////////////////////////////////////////////////////////////////////

@Service(id = "test.HandshakeService", faults = [Group::class, Other::class])
interface RetypedService {

    fun echo(value: Long): Int
}

@ServerService(RetypedService::class)
class RetypedServerService {

    override fun echo(value: Long): Int = value.toInt()
}

@ServerEnvironment(RetypedServerService::class)
interface RetypedServerEnvironment

///////////////////////////////////////////////////////////////////////////
// Removed fault
///////////////////////////////////////////////////////////////////////////

@Service(id = "test.HandshakeService", faults = [Group::class])
interface TruncatedService {

    fun echo(value: Int): Int
}

@ServerService(TruncatedService::class)
class TruncatedServerService {

    override fun echo(value: Int): Int = value
}

@ServerEnvironment(TruncatedServerService::class)
interface TruncatedServerEnvironment

///////////////////////////////////////////////////////////////////////////
// Reordered faults
///////////////////////////////////////////////////////////////////////////

@Service(id = "test.HandshakeService", faults = [Other::class, Group::class])
interface ReorderedService {

    fun echo(value: Int): Int
}

@ServerService(ReorderedService::class)
class ReorderedServerService {

    override fun echo(value: Int): Int = value
}

@ServerEnvironment(ReorderedServerService::class)
interface ReorderedServerEnvironment

///////////////////////////////////////////////////////////////////////////
// Changed fault fields
///////////////////////////////////////////////////////////////////////////

// The same fault name, now with a code.
object Changed {

    @Fault
    sealed class Group(val code: Int) : IllegalStateException("Group $code")
}

@Service(id = "test.HandshakeService", faults = [Changed.Group::class, Other::class])
interface ChangedService {

    fun echo(value: Int): Int
}

@ServerService(ChangedService::class)
class ChangedServerService {

    override fun echo(value: Int): Int = value
}

@ServerEnvironment(ChangedServerService::class)
interface ChangedServerEnvironment
