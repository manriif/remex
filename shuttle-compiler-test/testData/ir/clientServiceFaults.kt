package test

import shuttle.annotation.ClientService
import shuttle.annotation.Fault
import shuttle.annotation.Service
import shuttle.client.fault.Catchable
import shuttle.fault.IllegalStateException

open class PaymentException(val code: Int) : kotlin.IllegalStateException("Payment refused")

class CardException(code: Int, val expiry: Long) : PaymentException(code)

// A catch-only group.
@Fault
sealed class OrderFault(message: String?) : IllegalStateException(message)

@Fault
open class PaymentRefused(val code: Int) : OrderFault("Payment refused")

@Fault
class CardExpired(code: Int, val expiry: Long) : PaymentRefused(code)

@Service(
    id = "test.OrderService",
    faults = [OrderFault::class, PaymentRefused::class, CardExpired::class]
)
interface OrderService

@ClientService(OrderService::class)
abstract class OrderClientService {

    override fun paymentRefused(throwable: Throwable): PaymentRefused? =
        (throwable as? PaymentException)?.let { PaymentRefused(it.code) }

    override fun cardExpired(throwable: Throwable): CardExpired? =
        (throwable as? CardException)?.let { CardExpired(it.code, it.expiry) }

    override fun paymentRefused(model: PaymentRefused, cause: Throwable?): PaymentException =
        PaymentException(model.code)

    override fun cardExpired(model: CardExpired, cause: Throwable?): CardException =
        CardException(model.code, model.expiry)
}

context(provider: OrderClientService.Provider)
fun catchable(): Catchable<CardExpired, CardExpired.Export> =
    (provider[OrderClientService] as OrderClientService.Impl).`cardExpired$2`
