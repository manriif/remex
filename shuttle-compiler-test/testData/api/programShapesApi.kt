// RUN_PIPELINE_TILL: FRONTEND

package test

import kotlinx.coroutines.flow.FlowCollector
import shuttle.adapter.Mapper
import shuttle.annotation.ClientService
import shuttle.annotation.Composite
import shuttle.annotation.Function
import shuttle.annotation.FunctionInput
import shuttle.annotation.Inline
import shuttle.annotation.Lambda
import shuttle.annotation.Service

// A composite with operators.
class Money(val cents: Int)

object MoneyMapper : Mapper<Money, Int> {

    override fun map(value: Money): Int = value.cents

    override fun unmap(transfer: Int): Money = Money(transfer)
}

@FunctionInput
class MoneyPair(val value: Money, val other: Money)

@FunctionInput
class Words(val text: String, val words: FlowCollector<String>)

// The parameters of an indexed lambda.
class Indexed(val index: Int, val value: Char)

@Service(
    id = "test.ShapesService",
    functions = [Function("splitWords", Words::class, Unit::class, suspend = true, flow = true)],
    extensions = [
        Function("plus", MoneyPair::class, Money::class, operator = true),
        Function("unaryMinus", Money::class, Money::class, operator = true),
        Function("compareTo", MoneyPair::class, Int::class, operator = true),
        Function("wordsOf", Words::class, Unit::class, suspend = true, flow = true)
    ],
    inlines = [
        Inline("ensure", Boolean::class, Unit::class),
        Inline(
            "visit",
            String::class,
            Int::class,
            [Lambda("action", Indexed::class, Boolean::class)],
            extension = true
        )
    ],
    composites = [Composite(Money::class, MoneyMapper::class)]
)
interface ShapesService

@ClientService(ShapesService::class)
abstract class ShapesClientService
