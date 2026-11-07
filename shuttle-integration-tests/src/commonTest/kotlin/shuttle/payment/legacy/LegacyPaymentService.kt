package shuttle.payment.legacy

import shuttle.annotation.ClientEnvironment
import shuttle.annotation.ClientService
import shuttle.annotation.Fault
import shuttle.annotation.Function
import shuttle.annotation.ServerEnvironment
import shuttle.annotation.ServerService
import shuttle.annotation.Service
import shuttle.fault.IllegalStateException

// The payment service as it was when PaymentRefused did not extend PaymentFault yet.
// The entries match by name and signature, only the hierarchy differs.

@Fault
sealed class PaymentFault(message: String?) : IllegalStateException(message)

@Fault
open class PaymentRefused(val code: Int) : IllegalStateException("Refused $code")

@Fault
class CardExpired(code: Int, val month: Int) : PaymentRefused(code)

@Fault
class Declined : PaymentFault("Declined")

@Service(
    id = "test.PaymentService",
    functions = [
        Function("charge", Int::class, Int::class),
        Function("refund", Int::class, Int::class, suspend = true)
    ],
    faults = [PaymentFault::class, PaymentRefused::class, CardExpired::class, Declined::class]
)
interface LegacyPaymentService

class LegacyRefusedException(val code: Int) : kotlin.IllegalStateException("Legacy refused $code")

// Both directions of the faults, written once for the client and the server.
interface LegacyPaymentFaults : LegacyPaymentService.Faults {

    override fun paymentRefused(throwable: Throwable): PaymentRefused? =
        (throwable as? LegacyRefusedException)?.let { PaymentRefused(it.code) }

    override fun cardExpired(throwable: Throwable): CardExpired? = null

    override fun declined(throwable: Throwable): Declined? = null

    override fun paymentRefused(model: PaymentRefused, cause: Throwable?): Throwable =
        LegacyRefusedException(model.code)

    override fun cardExpired(model: CardExpired, cause: Throwable?): Throwable =
        LegacyRefusedException(model.code)

    override fun declined(model: Declined, cause: Throwable?): Throwable =
        kotlin.IllegalStateException(model.message, cause)
}

@ServerService(LegacyPaymentService::class)
class LegacyPaymentServerService : LegacyPaymentFaults {

    override fun charge(value: Int): Int = value

    override suspend fun refund(value: Int): Int = value
}

@ServerEnvironment(LegacyPaymentServerService::class)
interface LegacyPaymentServerEnvironment

@ClientService(LegacyPaymentService::class)
abstract class LegacyPaymentClientService : LegacyPaymentFaults

@ClientEnvironment(LegacyPaymentClientService::class)
interface LegacyPaymentClientEnvironment
