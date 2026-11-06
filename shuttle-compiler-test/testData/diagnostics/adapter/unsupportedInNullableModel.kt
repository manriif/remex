// RUN_PIPELINE_TILL: FRONTEND

package test

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import shuttle.annotation.ProgramInput
import shuttle.annotation.ProgramOutput

@ProgramOutput
class Size(val value: Int)

@ProgramInput
class Stream(val values: Flow<Int>)

@ProgramInput
class Sink(val sizes: FlowCollector<Size>)

@ProgramInput
class Tags(val tags: List<String>)

// A model nesting a stream deeper down.
@ProgramInput
class Holder(val stream: Stream)

@ProgramInput
class Request(
    val stream: <!UNSUPPORTED_IN_NULLABLE_MODEL!>Stream?<!>,
    val sink: <!UNSUPPORTED_IN_NULLABLE_MODEL!>Sink?<!>,
    val tags: <!UNSUPPORTED_IN_NULLABLE_MODEL!>Tags?<!>,
    val holder: <!UNSUPPORTED_IN_NULLABLE_MODEL!>Holder?<!>
)

// Non-null, the same models are fine.
@ProgramInput
class Plain(val stream: Stream, val sink: Sink, val tags: Tags, val holder: Holder)

// A nullable model of plain leaves is fine.
@ProgramInput
class Bounds(val low: Int, val high: Int?)

@ProgramInput
class Range(val bounds: Bounds?)
