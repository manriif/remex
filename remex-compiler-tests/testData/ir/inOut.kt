package test

import kotlin.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import remex.annotation.Model

@Model
class Row(val id: Int, val name: String?, val nested: Nested)

@Model
class Nested(val value: Long)

@Model
class Rows(val rows: Flow<Row>, val sink: FlowCollector<Row>, val first: Row)

@Model
class ProgramRow(val id: Int, val name: String?, val nested: ProgramNested, val at: Instant?)

@Model
class ProgramNested(val value: Long)

@Model
class ProgramRows(val rows: Flow<ProgramRow>, val sink: FlowCollector<ProgramRow>, val first: ProgramRow)
