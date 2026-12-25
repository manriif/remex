/**
 * Copyright (C) 2026 Maanrifa Bacar Ali
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
@file:Suppress("unused")

package remex.tests.split

import remex.annotation.Blocking
import remex.annotation.ClientEnvironment
import remex.annotation.ClientService
import remex.annotation.HandleBinding
import remex.annotation.Model
import remex.annotation.ResourceBinding
import remex.annotation.ServerEnvironment
import remex.annotation.ServerService
import remex.annotation.Service
import remex.handle.ServerHandle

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

@Model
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
class SplitServerService(ledgers: LedgerFunctions = LedgerFunctions()) :
    SplitServerServiceFunctions.Ledger by ledgers,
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
