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

import org.jetbrains.kotlin.backend.common.IrElementTransformerVoidWithContext
import org.jetbrains.kotlin.backend.common.extensions.DeclarationFinder
import org.jetbrains.kotlin.backend.common.extensions.IrPluginContext
import org.jetbrains.kotlin.ir.IrStatement
import org.jetbrains.kotlin.ir.builders.IrBuilderWithScope
import org.jetbrains.kotlin.ir.builders.irBoolean
import org.jetbrains.kotlin.ir.builders.irCall
import org.jetbrains.kotlin.ir.builders.irCallConstructor
import org.jetbrains.kotlin.ir.builders.irGetObject
import org.jetbrains.kotlin.ir.builders.irVararg
import org.jetbrains.kotlin.ir.declarations.IrConstructor
import org.jetbrains.kotlin.ir.declarations.IrEnumEntry
import org.jetbrains.kotlin.ir.declarations.IrField
import org.jetbrains.kotlin.ir.declarations.IrFile
import org.jetbrains.kotlin.ir.declarations.IrFunction
import org.jetbrains.kotlin.ir.declarations.IrModuleFragment
import org.jetbrains.kotlin.ir.declarations.IrParameterKind.DispatchReceiver
import org.jetbrains.kotlin.ir.declarations.IrValueParameter
import org.jetbrains.kotlin.ir.declarations.IrVariable
import org.jetbrains.kotlin.ir.expressions.IrExpression
import org.jetbrains.kotlin.ir.expressions.IrFunctionAccessExpression
import org.jetbrains.kotlin.ir.expressions.IrReturn
import org.jetbrains.kotlin.ir.expressions.IrSetField
import org.jetbrains.kotlin.ir.expressions.IrSetValue
import org.jetbrains.kotlin.ir.expressions.IrSpreadElement
import org.jetbrains.kotlin.ir.expressions.IrTry
import org.jetbrains.kotlin.ir.expressions.IrVararg
import org.jetbrains.kotlin.ir.expressions.IrWhen
import org.jetbrains.kotlin.ir.expressions.impl.IrGetEnumValueImpl
import org.jetbrains.kotlin.ir.symbols.IrClassSymbol
import org.jetbrains.kotlin.ir.symbols.IrSimpleFunctionSymbol
import org.jetbrains.kotlin.ir.symbols.IrTypeParameterSymbol
import org.jetbrains.kotlin.ir.types.IrSimpleType
import org.jetbrains.kotlin.ir.types.IrType
import org.jetbrains.kotlin.ir.types.classOrNull
import org.jetbrains.kotlin.ir.types.isMarkedNullable
import org.jetbrains.kotlin.ir.types.typeOrNull
import org.jetbrains.kotlin.ir.util.classId
import org.jetbrains.kotlin.ir.util.constructedClass
import org.jetbrains.kotlin.ir.util.constructors
import org.jetbrains.kotlin.ir.util.defaultType
import org.jetbrains.kotlin.ir.util.isSubtypeOfClass
import org.jetbrains.kotlin.ir.util.parentAsClass
import org.jetbrains.kotlin.ir.util.parentClassOrNull
import org.jetbrains.kotlin.ir.util.primaryConstructor
import org.jetbrains.kotlin.ir.util.substitute
import org.jetbrains.kotlin.ir.visitors.transformChildrenVoid
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.util.OperatorNameConventions
import remex.compiler.Remex

/**
 * Lays out a value of a program like the type that Kotlin widens it to, where it fills a place of a
 * wider type: an argument or its default, an element of a vararg or a spread array, a returned
 * value, a variable, a field, or the branch of an `if` or a `try`. A nullable model has a presence
 * that a model lacks, so a `List<User>` given as a `List<User?>` is laid out otherwise than its
 * place. The value passes through `widened(value, shape)`, with the shape of the place built from
 * its type, so every value of a program is laid out like its Kotlin type. A mutable collection or
 * an array, which Kotlin keeps exact, takes the type of its place from its creation, as its
 * elements are widened to it.
 *
 * `Null` takes the type of its place the same way, every leaf null, where the adapters of the type
 * build a value of it. The optional of an optional is the defaulted field of a model, which `Null`
 * leaves out, so the client lays it out once the twin is built.
 *
 * A twin that a program builds passes through `shaped(twin)`, which gives each of its nullable
 * fields the type of the field. The module of a model may be without the client, so its generated
 * factory cannot call it: the module that builds the twin does.
 *
 * The client lays out its own values, so the module that declares `widened` is left as it is.
 */
internal class WideningIrGenerator(private val pluginContext: IrPluginContext) {

    fun generate(moduleFragment: IrModuleFragment) {
        moduleFragment.files.forEach(::generate)
    }

    private fun generate(file: IrFile) {
        val finder = pluginContext.finderForSource(file)
        val widened = finder.findFunctions(Remex.Client.Adapter.widened).singleOrNull() ?: return
        val elements = finder.findFunctions(Remex.Client.Adapter.widenedElements).single()
        val shaped = finder.findFunctions(Remex.Client.Adapter.shaped).single()

        if (widened.owner.parent is IrFile) {
            return
        }

        file.transformChildrenVoid(Places(widened, elements, shaped, Layouts(finder)))
    }

    ///////////////////////////////////////////////////////////////////////////
    // Places
    ///////////////////////////////////////////////////////////////////////////

    private inner class Places(
        private val widened: IrSimpleFunctionSymbol,
        private val widenedElements: IrSimpleFunctionSymbol,
        private val shaped: IrSimpleFunctionSymbol,
        private val layouts: Layouts
    ) : IrElementTransformerVoidWithContext() {

        override fun visitFunctionAccess(expression: IrFunctionAccessExpression): IrExpression {
            expression.transformChildrenVoid(this)

            val callee = expression.symbol.owner
            val substitution = substitutionOf(expression, callee)

            callee.parameters.forEach { parameter ->
                val index = parameter.indexInParameters
                val argument = expression.arguments[index] ?: return@forEach

                if (argument is IrVararg) {
                    val element = parameter.varargElementType?.substitute(substitution)
                        ?: return@forEach

                    argument.elements.forEachIndexed { position, value ->
                        when (value) {
                            is IrExpression -> {
                                argument.elements[position] = widened(value, element)
                            }

                            is IrSpreadElement -> {
                                value.expression = spread(value.expression, element)
                            }
                        }
                    }

                    return@forEach
                }

                val place = parameter.type.substitute(substitution)
                expression.arguments[index] = widened(argument, place)
            }

            return shaped(expression)
        }

        override fun visitValueParameterNew(declaration: IrValueParameter): IrStatement {
            val parameter = super.visitValueParameterNew(declaration) as IrValueParameter
            val default = parameter.defaultValue ?: return parameter

            default.expression = widened(default.expression, parameter.type)
            return parameter
        }

        override fun visitReturn(expression: IrReturn): IrExpression {
            expression.transformChildrenVoid(this)

            val target = expression.returnTargetSymbol.owner as? IrFunction ?: return expression
            expression.value = widened(expression.value, target.returnType)

            return expression
        }

        override fun visitVariable(declaration: IrVariable): IrStatement {
            declaration.transformChildrenVoid(this)
            declaration.initializer = declaration.initializer?.let { widened(it, declaration.type) }

            return declaration
        }

        override fun visitSetValue(expression: IrSetValue): IrExpression {
            expression.transformChildrenVoid(this)
            expression.value = widened(expression.value, expression.symbol.owner.type)

            return expression
        }

        override fun visitFieldNew(declaration: IrField): IrStatement {
            val field = super.visitFieldNew(declaration) as IrField
            val initializer = field.initializer ?: return field

            initializer.expression = widened(initializer.expression, field.type)
            return field
        }

        override fun visitSetField(expression: IrSetField): IrExpression {
            expression.transformChildrenVoid(this)
            expression.value = widened(expression.value, expression.symbol.owner.type)

            return expression
        }

        override fun visitWhen(expression: IrWhen): IrExpression {
            expression.transformChildrenVoid(this)

            expression.branches.forEach { branch ->
                branch.result = widened(branch.result, expression.type)
            }

            return expression
        }

        override fun visitTry(aTry: IrTry): IrExpression {
            aTry.transformChildrenVoid(this)
            aTry.tryResult = widened(aTry.tryResult, aTry.type)

            aTry.catches.forEach { catch ->
                catch.result = widened(catch.result, aTry.type)
            }

            return aTry
        }

        // shaped(Note(title, body)) where the call builds a twin that has a nullable field, the
        // call itself anywhere else.
        private fun shaped(call: IrFunctionAccessExpression): IrExpression {
            if (!layouts.buildsShapedTwin(call)) {
                return call
            }

            val builder = currentScope!!.builderAt(pluginContext, call)

            return builder.irCall(shaped, call.type).apply {
                typeArguments[0] = call.type
                arguments[0] = call
            }
        }

        // widened(value, shape) where the place lays the value out otherwise, or where Null takes
        // the null leaves of its place, the value itself anywhere else.
        private fun widened(value: IrExpression, place: IrType): IrExpression {
            val layout = layouts.of(place)
            val given = layouts.of(value.type)

            val widens = when {
                given == Layout.Null -> layouts.takesNull(place)
                else -> layouts.widens(given, layout)
            }

            if (!widens) {
                return value
            }

            val builder = currentScope!!.builderAt(pluginContext, value)

            return builder.irCall(widened, place).apply {
                typeArguments[0] = place
                arguments[0] = value
                arguments[1] = builder.shape(layout)
            }
        }

        // widenedElements(array, shape) where the elements of a spread array are laid out
        // otherwise than those of the vararg. A value that is not null keeps its kind, which the
        // array holds, so the vararg alone gives its presence.
        private fun spread(array: IrExpression, element: IrType): IrExpression {
            val type = array.type as? IrSimpleType ?: return array
            val held = type.arguments.singleOrNull()?.typeOrNull ?: return array
            val value = layouts.of(held)
            val layout = layouts.of(element)
            val bare = if (value is Layout.Nullable) layout else layout.withoutNull()

            if (!layouts.widens(value, bare)) {
                return array
            }

            val builder = currentScope!!.builderAt(pluginContext, array)

            return builder.irCall(widenedElements, type).apply {
                typeArguments[0] = held
                arguments[0] = array
                arguments[1] = builder.shape(layout)
            }
        }

        // Shape.Nullable(Shape.Elements(Shape.Elements.Kind.List, Shape.Value(User))), the shape
        // of a layout.
        private fun IrBuilderWithScope.shape(layout: Layout): IrExpression = when (layout) {
            is Layout.Opaque -> {
                val adapter = layouts.adapterOf(layout.type)

                if (adapter == null) {
                    irGetObject(layouts.opaque)
                } else {
                    construct(layouts.value, irAdapter(adapter, layouts.finder))
                }
            }

            is Layout.Nullable -> construct(layouts.nullable, shape(layout.value))

            is Layout.Elements -> {
                construct(layouts.elements, kind(layout.kind), shape(layout.element))
            }

            is Layout.Entries -> construct(
                layouts.entries,
                shape(layout.key),
                shape(layout.value),
                irBoolean(layout.mutable)
            )

            is Layout.Parts -> {
                val parts = layout.parts.map { shape(it) }
                construct(layouts.parts, irVararg(layouts.shape.owner.defaultType, parts))
            }

            Layout.Job -> irGetObject(layouts.job)
            is Layout.Deferred -> construct(layouts.deferred, shape(layout.result))
            Layout.Mutex -> irGetObject(layouts.mutex)
            Layout.Unknown, Layout.Null -> irGetObject(layouts.opaque)
        }

        // Shape.Elements.Kind.List, the kind of a collection or a flow.
        private fun IrBuilderWithScope.kind(name: Name): IrExpression {
            val kind = layouts.kind.owner
            val entry = kind.declarations.filterIsInstance<IrEnumEntry>().single { it.name == name }

            return IrGetEnumValueImpl(startOffset, endOffset, kind.defaultType, entry.symbol)
        }

        private fun IrBuilderWithScope.construct(
            shape: IrClassSymbol,
            vararg arguments: IrExpression
        ): IrExpression = irCallConstructor(shape.owner.constructors.single().symbol, emptyList())
            .apply {
                arguments.forEachIndexed { index, value ->
                    this.arguments[index] = value
                }
            }
    }

    // The types standing for the type parameters of the callee: its type arguments, those of a
    // constructed class, and those that the receiver gives to the class declaring a member.
    private fun substitutionOf(
        call: IrFunctionAccessExpression,
        callee: IrFunction
    ): Map<IrTypeParameterSymbol, IrType> {
        val own = when (callee) {
            is IrConstructor -> callee.constructedClass.typeParameters + callee.typeParameters
            else -> callee.typeParameters
        }

        val substitution = own.zip(call.typeArguments).mapNotNull { [parameter, argument] ->
            argument?.let { parameter.symbol to it }
        }.toMap(mutableMapOf())

        val owner = callee.parentClassOrNull?.takeIf { it.typeParameters.isNotEmpty() }
        val dispatch = callee.parameters.firstOrNull { it.kind == DispatchReceiver }
        val receiver = dispatch?.let { call.arguments[it.indexInParameters] }?.type

        val member = owner != null && callee !is IrConstructor

        if (member && receiver?.isSubtypeOfClass(owner.symbol) == true) {
            val arguments = receiver.argumentsOf(owner.symbol, pluginContext.irBuiltIns)
            owner.typeParameters.zip(arguments).forEach { [parameter, argument] ->
                substitution[parameter.symbol] = argument
            }
        }

        return substitution
    }

    ///////////////////////////////////////////////////////////////////////////
    // Layouts
    ///////////////////////////////////////////////////////////////////////////

    // How the client lays out a value of a type, as far as widening goes: whether it may be null,
    // and the elements, entries or parts it holds. A type parameter is unknown until the program
    // runs, where the value tells. Any other type is opaque, laid out by itself.
    private sealed interface Layout {

        class Opaque(val type: IrType) : Layout

        data object Unknown : Layout

        data object Null : Layout

        class Nullable(val value: Layout) : Layout

        class Elements(val kind: Name, val element: Layout) : Layout

        class Entries(val key: Layout, val value: Layout, val mutable: Boolean) : Layout

        class Parts(val parts: List<Layout>) : Layout

        // The job of a task, the one of a task that gives a value of a layout, and a mutex. None
        // crosses, so no adapter builds one, and each has a shape of its own.
        data object Job : Layout

        class Deferred(val result: Layout) : Layout

        data object Mutex : Layout

        // The layout of a value of the type that is not null.
        fun withoutNull(): Layout = if (this is Nullable) value else this
    }

    private class Layouts(val finder: DeclarationFinder) {

        val shape = finder.findClass(Remex.Client.Adapter.Shape.classId)!!
        val opaque = finder.findClass(Remex.Client.Adapter.Shape.opaque)!!
        val value = finder.findClass(Remex.Client.Adapter.Shape.value)!!
        val nullable = finder.findClass(Remex.Client.Adapter.Shape.nullable)!!
        val elements = finder.findClass(Remex.Client.Adapter.Shape.elements)!!
        val kind = finder.findClass(Remex.Client.Adapter.Shape.kind)!!
        val entries = finder.findClass(Remex.Client.Adapter.Shape.entries)!!
        val parts = finder.findClass(Remex.Client.Adapter.Shape.parts)!!
        val job = finder.findClass(Remex.Client.Adapter.Shape.job)!!
        val deferred = finder.findClass(Remex.Client.Adapter.Shape.deferred)!!
        val mutex = finder.findClass(Remex.Client.Adapter.Shape.mutex)!!

        private val builtin = finder.findClass(Remex.Reference.builtin)!!
        private val sealed = finder.findClass(Remex.Reference.sealed)!!
        private val twin = finder.findClass(Remex.Adapter.Twin.classId)!!
        private val adapters = ReferenceAdapters(finder)

        // The kind of each collection or flow, named like its entry of Shape.Elements.Kind.
        private val kinds = mapOf(
            Remex.Reference.collection to "Collection",
            Remex.Client.Dsl.Reference.mutableCollection to "MutableCollection",
            Remex.Reference.list to "List",
            Remex.Client.Dsl.Reference.mutableList to "MutableList",
            Remex.Reference.set to "Set",
            Remex.Client.Dsl.Reference.mutableSet to "MutableSet",
            Remex.Reference.array to "Array",
            Remex.Reference.flow to "Flow"
        ).mapValues { [_, name] -> Name.identifier(name) }

        private val maps = setOf(Remex.Reference.map, Remex.Client.Dsl.Reference.mutableMap)

        fun of(type: IrType): Layout {
            val simple = type as? IrSimpleType ?: return Layout.Unknown
            val classId = simple.classOrNull?.owner?.classId ?: return Layout.Unknown

            fun argument(index: Int): Layout =
                simple.arguments.getOrNull(index)?.typeOrNull?.let(::of) ?: Layout.Unknown

            // An optional of an optional is laid out like the inner one, like Kotlin's T? for a
            // nullable T.
            return when (classId) {
                Remex.Reference.optional -> argument(0).let { value ->
                    value as? Layout.Nullable ?: Layout.Nullable(value)
                }

                in kinds -> Layout.Elements(kinds.getValue(classId), argument(0))

                in maps -> {
                    val mutable = classId == Remex.Client.Dsl.Reference.mutableMap
                    Layout.Entries(argument(0), argument(1), mutable)
                }

                Remex.Reference.pair -> Layout.Parts((0..1).map(::argument))
                Remex.Reference.triple -> Layout.Parts((0..2).map(::argument))
                Remex.Client.Dsl.Reference.job -> Layout.Job
                Remex.Client.Dsl.Reference.deferred -> Layout.Deferred(argument(0))
                Remex.Client.Dsl.Reference.mutex -> Layout.Mutex
                Remex.Client.NullLiterals.classId -> Layout.Null
                else -> Layout.Opaque(type)
            }
        }

        // Whether the call builds the twin of a model that has a nullable field: through the
        // constructor of the twin, or through the factory of its model, the invoke of the
        // companion. Any other call that gives a twin, like a service function, gives one that
        // is shaped already.
        fun buildsShapedTwin(call: IrFunctionAccessExpression): Boolean {
            val built = call.type.classOrNull?.owner ?: return false

            val builds = when (val callee = call.symbol.owner) {
                is IrConstructor -> callee.constructedClass == built

                else -> callee.name == OperatorNameConventions.INVOKE &&
                        callee.parentClassOrNull?.isCompanion == true &&
                        callee.parentAsClass.parentClassOrNull == built.parentClassOrNull
            }

            if (!builds || !call.type.isSubtypeOfClass(twin)) {
                return false
            }

            return built.primaryConstructor?.parameters.orEmpty().any { parameter ->
                parameter.type.classOrNull?.owner?.classId == Remex.Reference.optional
            }
        }

        // Whether a value laid out like [value] is laid out otherwise in a place of [place]. A
        // builtin or a sealed value takes the null in its own leaves. Any other value, like a
        // model, a collection or a pair, has a presence when nullable. A value of a sealed
        // hierarchy is one leaf in a place of a sealed class, whatever its own type.
        fun widens(value: Layout, place: Layout): Boolean = when (place) {
            is Layout.Nullable -> when (value) {
                Layout.Null -> false
                is Layout.Nullable -> widens(value.value, place.value)
                is Layout.Opaque -> !holdsNull(value.type) || widens(value, place.value)
                else -> true
            }

            is Layout.Elements -> when (value) {
                is Layout.Elements -> widens(value.element, place.element)
                else -> value == Layout.Unknown
            }

            is Layout.Entries -> when (value) {
                is Layout.Entries -> {
                    widens(value.key, place.key) || widens(value.value, place.value)
                }

                else -> value == Layout.Unknown
            }

            is Layout.Parts -> when (value) {
                is Layout.Parts -> value.parts.zip(place.parts).any { [part, placed] ->
                    widens(part, placed)
                }

                else -> value == Layout.Unknown
            }

            is Layout.Opaque -> value is Layout.Opaque && retypes(value.type, place.type)
            else -> false
        }

        // Whether a place of a sealed class takes a value typed otherwise: the twin of a case,
        // which holds the fields of its case, a value of a class below, or a value that is never
        // null where the place may be. The place then holds any of its cases, which the value
        // alone does not tell.
        private fun retypes(value: IrType, place: IrType): Boolean {
            val placed = place.model() ?: return false

            if (!value.isSubtypeOfClass(sealed) || adapterOf(place) == null) {
                return false
            }

            val held = value.model() ?: return true

            return held.classOrNull != placed.classOrNull ||
                held.isMarkedNullable() != placed.isMarkedNullable()
        }

        // The model that a reference of a sealed class is typed with, none for another type.
        private fun IrType.model(): IrType? {
            val reference = (this as? IrSimpleType)?.takeIf { it.classOrNull == sealed }
            return reference?.arguments?.singleOrNull()?.typeOrNull
        }

        // Whether Null in a place of the type takes the null leaves of what the optional holds,
        // which the adapters of its types build. The optional of an optional is a defaulted
        // field, which Null leaves out.
        fun takesNull(place: IrType): Boolean {
            val optional = place as? IrSimpleType ?: return false
            val held = optional.arguments.singleOrNull()?.typeOrNull ?: return false

            if (optional.classOrNull?.owner?.classId != Remex.Reference.optional) {
                return false
            }

            return held.classOrNull?.owner?.classId != Remex.Reference.optional && builds(of(held))
        }

        // Whether the adapters of the types of the layout build a value of it.
        private fun builds(layout: Layout): Boolean = when (layout) {
            is Layout.Opaque -> adapterOf(layout.type) != null
            is Layout.Nullable -> builds(layout.value)
            is Layout.Elements -> builds(layout.element)
            is Layout.Entries -> builds(layout.key) && builds(layout.value)
            is Layout.Parts -> layout.parts.all(::builds)
            Layout.Job, Layout.Mutex -> true
            is Layout.Deferred -> builds(layout.result)
            Layout.Unknown, Layout.Null -> false
        }

        // The adapter building a value of the type, every leaf null where Null fills it. None
        // for a type that no adapter builds, like a case.
        fun adapterOf(type: IrType): ReferenceAdapter? = adapters.of(type)

        private fun holdsNull(type: IrType): Boolean =
            type.isSubtypeOfClass(builtin) || type.isSubtypeOfClass(sealed)
    }
}
