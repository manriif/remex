package shuttle.client.imports

import shuttle.client.compiler.primitive.PrimitiveMetadata
import shuttle.client.compiler.reference.Reference
import kotlin.reflect.KProperty1

internal class PrimitiveProperty<Parent, T, P : Reference.Primitive<T, P>>(
    val metadata: PrimitiveMetadata<T, P>,
    val property: KProperty1<Parent, T>
)