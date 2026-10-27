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
import org.jetbrains.kotlin.ir.declarations.IrConstructor
import org.jetbrains.kotlin.ir.declarations.IrDeclaration
import org.jetbrains.kotlin.ir.declarations.IrModuleFragment
import org.jetbrains.kotlin.ir.declarations.IrParameterKind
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
import shuttle.plugins.compiler.Shuttle
import shuttle.plugins.compiler.fir.environment.ServerEnvironmentDeclarationExtension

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

    // operator fun invoke(service, ...) = ServerEnvironment(listOf(Service.create(service), ...))
    private fun invoke(function: IrSimpleFunction) {
        val finder = pluginContext.finderForSource(function.file)
        val environment = finder.findClass(Shuttle.Server.serverEnvironment)!!.owner
        val serverService = finder.findClass(Shuttle.Server.Service.serverService)!!.owner

        function.body = DeclarationIrBuilder(pluginContext, function.symbol).irBlockBody {
            val services = function.parameters
                .filter { it.kind == IrParameterKind.Regular }
                .map { parameter ->
                    val companion = parameter.type.classOrFail.owner.companionObject()!!

                    val create = companion.functions.single {
                        it.name == Shuttle.Server.Service.ServerServiceFactory.create
                    }

                    irCall(create.symbol).apply {
                        arguments[0] = irGetObjectValue(companion.defaultType, companion.symbol)
                        arguments[1] = irGet(parameter)
                    }
                }

            val created = irCallConstructor(environment.primaryConstructor!!.symbol, emptyList())
                .apply { arguments[0] = irList(serverService.defaultType, services, finder) }

            +irReturn(created)
        }
    }

    private val IrDeclaration.isGenerated: Boolean
        get() = isGeneratedBy(ServerEnvironmentDeclarationExtension.Key)
}
