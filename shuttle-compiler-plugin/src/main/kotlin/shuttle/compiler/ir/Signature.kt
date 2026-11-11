package shuttle.compiler.ir

import org.jetbrains.kotlin.ir.declarations.IrClass
import org.jetbrains.kotlin.ir.types.IrSimpleType
import org.jetbrains.kotlin.ir.types.IrType
import org.jetbrains.kotlin.ir.types.classOrNull
import org.jetbrains.kotlin.ir.types.isMarkedNullable
import org.jetbrains.kotlin.ir.types.typeOrNull
import org.jetbrains.kotlin.ir.util.classId
import org.jetbrains.kotlin.ir.util.primaryConstructor
import org.jetbrains.kotlin.name.StandardClassIds
import shuttle.compiler.Kotlinx
import shuttle.compiler.Shuttle
import shuttle.compiler.fir.adapter.KotlinBuiltins
import shuttle.compiler.fir.adapter.KotlinCollections
import shuttle.compiler.fir.adapter.KotlinPrimitiveArrays
import shuttle.compiler.fir.adapter.KotlinTuples
import java.security.MessageDigest

// The wire layout of a function or fault, hashed so that client and server compare one number.
// A builtin used directly is a single leaf named self, as its adapter describes it.
// A resource handle field is named by its marker.
internal object Signature {

    // A function by the wire types of its inputs, a defaulted one marked, and of its output. Like
    // Kotlin, renaming a parameter changes nothing.
    fun function(name: String, inputs: List<Pair<IrType, Boolean>>, output: IrType?): Long {
        val types = inputs.joinToString(",", "(", ")") { (type, defaulted) ->
            field(type) + if (defaulted) "=" else ""
        }

        return hash("function $name$types:${output?.let(::field) ?: "Unit"}")
    }

    fun fault(name: String, model: IrClass): Long =
        hash("fault $name(${root(model)})")

    private fun root(type: IrClass?): String = when {
        type == null -> "Unit"
        type.classId in KotlinBuiltins -> "{self:${type.name}}"
        else -> model(type)
    }

    private fun model(model: IrClass): String =
        model.primaryConstructor?.parameters.orEmpty().joinToString(",", "{", "}") { parameter ->
            "${parameter.name}:${field(parameter.type)}"
        }

    // A nullable field travels behind a presence, whatever it holds.
    private fun field(type: IrType): String {
        val owner = type.classOrNull?.owner ?: return "?"
        val nullable = if (type.isMarkedNullable()) "?" else ""

        val field = when (owner.classId) {
            in KotlinBuiltins -> owner.name.asString()
            in KotlinPrimitiveArrays -> owner.name.asString()
            in KotlinCollections -> "${owner.name}<${field(type.argument)}>"

            StandardClassIds.Map -> {
                val (key, value) = (type as IrSimpleType).arguments.map { it.typeOrNull!! }
                "Map<${field(key)}, ${field(value)}>"
            }

            in KotlinTuples -> {
                val parts = (type as IrSimpleType).arguments.map { field(it.typeOrNull!!) }
                "${owner.name}<${parts.joinToString(", ")}>"
            }

            Kotlinx.Coroutines.Flow.flow -> "Flow<${field(type.argument)}>"
            Kotlinx.Coroutines.Flow.flowCollector -> "FlowCollector<${field(type.argument)}>"
            Shuttle.Resource.handle -> "Resource<${type.argument.classOrNull?.owner?.name}>"
            Shuttle.Handle.serverHandle -> "Handle<${type.argument.classOrNull?.owner?.name}>"
            StandardClassIds.Unit -> "Unit"
            else -> model(owner)
        }

        return field + nullable
    }

    private val IrType.argument: IrType
        get() = (this as IrSimpleType).arguments.single().typeOrNull!!

    private fun hash(canonical: String): Long =
        MessageDigest.getInstance("SHA-256").digest(canonical.toByteArray())
            .take(Long.SIZE_BYTES)
            .fold(0L) { value, byte ->
                (value shl Byte.SIZE_BITS) or (byte.toLong() and 0xFF)
            }
}
