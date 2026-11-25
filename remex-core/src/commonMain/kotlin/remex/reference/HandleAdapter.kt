package remex.reference

import remex.adapter.Converter
import remex.adapter.DescriptorScope
import remex.adapter.Exporter
import remex.adapter.Importer
import remex.adapter.TransferAdapter
import remex.adapter.self
import remex.handle.ServerHandle

// Adapts a handle to function inputs and outputs, which only programs use.
public class HandleAdapter<T> private constructor() :
    TransferAdapter<ServerHandle<T>, HandleReference<T>> {

    override fun Importer<ServerHandle<T>>.create(): HandleReference<T> =
        importHandle(ServerHandle<T>::self)

    override fun DescriptorScope<HandleReference<T>>.describe() {
        property(HandleReference<T>::self)
    }

    override fun Exporter<HandleReference<T>>.describe(): HandleReference<T> =
        exportHandle(HandleReference<T>::self)

    override fun Converter.convert(export: HandleReference<T>): ServerHandle<T> =
        export.handleValue

    public companion object {

        private val Instance = HandleAdapter<Any>()

        // The adapter holds no state, so one instance serves every handle type.
        @Suppress("UNCHECKED_CAST")
        public fun <T> of(): HandleAdapter<T> = Instance as HandleAdapter<T>
    }
}
