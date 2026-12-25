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
import org.jetbrains.kotlin.ir.builders.IrBuilderWithScope
import org.jetbrains.kotlin.ir.builders.irCall
import org.jetbrains.kotlin.ir.builders.irCallConstructor
import org.jetbrains.kotlin.ir.builders.irGetObject
import org.jetbrains.kotlin.ir.declarations.IrClass
import org.jetbrains.kotlin.ir.expressions.IrExpression
import org.jetbrains.kotlin.ir.types.IrSimpleType
import org.jetbrains.kotlin.ir.types.IrType
import org.jetbrains.kotlin.ir.types.classOrNull
import org.jetbrains.kotlin.ir.types.isMarkedNullable
import org.jetbrains.kotlin.ir.types.makeNotNull
import org.jetbrains.kotlin.ir.types.typeOrNull
import org.jetbrains.kotlin.ir.types.typeWith
import org.jetbrains.kotlin.ir.util.classId
import org.jetbrains.kotlin.ir.util.companionObject
import org.jetbrains.kotlin.ir.util.functions
import org.jetbrains.kotlin.ir.util.getPropertyGetter
import org.jetbrains.kotlin.ir.util.isSubtypeOfClass
import org.jetbrains.kotlin.ir.util.primaryConstructor
import org.jetbrains.kotlin.name.ClassId
import remex.compiler.KotlinBuiltins
import remex.compiler.Remex
import remex.compiler.fir.adapter.AdapterDeclarationExtension

/**
 * What adapts the values that a reference type stands for, found from that type alone: a builtin,
 * the twin of a model, a sealed value, a composite, a resource or a handle. It is described
 * first, so a caller knows whether a type has one before any code is written.
 */
internal sealed interface ReferenceAdapter {

    /**
     * `BuiltinAdapters.Int`, of a builtin.
     */
    class Builtin(val builtin: IrClass) : ReferenceAdapter

    /**
     * An object, like the companion of a model or of a sealed class.
     */
    class Object(val irClass: IrClass) : ReferenceAdapter

    /**
     * An adapter built from the adapters of its arguments, like `Page.Adapter(User)` or
     * `ListAdapter(User)`.
     */
    class Built(
        val irClass: IrClass,
        val typeArguments: List<IrType>,
        val arguments: List<ReferenceAdapter>
    ) : ReferenceAdapter

    /**
     * `CompositeAdapter(mapper, transfer)`, of a composite.
     */
    class Composite(val value: IrType, val mapper: IrClass) : ReferenceAdapter

    /**
     * `ResourceAdapter.of<Marker>()` or `HandleAdapter.of<Marker>()`.
     */
    class Marked(val adapter: ClassId, val marker: IrType) : ReferenceAdapter
}

/**
 * Finds the adapter of a reference type.
 */
internal class ReferenceAdapters(private val finder: DeclarationFinder) {

    private val twin = finder.findClass(Remex.Adapter.Twin.classId)!!
    private val case = finder.findClass(Remex.Adapter.Sealed.twin)!!

    // The adapter of each reference that holds others, built from the adapters of what it holds.
    private val holders = mapOf(
        Remex.Reference.optional to Remex.Adapter.OptionalAdapter.classId,
        Remex.Reference.list to Remex.Adapter.listAdapter,
        Remex.Reference.set to Remex.Adapter.setAdapter,
        Remex.Reference.map to Remex.Adapter.mapAdapter,
        Remex.Reference.pair to Remex.Adapter.pairAdapter,
        Remex.Reference.triple to Remex.Adapter.tripleAdapter
    )

    /**
     * The adapter of the values of the reference type: the one of a builtin, the companion of a
     * model or of a sealed class, the adapter of a generic model, or that of a composite, a
     * resource or a handle. Null for any other type, like a job or a collection. A case reads its
     * fields from its sealed value, so it has none either.
     */
    fun of(type: IrType): ReferenceAdapter? {
        val simple = type as? IrSimpleType ?: return null
        val irClass = simple.classOrNull?.owner ?: return null
        val classId = irClass.classId ?: return null
        val arguments = simple.arguments.map { it.typeOrNull ?: return null }
        val builtin = Remex.Reference.builtins.indexOf(classId)

        return when {
            builtin >= 0 -> {
                ReferenceAdapter.Builtin(finder.findClass(KotlinBuiltins[builtin])!!.owner)
            }

            simple.isSubtypeOfClass(case) -> null
            simple.isSubtypeOfClass(twin) -> twinAdapter(irClass, arguments)
            classId == Remex.Reference.sealed -> sealedAdapter(arguments.single())

            classId == Remex.Reference.composite -> {
                val mapper = arguments[1].classOrNull?.owner ?: return null
                ReferenceAdapter.Composite(arguments[0], mapper)
            }

            classId == Remex.Reference.resource -> {
                ReferenceAdapter.Marked(Remex.Adapter.ResourceAdapter.classId, arguments.single())
            }

            classId == Remex.Reference.handle -> {
                ReferenceAdapter.Marked(Remex.Adapter.HandleAdapter.classId, arguments.single())
            }

            else -> null
        }
    }

    // The companion of the model of the twin, or the adapter of a generic model built from
    // those of its type arguments. The twin has the Kotlin type of each, then its reference.
    private fun twinAdapter(twin: IrClass, arguments: List<IrType>): ReferenceAdapter? {
        val model = twin.parent as? IrClass ?: return null

        if (model.typeParameters.isEmpty()) {
            return model.adapterObject?.let { ReferenceAdapter.Object(it) }
        }

        val adapter = model.declarations.filterIsInstance<IrClass>().singleOrNull { nested ->
            nested.name == Remex.Adapter.adapterName &&
                    nested.isGeneratedBy(AdapterDeclarationExtension.Key)
        } ?: return null

        val adapters = arguments.chunked(2).map { [value, reference] ->
            argument(value, reference) ?: return null
        }

        return ReferenceAdapter.Built(adapter, arguments, adapters)
    }

    // The adapter of a type argument of a generic model, from its Kotlin type and its reference.
    // A nullable value, a list, a set, a map, a pair or a triple has the adapter of its kind,
    // built from those of what it holds. An array has none: its adapter converts it, which a
    // type does not tell how.
    private fun argument(value: IrType, reference: IrType): ReferenceAdapter? {
        val holder = holders[reference.classOrNull?.owner?.classId] ?: return of(reference)
        val references = (reference as IrSimpleType).arguments.map { it.typeOrNull ?: return null }

        // T? is the optional of the reference of T.
        val values = if (holder == Remex.Adapter.OptionalAdapter.classId) {
            listOf(value.makeNotNull())
        } else {
            (value as? IrSimpleType)?.arguments?.map { it.typeOrNull ?: return null }
        }

        if (values?.size != references.size) {
            return null
        }

        val adapters = values.zip(references) { held, heldReference ->
            argument(held, heldReference) ?: return null
        }

        // MapAdapter<K, V, KR, VR>. Any other names each Kotlin type, then its reference.
        val typeArguments = if (holder == Remex.Adapter.mapAdapter) {
            values + references
        } else {
            values.zip(references).flatMap { it.toList() }
        }

        return ReferenceAdapter.Built(finder.findClass(holder)!!.owner, typeArguments, adapters)
    }

    // The companion of the sealed class, or the adapter of its nullable values.
    private fun sealedAdapter(type: IrType): ReferenceAdapter? {
        val sealedClass = type.classOrNull?.owner ?: return null
        val companion = ReferenceAdapter.Object(sealedClass.adapterObject ?: return null)

        if (!type.isMarkedNullable()) {
            return companion
        }

        val nullable = finder.findClass(Remex.Adapter.nullableSealedAdapter)!!.owner
        return ReferenceAdapter.Built(nullable, listOf(type.makeNotNull()), listOf(companion))
    }
}

/**
 * The expression of a described [adapter]: `BuiltinAdapters.Int`, the companion of a model,
 * `Page.Adapter(User)`, the adapter of a composite, or `HandleAdapter.of<Marker>()`.
 */
internal fun IrBuilderWithScope.irAdapter(
    adapter: ReferenceAdapter,
    finder: DeclarationFinder
): IrExpression = when (adapter) {
    is ReferenceAdapter.Builtin -> irBuiltinAdapter(adapter.builtin.name.asString(), finder)
    is ReferenceAdapter.Object -> irGetObject(adapter.irClass.symbol)

    is ReferenceAdapter.Built -> {
        val constructor = adapter.irClass.primaryConstructor!!

        irCallConstructor(constructor.symbol, adapter.typeArguments).apply {
            type = adapter.irClass.typeWith(adapter.typeArguments)

            adapter.arguments.forEachIndexed { index, argument ->
                arguments[index] = irAdapter(argument, finder)
            }
        }
    }

    is ReferenceAdapter.Composite -> irCompositeAdapter(adapter.value, adapter.mapper, finder)
    is ReferenceAdapter.Marked -> irMarkedAdapter(adapter.adapter, adapter.marker, finder)
}

/**
 * `BuiltinAdapters.Int`, the adapter of a builtin by its [name], or `BuiltinAdapters.NullableInt`
 * for its nullable form.
 */
internal fun IrBuilderWithScope.irBuiltinAdapter(
    name: String,
    finder: DeclarationFinder
): IrExpression {
    val adapters = finder.findClass(Remex.Adapter.BuiltinAdapters.classId)!!.owner

    return irCall(adapters.getPropertyGetter(name)!!).apply {
        arguments[0] = irGetObject(adapters.symbol)
    }
}

/**
 * `ResourceAdapter.of<Marker>()` or `HandleAdapter.of<Marker>()`, the [adapter] of the resources
 * or the handles of a [marker].
 */
internal fun IrBuilderWithScope.irMarkedAdapter(
    adapter: ClassId,
    marker: IrType,
    finder: DeclarationFinder
): IrExpression {
    val adapterClass = finder.findClass(adapter)!!.owner
    val companion = adapterClass.companionObject()!!
    val of = companion.functions.single { it.name.asString() == "of" }

    return irCall(of.symbol, adapterClass.typeWith(marker), 1).apply {
        typeArguments[0] = marker
        arguments[0] = irGetObject(companion.symbol)
    }
}
