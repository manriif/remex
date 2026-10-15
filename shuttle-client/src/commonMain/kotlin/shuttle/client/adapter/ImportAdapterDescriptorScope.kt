package shuttle.client.adapter

import shuttle.client.dsl.reference.Reference
import shuttle.closeable.UnsafeCloseableScope
import kotlin.reflect.KProperty1

internal class ImportAdapterDescriptorScope<Import>(
    private val properties: MutableSet<KProperty1<Import, Reference<*>>>
) : ImportAdapter.DescriptorScope<Import>,
    UnsafeCloseableScope() {

    override fun <T> property(property: KProperty1<Import, T>, adapter: ImportAdapter<Import, T>) {
        TODO("Not yet implemented")
    }

    override fun property(property: KProperty1<Import, Reference<*>>) {
        check(properties.add(property)) {
            "Property $property was already declared"
        }
    }
}