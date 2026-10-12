package shuttle.client.adapter

import shuttle.client.dsl.reference.PrimitiveReference
import shuttle.client.dsl.reference.PrimitiveReferenceInternal
import shuttle.client.compiler.variable.UninitializedVariable

internal data class ExportEntry<Export, P : PrimitiveReference<*, P>>(
    val variable: UninitializedVariable<*>,
    val reference: PrimitiveReferenceInternal<*, P>,
)