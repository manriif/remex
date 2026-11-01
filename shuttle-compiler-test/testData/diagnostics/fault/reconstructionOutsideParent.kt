// RUN_PIPELINE_TILL: FRONTEND

package test

import shuttle.annotation.ClientService
import shuttle.annotation.Fault
import shuttle.annotation.Service
import shuttle.fault.IllegalStateException

class PaymentException : kotlin.IllegalStateException()

class CardException : IllegalArgumentException()

@Fault
open class PaymentRefused(val code: Int) : IllegalStateException("refused")

@Fault
class CardExpired(code: Int) : PaymentRefused(code)

@Service(id = "test.OrderService", faults = [PaymentRefused::class, CardExpired::class])
interface OrderService

@ClientService(OrderService::class)
abstract class OrderClientService {

    override fun paymentRefused(model: PaymentRefused, cause: Throwable?): PaymentException =
        PaymentException()

    override fun cardExpired(model: CardExpired, cause: Throwable?): <!FAULT_RECONSTRUCTION_OUTSIDE_PARENT!>CardException<!> =
        CardException()
}
