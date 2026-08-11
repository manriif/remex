package shuttle.client.reference

import shuttle.codec.Decoder
import shuttle.codec.Encoder
import shuttle.instruction.VariablePath

/**
 * Base for all [Variable] implementations.
 */
internal sealed class VariableBase<T>(
    val identifier: Short,
    val path: VariablePath
) : Variable<T> {

    var isAccessed: Boolean = false
}

///////////////////////////////////////////////////////////////////////////
// Pullable
///////////////////////////////////////////////////////////////////////////

/**
 * Base for all [Variable] implementations that the remote may pull.
 */
internal abstract class PullableVariable<Imports, T>(
    identifier: Short,
    path: VariablePath
) : VariableBase<T>(
    identifier = identifier,
    path = path
) {

    abstract fun Encoder.Scope.encode(imports: Imports)
}

internal class ImportVariable<Imports, T>(
    private val reference: ImportReference<Imports, T>,
    identifier: Short,
    path: VariablePath
) : Variable.Import<T>,
    PullableVariable<Imports, T>(identifier, path) {

    override fun Encoder.Scope.encode(imports: Imports) {
        with(reference.encoder) {
            encode(reference.property.get(imports))
        }
    }
}

internal class FunctionInputVariable<Imports, T>(
    identifier: Short,
    path: VariablePath
) : Variable.FunctionInput<T>,
    PullableVariable<Imports, T>(identifier, path)

///////////////////////////////////////////////////////////////////////////
// Pushable
///////////////////////////////////////////////////////////////////////////

/**
 * Base for all [Variable] implementations that the remote may push.
 */
internal abstract class PushableVariable<Exports, T>(
    identifier: Short,
    path: VariablePath
) : VariableBase<T>(identifier, path) {

    abstract fun Decoder.Scope.decode(exports: Exports)
}

internal class ExportVariable<Exports, T>(
    private val reference: ExportReference<Exports, T>,
    identifier: Short,
    path: VariablePath
) : Variable.Export<T>,
    PushableVariable<Exports, T>(identifier, path) {

    override fun Decoder.Scope.decode(exports: Exports) {
        reference.property.set(exports, with(reference.decoder) {
            decode()
        })
    }
}

internal class FunctionOutputVariable<Exports, T>(
    identifier: Short,
    path: VariablePath
) : Variable.FunctionOutput<T>,
    PullableVariable<Exports, T>(identifier, path)