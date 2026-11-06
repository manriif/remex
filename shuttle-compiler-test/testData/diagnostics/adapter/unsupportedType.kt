// RUN_PIPELINE_TILL: FRONTEND

package test

import kotlinx.coroutines.flow.Flow
import shuttle.annotation.FunctionInput

typealias Numbers = Map<String, Int>

@FunctionInput
class Model(
    val map: <!UNSUPPORTED_TYPE!>Map<String, Int><!>,
    val nullableFlow: <!UNSUPPORTED_TYPE!>Flow<Int>?<!>,
    val starFlow: <!UNSUPPORTED_TYPE!>Flow<*><!>,
    val nestedFlow: <!UNSUPPORTED_TYPE!>Flow<Flow<Int>><!>,
    val alias: <!UNSUPPORTED_TYPE!>Numbers<!>,
)

@FunctionInput
class Nested(val value: Int)
