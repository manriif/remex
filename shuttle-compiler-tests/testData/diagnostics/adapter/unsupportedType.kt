// RUN_PIPELINE_TILL: FRONTEND

package test

import kotlinx.coroutines.flow.Flow
import shuttle.annotation.FunctionInput

// A map travels whole, nullable or inside a collection too. A flow never sits in a flow or a
// collection.
typealias Numbers = Map<String, Int>?

@FunctionInput
class Model(
    val map: Map<String, Int>,
    val nullableMap: Map<String, Int>?,
    val mapList: List<Map<String, Int>?>,
    val starFlow: <!UNSUPPORTED_TYPE!>Flow<*><!>,
    val nestedFlow: <!UNSUPPORTED_TYPE!>Flow<Flow<Int>><!>,
    val flowList: <!UNSUPPORTED_TYPE!>List<Flow<Int>><!>,
    val alias: Numbers,
)

@FunctionInput
class Nested(val value: Int)

// A nullable flow travels behind its presence, like a nullable model.
@FunctionInput
class Maybe(val flow: Flow<Int>?)
