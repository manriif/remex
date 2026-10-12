package shuttle.client.imports

import shuttle.client.compiler.reference.Reference.Primitive
import shuttle.closeable.UnsafeCloseableScope
import kotlin.reflect.KProperty1

internal class ImportAdapterDescriptorScope<Import>(
    private val properties: MutableSet<KProperty1<Import, Primitive<*, *>>>
) : ImportAdapter.DescriptorScope<Import>,
    UnsafeCloseableScope() {

    override fun property(property: KProperty1<Import, Primitive<*, *>>) {
        check(properties.add(property)) {
            "Property $property was already declared"
        }
    }
}