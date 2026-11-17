package shuttle.adapter

import shuttle.annotation.ShuttleGeneratedApi

// The adapter of a value of a type parameter of a function, from the adapter of its type
// argument. The value crosses as one leaf, which the server holds as it is, never knowing its type.
@ShuttleGeneratedApi
public class GenericAdapter<Model, Transfer>(
    private val adapter: TransferAdapter<Model, Transfer>
) : TransferAdapter<Model, Transfer> {

    override fun Importer<Model>.create(): Transfer = importGeneric(self(), adapter)

    override fun DescriptorScope<Transfer>.describe(): Unit = genericProperty(self(), adapter)

    override fun Exporter<Transfer>.describe(): Transfer = exportGeneric(self(), adapter)

    override fun Converter.convert(export: Transfer): Model = adapter.run { convert(export) }
}
