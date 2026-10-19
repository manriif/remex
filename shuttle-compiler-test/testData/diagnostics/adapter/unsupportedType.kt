// RUN_PIPELINE_TILL: FRONTEND

package test

import kotlinx.coroutines.flow.Flow
import shuttle.annotation.Input

typealias Numbers = List<Int>

@Input
class Model(
    val list: <!UNSUPPORTED_TYPE!>List<Int><!>,
    val nullableNested: <!UNSUPPORTED_TYPE!>Nested?<!>,
    val nullableFlow: <!UNSUPPORTED_TYPE!>Flow<Int>?<!>,
    val starFlow: <!UNSUPPORTED_TYPE!>Flow<*><!>,
    val nestedFlow: <!UNSUPPORTED_TYPE!>Flow<Flow<Int>><!>,
    val alias: <!UNSUPPORTED_TYPE!>Numbers<!>,
)

@Input
class Nested(val value: Int)
