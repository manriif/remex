package remex.adapter

import remex.annotation.RemexGeneratedApi
import remex.reference.ResourceReference
import remex.handle.ResourceHandle

/**
 * Adapts a resource, on both the client and the server. It crosses as its id.
 */
@RemexGeneratedApi
public class ResourceAdapter<T> private constructor() :
    LeafAdapter<ResourceHandle<T>, ResourceReference<T>> {

    override fun LeafReader.read(): ResourceHandle<T> = readResourceHandle()

    override fun LeafWriter.write(value: ResourceHandle<T>) {
        writeResourceHandle(value)
    }

    override fun Leaves.absent() {
        absent(1)
    }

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
