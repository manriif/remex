package remex.reference

import remex.adapter.Converter
import remex.adapter.DescriptorScope
import remex.adapter.Exporter
import remex.adapter.Importer
import remex.adapter.TransferAdapter
import remex.adapter.self
import remex.resource.ResourceHandle

// Adapts a resource to function inputs and outputs, on both the client and the server.
public class ResourceAdapter<T> private constructor() :
    TransferAdapter<ResourceHandle<T>, ResourceReference<T>> {

    override fun Importer<ResourceHandle<T>>.create(): ResourceReference<T> =
        importResource(ResourceHandle<T>::self)

    override fun DescriptorScope<ResourceReference<T>>.describe() {
        property(ResourceReference<T>::self)
    }

    override fun Exporter<ResourceReference<T>>.describe(): ResourceReference<T> =
        exportResource(ResourceReference<T>::self)

    override fun Converter.convert(export: ResourceReference<T>): ResourceHandle<T> =
        export.resourceValue

    public companion object {

        private val Instance = ResourceAdapter<Any>()

        // The adapter holds no state, so one instance serves every resource type.
        @Suppress("UNCHECKED_CAST")
        public fun <T> of(): ResourceAdapter<T> = Instance as ResourceAdapter<T>
    }
}
