package remex.compiler.ir

import org.jetbrains.kotlin.backend.common.extensions.IrPluginContext
import org.jetbrains.kotlin.backend.common.lower.DeclarationIrBuilder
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
import org.jetbrains.kotlin.ir.declarations.IrSimpleFunction
import org.jetbrains.kotlin.ir.declarations.IrValueParameter
import org.jetbrains.kotlin.ir.types.IrSimpleType
import org.jetbrains.kotlin.ir.types.IrType
import org.jetbrains.kotlin.ir.types.classOrFail
import org.jetbrains.kotlin.ir.types.typeOrFail
import org.jetbrains.kotlin.ir.types.typeWith
import org.jetbrains.kotlin.ir.util.companionObject
import org.jetbrains.kotlin.ir.util.defaultType
import org.jetbrains.kotlin.ir.util.file
import org.jetbrains.kotlin.ir.util.functions
import org.jetbrains.kotlin.ir.util.parentAsClass
import org.jetbrains.kotlin.ir.util.primaryConstructor
import remex.compiler.Remex
import remex.compiler.Remex.Server.Service.ServerServiceRegistrar
import remex.compiler.fir.environment.ServerEnvironmentDeclarationExtension
import remex.compiler.fir.environment.ServerEnvironmentNames
import org.jetbrains.kotlin.ir.types.defaultType as typeParameterType

/**
 * Implements what ServerEnvironmentDeclarationExtension declares.
 */
internal class ServerEnvironmentIrGenerator(private val pluginContext: IrPluginContext) {

    private val irBuiltIns = pluginContext.irBuiltIns

    fun generate(generated: List<IrDeclaration>) {
        val declarations = generated.filter { it.isGenerated }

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

        constructor.buildBody(pluginContext) {
            +irDelegatingConstructorCall(irBuiltIns.anyClass.owner.primaryConstructor!!)
            +irInstanceInitializerCall(owner)
        }
    }

    // operator fun <M> invoke(
    //     service: (M) -> Service,
    //     dependency: (M) -> Dependency = sharedService(Dependency()),
    //     ...
    // ) = ServerEnvironmentDefinition<M> {
    //     register(id, service, Service)
    //     ...
    // }
    private fun invoke(function: IrSimpleFunction) {
        val finder = pluginContext.finderForSource(function.file)
        val registrar = finder.findClass(ServerServiceRegistrar.classId)!!.owner
        val register = registrar.functions.single { it.name == ServerServiceRegistrar.register }
        val shared = finder.findFunctions(Remex.Server.Service.sharedService).single()
        val metadata = function.typeParameters.single().typeParameterType
        val services = function.parameters.filter { it.kind == Regular }

        // A defaulted service is built once with its constructor without arguments, then shared
        // by every session.
        services.filter { it.defaultValue != null }.forEach { service ->
            val instance = service.instance
            val constructor = instance.classOrFail.owner.defaultConstructor()

            service.defaultValue = DeclarationIrBuilder(pluginContext, service.symbol).run {
                irExprBody(
                    irCall(shared, service.type, 2).apply {
                        typeArguments[0] = metadata
                        typeArguments[1] = instance
                        arguments[0] = irCallConstructor(constructor.symbol, emptyList())
                    }
                )
            }
        }

        val receiver = ServerEnvironmentNames.registrar to registrar.typeWith(metadata)

        function.buildBody(pluginContext) {
            val registration = irLambda(
                pluginContext = pluginContext,
                parent = function,
                parameters = listOf(receiver),
                returnType = irBuiltIns.unitType,
                suspend = false
            ) { [registrarParameter] ->
                services.forEach { service ->
                    val serverService = service.instance.classOrFail.owner
                    val companion = serverService.companionObject()!!

                    +irCall(register.symbol, irBuiltIns.unitType, 1).apply {
                        typeArguments[0] = service.instance
                        arguments[0] = irGet(registrarParameter)
                        arguments[1] = irString(serverService.implementedService()!!.id)
                        arguments[2] = irGet(service)
                        arguments[3] = irGetObjectValue(companion.defaultType, companion.symbol)
                    }
                }
            }

            +irReturn(irSamConversion(registration, function.returnType))
        }
    }

    // The service of a parameter of the environment, typed (M) -> Service.
    private val IrValueParameter.instance: IrType
        get() = (type as IrSimpleType).arguments.last().typeOrFail

    private val IrDeclaration.isGenerated: Boolean
        get() = isGeneratedBy(ServerEnvironmentDeclarationExtension.Key)
}
