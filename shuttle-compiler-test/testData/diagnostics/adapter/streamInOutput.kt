// RUN_PIPELINE_TILL: FRONTEND

package test

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import shuttle.annotation.Exportable
import shuttle.annotation.Input
import shuttle.annotation.Output

@Output
class Result(val flow: <!STREAM_IN_OUTPUT!>Flow<Int><!>)

@Exportable
class Program(val collector: <!STREAM_IN_OUTPUT!>FlowCollector<Int><!>)

@Input
@Output
class Both(val flow: <!STREAM_IN_OUTPUT!>Flow<Int><!>)
