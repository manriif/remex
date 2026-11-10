package shuttle.reference

import shuttle.adapter.Converter
import shuttle.adapter.DescriptorScope
import shuttle.adapter.Exporter
import shuttle.adapter.Importer
import shuttle.adapter.TransferAdapter
import shuttle.adapter.self
import shuttle.handle.ServerHandle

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
