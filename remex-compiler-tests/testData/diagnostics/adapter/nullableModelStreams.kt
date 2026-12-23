// RUN_PIPELINE_TILL: FRONTEND

package test

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import remex.annotation.Model

@Model
class Size(val value: Int)

@Model
class Stream(val values: Flow<Int>)

@Model
class Sink(val sizes: FlowCollector<Size>)

@Model
class Tags(val tags: List<String>)

// A model nesting a stream deeper down.
@Model
class Holder(val stream: Stream)

// A nullable model may hold streams and collections, an absent one never opens them.
@Model
class Request(val stream: Stream?, val sink: Sink?, val tags: Tags?, val holder: Holder?)
