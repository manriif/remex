// RUN_PIPELINE_TILL: FRONTEND

package test

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import shuttle.annotation.ProgramInput
import shuttle.annotation.ProgramOutput

@ProgramOutput
class Size(val value: Int)

@ProgramInput
class Box(val label: String, val sink: FlowCollector<Size>)

@ProgramInput
class Shelf(val boxes: <!COLLECTOR_IN_FLOW_ELEMENT!>Flow<Box><!>)

// A model holding the box outside a flow is fine.
@ProgramInput
class Crate(val box: Box)

@ProgramInput
class Wall(val shelves: <!COLLECTOR_IN_FLOW_ELEMENT!>Flow<Crate><!>)
