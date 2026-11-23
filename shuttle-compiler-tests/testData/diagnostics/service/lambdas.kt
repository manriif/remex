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
@Service(id = "test.LeadingService")
interface LeadingService {

    <!UNSUPPORTED_LAMBDA!>fun each(action: (Int) -> Unit, count: Int)<!>
}

// A lambda defaults to null only, a default lambda would be code of the client.
@Service(id = "test.DefaultedService")
interface DefaultedService {

    <!UNSUPPORTED_LAMBDA!>fun each(count: Int, action: (Int) -> Unit = {})<!>
}

// A flow runs once its function returned.
@Service(id = "test.FlowLambdaService")
interface FlowLambdaService {

    <!UNSUPPORTED_LAMBDA!>fun numbers(transform: (Int) -> Int): Flow<Int><!>
}

@Service(id = "test.WideService")
interface WideService {

    // One value more than Kotlin's 22.
    <!UNSUPPORTED_LAMBDA!>fun each(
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
    )<!>
}

// A nullable result is not supported yet.
@Service(id = "test.NullableResultService")
interface NullableResultService {

    <!UNSUPPORTED_LAMBDA!>fun find(predicate: (Int) -> String?): String<!>
}

// The receiver of a lambda is a marker, which programs get as a context.
@Service(id = "test.ReceiverService")
interface ReceiverService {

    <!UNSUPPORTED_LAMBDA!>fun each(action: Int.() -> Unit)<!>
}
