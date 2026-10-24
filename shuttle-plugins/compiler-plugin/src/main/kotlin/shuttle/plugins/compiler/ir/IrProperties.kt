package shuttle.plugins.compiler.ir

import org.jetbrains.kotlin.backend.common.extensions.IrPluginContext
import org.jetbrains.kotlin.backend.common.lower.DeclarationIrBuilder
import org.jetbrains.kotlin.descriptors.DescriptorVisibilities
import org.jetbrains.kotlin.ir.builders.declarations.addBackingField
import org.jetbrains.kotlin.ir.builders.declarations.addDefaultGetter
import org.jetbrains.kotlin.ir.builders.declarations.addProperty
import org.jetbrains.kotlin.ir.builders.irExprBody
import org.jetbrains.kotlin.ir.declarations.IrClass
import org.jetbrains.kotlin.ir.declarations.IrField
import org.jetbrains.kotlin.ir.declarations.IrProperty
import org.jetbrains.kotlin.ir.expressions.IrExpression
import org.jetbrains.kotlin.ir.types.IrType
import org.jetbrains.kotlin.name.Name

// An IR-only property. Generated code reads it through its getter.
// Fields cannot be read from another file.
internal fun IrClass.addInternalProperty(
    pluginContext: IrPluginContext,
    name: Name,
    type: IrType,
    initializer: (IrField) -> IrExpression
): IrProperty =
    addProperty {
        this.name = name
        visibility = DescriptorVisibilities.INTERNAL
    }.apply {
        addBackingField { this.type = type }.also { field ->
            val builder = DeclarationIrBuilder(pluginContext, field.symbol)
            field.initializer = builder.irExprBody(initializer(field))
        }

        addDefaultGetter(this@addInternalProperty, pluginContext.irBuiltIns)
    }
