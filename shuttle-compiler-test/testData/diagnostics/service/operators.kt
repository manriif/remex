// RUN_PIPELINE_TILL: FRONTEND

package test

import shuttle.annotation.Function
import shuttle.annotation.FunctionInput
import shuttle.annotation.Service

@FunctionInput
class Operands(val value: Int, val other: Int)

@Service(
    id = "test.ValidOperators",
    extensions = [
        Function("plus", Operands::class, Int::class, operator = true),
        Function("unaryMinus", Int::class, Int::class, operator = true),
        Function("get", Operands::class, Int::class, operator = true),
        Function("compareTo", Operands::class, Int::class, operator = true),
        Function("contains", Operands::class, Boolean::class, operator = true)
    ]
)
interface ValidOperators

// Not called on a receiver.
<!INVALID_OPERATOR!>@Service(id = "test.RegularOperator", functions = [Function("plus", Operands::class, Int::class, operator = true)])<!>
interface RegularOperator

<!INVALID_OPERATOR!>@Service(id = "test.UnknownOperator", extensions = [Function("rangeTo", Operands::class, Int::class, operator = true)])<!>
interface UnknownOperator

<!INVALID_OPERATOR!>@Service(id = "test.UnaryArgument", extensions = [Function("unaryMinus", Operands::class, Int::class, operator = true)])<!>
interface UnaryArgument

<!INVALID_OPERATOR!>@Service(id = "test.BinaryReceiverOnly", extensions = [Function("plus", Int::class, Int::class, operator = true)])<!>
interface BinaryReceiverOnly

<!INVALID_OPERATOR!>@Service(id = "test.ComparisonOutput", extensions = [Function("compareTo", Operands::class, Boolean::class, operator = true)])<!>
interface ComparisonOutput
