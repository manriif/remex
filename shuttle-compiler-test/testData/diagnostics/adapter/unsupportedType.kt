// RUN_PIPELINE_TILL: FRONTEND

package test

import kotlinx.coroutines.flow.Flow
import shuttle.annotation.FunctionInput

// A map travels whole, never nullable nor inside a collection.
typealias Numbers = Map<String, Int>?

@FunctionInput
class Model(
    val map: Map<String, Int>,
    val nullableMap: <!UNSUPPORTED_TYPE!>Map<String, Int>?<!>,
    val mapList: <!UNSUPPORTED_TYPE!>List<Map<String, Int>><!>,
    val starFlow: <!UNSUPPORTED_TYPE!>Flow<*><!>,
    val nestedFlow: <!UNSUPPORTED_TYPE!>Flow<Flow<Int>><!>,
    val alias: <!UNSUPPORTED_TYPE!>Numbers<!>,
)

@FunctionInput
class Nested(val value: Int)

// A nullable flow travels behind its presence, like a nullable model.
@FunctionInput
class Maybe(val flow: Flow<Int>?)
