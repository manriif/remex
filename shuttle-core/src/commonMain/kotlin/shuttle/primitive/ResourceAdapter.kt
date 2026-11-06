package shuttle.primitive

import shuttle.adapter.Converter
import shuttle.adapter.DescriptorScope
import shuttle.adapter.Exporter
import shuttle.adapter.Importer
import shuttle.adapter.TransferAdapter
import shuttle.adapter.self
import shuttle.resource.ResourceHandle

// Adapts a resource to function inputs and outputs, on both the client and the server.
public class ResourceAdapter<T> private constructor() :
    TransferAdapter<ResourceHandle<T>, ResourcePrimitive<T>> {

    override fun Importer<ResourceHandle<T>>.create(): ResourcePrimitive<T> =
        importResource(ResourceHandle<T>::self)

    override fun DescriptorScope<ResourcePrimitive<T>>.describe() {
        property(ResourcePrimitive<T>::self)
    }

    override fun Exporter<ResourcePrimitive<T>>.describe(): ResourcePrimitive<T> =
        exportResource(ResourcePrimitive<T>::self)

    override fun Converter.convert(export: ResourcePrimitive<T>): ResourceHandle<T> =
        export.resourceValue

    public companion object {

        private val Instance = ResourceAdapter<Any>()

        // The adapter holds no state, so one instance serves every resource type.
        @Suppress("UNCHECKED_CAST")
        public fun <T> of(): ResourceAdapter<T> = Instance as ResourceAdapter<T>
    }
}
