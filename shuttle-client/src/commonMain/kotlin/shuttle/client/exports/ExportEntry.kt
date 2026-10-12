package shuttle.client.exports

import shuttle.client.compiler.reference.Primitive
import shuttle.client.compiler.reference.PrimitiveInternal
import shuttle.client.compiler.variable.UninitializedVariable

internal data class ExportEntry<Export, P : Primitive<*, P>>(
    val variable: UninitializedVariable<*>,
    val reference: PrimitiveInternal<*, P>,
)