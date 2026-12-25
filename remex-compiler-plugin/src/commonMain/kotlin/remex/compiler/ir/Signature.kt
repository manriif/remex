/**
 * Copyright (C) 2026 Maanrifa Bacar Ali
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package remex.compiler.ir

import org.jetbrains.kotlin.backend.common.extensions.DeclarationFinder
import org.jetbrains.kotlin.descriptors.ClassKind
import org.jetbrains.kotlin.ir.declarations.IrClass
import org.jetbrains.kotlin.ir.declarations.IrEnumEntry
import org.jetbrains.kotlin.ir.declarations.IrTypeParameter
import org.jetbrains.kotlin.ir.symbols.IrTypeParameterSymbol
import org.jetbrains.kotlin.ir.types.IrSimpleType
import org.jetbrains.kotlin.ir.types.IrType
import org.jetbrains.kotlin.ir.types.classOrNull
import org.jetbrains.kotlin.ir.types.classifierOrNull
import org.jetbrains.kotlin.ir.types.isMarkedNullable
import org.jetbrains.kotlin.ir.types.typeOrNull
import org.jetbrains.kotlin.ir.util.classId
import org.jetbrains.kotlin.ir.util.classIdOrFail
import org.jetbrains.kotlin.ir.util.defaultType
import org.jetbrains.kotlin.ir.util.isSuspendFunction
import org.jetbrains.kotlin.ir.util.primaryConstructor
import org.jetbrains.kotlin.name.StandardClassIds
import remex.compiler.KotlinBuiltins
import remex.compiler.KotlinCollections
import remex.compiler.KotlinPrimitiveArrays
import remex.compiler.KotlinTuples
import remex.compiler.Kotlinx
import remex.compiler.Remex
import java.security.MessageDigest

/**
 * The wire types of a function or fault, hashed so that client and server compare one number.
 * A resource handle field is named by its marker. A composite the service declares is its transfer,
 * whatever its type holds, so its cases may differ between both sides until one crosses. So may
 * those of an enum or a sealed hierarchy and the fields of a model, named without them: the
 * handshake matches them by name, so that a server may add some, like Kotlin binary compatibility.
 */
internal class Signature(private val service: IrService) {

    private val composites = service.composites

    /**
     * The enums and sealed hierarchies met so far, by their root, each with its cases.
     */
    val cases = linkedMapOf<IrClass, List<IrEntry>>()

    /**
     * The models met so far, each with its fields.
     */
    val models = linkedMapOf<IrClass, List<IrEntry>>()

    /**
     * A function by the wire types of its inputs, a defaulted one marked, and of its output. Like
     * Kotlin, renaming a parameter changes nothing.
     */
    fun function(name: String, inputs: List<Pair<IrType, Boolean>>, output: IrType?): Long {
        val types = inputs.joinToString(",", "(", ")") { [type, defaulted] ->
            field(type) + if (defaulted) "=" else ""
        }

        return hash("function $name$types:${output?.let(::field) ?: "Unit"}")
    }

    fun fault(name: String, model: IrClass): Long =
        hash("fault $name(${model(model, model.defaultType)})")

    /**
     * A composite the service declares, by its type, its mapper and its transfer, so that both
     * sides read the same leaves into the same value. Several services may declare it, so it is
     * named in full. The fields of a model transfer match like those of any model.
     */
    fun composite(type: IrClass): Long {
        val mapper = composites.getValue(type).classIdOrFail.asString()
        val transfer = composites.getValue(type).mapperTransfer.classIdOrFail.asString()
        val _ = field(type.defaultType)

        return hash("composite ${type.classIdOrFail.asString()}:$mapper=$transfer")
    }

    /**
     * The key of the enum or sealed hierarchy that the class belongs to, unique in its service.
     */
    fun caseKey(type: IrClass): Long = hash("cases ${service.id} ${name(type.caseRoot)}")

    /**
     * The key of a model, unique in its service.
     */
    fun modelKey(type: IrClass): Long = hash("model ${service.id} ${name(type)}")

    // A nullable field travels behind a presence, whatever it holds.
    private fun field(type: IrType): String {
        val nullable = if (type.isMarkedNullable()) "?" else ""
        val parameter = (type.classifierOrNull as? IrTypeParameterSymbol)?.owner

        // A value of a type parameter of a function crosses as one leaf, whatever its type. One
        // of a model is described by the name of its parameter, given by its type arguments.
        if (parameter != null) {
            return parameter.described() + nullable
        }

        val owner = type.classOrNull?.owner ?: return "?"

        composites.declaredMapper(owner)?.let { mapper ->
            return "${owner.name}:${field(mapper.mapperTransfer.defaultType)}$nullable"
        }

        if (type.isLambda) {
            return lambda(type)
        }

        val field = when (owner.classId) {
            in KotlinBuiltins -> owner.name.asString()
            in KotlinPrimitiveArrays -> owner.name.asString()
            in KotlinCollections -> "${owner.name}<${field(type.argument)}>"

            StandardClassIds.Map -> {
                val [key, value] = (type as IrSimpleType).arguments.map { it.typeOrNull!! }
                "Map<${field(key)}, ${field(value)}>"
            }

            in KotlinTuples -> {
                val arguments = (type as IrSimpleType).arguments
                val parts = arguments.map { field(it.typeOrNull!!) }
                "${owner.name}<${parts.joinToString(", ")}>"
            }

            Kotlinx.Coroutines.Flow.flow -> "Flow<${field(type.argument)}>"
            Kotlinx.Coroutines.Flow.flowCollector -> "FlowCollector<${field(type.argument)}>"
            Remex.Handle.resourceHandle -> "Resource<${type.argument.classOrNull?.owner?.name}>"
            Remex.Handle.serverHandle -> "Handle<${type.argument.classOrNull?.owner?.name}>"
            StandardClassIds.Unit -> "Unit"

            else -> when {
                owner.kind == ClassKind.ENUM_CLASS -> closed("enum", owner)
                owner.sealedObjects() != null -> closed("objects", owner)
                owner.isSealedModel -> closed("sealed", owner)
                else -> model(owner, type)
            }
        }

        return field + nullable
    }

    // A type parameter of a model by its name, or of a function as one generic leaf.
    private fun IrTypeParameter.described(): String =
        if (parent is IrClass) name.asString() else "generic"

    // A model by its name, and by its type arguments when generic. Its fields are read once, so a
    // model that meets itself through a collection or a sealed case ends.
    private fun model(owner: IrClass, type: IrType): String {
        if (owner !in models) {
            models[owner] = emptyList()
            models[owner] = fieldsOf(owner)
        }

        val arguments = (type as IrSimpleType).arguments.map { field(it.typeOrNull!!) }
        val generic = if (arguments.isEmpty()) "" else arguments.joinToString(",", "<", ">")

        return "model ${name(owner)}$generic"
    }

    // The fields of a model in the order of its primary constructor, each by its name and its type,
    // and marked when a call may leave it out, since it then travels otherwise.
    private fun fieldsOf(owner: IrClass): List<IrEntry> {
        if (owner.kind == ClassKind.OBJECT) {
            return emptyList()
        }

        val kinds = owner.fieldKinds()

        return owner.primaryConstructor?.parameters.orEmpty().mapIndexed { index, parameter ->
            val name = parameter.name.asString()
            val defaulted = if (kinds[index] == FieldKind.Regular) "" else "="

            IrEntry(name, hash("$name:${field(parameter.type)}$defaulted"))
        }
    }

    // An enum or a sealed hierarchy by its name, and by the root whose cases cross when it is
    // below one. A recursive hierarchy meets itself while its cases are read, so they are read
    // once.
    private fun closed(kind: String, owner: IrClass): String {
        val root = owner.caseRoot

        if (root !in cases) {
            cases[root] = emptyList()
            cases[root] = casesOf(root)
        }

        val below = if (root == owner) "" else " in ${name(root)}"
        return "$kind ${name(owner)}$below"
    }

    // The cases in the order of their positions: the entries of an enum, the objects of a sealed
    // hierarchy of objects, or the cases of a sealed model, whose fields match like those of any
    // model.
    private fun casesOf(root: IrClass): List<IrEntry> {
        if (root.kind == ClassKind.ENUM_CLASS) {
            return root.declarations.filterIsInstance<IrEnumEntry>().map { entry ->
                val name = entry.name.asString()
                IrEntry("${root.name}.$name", hash(name))
            }
        }

        root.sealedObjects()?.let { objects ->
            return objects.map { case(it.objectClass) }
        }

        return root.sealedCases().map { [_, case] ->
            val _ = model(case, case.defaultType)
            case(case)
        }
    }

    private fun case(case: IrClass): IrEntry {
        val name = case.classIdOrFail.relativeClassName.asString()
        return IrEntry(name, hash(name))
    }

    // A class by its name in the package of the service, or by its full name in another one.
    private fun name(type: IrClass): String {
        val id = type.classIdOrFail
        val local = id.packageFqName == service.packageName

        return if (local) id.relativeClassName.asString() else id.asString()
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

///////////////////////////////////////////////////////////////////////////
// Layouts
///////////////////////////////////////////////////////////////////////////

/**
 * A case of an enum or a sealed hierarchy, or a field of a model, by the name the server tells it
 * by and the key the handshake matches it by.
 */
internal class IrEntry(val name: String, val key: Long)

/**
 * An enum, a sealed hierarchy or a model that a service crosses, by its key, with its cases in the
 * order of their positions or its fields in the order of its primary constructor. The server
 * tells it by its [type], the enum, the root of the hierarchy or the model.
 */
internal class IrLayout(
    val key: Long,
    val type: IrClass,
    val name: String,
    val entries: List<IrEntry>
)

/**
 * The enums and sealed hierarchies, and the models, that a service crosses.
 */
internal class IrLayouts(val cases: List<IrLayout>, val models: List<IrLayout>)

/**
 * The enums, sealed hierarchies and models that the functions, the faults and the composites of
 * the service cross, which the client and the server both register for the handshake.
 */
internal fun IrService.layouts(finder: DeclarationFinder): IrLayouts {
    val signature = Signature(this)

    // Only the cases and the models they meet are kept, not their hashes.
    functions.forEach { function ->
        val declared = function.declared
        val _ = declared.signature(function.receiver, function.name, this, finder, signature)
    }

    faults.forEach { fault ->
        val _ = signature.fault(fault.name.asString(), fault.model)
    }

    composites.keys.forEach { type ->
        val _ = signature.composite(type)
    }

    val cases = signature.cases.map { [root, cases] ->
        IrLayout(signature.caseKey(root), root, root.relativeName, cases)
    }

    val models = signature.models.map { [model, fields] ->
        IrLayout(signature.modelKey(model), model, model.relativeName, fields)
    }

    return IrLayouts(cases, models)
}

/**
 * The name of the class in its package, like Shape.Circle.
 */
internal val IrClass.relativeName: String
    get() = classIdOrFail.relativeClassName.asString()

/**
 * The class whose cases a value of an enum or of a sealed hierarchy crosses as: the enum itself,
 * the root of its hierarchy of objects, or its topmost sealed model.
 */
internal val IrClass.caseRoot: IrClass
    get() = when {
        kind == ClassKind.ENUM_CLASS -> this
        sealedObjects() != null -> sealedObjectRoot()
        else -> sealedRoot
    }
