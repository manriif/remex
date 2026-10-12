package shuttle.client.exports

import shuttle.client.compiler.reference.PrimitiveReference
import shuttle.client.compiler.reference.Reference
import shuttle.client.compiler.variable.UninitializedVariable

internal data class ExportEntry<Export, P : Reference.Primitive<*, P>>(
    val variable: UninitializedVariable<*>,
    val reference: PrimitiveReference<*, P>,
)