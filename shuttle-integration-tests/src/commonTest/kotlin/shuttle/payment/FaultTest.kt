package shuttle.payment

import kotlinx.coroutines.test.runTest
import shuttle.client.ClientEnvironmentFactory
import shuttle.client.ShuttleClient
import shuttle.client.invocable.await
import shuttle.client.service.dsl.IllegalStateException
import shuttle.payment.dsl.CardExpired
import shuttle.payment.dsl.Charge
import shuttle.payment.dsl.Declined
import shuttle.payment.dsl.PaymentFault
import shuttle.payment.dsl.PaymentRefused
import shuttle.payment.dsl.Throw
import shuttle.payment.legacy.LegacyPaymentClientEnvironment
import shuttle.payment.legacy.LegacyPaymentServerEnvironment
import shuttle.payment.legacy.LegacyPaymentServerService
import shuttle.payment.legacy.LegacyRefusedException
import shuttle.payment.v1.PaymentClientEnvironmentV1
import shuttle.payment.v1.PaymentServerEnvironmentV1
import shuttle.payment.v1.PaymentServerServiceV1
import shuttle.payment.v1.charge
import shuttle.server.ServerEnvironmentFactory
import shuttle.server.ShuttleServer
import shuttle.transport.memory.MemoryTransport
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import shuttle.payment.legacy.charge as legacyCharge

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

            Try<Unit> {
                total = Charge(payment.amount)
            }.Catch(IllegalStateException) { throwable ->
                val error by throwable
                label = Literal("caught ") + error.data.message
            }

            Return(Outcome(label, total))
        }

        assertEquals("caught Payment refused with -3", charged(Payment(-3)).await().label)
    }

    // An abstract fault groups its subclasses.
    @Test
    fun groupCatch() = payment(PaymentClientEnvironment()) { client ->
        val charged by client.programs.creating(Payment, Outcome) { payment ->
            var label by "none"
            var total by 0

            Try<Unit> {
                total = Charge(payment.amount)
            }.Catch(PaymentFault) {
                label = Literal("payment fault")
            }

            Return(Outcome(label, total))
        }

        assertEquals("payment fault", charged(Payment(0)).await().label)
    }

    // Caught as its parent, a fault exposes the fields of the parent.
    @Test
    fun parentFields() = payment(PaymentClientEnvironment()) { client ->
        val charged by client.programs.creating(Payment, Outcome) { payment ->
            var code by 0

            Try<Unit> {
                code = Charge(payment.amount)
            }.Catch(PaymentRefused) { throwable ->
                val error by throwable
                code = error.data.code
            }

            Return(Outcome(Literal("done"), code))
        }

        assertEquals(7, charged(Payment(0)).await().code)
    }

    // A fault the program throws is matched by its ancestors too.
    @Test
    fun thrownFault() = payment(PaymentClientEnvironment()) { client ->
        val charged by client.programs.creating(Payment, Outcome) { payment ->
            var label by "none"

            Try<Unit> {
                Throw(CardExpired(payment.amount, Literal(3)))
            }.Catch(PaymentRefused) { throwable ->
                val error by throwable
                label = Literal("refused ") + error.data.code.ToString()
            }

            Return(Outcome(label, payment.amount))
        }

        assertEquals("refused 5", charged(Payment(5)).await().label)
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
                label = Literal("caught ") + error.data.message
            }

            Return(Outcome(label, payment.amount))
        }

        assertEquals("caught Declined", charged(Payment(1)).await().label)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Clients
    ///////////////////////////////////////////////////////////////////////////

    // The runtime class of the model picks the most specific fault.
    @Test
    fun polymorphicMatch() = payment(PaymentClientEnvironment()) { client ->
        val failure = assertFailsWith<CardExpiredException> {
            client.charge(0).await()
        }

        assertEquals(12, failure.month)
    }

    // A client that does not know CardExpired receives its nearest known ancestor.
    @Test
    fun olderClient() = payment(PaymentClientEnvironmentV1()) { client ->
        val failure = assertFailsWith<PaymentRefusedException> {
            client.charge(0).await()
        }

        assertEquals(7, failure.code)
    }

    // A server may insert an ancestor, PaymentFault here, like Kotlin binary compatibility.
    @Test
    fun insertedAncestor() = payment(LegacyPaymentClientEnvironment()) { client ->
        val failure = assertFailsWith<LegacyRefusedException> {
            client.legacyCharge(-2).await()
        }

        assertEquals(-2, failure.code)
    }

    // A server that lost an ancestor refuses the client.
    @Test
    fun removedAncestor() = payment(
        factory = PaymentClientEnvironment(),
        environment = LegacyPaymentServerEnvironment(LegacyPaymentServerService())
    ) { client ->
        val failure = assertFailsWith<IllegalStateException> {
            client.charge(1).await()
        }

        assertTrue("ancestors" in failure.message.orEmpty(), failure.message)
    }

    // A client knowing a function the server does not offer is refused, the function named.
    @Test
    fun missingFunction() = payment(
        factory = PaymentClientEnvironment(),
        environment = PaymentServerEnvironmentV1(PaymentServerServiceV1())
    ) { client ->
        val failure = assertFailsWith<IllegalStateException> {
            client.charge(1).await()
        }

        assertTrue("refund" in failure.message.orEmpty(), failure.message)
    }

    // A suspend server function registers through its own overload, on every target.
    @Test
    fun suspendFunction() = payment(PaymentClientEnvironment()) { client ->
        assertEquals(4, client.refund(4).await())
    }

    ///////////////////////////////////////////////////////////////////////////
    // Utilities
    ///////////////////////////////////////////////////////////////////////////

    private fun <Services> payment(
        factory: ClientEnvironmentFactory<Services>,
        environment: ServerEnvironmentFactory = PaymentServerEnvironment(PaymentServerService()),
        block: suspend (ShuttleClient<Services>) -> Unit
    ) = runTest {
        val transport = MemoryTransport()
        val server = ShuttleServer(environment, transport)
        val client = ShuttleClient(factory, transport)

        try {
            block(client)
        } finally {
            client.close()
            server.close()
            transport.close()
        }
    }
}
