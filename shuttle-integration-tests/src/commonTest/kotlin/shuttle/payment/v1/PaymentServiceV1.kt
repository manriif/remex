package shuttle.payment.v1

import shuttle.annotation.ClientEnvironment
import shuttle.annotation.ClientService
import shuttle.annotation.Function
import shuttle.annotation.Service
import shuttle.payment.PaymentFault
import shuttle.payment.PaymentRefused
import shuttle.payment.PaymentRefusedException

// An older client of the payment service, before CardExpired was appended.
@Service(
    id = "test.PaymentService",
    functions = [Function("charge", Int::class, Int::class)],
    faults = [PaymentFault::class, PaymentRefused::class]
)
interface PaymentServiceV1

@ClientService(PaymentServiceV1::class)
abstract class PaymentClientServiceV1 {

    override fun paymentRefused(throwable: Throwable): PaymentRefused? =
        (throwable as? PaymentRefusedException)?.let { PaymentRefused(it.code) }

    override fun paymentRefused(model: PaymentRefused, cause: Throwable?): PaymentRefusedException =
        PaymentRefusedException(model.code)
}

@ClientEnvironment(PaymentClientServiceV1::class)
interface PaymentClientEnvironmentV1
