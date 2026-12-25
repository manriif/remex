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
package remex.tests.payment

import kotlinx.coroutines.test.runTest
import remex.client.ClientEnvironmentFactory
import remex.client.RemexClient
import remex.client.stdlib.dsl.IllegalStateException
import remex.server.RemexServer
import remex.server.ServerEnvironmentDefinition
import remex.tests.TestTransport
import remex.tests.payment.dsl.CardExpired
import remex.tests.payment.dsl.Charge
import remex.tests.payment.dsl.Declined
import remex.tests.payment.dsl.PaymentFault
import remex.tests.payment.dsl.PaymentRefused
import remex.tests.payment.dsl.Rejected
import remex.tests.payment.dsl.Throw
import remex.tests.payment.legacy.LegacyPaymentClientEnvironment
import remex.tests.payment.legacy.LegacyPaymentServerEnvironment
import remex.tests.payment.legacy.LegacyPaymentServerService
import remex.tests.payment.legacy.LegacyRefusedException
import remex.tests.payment.v1.PaymentClientEnvironmentV1
import remex.tests.payment.v1.PaymentServerEnvironmentV1
import remex.tests.payment.v1.PaymentServerServiceV1
import remex.tests.payment.v1.charge
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import remex.tests.payment.legacy.charge as legacyCharge

class FaultTest {

    ///////////////////////////////////////////////////////////////////////////
    // Programs
    ///////////////////////////////////////////////////////////////////////////

    // A service fault is caught as one of its builtin ancestors, like a Kotlin subclass.
    @Test
    fun ancestorCatch() = payment(PaymentClientEnvironment()) { client ->
        val charged by client.programs.creating(Payment, Outcome) { payment ->
            var label by "none"
            var total by 0

            Try {
                total = Charge(payment.Amount)
            }.Catch(IllegalStateException) { throwable ->
                val error by throwable
                label = Literal("caught ") + error.Data.Message
            }

            Return(Outcome(label, total))
        }

        assertEquals("caught Payment refused with -3", charged(Payment(-3)).label)
    }

    // An abstract fault groups its subclasses.
    @Test
    fun groupCatch() = payment(PaymentClientEnvironment()) { client ->
        val charged by client.programs.creating(Payment, Outcome) { payment ->
            var label by "none"
            var total by 0

            Try {
                total = Charge(payment.Amount)
            }.Catch(PaymentFault) {
                label = Literal("payment fault")
            }

            Return(Outcome(label, total))
        }

        assertEquals("payment fault", charged(Payment(0)).label)
    }

    // Caught as its parent, a fault exposes the fields of the parent.
    @Test
    fun parentFields() = payment(PaymentClientEnvironment()) { client ->
        val charged by client.programs.creating(Payment, Outcome) { payment ->
            var code by 0

            Try {
                code = Charge(payment.Amount)
            }.Catch(PaymentRefused) { throwable ->
                val error by throwable
                code = error.Data.Code
            }

            Return(Outcome(Literal("done"), code))
        }

        assertEquals(7, charged(Payment(0)).code)
    }

    // A fault parameter passed to its parent travels, read back through the inherited property.
    @Test
    fun parentParameter() = payment(PaymentClientEnvironment()) { client ->
        val charged by client.programs.creating(Payment, Outcome) { payment ->
            var label by "none"
            var code by 0

            Try {
                code = Charge(payment.Amount)
            }.Catch(Rejected) { throwable ->
                val error by throwable
                label = error.Data.Message
                code = error.Data.Code
            }

            Return(Outcome(label, code))
        }

        val outcome = charged(Payment(LIMIT + 1))

        assertEquals("Over the limit", outcome.label)
        assertEquals(9, outcome.code)
    }

    // A fault the program throws is matched by its ancestors too.
    @Test
    fun thrownFault() = payment(PaymentClientEnvironment()) { client ->
        val charged by client.programs.creating(Payment, Outcome) { payment ->
            var label by "none"

            Try<Unit> {
                Throw(CardExpired(payment.Amount, Literal(3)))
            }.Catch(PaymentRefused) { throwable ->
                val error by throwable
                label = Literal("refused ") + error.Data.Code.ToString()
            }

            Return(Outcome(label, payment.Amount))
        }

        assertEquals("refused 5", charged(Payment(5)).label)
    }

    // A fault without fields is thrown through its class, like it is caught.
    @Test
    fun thrownWithoutFields() = payment(PaymentClientEnvironment()) { client ->
        val charged by client.programs.creating(Payment, Outcome) { payment ->
            var label by "none"

            Try<Unit> {
                Throw(Declined)
            }.Catch(PaymentFault) { throwable ->
                val error by throwable
                label = Literal("caught ") + error.Data.Message
            }

            Return(Outcome(label, payment.Amount))
        }

        assertEquals("caught Declined", charged(Payment(1)).label)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Clients
    ///////////////////////////////////////////////////////////////////////////

    // The runtime class of the model picks the most specific fault.
    @Test
    fun polymorphicMatch() = payment(PaymentClientEnvironment()) { client ->
        val failure = assertFailsWith<CardExpiredException> {
            client.charge(0)
        }

        assertEquals(12, failure.month)
    }

    // A client that does not know CardExpired receives its nearest known ancestor.
    @Test
    fun olderClient() = payment(PaymentClientEnvironmentV1()) { client ->
        val failure = assertFailsWith<PaymentRefusedException> {
            client.charge(0)
        }

        assertEquals(7, failure.code)
    }

    // A server may insert an ancestor, PaymentFault here, like Kotlin binary compatibility.
    @Test
    fun insertedAncestor() = payment(LegacyPaymentClientEnvironment()) { client ->
        val failure = assertFailsWith<LegacyRefusedException> {
            client.legacyCharge(-2)
        }

        assertEquals(-2, failure.code)
    }

    // A server that lost an ancestor refuses the client.
    @Test
    fun removedAncestor() = payment(
        factory = PaymentClientEnvironment(),
        environment = LegacyPaymentServerEnvironment { LegacyPaymentServerService() }
    ) { client ->
        val failure = assertFailsWith<IllegalStateException> {
            client.charge(1)
        }

        assertEquals(
            "The server refused the connection: The ancestors of fault paymentRefused of " +
                    "service test.PaymentService changed, paymentFault of service " +
                    "test.PaymentService is missing or out of order",
            failure.message
        )
    }

    // A client knowing a function the server does not offer is refused, the function named.
    @Test
    fun missingFunction() = payment(
        factory = PaymentClientEnvironment(),
        environment = PaymentServerEnvironmentV1 { PaymentServerServiceV1() }
    ) { client ->
        val failure = assertFailsWith<IllegalStateException> {
            client.charge(1)
        }

        assertTrue("refund" in failure.message.orEmpty(), failure.message)
    }

    // A direct call rebuilds the fault with the parameter passed to its parent.
    @Test
    fun directParentParameter() = payment(PaymentClientEnvironment()) { client ->
        val failure = assertFailsWith<RejectedException> { client.charge(LIMIT + 1) }

        assertEquals(9, failure.code)
        assertEquals("Over the limit", failure.message)
    }

    // A suspend server function registers through its own overload, on every target.
    @Test
    fun suspendFunction() = payment(PaymentClientEnvironment()) { client ->
        assertEquals(4, client.refund(4))
    }

    ///////////////////////////////////////////////////////////////////////////
    // Utilities
    ///////////////////////////////////////////////////////////////////////////

    private fun <Services> payment(
        factory: ClientEnvironmentFactory<Services>,
        environment: ServerEnvironmentDefinition<Unit> =
            PaymentServerEnvironment { PaymentServerService() },
        block: suspend (RemexClient<Services>) -> Unit
    ) = runTest {
        val transport = TestTransport()
        val server = RemexServer.local(environment, transport)
        val client = RemexClient(factory, transport)

        try {
            block(client)
        } finally {
            client.close()
            server.close()
            transport.close()
        }
    }
}
