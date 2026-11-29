package remex.adapter

import remex.annotation.RemexGeneratedApi
import remex.reference.ResourceReference
import remex.handle.ResourceHandle

/**
 * Adapts a resource to the inputs and outputs of functions, on both the client and the server.
 */
@RemexGeneratedApi
public class ResourceAdapter<T> private constructor() :
    InOutAdapter<ResourceHandle<T>, ResourceReference<T>> {

    override fun Importer<ResourceHandle<T>>.create(): ResourceReference<T> =
        importResource(ResourceHandle<T>::self)

    override fun DescriptorScope<ResourceReference<T>>.describe() {
        property(ResourceReference<T>::self)
    }

    override fun Exporter<ResourceReference<T>>.describe(): ResourceReference<T> =
        exportResource(ResourceReference<T>::self)

    override fun Converter.convert(export: ResourceReference<T>): ResourceHandle<T> =
        export.resourceValue

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    public companion object {

        private val Instance = ResourceAdapter<Any>()

        /**
         * Returns the adapter of the resources of [T]. It holds no state, so one instance serves
         * every resource type.
         */
        @Suppress("UNCHECKED_CAST")
        public fun <T> of(): ResourceAdapter<T> = Instance as ResourceAdapter<T>
    }
}
