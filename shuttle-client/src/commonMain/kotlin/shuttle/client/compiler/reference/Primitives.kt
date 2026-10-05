package shuttle.client.compiler.reference

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.StackValueSource
import shuttle.client.compiler.evaluation.Evaluation
import shuttle.client.exports.Export
import shuttle.client.exports.Exporter
import shuttle.client.imports.Importer
import shuttle.client.imports.PrimitiveImporter
import shuttle.value.ValueType
import kotlin.reflect.KProperty1

internal interface PrimitiveReference<T> :
    ArgumentReference<T>,
    EvaluatedReference<T>,
    Reference.Primitive<T>,
    StackValueSource.Owner {

    companion object {

        val <T> Reference.Primitive<T>.impl: PrimitiveReference<T>
            get() = when (this) {
                is PrimitiveReference -> this
            }
    }
}

internal class PrimitiveReferenceImpl<T>(source: StackValueSource) :
    PrimitiveReference<T> {

    override fun createImporter(): Importer<T> = PrimitiveImporter(this)

    override fun createExport(
        exporter: Exporter,
        block: Block
    ): Export<T> = exporter.export(variable.name, variable.type, block, this)
}

internal class PrimitiveProperty<Parent, T, P : Reference<T>>(
    val property: KProperty1<Parent, T>,
    val type: ValueType<T>,
    val constructor: (StackValueSource) -> P
)