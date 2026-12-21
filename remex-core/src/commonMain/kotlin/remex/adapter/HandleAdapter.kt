package remex.adapter

import remex.annotation.RemexGeneratedApi
import remex.handle.ServerHandle
import remex.reference.HandleReference

/**
 * Adapts a handle to the inputs and outputs of functions, which only programs use.
 */
@RemexGeneratedApi
public class HandleAdapter<T> private constructor() :
    LeafAdapter<ServerHandle<T>, HandleReference<T>> {

    override fun LeafReader.read(): ServerHandle<T> = readServerHandle()

    override fun LeafWriter.write(value: ServerHandle<T>) {
        writeServerHandle(value)
    }

    override fun Leaves.absent() {
        absent(1)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    public companion object {

        private val Instance = HandleAdapter<Any>()

        /**
         * Returns the adapter of the handles of [T]. It holds no state, so one instance serves
         * every handle type.
         */
        @Suppress("UNCHECKED_CAST")
        public fun <T> of(): HandleAdapter<T> = Instance as HandleAdapter<T>
    }
}
