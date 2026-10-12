package shuttle.client.adapter

import shuttle.client.dsl.reference.PrimitiveReference
import shuttle.closeable.UnsafeCloseableScope
import kotlin.reflect.KProperty1

internal class ImportAdapterDescriptorScope<Import>(
    private val properties: MutableSet<KProperty1<Import, PrimitiveReference<*, *>>>
) : ImportAdapter.DescriptorScope<Import>,
    UnsafeCloseableScope() {

    override fun property(property: KProperty1<Import, PrimitiveReference<*, *>>) {
        check(properties.add(property)) {
            "Property $property was already declared"
        }
    }
}