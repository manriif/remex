// RUN_PIPELINE_TILL: FRONTEND

package test

import shuttle.annotation.ResourceBinding
import shuttle.annotation.ServerService
import shuttle.annotation.Service

interface Ledger {

    fun total(): Int
}

class MemoryLedger : AutoCloseable {

    override fun close() {}
}

@Service(id = "test.LedgerService", resources = [Ledger::class])
interface LedgerService {

    fun open(): Ledger
}

class LedgerFunctions : DelegatedServerServiceFunctions.Ledger {

    override fun total(receiver: MemoryLedger): Int = 0
}

typealias Ledgers = DelegatedServerServiceFunctions.Ledger

// A marker interface written in the header, through an alias too, is not added again.
@ServerService(
    LedgerService::class,
    resources = [ResourceBinding(Ledger::class, MemoryLedger::class)]
)
class DelegatedServerService : Ledgers by LedgerFunctions() {

    override fun open(): MemoryLedger = MemoryLedger()
}

// A member left out is reported by Kotlin.
@ServerService(
    LedgerService::class,
    resources = [ResourceBinding(Ledger::class, MemoryLedger::class)]
)
<!ABSTRACT_MEMBER_NOT_IMPLEMENTED!>class PartialServerService<!> {

    override fun open(): MemoryLedger = MemoryLedger()
}

object First {

    interface Item
}

object Second {

    interface Item
}

// Each marker gets a server interface named like it.
<!MARKER_INTERFACE_CLASH!>@Service(
    id = "test.ItemService",
    handles = [First.Item::class, Second.Item::class]
)<!>
interface ItemService
