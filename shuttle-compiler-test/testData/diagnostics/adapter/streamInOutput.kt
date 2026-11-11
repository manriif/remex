// RUN_PIPELINE_TILL: FRONTEND

package test

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import shuttle.annotation.FunctionOutput
import shuttle.annotation.FunctionTransfer
import shuttle.annotation.ProgramInput
import shuttle.annotation.ProgramOutput
import shuttle.annotation.ProgramTransfer

@FunctionOutput
class Result(val flow: <!STREAM_IN_OUTPUT!>Flow<Int><!>)

@ProgramOutput
class Program(val collector: <!STREAM_IN_OUTPUT!>FlowCollector<Int><!>)

// A program returns flows, nullable ones and flows of models included.
@ProgramOutput
class Flows(val flow: Flow<Int>, val maybe: Flow<Int>?, val steps: Flow<Step>)

@ProgramTransfer
class Step(val index: Int)

// A function output never holds a flow, nor do the models it holds.
@FunctionOutput
class Wrapped(val flows: <!STREAM_IN_OUTPUT!>Flows<!>)

// Flows are cold, a hot one is never declared.
@ProgramOutput
class State(val state: <!HOT_FLOW!>StateFlow<Int><!>)

@ProgramInput
class Shared(val shared: <!HOT_FLOW!>SharedFlow<Int><!>)

@FunctionTransfer
class Both(val flow: <!STREAM_IN_OUTPUT!>Flow<Int><!>)

// A nullable stream does not leave either.
@FunctionOutput
class MaybeResult(val flow: <!STREAM_IN_OUTPUT!>Flow<Int>?<!>)
