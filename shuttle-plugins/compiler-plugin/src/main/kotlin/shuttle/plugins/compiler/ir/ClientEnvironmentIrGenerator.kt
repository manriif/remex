package shuttle.plugins.compiler.ir

import org.jetbrains.kotlin.backend.common.extensions.IrPluginContext
import org.jetbrains.kotlin.backend.common.lower.DeclarationIrBuilder
import org.jetbrains.kotlin.ir.IrElement
import org.jetbrains.kotlin.ir.builders.irBlockBody
import org.jetbrains.kotlin.ir.builders.irCall
import org.jetbrains.kotlin.ir.builders.irCallConstructor
import org.jetbrains.kotlin.ir.builders.irDelegatingConstructorCall
import org.jetbrains.kotlin.ir.builders.irGet
import org.jetbrains.kotlin.ir.builders.irGetObjectValue
import org.jetbrains.kotlin.ir.builders.irReturn
import org.jetbrains.kotlin.ir.builders.irString
import org.jetbrains.kotlin.ir.declarations.IrClass
import org.jetbrains.kotlin.ir.declarations.IrConstructor
import org.jetbrains.kotlin.ir.declarations.IrDeclaration
import org.jetbrains.kotlin.ir.declarations.IrDeclarationOrigin
import org.jetbrains.kotlin.ir.declarations.IrModuleFragment
import org.jetbrains.kotlin.ir.declarations.IrParameterKind
import org.jetbrains.kotlin.ir.declarations.IrProperty
import org.jetbrains.kotlin.ir.declarations.IrSimpleFunction
import org.jetbrains.kotlin.ir.expressions.impl.IrInstanceInitializerCallImpl
import org.jetbrains.kotlin.ir.types.classOrFail
import org.jetbrains.kotlin.ir.util.companionObject
import org.jetbrains.kotlin.ir.util.defaultType
import org.jetbrains.kotlin.ir.util.functions
import org.jetbrains.kotlin.ir.util.parentAsClass
import org.jetbrains.kotlin.ir.util.primaryConstructor
import org.jetbrains.kotlin.ir.visitors.IrVisitorVoid
import org.jetbrains.kotlin.ir.visitors.acceptChildrenVoid
import org.jetbrains.kotlin.ir.visitors.acceptVoid
import shuttle.plugins.compiler.Shuttle
import shuttle.plugins.compiler.fir.environment.ClientEnvironmentDeclarationExtension
import shuttle.plugins.compiler.fir.environment.ClientEnvironmentNames
import shuttle.plugins.compiler.fir.service.ClientServiceNames

// Implements what ClientEnvironmentDeclarationExtension declares.
internal class ClientEnvironmentIrGenerator(private val pluginContext: IrPluginContext) {

    private val irBuiltIns = pluginContext.irBuiltIns

    // The client service properties of each Impl, in constructor order.
    private val services = mutableMapOf<IrClass, List<IrProperty>>()

    fun generate(moduleFragment: IrModuleFragment) {
        val declarations = mutableListOf<IrDeclaration>()

        moduleFragment.acceptVoid(object : IrVisitorVoid() {

            override fun visitElement(element: IrElement) {
                if (element is IrDeclaration && element.isGenerated) {
                    declarations += element
                }

                element.acceptChildrenVoid(this)
            }
        })

        declarations.filterIsInstance<IrClass>()
            .filter { it.name == ClientEnvironmentNames.impl }
            .forEach { impl -> services[impl] = properties(impl) }

        declarations.forEach { declaration ->
            when (declaration) {
                is IrConstructor -> constructor(declaration)
                is IrSimpleFunction -> function(declaration)
                else -> Unit
            }
        }
    }

    // One property per constructor parameter, read by the get overloads.
    private fun properties(impl: IrClass): List<IrProperty> =
        impl.primaryConstructor!!.parameters
            .filter { it.kind == IrParameterKind.Regular }
            .map { parameter ->
                impl.addInternalProperty(pluginContext, parameter.name, parameter.type) { field ->
                    DeclarationIrBuilder(pluginContext, field.symbol).irGet(parameter)
                }
            }

    private fun constructor(constructor: IrConstructor) {
        val owner = constructor.parentAsClass

        constructor.body = DeclarationIrBuilder(pluginContext, constructor.symbol).irBlockBody {
            +irDelegatingConstructorCall(irBuiltIns.anyClass.owner.primaryConstructor!!)

            +IrInstanceInitializerCallImpl(
                startOffset = startOffset,
                endOffset = endOffset,
                classSymbol = owner.symbol,
                type = irBuiltIns.unitType
            )
        }
    }

    private fun function(function: IrSimpleFunction) {
        when (function.name) {
            ClientServiceNames.get -> get(function)
            Shuttle.Client.ClientEnvironmentFactory.create -> create(function)
        }
    }

    // override fun get(key: Service.Companion): Service = service$index
    private fun get(function: IrSimpleFunction) {
        val impl = function.parentAsClass
        val dispatch = function.parameters.single { it.kind == IrParameterKind.DispatchReceiver }
        val property = services.getValue(impl).single { property ->
            property.getter!!.returnType == function.returnType
        }

        function.body = DeclarationIrBuilder(pluginContext, function.symbol).irBlockBody {
            +irReturn(irCall(property.getter!!).apply { arguments[0] = irGet(dispatch) })
        }
    }

    // override fun ClientServiceRegistrar.create() = Impl(register(id, Service), ...)
    private fun create(function: IrSimpleFunction) {
        val impl = function.parentAsClass.parentAsClass.declarations
            .filterIsInstance<IrClass>()
            .single { it.name == ClientEnvironmentNames.impl }

        val registrar = function.parameters.single { it.kind == IrParameterKind.ExtensionReceiver }
        val register = registrar.type.classOrFail.owner.functions.single {
            it.name == Shuttle.Client.Service.ClientServiceRegistrar.register
        }

        val constructor = impl.primaryConstructor!!

        function.body = DeclarationIrBuilder(pluginContext, function.symbol).irBlockBody {
            val parameters = constructor.parameters.filter { it.kind == IrParameterKind.Regular }

            val registered = parameters.map { parameter ->
                val clientService = parameter.type.classOrFail.owner
                val companion = clientService.companionObject()!!

                irCall(register.symbol, parameter.type, 1).apply {
                    typeArguments[0] = parameter.type
                    arguments[0] = irGet(registrar)
                    arguments[1] = irString(clientService.implementedService()!!.id)
                    arguments[2] = irGetObjectValue(companion.defaultType, companion.symbol)
                }
            }

            +irReturn(irCallConstructor(constructor.symbol, emptyList()).apply {
                registered.forEachIndexed { index, service -> arguments[index] = service }
            })
        }
    }

    private val IrDeclaration.isGenerated: Boolean
        get() {
            val origin = origin as? IrDeclarationOrigin.GeneratedByPlugin
            return origin?.pluginKey == ClientEnvironmentDeclarationExtension.Key
        }
}
