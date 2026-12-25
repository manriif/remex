// RUN_PIPELINE_TILL: FRONTEND

package test

import kotlinx.coroutines.flow.Flow
import remex.annotation.Model

// A map travels whole, nullable or inside a collection too. A flow never sits in a flow or a
// collection.
typealias Numbers = Map<String, Int>?

@Model
class Model(
    val map: Map<String, Int>,
    val nullableMap: Map<String, Int>?,
    val mapList: List<Map<String, Int>?>,
    val starFlow: <!UNSUPPORTED_TYPE!>Flow<*><!>,
    val nestedFlow: <!UNSUPPORTED_TYPE!>Flow<Flow<Int>><!>,
    val flowList: <!UNSUPPORTED_TYPE!>List<Flow<Int>><!>,
    val alias: Numbers,
)

@Model
class Nested(val value: Int)

// A nullable flow travels behind its presence, like a nullable model.
@Model
class Maybe(val flow: Flow<Int>?)

// A generic class that is no model is refused the same way, nullable or not.
class Both<A, B>(val first: A, val second: B)

@Model
class Holder(
    val both: <!UNSUPPORTED_TYPE!>Both<Int, String><!>,
    val nullableBoth: <!UNSUPPORTED_TYPE!>Both<Int, String>?<!>
)
