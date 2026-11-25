package remex.tests.payment.v1

import remex.annotation.ClientEnvironment
import remex.annotation.ClientService
import remex.annotation.ServerEnvironment
import remex.annotation.ServerService
import remex.annotation.Service
import remex.tests.payment.PaymentFault
import remex.tests.payment.PaymentRefused
import remex.tests.payment.PaymentRefusedException

// An older version of the payment service, before CardExpired and refund were added.
@Service(
    id = "test.PaymentService",
    faults = [PaymentFault::class, PaymentRefused::class]
)
interface PaymentServiceV1 {

    fun charge(value: Int): Int
}

@ClientService(PaymentServiceV1::class)
class PaymentClientServiceV1 {

    override fun paymentRefused(throwable: Throwable): PaymentRefused? =
        (throwable as? PaymentRefusedException)?.let { PaymentRefused(it.code) }

    override fun paymentRefused(model: PaymentRefused, cause: Throwable?): PaymentRefusedException =
        PaymentRefusedException(model.code)
}

@ClientEnvironment(PaymentClientServiceV1::class)
interface PaymentClientEnvironmentV1

// The server of the first version, which does not offer refund yet.
@ServerService(PaymentServiceV1::class)
class PaymentServerServiceV1 {

    override fun charge(value: Int): Int = value

    override fun paymentRefused(throwable: Throwable): PaymentRefused? =
        (throwable as? PaymentRefusedException)?.let { PaymentRefused(it.code) }

    override fun paymentRefused(model: PaymentRefused, cause: Throwable?): Throwable =
        PaymentRefusedException(model.code)
}

@ServerEnvironment(PaymentServerServiceV1::class)
interface PaymentServerEnvironmentV1
