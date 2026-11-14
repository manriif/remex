package shuttle.compiler.ir

import org.jetbrains.kotlin.backend.common.extensions.IrPluginContext
import org.jetbrains.kotlin.backend.common.lower.DeclarationIrBuilder
import org.jetbrains.kotlin.ir.IrElement
import org.jetbrains.kotlin.ir.builders.irBlockBody
import org.jetbrains.kotlin.ir.builders.irCall
import org.jetbrains.kotlin.ir.builders.irCallConstructor
import org.jetbrains.kotlin.ir.builders.irDelegatingConstructorCall
import org.jetbrains.kotlin.ir.builders.irExprBody
import org.jetbrains.kotlin.ir.builders.irGet
import org.jetbrains.kotlin.ir.builders.irGetObjectValue
import org.jetbrains.kotlin.ir.builders.irReturn
import org.jetbrains.kotlin.ir.builders.irSamConversion
import org.jetbrains.kotlin.ir.builders.irString
import org.jetbrains.kotlin.ir.declarations.IrClass
import org.jetbrains.kotlin.ir.declarations.IrConstructor
import org.jetbrains.kotlin.ir.declarations.IrDeclaration
import org.jetbrains.kotlin.ir.declarations.IrModuleFragment
import org.jetbrains.kotlin.ir.declarations.IrProperty
import org.jetbrains.kotlin.ir.declarations.IrSimpleFunction
import org.jetbrains.kotlin.ir.types.classOrFail
import org.jetbrains.kotlin.ir.util.companionObject
import org.jetbrains.kotlin.ir.util.defaultType
import org.jetbrains.kotlin.ir.util.file
import org.jetbrains.kotlin.ir.util.functions
import org.jetbrains.kotlin.ir.util.parentAsClass
import org.jetbrains.kotlin.ir.util.primaryConstructor
import org.jetbrains.kotlin.ir.visitors.IrVisitorVoid
import org.jetbrains.kotlin.ir.visitors.acceptChildrenVoid
import org.jetbrains.kotlin.ir.visitors.acceptVoid
import org.jetbrains.kotlin.util.OperatorNameConventions
import shuttle.compiler.Shuttle.Client.Service.ClientServiceRegistrar
import shuttle.compiler.fir.environment.ClientEnvironmentDeclarationExtension
import shuttle.compiler.fir.environment.ClientEnvironmentNames
import shuttle.compiler.fir.service.ClientServiceNames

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
            .forEach { services[it] = properties(it) }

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
            .filter { it.kind == Regular }
            .map { parameter ->
                impl.addInternalProperty(pluginContext, parameter.name, parameter.type) { field ->
                    DeclarationIrBuilder(pluginContext, field.symbol).irGet(parameter)
                }
            }

    private fun constructor(constructor: IrConstructor) {
        val owner = constructor.parentAsClass

        constructor.body = DeclarationIrBuilder(pluginContext, constructor.symbol).irBlockBody {
            +irDelegatingConstructorCall(irBuiltIns.anyClass.owner.primaryConstructor!!)

            +irInstanceInitializerCall(owner)
        }
    }

    private fun function(function: IrSimpleFunction) {
        when (function.name) {
            ClientServiceNames.get -> get(function)
            OperatorNameConventions.INVOKE -> invoke(function)
        }
    }

    // override fun get(key: Service.Companion): Service.Stub = service$index
    private fun get(function: IrSimpleFunction) {
        val impl = function.parentAsClass
        val dispatch = function.parameters.single { it.kind == DispatchReceiver }
        val property = services.getValue(impl).single { property ->
            property.getter!!.returnType == function.returnType
        }

        function.body = DeclarationIrBuilder(pluginContext, function.symbol).irBlockBody {
            +irReturn(irCall(property.getter!!).apply { arguments[0] = irGet(dispatch) })
        }
    }

    // operator fun invoke(clientService, other = Other(), ...) = ClientEnvironmentFactory {
    //     Impl(register(id, StdlibClientService(), StdlibClientService),
    //     register(id, clientService, ClientService), ...)
    // }
    // A builtin client service is built without arguments, so is a defaulted one.
    private fun invoke(function: IrSimpleFunction) {
        val finder = pluginContext.finderForSource(function.file)
        val registrarClass = finder.findClass(ClientServiceRegistrar.classId)!!.owner
        val register = registrarClass.functions.single {
            it.name == ClientServiceRegistrar.register
        }
        val given = function.parameters.filter { it.kind == Regular }
        val environment = function.parentAsClass.parentAsClass

        val impl = environment.declarations
            .filterIsInstance<IrClass>()
            .single { it.name == ClientEnvironmentNames.impl }

        given.filter { it.defaultValue != null }.forEach { service ->
            service.defaultValue = DeclarationIrBuilder(pluginContext, service.symbol).run {
                val constructor = service.type.classOrFail.owner.defaultConstructor()
                irExprBody(irCallConstructor(constructor.symbol, emptyList()))
            }
        }

        val constructor = impl.primaryConstructor!!

        function.body = DeclarationIrBuilder(pluginContext, function.symbol).irBlockBody {
            val creation = irLambda(
                pluginContext = pluginContext,
                parent = function,
                parameters = listOf(ClientEnvironmentNames.registrar to registrarClass.defaultType),
                returnType = environment.defaultType,
                suspend = false
            ) { (registrar) ->
                val stubs = constructor.parameters.filter { it.kind == Regular }.map { stub ->
                    val clientService = stub.type.classOrFail.owner.parentAsClass
                    val companion = clientService.companionObject()!!
                    val service = given.firstOrNull { it.type.classOrFail.owner == clientService }

                    val instance = service?.let(::irGet) ?: irCallConstructor(
                        clientService.defaultConstructor().symbol,
                        emptyList()
                    )

                    irCall(register.symbol, stub.type, 2).apply {
                        typeArguments[0] = clientService.defaultType
                        typeArguments[1] = stub.type
                        arguments[0] = irGet(registrar)
                        arguments[1] = irString(clientService.implementedService()!!.id)
                        arguments[2] = instance
                        arguments[3] = irGetObjectValue(companion.defaultType, companion.symbol)
                    }
                }

                +irReturn(irCallConstructor(constructor.symbol, emptyList()).apply {
                    stubs.forEachIndexed { index, stub -> arguments[index] = stub }
                })
            }

            +irReturn(irSamConversion(creation, function.returnType))
        }
    }

    private val IrDeclaration.isGenerated: Boolean
        get() = isGeneratedBy(ClientEnvironmentDeclarationExtension.Key)
}
