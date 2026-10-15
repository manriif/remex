package shuttle.client.adapter

import shuttle.client.dsl.reference.FlowReference
import shuttle.client.dsl.reference.Reference
import shuttle.client.field.FieldGetter
import shuttle.closeable.UnsafeCloseableScope
import kotlin.jvm.JvmName
import kotlin.reflect.KProperty1

internal class ImportAdapterDescriptorScope<Root, Import>(
    private val getter: FieldGetter<Root, Import>,
    private val properties: MutableList<ImportProperty<Root>>,
    private val registeredPaths: MutableSet<String> = mutableSetOf(),
    private val parentPath: String? = null
) : ImportAdapter.DescriptorScope<Import>,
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
        adapter: ImportAdapter<*, T>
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

    override fun property(property: KProperty1<Import, Reference<*>>) = describeUnique(property) {
        properties.add(ImportProperty.OfReference(getter.then(property)))
    }

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("flowProperty")
    override fun property(property: KProperty1<Import, FlowReference<*>>) = describeUnique(property) {
        properties.add(ImportProperty.OfFlow(getter.then(property)))
    }
}