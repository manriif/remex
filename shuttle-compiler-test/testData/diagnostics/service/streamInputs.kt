// RUN_PIPELINE_TILL: FRONTEND

package test

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import shuttle.annotation.FunctionInput
import shuttle.annotation.FunctionOutput
import shuttle.annotation.Service

@FunctionInput
class Numbers(val values: Flow<Int>)

@FunctionOutput
class Size(val value: Int)

@FunctionInput
class Box(val sizes: Flow<Int>)

@FunctionInput
class Tags(val tags: List<String>, val codes: Set<Int>, val names: Array<String>)

// A stream needs a suspend function, nested in a model or nullable too. A flow element may hold
// flows. A collection element holds no stream, since a collection comes whole, while a flow
// element may hold a collection.
@Service(id = "test.StreamService")
interface StreamService {

    <!STREAM_INPUT_NOT_SUSPEND!>fun sum(values: Flow<Int>): Int<!>

    <!STREAM_INPUT_NOT_SUSPEND!>fun sumNested(numbers: Numbers): Int<!>

    suspend fun count(boxes: Flow<Box>): Int

    <!STREAM_INPUT_NOT_SUSPEND!>fun sumOrNull(values: Flow<Int>?): Int<!>

    <!NESTED_STREAM_INPUT!>fun countRack(boxes: List<Box>): Int<!>

    suspend fun countStack(tags: Flow<Tags>): Int

    suspend fun sumValid(values: Flow<Int>): Int

    suspend fun fill(sizes: FlowCollector<Size>)

    fun countTags(tags: List<String>, codes: Set<Int>, names: Array<String>): Int
}
