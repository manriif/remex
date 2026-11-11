package shuttle.compiler.ir

import org.jetbrains.kotlin.backend.common.extensions.IrPluginContext
import org.jetbrains.kotlin.backend.common.lower.DeclarationIrBuilder
import org.jetbrains.kotlin.ir.IrElement
import org.jetbrains.kotlin.ir.builders.irBlockBody
import org.jetbrains.kotlin.ir.builders.irDelegatingConstructorCall
import org.jetbrains.kotlin.ir.builders.irReturn
import org.jetbrains.kotlin.ir.declarations.IrClass
import org.jetbrains.kotlin.ir.declarations.IrModuleFragment
import org.jetbrains.kotlin.ir.declarations.IrParameterKind.ExtensionReceiver
import org.jetbrains.kotlin.ir.declarations.IrParameterKind.Regular
import org.jetbrains.kotlin.ir.declarations.IrSimpleFunction
import org.jetbrains.kotlin.ir.expressions.IrExpression
import org.jetbrains.kotlin.ir.expressions.IrGetValue
import org.jetbrains.kotlin.ir.expressions.impl.IrGetValueImpl
import org.jetbrains.kotlin.ir.symbols.IrSymbol
import org.jetbrains.kotlin.ir.util.classId
import org.jetbrains.kotlin.ir.util.constructors
import org.jetbrains.kotlin.ir.util.deepCopyWithSymbols
import org.jetbrains.kotlin.ir.util.parentAsClass
import org.jetbrains.kotlin.ir.util.primaryConstructor
import org.jetbrains.kotlin.ir.visitors.IrElementTransformerVoid
import org.jetbrains.kotlin.ir.visitors.IrVisitorVoid
import org.jetbrains.kotlin.ir.visitors.acceptChildrenVoid
import org.jetbrains.kotlin.name.Name
import shuttle.compiler.fir.service.ServiceDeclarationExtension
import shuttle.compiler.fir.service.ServiceNames

// Implements the Defaults object ServiceDeclarationExtension declares. Each function computes the
// default of a parameter of the service body, its reads of earlier inputs reading its parameters.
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
        defaults.constructors.forEach { constructor ->
            constructor.body = builder(constructor.symbol).irBlockBody {
                +irDelegatingConstructorCall(irBuiltIns.anyClass.owner.primaryConstructor!!)
                +irInstanceInitializerCall(defaults)
            }
        }

        val service = defaults.parentAsClass.declaredService() ?: return

        service.functions.mapNotNull { it.declared }.forEach { declared ->
            declared.defaults.forEach { (name, function) ->
                function.body = builder(function.symbol).irBlockBody {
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

        return expression.transform(
            object : IrElementTransformerVoid() {

                override fun visitGetValue(expression: IrGetValue): IrExpression {
                    val read = inputs[expression.symbol] ?: return super.visitGetValue(expression)
                    return IrGetValueImpl(expression.startOffset, expression.endOffset, read.symbol)
                }
            },
            null
        )
    }

    private val IrClass.isDefaults: Boolean
        get() = isGeneratedBy(ServiceDeclarationExtension.Key) &&
                name == ServiceNames.defaults(parentAsClass.classId!!).shortClassName

    private fun builder(symbol: IrSymbol) = DeclarationIrBuilder(pluginContext, symbol)
}
