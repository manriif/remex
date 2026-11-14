// RUN_PIPELINE_TILL: FRONTEND

package test

import shuttle.annotation.Service

class Money(val cents: Int)

// Operators programs use like Kotlin ones. A range is not one of them.
@Service(id = "test.OperatorService")
interface OperatorService {

    operator fun Money.plus(other: Money): Money

    operator fun Money.unaryMinus(): Money

    operator fun Money.get(index: Int): Int

    operator fun Money.compareTo(other: Money): Int

    operator fun Money.contains(other: Money): Boolean

    <!INVALID_OPERATOR!>operator fun Money.rangeTo(other: Money): Int<!>
}
