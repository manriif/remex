// RUN_PIPELINE_TILL: FRONTEND

package test

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import remex.annotation.Model

@Model
class Step(val index: Int)

// A model holds flows, nullable ones and flows of models included, and collectors.
@Model
class Flows(
    val flow: Flow<Int>,
    val maybe: Flow<Int>?,
    val steps: Flow<Step>,
    val sink: FlowCollector<Step>
)

// Flows are cold, a hot one is never declared.
@Model
class State(val state: <!HOT_FLOW!>StateFlow<Int><!>)

@Model
class Shared(val shared: <!HOT_FLOW!>SharedFlow<Int><!>)
