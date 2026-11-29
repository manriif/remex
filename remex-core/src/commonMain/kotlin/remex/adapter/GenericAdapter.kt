package remex.adapter

import remex.annotation.RemexGeneratedApi

/**
 * Adapts a value of a type parameter of a function, from the adapter of its type argument.
 *
 * The value crosses as one leaf, which the server holds as it is, without knowing its type.
 */
@RemexGeneratedApi
public class GenericAdapter<Model, InOut>(
    private val adapter: InOutAdapter<Model, InOut>
) : InOutAdapter<Model, InOut> {

    override fun Importer<Model>.create(): InOut = importGeneric(self(), adapter)

    override fun DescriptorScope<InOut>.describe(): Unit = genericProperty(self(), adapter)

    override fun Exporter<InOut>.describe(): InOut = exportGeneric(self(), adapter)

    override fun Converter.convert(export: InOut): Model = export.genericValue(adapter)
}
