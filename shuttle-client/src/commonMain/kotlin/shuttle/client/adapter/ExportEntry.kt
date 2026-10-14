package shuttle.client.adapter

import shuttle.client.dsl.reference.PrimitiveReference
import shuttle.client.dsl.reference.PrimitiveReferenceInternal
import shuttle.client.compiler.variable.LocalVariable

internal data class ExportEntry<P : PrimitiveReference<*, P>>(
    val variable: LocalVariable<*>,
    val reference: PrimitiveReferenceInternal<*, P>,
)