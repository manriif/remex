package shuttle.tests.split

import shuttle.annotation.Blocking
import shuttle.annotation.ClientEnvironment
import shuttle.annotation.ClientService
import shuttle.annotation.FunctionOutput
import shuttle.annotation.HandleBinding
import shuttle.annotation.ResourceBinding
import shuttle.annotation.ServerEnvironment
import shuttle.annotation.ServerService
import shuttle.annotation.Service
import shuttle.handle.ServerHandle

///////////////////////////////////////////////////////////////////////////
// Shared
///////////////////////////////////////////////////////////////////////////

// A resource and a handle, each with members.
interface Ledger {

    fun add(amount: Int)

    fun total(): Int

    fun snapshot(): Snapshot

    fun threadName(): String
}

interface Account {

    fun balance(): Int

    fun threadName(): String
}

@FunctionOutput
class Snapshot(val account: ServerHandle<Account>, val total: Int)

@Service(id = "test.SplitService", resources = [Ledger::class], handles = [Account::class])
interface SplitService {

    fun open(): Ledger

    fun Ledger.account(): Account
}

///////////////////////////////////////////////////////////////////////////
// Server
///////////////////////////////////////////////////////////////////////////

class MemoryLedger : AutoCloseable {

    var total = 0
    val account = MemoryAccount(this)

    override fun close() = Unit
}

class MemoryAccount(val ledger: MemoryLedger)

// Assembled from one class per marker, the service body implemented in place.
@ServerService(
    SplitService::class,
    resources = [ResourceBinding(Ledger::class, MemoryLedger::class)],
    handles = [HandleBinding(Account::class, MemoryAccount::class)]
)
class SplitServerService(
    ledgers: LedgerFunctions = LedgerFunctions()
) : SplitServerServiceFunctions.Ledger by ledgers,
    SplitServerServiceFunctions.Account by AccountFunctions() {

    override fun open(): MemoryLedger = MemoryLedger()

    override fun account(receiver: MemoryLedger): MemoryAccount = receiver.account
}

// Its handle helpers come from the handles interface. Its blocking member runs off the program
// thread, the service delegating to this class.
class LedgerFunctions : SplitServerServiceFunctions.Ledger, SplitServerServiceHandles {

    override fun add(receiver: MemoryLedger, amount: Int) {
        receiver.total += amount
    }

    override fun total(receiver: MemoryLedger): Int = receiver.total

    override fun snapshot(receiver: MemoryLedger): Snapshot =
        Snapshot(receiver.account.asHandle(), receiver.total)

    @Blocking
    override fun threadName(receiver: MemoryLedger): String = Thread.currentThread().name
}

class AccountFunctions : SplitServerServiceFunctions.Account {

    override fun balance(receiver: MemoryAccount): Int = receiver.ledger.total

    override fun threadName(receiver: MemoryAccount): String = Thread.currentThread().name
}

// A blocking server service makes its delegated members blocking too.
@Blocking
@ServerService(
    SplitService::class,
    resources = [ResourceBinding(Ledger::class, MemoryLedger::class)],
    handles = [HandleBinding(Account::class, MemoryAccount::class)]
)
class BlockingSplitServerService(
    accounts: BlockingSplitServerServiceFunctions.Account = BlockingAccountFunctions()
) : BlockingSplitServerServiceFunctions.Account by accounts {

    override fun open(): MemoryLedger = MemoryLedger()

    override fun account(receiver: MemoryLedger): MemoryAccount = receiver.account

    override fun add(receiver: MemoryLedger, amount: Int) {
        receiver.total += amount
    }

    override fun total(receiver: MemoryLedger): Int = receiver.total

    override fun snapshot(receiver: MemoryLedger): Snapshot =
        Snapshot(receiver.account.asHandle(), receiver.total)

    override fun threadName(receiver: MemoryLedger): String = Thread.currentThread().name
}

class BlockingAccountFunctions : BlockingSplitServerServiceFunctions.Account {

    override fun balance(receiver: MemoryAccount): Int = receiver.ledger.total

    override fun threadName(receiver: MemoryAccount): String = Thread.currentThread().name
}

@ServerEnvironment(SplitServerService::class)
interface SplitServerEnvironment

@ServerEnvironment(BlockingSplitServerService::class)
interface BlockingSplitServerEnvironment

///////////////////////////////////////////////////////////////////////////
// Client
///////////////////////////////////////////////////////////////////////////

@ClientService(SplitService::class)
class SplitClientService

@ClientEnvironment(SplitClientService::class)
interface SplitClientEnvironment
