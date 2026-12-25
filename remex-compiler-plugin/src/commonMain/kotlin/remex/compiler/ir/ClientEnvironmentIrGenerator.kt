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
import org.jetbrains.kotlin.backend.common.lower.DeclarationIrBuilder
import org.jetbrains.kotlin.ir.builders.irCall
import org.jetbrains.kotlin.ir.builders.irCallConstructor
import org.jetbrains.kotlin.ir.builders.irExprBody
import org.jetbrains.kotlin.ir.builders.irGet
import org.jetbrains.kotlin.ir.builders.irGetObjectValue
import org.jetbrains.kotlin.ir.builders.irReturn
import org.jetbrains.kotlin.ir.builders.irSamConversion
import org.jetbrains.kotlin.ir.builders.irString
import org.jetbrains.kotlin.ir.declarations.IrClass
import org.jetbrains.kotlin.ir.declarations.IrConstructor
import org.jetbrains.kotlin.ir.declarations.IrDeclaration
import org.jetbrains.kotlin.ir.declarations.IrProperty
import org.jetbrains.kotlin.ir.declarations.IrSimpleFunction
import org.jetbrains.kotlin.ir.types.classOrFail
import org.jetbrains.kotlin.ir.util.companionObject
import org.jetbrains.kotlin.ir.util.defaultType
import org.jetbrains.kotlin.ir.util.file
import org.jetbrains.kotlin.ir.util.functions
import org.jetbrains.kotlin.ir.util.parentAsClass
import org.jetbrains.kotlin.ir.util.primaryConstructor
import org.jetbrains.kotlin.util.OperatorNameConventions
import remex.compiler.Remex.Client.Service.ClientServiceRegistrar
import remex.compiler.fir.environment.ClientEnvironmentDeclarationExtension
import remex.compiler.fir.environment.ClientEnvironmentNames
import remex.compiler.fir.service.ClientServiceNames

/**
 * Implements what ClientEnvironmentDeclarationExtension declares.
 */
internal class ClientEnvironmentIrGenerator(private val pluginContext: IrPluginContext) {

    // The client service properties of each Impl, in constructor order.
    private val services = mutableMapOf<IrClass, List<IrProperty>>()

    fun generate(generated: List<IrDeclaration>) {
        val declarations = generated.filter { it.isGenerated }

        declarations.filterIsInstance<IrClass>()
            .filter { it.name == ClientEnvironmentNames.impl }
            .forEach { services[it] = properties(it) }

        declarations.forEach { declaration ->
            when (declaration) {
                is IrConstructor -> declaration.delegateToAny(pluginContext)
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

        function.buildBody(pluginContext) {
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

        function.buildBody(pluginContext) {
            val creation = irLambda(
                pluginContext = pluginContext,
                parent = function,
                parameters = listOf(ClientEnvironmentNames.registrar to registrarClass.defaultType),
                returnType = environment.defaultType,
                suspend = false
            ) { [registrar] ->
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
                    stubs.forEachIndexed { index, stub ->
                        arguments[index] = stub
                    }
                })
            }

            +irReturn(irSamConversion(creation, function.returnType))
        }
    }

    private val IrDeclaration.isGenerated: Boolean
        get() = isGeneratedBy(ClientEnvironmentDeclarationExtension.Key)
}
