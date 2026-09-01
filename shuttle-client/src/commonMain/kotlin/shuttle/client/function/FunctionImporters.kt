package shuttle.client.function

import shuttle.client.import.Import
import shuttle.client.import.Importer
import shuttle.codec.Encoder

internal typealias FunctionImporter<Input> = Importer<Input, List<Import<*>>>

internal val UnitFunctionImporter= FunctionImporter<Unit> { emptyList() }

internal class EncodingFunctionImporter<Input>(private val encoder: Encoder<Input>):
    FunctionImporter<Input> {

    override fun Importer.Scope<Input>.import(): List<Import<*>> {
        TODO("Not yet implemented")
    }
}