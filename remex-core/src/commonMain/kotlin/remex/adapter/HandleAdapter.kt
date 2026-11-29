package remex.adapter

import remex.annotation.RemexGeneratedApi
import remex.handle.ServerHandle
import remex.reference.HandleReference

/**
 * Adapts a handle to the inputs and outputs of functions, which only programs use.
 */
@RemexGeneratedApi
public class HandleAdapter<T> private constructor() :
    InOutAdapter<ServerHandle<T>, HandleReference<T>> {

    override fun Importer<ServerHandle<T>>.create(): HandleReference<T> =
        importHandle(ServerHandle<T>::self)

    override fun DescriptorScope<HandleReference<T>>.describe() {
        property(HandleReference<T>::self)
    }

    override fun Exporter<HandleReference<T>>.describe(): HandleReference<T> =
        exportHandle(HandleReference<T>::self)

    override fun Converter.convert(export: HandleReference<T>): ServerHandle<T> =
        export.handleValue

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
