package shuttle.compiler.ir

import org.jetbrains.kotlin.descriptors.ClassKind
import org.jetbrains.kotlin.ir.declarations.IrClass
import org.jetbrains.kotlin.ir.declarations.IrEnumEntry
import org.jetbrains.kotlin.ir.types.IrSimpleType
import org.jetbrains.kotlin.ir.types.IrType
import org.jetbrains.kotlin.ir.types.classOrNull
import org.jetbrains.kotlin.ir.types.isMarkedNullable
import org.jetbrains.kotlin.ir.types.typeOrNull
import org.jetbrains.kotlin.ir.util.classId
import org.jetbrains.kotlin.ir.util.isSuspendFunction
import org.jetbrains.kotlin.ir.util.classIdOrFail
import org.jetbrains.kotlin.ir.util.defaultType
import org.jetbrains.kotlin.ir.util.primaryConstructor
import org.jetbrains.kotlin.ir.util.substitute
import org.jetbrains.kotlin.name.StandardClassIds
import shuttle.compiler.Kotlinx
import shuttle.compiler.Shuttle
import shuttle.compiler.fir.adapter.KotlinBuiltins
import shuttle.compiler.fir.adapter.KotlinCollections
import shuttle.compiler.fir.adapter.KotlinPrimitiveArrays
import shuttle.compiler.fir.adapter.KotlinTuples
import java.security.MessageDigest
import org.jetbrains.kotlin.ir.symbols.IrTypeParameterSymbol
import org.jetbrains.kotlin.ir.types.classifierOrNull

// The wire layout of a function or fault, hashed so that client and server compare one number.
// A builtin used directly is a single leaf named self, as its adapter describes it.
// A resource handle field is named by its marker. A composite the service declares is its transfer,
// whatever its type holds, so its cases may differ between both sides until one crosses.
internal class Signature(private val composites: Map<IrClass, IrClass>) {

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

    // A composite the service declares, by its type, its mapper and the layout of its transfer, so
    // that both sides read the same leaves into the same value.
    fun composite(type: IrClass): Long {
        val mapper = composites.getValue(type).classIdOrFail.asString()
        return hash("composite ${type.classIdOrFail.asString()}:$mapper=${field(type.defaultType)}")
    }

    private fun root(type: IrClass?): String = when {
        type == null -> "Unit"
        type.classId in KotlinBuiltins -> "{self:${type.name}}"
        else -> model(type)
    }

    // A generic model by its fields, given the type arguments of the type. The models a field is
    // described below are enclosing it. A model met again below itself is only named, so a
    // recursive model ends.
    private fun model(
        model: IrClass,
        enclosing: Set<IrClass> = emptySet(),
        type: IrType? = null
    ): String {
        if (model in enclosing) {
            return "model ${model.name}"
        }

        val arguments = (type as? IrSimpleType)?.arguments.orEmpty().map { it.typeOrNull!! }
        val substitution = model.typeParameters.map { it.symbol }.zip(arguments).toMap()

        return model.primaryConstructor?.parameters.orEmpty().joinToString(",", "{", "}") {
            "${it.name}:${field(it.type.substitute(substitution), enclosing + model)}"
        }
    }

    // A sealed model by its cases, each by its index, name and fields. A sealed model met again
    // below itself is only named, so a recursive hierarchy ends.
    private fun sealed(model: IrClass, enclosing: Set<IrClass>): String {
        if (model in enclosing) {
            return "sealed ${model.name}"
        }

        val cases = model.sealedCases().joinToString(",", "{", "}") { (index, case) ->
            "$index:${case.name}${model(case, enclosing + model)}"
        }

        return "sealed ${model.name}$cases"
    }

    // A nullable field travels behind a presence, whatever it holds.
    private fun field(type: IrType, enclosing: Set<IrClass> = emptySet()): String {
        val nullable = if (type.isMarkedNullable()) "?" else ""

        // A value of a type parameter of a function crosses as one leaf, whatever its type.
        if (type.classifierOrNull is IrTypeParameterSymbol) {
            return "generic$nullable"
        }

        val owner = type.classOrNull?.owner ?: return "?"

        composites.declaredMapper(owner)?.let { mapper ->
            return "${owner.name}:${field(mapper.mapperTransfer.defaultType, enclosing)}$nullable"
        }

        if (type.isLambda) {
            return lambda(type)
        }

        val field = when (owner.classId) {
            in KotlinBuiltins -> owner.name.asString()
            in KotlinPrimitiveArrays -> owner.name.asString()
            in KotlinCollections -> "${owner.name}<${field(type.argument, enclosing)}>"

            StandardClassIds.Map -> {
                val (key, value) = (type as IrSimpleType).arguments.map { it.typeOrNull!! }
                "Map<${field(key, enclosing)}, ${field(value, enclosing)}>"
            }

            in KotlinTuples -> {
                val arguments = (type as IrSimpleType).arguments
                val parts = arguments.map { field(it.typeOrNull!!, enclosing) }
                "${owner.name}<${parts.joinToString(", ")}>"
            }

            Kotlinx.Coroutines.Flow.flow -> "Flow<${field(type.argument, enclosing)}>"

            Kotlinx.Coroutines.Flow.flowCollector -> {
                "FlowCollector<${field(type.argument, enclosing)}>"
            }

            Shuttle.Resource.handle -> "Resource<${type.argument.classOrNull?.owner?.name}>"
            Shuttle.Handle.serverHandle -> "Handle<${type.argument.classOrNull?.owner?.name}>"
            StandardClassIds.Unit -> "Unit"

            else -> when {
                owner.kind == ClassKind.ENUM_CLASS -> enum(owner)
                owner.sealedObjects() != null -> sealedObjects(owner)
                owner.isSealedModel -> sealed(owner, enclosing)
                else -> model(owner, enclosing, type)
            }
        }

        return field + nullable
    }

    // An enum by its entries in order, whose positions cross the wire.
    private fun enum(owner: IrClass): String {
        val entries = owner.declarations.filterIsInstance<IrEnumEntry>()
        return "enum ${owner.name}${entries.joinToString(",", "{", "}") { it.name.asString() }}"
    }

    // A sealed hierarchy of objects by the objects of its root in order, whose positions cross
    // the wire, and what each stands for.
    private fun sealedObjects(owner: IrClass): String {
        val root = owner.sealedObjectRoot()

        val objects = root.sealedObjects().orEmpty().joinToString(",", "{", "}") {
            "${it.objectClass.classIdOrFail.relativeClassName}*${it.size}"
        }

        return "objects ${owner.name}$objects"
    }

    // A lambda by its values, then its result, like (Int)->Boolean.
    private fun lambda(type: IrType): String {
        val types = (type as IrSimpleType).arguments.map { field(it.typeOrNull!!) }
        val suspend = if (type.isSuspendFunction()) "suspend " else ""

        val lambda = "$suspend${types.dropLast(1).joinToString(",", "(", ")")}->${types.last()}"
        return if (type.isMarkedNullable()) "($lambda)?" else lambda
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
