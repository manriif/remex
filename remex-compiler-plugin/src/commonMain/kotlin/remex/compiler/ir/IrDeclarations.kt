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

import org.jetbrains.kotlin.GeneratedDeclarationKey
import org.jetbrains.kotlin.backend.common.ScopeWithIr
import org.jetbrains.kotlin.backend.common.extensions.DeclarationFinder
import org.jetbrains.kotlin.backend.common.extensions.IrPluginContext
import org.jetbrains.kotlin.backend.common.lower.DeclarationIrBuilder
import org.jetbrains.kotlin.descriptors.DescriptorVisibilities
import org.jetbrains.kotlin.ir.IrBuiltIns
import org.jetbrains.kotlin.ir.IrElement
import org.jetbrains.kotlin.ir.builders.IrBlockBodyBuilder
import org.jetbrains.kotlin.ir.builders.IrBuilderWithScope
import org.jetbrains.kotlin.ir.builders.declarations.addBackingField
import org.jetbrains.kotlin.ir.builders.declarations.addDefaultGetter
import org.jetbrains.kotlin.ir.builders.declarations.addProperty
import org.jetbrains.kotlin.ir.builders.declarations.addValueParameter
import org.jetbrains.kotlin.ir.builders.declarations.buildFun
import org.jetbrains.kotlin.ir.builders.irBlockBody
import org.jetbrains.kotlin.ir.builders.irCall
import org.jetbrains.kotlin.ir.builders.irDelegatingConstructorCall
import org.jetbrains.kotlin.ir.builders.irExprBody
import org.jetbrains.kotlin.ir.builders.irVararg
import org.jetbrains.kotlin.ir.declarations.IrClass
import org.jetbrains.kotlin.ir.declarations.IrConstructor
import org.jetbrains.kotlin.ir.declarations.IrDeclaration
import org.jetbrains.kotlin.ir.declarations.IrDeclarationOrigin
import org.jetbrains.kotlin.ir.declarations.IrDeclarationParent
import org.jetbrains.kotlin.ir.declarations.IrField
import org.jetbrains.kotlin.ir.declarations.IrFunction
import org.jetbrains.kotlin.ir.declarations.IrModuleFragment
import org.jetbrains.kotlin.ir.declarations.IrParameterKind.ExtensionReceiver
import org.jetbrains.kotlin.ir.declarations.IrParameterKind.Regular
import org.jetbrains.kotlin.ir.declarations.IrProperty
import org.jetbrains.kotlin.ir.declarations.IrTypeParametersContainer
import org.jetbrains.kotlin.ir.declarations.IrValueParameter
import org.jetbrains.kotlin.ir.expressions.IrExpression
import org.jetbrains.kotlin.ir.expressions.IrStatementOrigin
import org.jetbrains.kotlin.ir.expressions.impl.IrClassReferenceImpl
import org.jetbrains.kotlin.ir.expressions.impl.IrFunctionExpressionImpl
import org.jetbrains.kotlin.ir.expressions.impl.IrInstanceInitializerCallImpl
import org.jetbrains.kotlin.ir.symbols.IrClassSymbol
import org.jetbrains.kotlin.ir.symbols.IrTypeParameterSymbol
import org.jetbrains.kotlin.ir.types.IrSimpleType
import org.jetbrains.kotlin.ir.types.IrType
import org.jetbrains.kotlin.ir.types.classOrNull
import org.jetbrains.kotlin.ir.types.starProjectedType
import org.jetbrains.kotlin.ir.types.typeOrNull
import org.jetbrains.kotlin.ir.types.typeWith
import org.jetbrains.kotlin.ir.util.TypeRemapper
import org.jetbrains.kotlin.ir.util.constructors
import org.jetbrains.kotlin.ir.util.isSubtypeOfClass
import org.jetbrains.kotlin.ir.util.parentAsClass
import org.jetbrains.kotlin.ir.util.primaryConstructor
import org.jetbrains.kotlin.ir.util.remapTypes
import org.jetbrains.kotlin.ir.util.substitute
import org.jetbrains.kotlin.ir.visitors.IrVisitorVoid
import org.jetbrains.kotlin.ir.visitors.acceptChildrenVoid
import org.jetbrains.kotlin.ir.visitors.acceptVoid
import org.jetbrains.kotlin.name.CallableId
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.name.SpecialNames
import org.jetbrains.kotlin.name.StandardClassIds

/**
 * An IR-only property. Generated code reads it through its getter.
 * Fields cannot be read from another file.
 */
internal fun IrClass.addInternalProperty(
    pluginContext: IrPluginContext,
    name: Name,
    type: IrType,
    initializer: (IrField) -> IrExpression
): IrProperty = addProperty {
    this.name = name
    visibility = DescriptorVisibilities.INTERNAL
}.apply {
    addBackingField { this.type = type }.also { field ->
        val builder = DeclarationIrBuilder(pluginContext, field.symbol)
        field.initializer = builder.irExprBody(initializer(field))
    }

    addDefaultGetter(this@addInternalProperty, pluginContext.irBuiltIns)
}

/**
 * The declarations that compiler plugins generated, in the order of the module. Each IR generator
 * of Remex keeps those of its key.
 */
internal fun IrModuleFragment.generatedDeclarations(): List<IrDeclaration> = buildList {
    acceptVoid(object : IrVisitorVoid() {

        override fun visitElement(element: IrElement) {
            if (
                element is IrDeclaration &&
                element.origin is IrDeclarationOrigin.GeneratedByPlugin
            ) {
                add(element)
            }

            element.acceptChildrenVoid(this)
        }
    })
}

/**
 * Gives the function the body the block builds.
 */
internal fun IrFunction.buildBody(
    pluginContext: IrPluginContext,
    block: IrBlockBodyBuilder.() -> Unit
) {
    body = DeclarationIrBuilder(pluginContext, symbol).irBlockBody(body = block)
}

/**
 * A builder of the code that replaces the [element] in this scope, at the offsets of the element.
 */
internal fun ScopeWithIr.builderAt(
    pluginContext: IrPluginContext,
    element: IrElement
) = DeclarationIrBuilder(
    generatorContext = pluginContext,
    symbol = scope.scopeOwnerSymbol,
    startOffset = element.startOffset,
    endOffset = element.endOffset
)

/**
 * Gives the constructor of a generated class that extends nothing its body: it delegates to Any,
 * then runs the initializers of its class.
 */
internal fun IrConstructor.delegateToAny(pluginContext: IrPluginContext) {
    val owner = parentAsClass

    buildBody(pluginContext) {
        +irDelegatingConstructorCall(pluginContext.irBuiltIns.anyClass.owner.primaryConstructor!!)
        +irInstanceInitializerCall(owner)
    }
}

/**
 * Whether the FIR extension of this key declared it.
 */
internal fun IrDeclaration.isGeneratedBy(key: GeneratedDeclarationKey): Boolean {
    val origin = origin as? IrDeclarationOrigin.GeneratedByPlugin
    return origin?.pluginKey == key
}

/**
 * Ends the body of a generated constructor, after the delegating call.
 */
internal fun IrBuilderWithScope.irInstanceInitializerCall(owner: IrClass): IrExpression =
    IrInstanceInitializerCallImpl(
        startOffset = startOffset,
        endOffset = endOffset,
        classSymbol = owner.symbol,
        type = context.irBuiltIns.unitType
    )

/**
 * listOf(elements...)
 */
internal fun IrBuilderWithScope.irList(
    elementType: IrType,
    elements: List<IrExpression>,
    finder: DeclarationFinder
): IrExpression {
    val id = CallableId(StandardClassIds.BASE_COLLECTIONS_PACKAGE, Name.identifier("listOf"))

    val listOf = finder.findFunctions(id).single { symbol ->
        symbol.owner.parameters.singleOrNull()?.varargElementType != null
    }

    return irCall(listOf, context.irBuiltIns.listClass.typeWith(elementType), 1).apply {
        typeArguments[0] = elementType
        arguments[0] = irVararg(elementType, elements)
    }
}

/**
 * { parameters -> body }, a plain or suspend lambda.
 */
internal fun IrBuilderWithScope.irLambda(
    pluginContext: IrPluginContext,
    parent: IrDeclarationParent,
    parameters: List<Pair<Name, IrType>>,
    returnType: IrType,
    suspend: Boolean,
    body: IrBlockBodyBuilder.(List<IrValueParameter>) -> Unit
): IrExpression {
    val lambda = pluginContext.irFactory.buildFun {
        name = SpecialNames.ANONYMOUS
        origin = IrDeclarationOrigin.LOCAL_FUNCTION_FOR_LAMBDA
        visibility = DescriptorVisibilities.LOCAL
        this.returnType = returnType
        isSuspend = suspend
    }

    lambda.parent = parent

    val values = parameters.map { [name, type] -> lambda.addValueParameter(name, type) }
    lambda.buildBody(pluginContext) { body(values) }

    val types = parameters.map { it.second } + returnType
    val arity = parameters.size

    val functionClass = if (suspend) {
        pluginContext.irBuiltIns.suspendFunctionN(arity)
    } else {
        pluginContext.irBuiltIns.functionN(arity)
    }

    return IrFunctionExpressionImpl(
        startOffset = startOffset,
        endOffset = endOffset,
        type = functionClass.typeWith(types),
        function = lambda,
        origin = IrStatementOrigin.LAMBDA
    )
}

/**
 * Model::class, star projected for a generic class, whose type parameters no caller holds.
 */
internal fun IrBuilderWithScope.irKClass(irClass: IrClass) = IrClassReferenceImpl(
    startOffset = startOffset,
    endOffset = endOffset,
    type = context.irBuiltIns.kClassClass.typeWith(irClass.symbol.starProjectedType),
    symbol = irClass.symbol,
    classType = irClass.symbol.starProjectedType
)

/**
 * list.toTypedArray(), an array of the element type.
 */
internal fun IrBuilderWithScope.irTypedArray(
    list: IrExpression,
    element: IrType,
    finder: DeclarationFinder
): IrExpression {
    val name = Name.identifier("toTypedArray")
    val id = CallableId(StandardClassIds.BASE_COLLECTIONS_PACKAGE, name)
    val collection = context.irBuiltIns.collectionClass

    val function = finder.findFunctions(id).single { symbol ->
        val receiver = symbol.owner.parameters.firstOrNull { it.kind == ExtensionReceiver }
        receiver?.type?.classOrNull == collection
    }

    return irCall(function, context.irBuiltIns.arrayClass.typeWith(element), 1).apply {
        typeArguments[0] = element
        arguments[0] = list
    }
}

/**
 * receiver.name(), a kotlin.collections extension chosen by the class it extends, like
 * Collection<Int>.toIntArray() or IntArray.asList().
 */
internal fun IrBuilderWithScope.irCollectionsCall(
    name: String,
    receiver: IrExpression,
    extended: IrClassSymbol,
    type: IrType,
    finder: DeclarationFinder
): IrExpression {
    val id = CallableId(StandardClassIds.BASE_COLLECTIONS_PACKAGE, Name.identifier(name))

    val function = finder.findFunctions(id).single { symbol ->
        val extension = symbol.owner.parameters.firstOrNull { it.kind == ExtensionReceiver }
        extension?.type?.classOrNull == extended && symbol.owner.typeParameters.isEmpty()
    }

    return irCall(function, type).apply { arguments[0] = receiver }
}

/**
 * The constructor called without arguments, its parameters all defaulted.
 */
internal fun IrClass.defaultConstructor(): IrConstructor = constructors.first { constructor ->
    constructor.parameters.filter { it.kind == Regular }.all { it.defaultValue != null }
}

/**
 * Replaces the type parameters of the [substitution] in every type of the element, like in code
 * copied from a generic function into another.
 */
internal fun IrElement.substituteTypes(substitution: Map<IrTypeParameterSymbol, IrType>) {
    if (substitution.isEmpty()) {
        return
    }

    remapTypes(
        object : TypeRemapper {

            override fun enterScope(irTypeParametersContainer: IrTypeParametersContainer) = Unit

            override fun remapType(type: IrType): IrType = type.substitute(substitution)

            override fun leaveScope() = Unit
        }
    )
}

/**
 * The type arguments that this type gives to the [target] class, through its supertypes. A star
 * projection gives `Any?`.
 */
internal fun IrType.argumentsOf(target: IrClassSymbol, irBuiltIns: IrBuiltIns): List<IrType> {
    val type = this as IrSimpleType
    val owner = type.classOrNull!!
    val arguments = type.arguments.map { it.typeOrNull ?: irBuiltIns.anyNType }

    if (owner == target) {
        return arguments
    }

    val substitution = owner.owner.typeParameters.map { it.symbol }.zip(arguments).toMap()

    return owner.owner.superTypes
        .first { it.isSubtypeOfClass(target) }
        .substitute(substitution)
        .argumentsOf(target, irBuiltIns)
}
