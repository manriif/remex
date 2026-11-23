// RUN_PIPELINE_TILL: FRONTEND

package test

import shuttle.annotation.Service

open class Money(val cents: Int)

class Coin(cents: Int) : Money(cents)

// Operators programs use like Kotlin ones, with the same shapes.
@Service(id = "test.OperatorService")
interface OperatorService {

    operator fun Money.plus(other: Money): Money

    operator fun Money.unaryMinus(): Money

    operator fun Money.inc(): Money

    operator fun Money.get(index: Int): Int

    operator fun Money.set(index: Int, value: Int)

    operator fun Money.compareTo(other: Money): Int

    operator fun Money.contains(other: Money): Boolean

    operator fun Money.rangeTo(other: Money): Int

    operator fun Money.rangeUntil(other: Money): Int

    operator fun Money.invoke(): Int

    <!INVALID_OPERATOR!>operator fun Money.dec(): Coin<!>

    <!INVALID_OPERATOR!>operator fun Money.plusAssign(other: Money)<!>
}
