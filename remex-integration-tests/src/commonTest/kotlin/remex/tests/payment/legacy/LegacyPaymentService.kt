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

package remex.tests.payment.legacy

import remex.annotation.ClientEnvironment
import remex.annotation.ClientService
import remex.annotation.Fault
import remex.annotation.ServerEnvironment
import remex.annotation.ServerService
import remex.annotation.Service
import remex.stdlib.IllegalStateException

// The payment service as it was when PaymentRefused did not extend PaymentFault yet.
// The entries match by name and signature, only the hierarchy differs. Its functions are declared
// in another order than today's, which the handshake accepts.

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
    faults = [PaymentFault::class, PaymentRefused::class, CardExpired::class, Declined::class]
)
interface LegacyPaymentService {

    suspend fun refund(value: Int): Int

    fun charge(value: Int): Int
}

class LegacyRefusedException(val code: Int) : kotlin.IllegalStateException("Legacy refused $code")

// Both directions of the faults, written once for the client and the server.
@Suppress("RemoveRedundantQualifierName")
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

    override suspend fun refund(value: Int): Int = value

    override fun charge(value: Int): Int = value
}

@ServerEnvironment(LegacyPaymentServerService::class)
interface LegacyPaymentServerEnvironment

@ClientService(LegacyPaymentService::class)
class LegacyPaymentClientService : LegacyPaymentFaults

@ClientEnvironment(LegacyPaymentClientService::class)
interface LegacyPaymentClientEnvironment
