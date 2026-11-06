package shuttle.plugins.compiler.ir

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
import org.jetbrains.kotlin.ir.declarations.IrConstructor
import org.jetbrains.kotlin.ir.declarations.IrDeclaration
import org.jetbrains.kotlin.ir.declarations.IrModuleFragment
import org.jetbrains.kotlin.ir.declarations.IrSimpleFunction
import org.jetbrains.kotlin.ir.types.classOrFail
import org.jetbrains.kotlin.ir.util.companionObject
import org.jetbrains.kotlin.ir.util.constructors
import org.jetbrains.kotlin.ir.util.defaultType
import org.jetbrains.kotlin.ir.util.file
import org.jetbrains.kotlin.ir.util.functions
import org.jetbrains.kotlin.ir.util.parentAsClass
import org.jetbrains.kotlin.ir.util.primaryConstructor
import org.jetbrains.kotlin.ir.visitors.IrVisitorVoid
import org.jetbrains.kotlin.ir.visitors.acceptChildrenVoid
import org.jetbrains.kotlin.ir.visitors.acceptVoid
import shuttle.plugins.compiler.Shuttle.Server.Service.ServerServiceRegistrar
import shuttle.plugins.compiler.fir.environment.ServerEnvironmentDeclarationExtension
import shuttle.plugins.compiler.fir.environment.ServerEnvironmentNames

// Implements what ServerEnvironmentDeclarationExtension declares.
internal class ServerEnvironmentIrGenerator(private val pluginContext: IrPluginContext) {

    private val irBuiltIns = pluginContext.irBuiltIns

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

        declarations.forEach { declaration ->
            when (declaration) {
                is IrConstructor -> constructor(declaration)
                is IrSimpleFunction -> invoke(declaration)
                else -> Unit
            }
        }
    }

    // The generated companion delegates to Any.
    private fun constructor(constructor: IrConstructor) {
        val owner = constructor.parentAsClass

        constructor.body = DeclarationIrBuilder(pluginContext, constructor.symbol).irBlockBody {
            +irDelegatingConstructorCall(irBuiltIns.anyClass.owner.primaryConstructor!!)
            +irInstanceInitializerCall(owner)
        }
    }

    // operator fun invoke(service, dependency = Dependency(), ...) = ServerEnvironmentFactory {
    //     install(id, service, Service)
    //     ...
    // }
    private fun invoke(function: IrSimpleFunction) {
        val finder = pluginContext.finderForSource(function.file)
        val registrar = finder.findClass(ServerServiceRegistrar.classId)!!.owner
        val install = registrar.functions.single { it.name == ServerServiceRegistrar.install }
        val services = function.parameters.filter { it.kind == Regular }

        // A defaulted service is built with its constructor without arguments.
        services.filter { it.defaultValue != null }.forEach { service ->
            val constructor = service.type.classOrFail.owner.constructors.first {
                it.parameters.none { parameter -> parameter.kind == Regular }
            }

            service.defaultValue = DeclarationIrBuilder(pluginContext, service.symbol).run {
                irExprBody(irCallConstructor(constructor.symbol, emptyList()))
            }
        }

        function.body = DeclarationIrBuilder(pluginContext, function.symbol).irBlockBody {
            val installation = irLambda(
                pluginContext = pluginContext,
                parent = function,
                parameters = listOf(ServerEnvironmentNames.registrar to registrar.defaultType),
                returnType = irBuiltIns.unitType,
                suspend = false
            ) { (receiver) ->
                services.forEach { service ->
                    val serverService = service.type.classOrFail.owner
                    val companion = serverService.companionObject()!!

                    +irCall(install.symbol, irBuiltIns.unitType, 1).apply {
                        typeArguments[0] = service.type
                        arguments[0] = irGet(receiver)
                        arguments[1] = irString(serverService.implementedService()!!.id)
                        arguments[2] = irGet(service)
                        arguments[3] = irGetObjectValue(companion.defaultType, companion.symbol)
                    }
                }
            }

            +irReturn(irSamConversion(installation, function.returnType))
        }
    }

    private val IrDeclaration.isGenerated: Boolean
        get() = isGeneratedBy(ServerEnvironmentDeclarationExtension.Key)
}
