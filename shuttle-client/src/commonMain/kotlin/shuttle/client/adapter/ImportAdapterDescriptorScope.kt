package shuttle.client.adapter

import shuttle.client.dsl.reference.TransferableReference
import shuttle.client.field.FieldGetter
import shuttle.closeable.UnsafeCloseableScope
import kotlin.reflect.KProperty1

internal class ImportAdapterDescriptorScope<Root, Import>(
    private val getter: FieldGetter<Root, Import>,
    private val properties: MutableList<FieldGetter<Root, TransferableReference>>,
    private val registeredPaths: MutableSet<String> = mutableSetOf(),
    private val parentPath: String? = null
) : ReferenceImportAdapter.DescriptorScope<Import>,
    UnsafeCloseableScope() {

    private inline fun describeUnique(
        property: KProperty1<Import, *>,
        block: (path: String) -> Unit
    ) = notClosed {
        val path = parentPath?.let { "$it.${property.name}" } ?: property.name

        check(registeredPaths.add(path)) {
            "Property at $path was already declared"
        }

        block(path)
    }

    override fun <T> property(
        property: KProperty1<Import, T>,
        adapter: ReferenceImportAdapter<*, T>
    ) = describeUnique(property) { path ->
        ImportAdapterDescriptorScope(
            getter = getter.then(property),
            properties = properties,
            registeredPaths = registeredPaths,
            parentPath = path
        ).use { scope ->
            adapter.run { scope.describe() }
        }
    }

    override fun property(
        property: KProperty1<Import, TransferableReference>
    ) = describeUnique(property) {
        properties.add(getter.then(property))
    }
}