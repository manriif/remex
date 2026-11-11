// RUN_PIPELINE_TILL: FRONTEND

package test

import shuttle.annotation.Service

class Money(val cents: Int)

// Operators programs use like Kotlin ones. A range is not one of them.
<!INVALID_OPERATOR!>@Service(id = "test.OperatorService")<!>
interface OperatorService {

    operator fun Money.plus(other: Money): Money

    operator fun Money.unaryMinus(): Money

    operator fun Money.get(index: Int): Int

    operator fun Money.compareTo(other: Money): Int

    operator fun Money.contains(other: Money): Boolean

    operator fun Money.rangeTo(other: Money): Int
}
