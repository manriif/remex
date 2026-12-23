// RUN_PIPELINE_TILL: FRONTEND

package test

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import remex.annotation.Model

@Model
class Size(val value: Int)

@Model
class Box(val label: String, val sink: FlowCollector<Size>)

@Model
class Shelf(val boxes: <!COLLECTOR_IN_FLOW_ELEMENT!>Flow<Box><!>)

// A model holding the box outside a flow is fine.
@Model
class Crate(val box: Box)

@Model
class Wall(val shelves: <!COLLECTOR_IN_FLOW_ELEMENT!>Flow<Crate><!>)

// A collection travels as a flow, so its elements cannot hold a collector either.
@Model
class Rack(val boxes: <!COLLECTOR_IN_FLOW_ELEMENT!>List<Box><!>)
