// RUN_PIPELINE_TILL: FRONTEND

package test

import kotlinx.coroutines.flow.Flow
import shuttle.annotation.FunctionInput
import shuttle.annotation.Service

@FunctionInput
class Step(val value: Int)

// Trailing lambdas of up to three values, suspend or not, giving nothing, a builtin or a model.
@Service(id = "test.LambdaService")
interface LambdaService {

    fun each(count: Int, action: (Int) -> Unit)

    fun List<Int>.retain(predicate: (Int) -> Boolean): List<Int>

    suspend fun forEach(numbers: List<Int>, action: suspend (Int) -> Unit)

    fun fold(numbers: List<Int>, first: (Int) -> Step, next: (Int, Int, Int) -> Step): Int

    fun bind(value: Int, cleanup: ((Int) -> Unit)? = null): Int
}

// A lambda comes last, like a trailing one.
<!UNSUPPORTED_LAMBDA!>@Service(id = "test.LeadingService")<!>
interface LeadingService {

    fun each(action: (Int) -> Unit, count: Int)
}

// A lambda defaults to null only, a default lambda would be code of the client.
<!UNSUPPORTED_LAMBDA!>@Service(id = "test.DefaultedService")<!>
interface DefaultedService {

    fun each(count: Int, action: (Int) -> Unit = {})
}

// A flow runs once its function returned.
<!UNSUPPORTED_LAMBDA!>@Service(id = "test.FlowLambdaService")<!>
interface FlowLambdaService {

    fun numbers(transform: (Int) -> Int): Flow<Int>
}

<!UNSUPPORTED_LAMBDA!>@Service(id = "test.WideService")<!>
interface WideService {

    // One value more than Kotlin's 22.
    fun each(
        action: (
        Int,
        Int,
        Int,
        Int,
        Int,
        Int,
        Int,
        Int,
        Int,
        Int,
        Int,
        Int,
        Int,
        Int,
        Int,
        Int,
        Int,
        Int,
        Int,
        Int,
        Int,
        Int,
        Int
        ) -> Unit
    )
}

// A nullable result is not supported yet.
<!UNSUPPORTED_LAMBDA!>@Service(id = "test.NullableResultService")<!>
interface NullableResultService {

    fun find(predicate: (Int) -> String?): String
}

// The receiver of a lambda is a marker, which programs get as a context.
<!UNSUPPORTED_LAMBDA!>@Service(id = "test.ReceiverService")<!>
interface ReceiverService {

    fun each(action: Int.() -> Unit)
}
