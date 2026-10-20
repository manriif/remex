// RUN_PIPELINE_TILL: FRONTEND

package test

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import shuttle.annotation.FunctionInput
import shuttle.annotation.FunctionOutput

@FunctionInput
class Model(
    val plain: <!MISSING_MODEL_ANNOTATION!>Plain<!>,
    val output: <!MISSING_MODEL_ANNOTATION!>Exported<!>,
    val flow: <!MISSING_MODEL_ANNOTATION!>Flow<Plain><!>,
    val collector: <!MISSING_MODEL_ANNOTATION!>FlowCollector<Nested><!>,
)

@FunctionOutput
class Result(val nested: <!MISSING_MODEL_ANNOTATION!>Nested<!>)

class Plain(val value: Int)

@FunctionInput
class Nested(val value: Int)

@FunctionOutput
class Exported(val value: Int)
