// RUN_PIPELINE_TILL: FRONTEND

package test

import kotlinx.coroutines.flow.Flow
import remex.adapter.Mapper
import remex.annotation.ClientService
import remex.annotation.Composite
import remex.annotation.Inline
import remex.annotation.Service

// A composite with operators.
class Money(val cents: Int)

object MoneyMapper : Mapper<Money, Int> {

    override fun map(value: Money): Int = value.cents

    override fun unmap(transfer: Int): Money = Money(transfer)
}

@Service(id = "test.ShapesService", composites = [Composite(Money::class, MoneyMapper::class)])
interface ShapesService {

    fun splitWords(text: String): Flow<String>

    operator fun Money.plus(other: Money): Money

    operator fun Money.unaryMinus(): Money

    operator fun Money.compareTo(other: Money): Int

    fun String.wordsOf(): Flow<String>

    @Inline
    fun ensure(value: Boolean)

    @Inline
    fun String.visit(action: (Int, Char) -> Boolean): Int

    // Without a lambda, it gives an expression of its values, which the API marks as computed
    // again.
    @Inline
    fun String.initial(): Char
}

@ClientService(ShapesService::class)
<!ABSTRACT_MEMBER_NOT_IMPLEMENTED!>class ShapesClientService<!>
