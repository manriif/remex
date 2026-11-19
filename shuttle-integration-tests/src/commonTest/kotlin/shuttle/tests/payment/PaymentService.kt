package shuttle.tests.payment

import kotlinx.coroutines.yield
import shuttle.annotation.ClientEnvironment
import shuttle.annotation.ClientService
import shuttle.annotation.Fault
import shuttle.annotation.ProgramInput
import shuttle.annotation.ProgramOutput
import shuttle.annotation.ServerEnvironment
import shuttle.annotation.ServerService
import shuttle.annotation.Service
import shuttle.stdlib.IllegalStateException

///////////////////////////////////////////////////////////////////////////
// Shared
///////////////////////////////////////////////////////////////////////////

// A catch-only group.
@Fault
sealed class PaymentFault(message: String?) : IllegalStateException(message)

@Fault
open class PaymentRefused(val code: Int) : PaymentFault("Payment refused with $code")

@Fault
class CardExpired(code: Int, val month: Int) : PaymentRefused(code)

// A fault without fields, which programs throw through its class.
@Fault
class Declined : PaymentFault("Declined")

// A parameter passed to the parent is read back through the inherited message, which is wider.
@Fault
class Rejected(val code: Int, message: String) : PaymentFault(message)

@Service(
    id = "test.PaymentService",
    faults = [
        PaymentFault::class,
        PaymentRefused::class,
        CardExpired::class,
        Declined::class,
        Rejected::class
    ]
)
interface PaymentService {

    fun charge(value: Int): Int

    suspend fun refund(value: Int): Int
}

@ProgramInput
class Payment(val amount: Int)

@ProgramOutput
class Outcome(val label: String, val code: Int)

open class PaymentRefusedException(val code: Int) : kotlin.IllegalStateException("Refused $code")

class CardExpiredException(code: Int, val month: Int) : PaymentRefusedException(code)

class RejectedException(val code: Int, message: String) : kotlin.IllegalStateException(message)

// Both directions of the faults, written once for the client and the server.
interface PaymentFaults : PaymentService.Faults {

    override fun paymentRefused(throwable: Throwable): PaymentRefused? =
        (throwable as? PaymentRefusedException)?.let { PaymentRefused(it.code) }

    override fun cardExpired(throwable: Throwable): CardExpired? =
        (throwable as? CardExpiredException)?.let { CardExpired(it.code, it.month) }

    override fun declined(throwable: Throwable): Declined? = null

    override fun rejected(throwable: Throwable): Rejected? =
        (throwable as? RejectedException)?.let { Rejected(it.code, it.message.orEmpty()) }

    override fun paymentRefused(model: PaymentRefused, cause: Throwable?): PaymentRefusedException =
        PaymentRefusedException(model.code)

    override fun cardExpired(model: CardExpired, cause: Throwable?): CardExpiredException =
        CardExpiredException(model.code, model.month)

    override fun declined(model: Declined, cause: Throwable?): Throwable =
        kotlin.IllegalStateException(model.message, cause)

    override fun rejected(model: Rejected, cause: Throwable?): RejectedException =
        RejectedException(model.code, model.message.orEmpty())
}

///////////////////////////////////////////////////////////////////////////
// Server
///////////////////////////////////////////////////////////////////////////

// A server-only exception, which the server maps to the shared faults.
class GatewayException(val code: Int, val month: Int?) : Exception("Gateway refused $code")

// A negative amount is refused, zero means an expired card, above the limit is rejected.
@ServerService(PaymentService::class)
class PaymentServerService : PaymentFaults {

    override fun charge(value: Int): Int = when {
        value < 0 -> throw GatewayException(value, null)
        value == 0 -> throw GatewayException(7, 12)
        value > LIMIT -> throw RejectedException(9, "Over the limit")
        else -> value
    }

    // Suspends for real, so the suspend call path runs.
    override suspend fun refund(value: Int): Int {
        yield()
        return value
    }

    // The runtime class of the model picks the most specific fault.
    override fun paymentRefused(throwable: Throwable): PaymentRefused? {
        val exception = throwable as? GatewayException ?: return super.paymentRefused(throwable)
        val month = exception.month ?: return PaymentRefused(exception.code)

        return CardExpired(exception.code, month)
    }
}

@ServerEnvironment(PaymentServerService::class)
interface PaymentServerEnvironment

const val LIMIT = 1_000

///////////////////////////////////////////////////////////////////////////
// Client
///////////////////////////////////////////////////////////////////////////

@ClientService(PaymentService::class)
class PaymentClientService : PaymentFaults

@ClientEnvironment(PaymentClientService::class)
interface PaymentClientEnvironment
