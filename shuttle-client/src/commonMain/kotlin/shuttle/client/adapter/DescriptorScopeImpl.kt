package shuttle.client.adapter

import shuttle.adapter.Descriptor
import shuttle.adapter.DescriptorScope
import shuttle.client.field.FieldGetter
import shuttle.utils.closeable.UnsafeCloseableScope
import shuttle.primitive.Primitive
import kotlin.reflect.KProperty1

internal class DescriptorScopeImpl<Root, Import>(
    private val getter: FieldGetter<Root, Import>,
    private val properties: MutableList<FieldGetter<Root, Primitive>>,
    private val registeredPaths: MutableSet<String> = mutableSetOf(),
    private val parentPath: String? = null
) : DescriptorScope<Import>,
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
        descriptor: Descriptor<T>
    ) = describeUnique(property) { path ->
        DescriptorScopeImpl(
            getter = getter.then(property),
            properties = properties,
            registeredPaths = registeredPaths,
            parentPath = path
        ).use { scope ->
            descriptor.run { scope.describe() }
        }
    }

    override fun property(
        property: KProperty1<Import, Primitive>
    ) = describeUnique(property) {
        properties.add(getter.then(property))
    }
}