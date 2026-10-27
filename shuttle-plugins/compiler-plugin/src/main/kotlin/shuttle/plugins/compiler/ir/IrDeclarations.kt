package shuttle.plugins.compiler.ir

import org.jetbrains.kotlin.GeneratedDeclarationKey
import org.jetbrains.kotlin.backend.common.extensions.DeclarationFinder
import org.jetbrains.kotlin.backend.common.extensions.IrPluginContext
import org.jetbrains.kotlin.backend.common.lower.DeclarationIrBuilder
import org.jetbrains.kotlin.descriptors.DescriptorVisibilities
import org.jetbrains.kotlin.ir.builders.IrBuilderWithScope
import org.jetbrains.kotlin.ir.builders.declarations.addBackingField
import org.jetbrains.kotlin.ir.builders.declarations.addDefaultGetter
import org.jetbrains.kotlin.ir.builders.declarations.addProperty
import org.jetbrains.kotlin.ir.builders.irCall
import org.jetbrains.kotlin.ir.builders.irExprBody
import org.jetbrains.kotlin.ir.builders.irVararg
import org.jetbrains.kotlin.ir.declarations.IrClass
import org.jetbrains.kotlin.ir.declarations.IrDeclaration
import org.jetbrains.kotlin.ir.declarations.IrDeclarationOrigin
import org.jetbrains.kotlin.ir.declarations.IrField
import org.jetbrains.kotlin.ir.declarations.IrProperty
import org.jetbrains.kotlin.ir.expressions.IrExpression
import org.jetbrains.kotlin.ir.expressions.impl.IrInstanceInitializerCallImpl
import org.jetbrains.kotlin.ir.types.IrType
import org.jetbrains.kotlin.ir.types.typeWith
import org.jetbrains.kotlin.name.CallableId
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.name.StandardClassIds

// An IR-only property. Generated code reads it through its getter.
// Fields cannot be read from another file.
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

// Whether the FIR extension of this key declared it.
internal fun IrDeclaration.isGeneratedBy(key: GeneratedDeclarationKey): Boolean {
    val origin = origin as? IrDeclarationOrigin.GeneratedByPlugin
    return origin?.pluginKey == key
}

// Ends the body of a generated constructor, after the delegating call.
internal fun IrBuilderWithScope.irInstanceInitializerCall(owner: IrClass): IrExpression =
    IrInstanceInitializerCallImpl(
        startOffset = startOffset,
        endOffset = endOffset,
        classSymbol = owner.symbol,
        type = context.irBuiltIns.unitType
    )

// listOf(elements...)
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
