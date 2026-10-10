package shuttle.client.imports

import shuttle.client.compiler.reference.Reference
import shuttle.client.compiler.reference.ReferenceDescriptor
import shuttle.closeable.UnsafeCloseableScope
import kotlin.reflect.KProperty1

internal class ImportReferenceDescriptorScope<T>(
    private val properties: MutableList<KProperty1<T, Reference.Primitive<*, *>>>
) : ReferenceDescriptor.Scope<T>,
    UnsafeCloseableScope() {

    override fun property(property: KProperty1<T, Reference.Primitive<*, *>>): Unit = notClosed {
        properties.add(property)
    }
}