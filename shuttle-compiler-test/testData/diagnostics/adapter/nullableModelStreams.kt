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

// A nullable model may hold streams and collections, an absent one never opens them.
@ProgramInput
class Request(val stream: Stream?, val sink: Sink?, val tags: Tags?, val holder: Holder?)
