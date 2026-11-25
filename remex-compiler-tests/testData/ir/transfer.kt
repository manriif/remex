package test

import kotlin.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import remex.annotation.FunctionInput
import remex.annotation.FunctionTransfer
import remex.annotation.ProgramInput
import remex.annotation.ProgramTransfer

@FunctionTransfer
class Row(val id: Int, val name: String?, val nested: Nested)

@FunctionTransfer
class Nested(val value: Long)

@FunctionInput
class Rows(val rows: Flow<Row>, val sink: FlowCollector<Row>, val first: Row)

@ProgramTransfer
class ProgramRow(val id: Int, val name: String?, val nested: ProgramNested, val at: Instant?)

@ProgramTransfer
class ProgramNested(val value: Long)

@ProgramInput
class ProgramRows(val rows: Flow<ProgramRow>, val sink: FlowCollector<ProgramRow>, val first: ProgramRow)
