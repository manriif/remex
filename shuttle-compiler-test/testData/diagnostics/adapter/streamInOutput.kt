// RUN_PIPELINE_TILL: FRONTEND

package test

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import shuttle.annotation.FunctionInput
import shuttle.annotation.FunctionOutput
import shuttle.annotation.ProgramOutput

@FunctionOutput
class Result(val flow: <!STREAM_IN_OUTPUT!>Flow<Int><!>)

@ProgramOutput
class Program(val collector: <!STREAM_IN_OUTPUT!>FlowCollector<Int><!>)

@FunctionInput
@FunctionOutput
class Both(val flow: <!STREAM_IN_OUTPUT!>Flow<Int><!>)
