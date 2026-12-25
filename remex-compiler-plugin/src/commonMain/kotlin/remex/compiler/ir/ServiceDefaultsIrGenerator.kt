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

import org.jetbrains.kotlin.backend.common.extensions.IrPluginContext
import org.jetbrains.kotlin.ir.IrElement
import org.jetbrains.kotlin.ir.builders.irReturn
import org.jetbrains.kotlin.ir.declarations.IrClass
import org.jetbrains.kotlin.ir.declarations.IrModuleFragment
import org.jetbrains.kotlin.ir.declarations.IrParameterKind.ExtensionReceiver
import org.jetbrains.kotlin.ir.declarations.IrParameterKind.Regular
import org.jetbrains.kotlin.ir.declarations.IrSimpleFunction
import org.jetbrains.kotlin.ir.expressions.IrExpression
import org.jetbrains.kotlin.ir.expressions.IrGetValue
import org.jetbrains.kotlin.ir.expressions.impl.IrGetValueImpl
import org.jetbrains.kotlin.ir.types.defaultType
import org.jetbrains.kotlin.ir.util.classId
import org.jetbrains.kotlin.ir.util.constructors
import org.jetbrains.kotlin.ir.util.deepCopyWithSymbols
import org.jetbrains.kotlin.ir.util.parentAsClass
import org.jetbrains.kotlin.ir.visitors.IrElementTransformerVoid
import org.jetbrains.kotlin.ir.visitors.IrVisitorVoid
import org.jetbrains.kotlin.ir.visitors.acceptChildrenVoid
import org.jetbrains.kotlin.name.Name
import remex.compiler.fir.service.ServiceDeclarationExtension
import remex.compiler.fir.service.ServiceNames

/**
 * Implements the Defaults object ServiceDeclarationExtension declares. Each function computes the
 * default of a parameter of the service body, its reads of earlier inputs reading its parameters.
 */
internal class ServiceDefaultsIrGenerator(private val pluginContext: IrPluginContext) {

    private val irBuiltIns = pluginContext.irBuiltIns

    fun generate(moduleFragment: IrModuleFragment) {
        val objects = mutableListOf<IrClass>()

        moduleFragment.acceptChildrenVoid(object : IrVisitorVoid() {

            override fun visitElement(element: IrElement) {
                if (element is IrClass && element.isDefaults) {
                    objects += element
                }

                element.acceptChildrenVoid(this)
            }
        })

        objects.forEach(::implement)
    }

    private fun implement(defaults: IrClass) {
        defaults.constructors.forEach { it.delegateToAny(pluginContext) }

        val service = defaults.parentAsClass.declaredService() ?: return

        service.functions.map { it.declared }.forEach { declared ->
            declared.defaults.forEach { [name, function] ->
                function.buildBody(pluginContext) {
                    +irReturn(default(declared, name, function))
                }
            }
        }
    }

    // The default expression, its reads of the receiver and of earlier parameters reading the
    // parameters of the function, named like them.
    private fun default(
        declared: IrDeclaredFunction,
        name: Name,
        function: IrSimpleFunction
    ): IrExpression {
        val parameters = function.parameters.filter { it.kind == Regular }.associateBy { it.name }

        val inputs = declared.function.parameters.mapNotNull { input ->
            val field = when (input.kind) {
                ExtensionReceiver -> ServiceNames.receiver
                Regular -> input.name
                else -> return@mapNotNull null
            }

            parameters[field]?.let { input.symbol to it }
        }.toMap()

        val parameter = declared.function.parameters.first { it.kind == Regular && it.name == name }
        val expression = parameter.defaultValue!!.expression.deepCopyWithSymbols(function)

        val default = expression.transform(
            object : IrElementTransformerVoid() {

                override fun visitGetValue(expression: IrGetValue): IrExpression {
                    val read = inputs[expression.symbol] ?: return super.visitGetValue(expression)
                    return IrGetValueImpl(expression.startOffset, expression.endOffset, read.symbol)
                }
            },
            null
        )

        // A type parameter of a generic function is the one of the default named alike, or Any?
        // when its types do not hold it.
        val own = function.typeParameters.associateBy { it.name }

        val substitution = declared.function.typeParameters.associate { original ->
            original.symbol to (own[original.name]?.defaultType ?: irBuiltIns.anyNType)
        }

        default.substituteTypes(substitution)
        return default
    }

    private val IrClass.isDefaults: Boolean
        get() = isGeneratedBy(ServiceDeclarationExtension.Key) &&
                name == ServiceNames.defaults(parentAsClass.classId!!).shortClassName

}
