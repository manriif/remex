package shuttle.plugins.compiler.ir

import org.jetbrains.kotlin.backend.common.extensions.IrPluginContext
import org.jetbrains.kotlin.backend.common.lower.DeclarationIrBuilder
import org.jetbrains.kotlin.descriptors.DescriptorVisibilities
import org.jetbrains.kotlin.ir.IrElement
import org.jetbrains.kotlin.ir.builders.IrBlockBodyBuilder
import org.jetbrains.kotlin.ir.builders.IrBuilderWithScope
import org.jetbrains.kotlin.ir.builders.declarations.addValueParameter
import org.jetbrains.kotlin.ir.builders.declarations.buildFun
import org.jetbrains.kotlin.ir.builders.irBlockBody
import org.jetbrains.kotlin.ir.builders.irCall
import org.jetbrains.kotlin.ir.builders.irCallConstructor
import org.jetbrains.kotlin.ir.builders.irDelegatingConstructorCall
import org.jetbrains.kotlin.ir.builders.irGet
import org.jetbrains.kotlin.ir.builders.irLong
import org.jetbrains.kotlin.ir.builders.irReturn
import org.jetbrains.kotlin.ir.builders.irString
import org.jetbrains.kotlin.ir.declarations.IrClass
import org.jetbrains.kotlin.ir.declarations.IrConstructor
import org.jetbrains.kotlin.ir.declarations.IrDeclaration
import org.jetbrains.kotlin.ir.declarations.IrDeclarationOrigin
import org.jetbrains.kotlin.ir.declarations.IrDeclarationParent
import org.jetbrains.kotlin.ir.declarations.IrModuleFragment
import org.jetbrains.kotlin.ir.declarations.IrParameterKind
import org.jetbrains.kotlin.ir.declarations.IrSimpleFunction
import org.jetbrains.kotlin.ir.declarations.IrValueParameter
import org.jetbrains.kotlin.ir.expressions.IrExpression
import org.jetbrains.kotlin.ir.expressions.IrStatementOrigin
import org.jetbrains.kotlin.ir.expressions.impl.IrFunctionExpressionImpl
import org.jetbrains.kotlin.ir.symbols.IrSymbol
import org.jetbrains.kotlin.ir.types.IrType
import org.jetbrains.kotlin.ir.types.classOrFail
import org.jetbrains.kotlin.ir.types.classOrNull
import org.jetbrains.kotlin.ir.types.classifierOrNull
import org.jetbrains.kotlin.ir.types.isMarkedNullable
import org.jetbrains.kotlin.ir.types.makeNullable
import org.jetbrains.kotlin.ir.types.starProjectedType
import org.jetbrains.kotlin.ir.types.typeWith
import org.jetbrains.kotlin.ir.util.classId
import org.jetbrains.kotlin.ir.util.defaultType
import org.jetbrains.kotlin.ir.util.file
import org.jetbrains.kotlin.ir.util.functions
import org.jetbrains.kotlin.ir.util.parentAsClass
import org.jetbrains.kotlin.ir.util.primaryConstructor
import org.jetbrains.kotlin.ir.visitors.IrVisitorVoid
import org.jetbrains.kotlin.ir.visitors.acceptChildrenVoid
import org.jetbrains.kotlin.ir.visitors.acceptVoid
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.name.SpecialNames
import shuttle.plugins.compiler.Shuttle
import shuttle.plugins.compiler.fir.adapter.KotlinBuiltins
import shuttle.plugins.compiler.fir.service.ServerServiceDeclarationExtension
import shuttle.plugins.compiler.fir.service.ServerServiceNames

// Implements what ServerServiceDeclarationExtension declares.
// The companion create wraps each implementation in a ServerFunction or ServerFault.
internal class ServerServiceIrGenerator(private val pluginContext: IrPluginContext) {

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
                is IrSimpleFunction -> create(declaration)
                else -> Unit
            }
        }
    }

    // The generated companion delegates to Any.
    private fun constructor(constructor: IrConstructor) {
        val owner = constructor.parentAsClass

        constructor.body = builder(constructor.symbol).irBlockBody {
            +irDelegatingConstructorCall(irBuiltIns.anyClass.owner.primaryConstructor!!)
            +irInstanceInitializerCall(owner)
        }
    }

    // override fun create(service) = ServerService(id, listOf(functions), listOf(faults))
    private fun create(function: IrSimpleFunction) {
        if (function.name != Shuttle.Server.Service.ServerServiceFactory.create) {
            return
        }

        val serverService = function.parentAsClass.parentAsClass
        val service = serverService.implementedService() ?: return
        val instance = function.parameters.single { it.kind == IrParameterKind.Regular }
        val finder = pluginContext.finderForSource(function.file)
        val codec = ServerCodec(finder)

        val constructor = finder.findClass(Shuttle.Server.Service.serverService)!!
            .owner
            .primaryConstructor!!

        val types = AdapterTypes(
            reader = finder.findClass(Shuttle.Server.Adapter.argumentReader)!!.owner.defaultType,
            writer = finder.findClass(Shuttle.Server.Adapter.resultWriter)!!.owner.defaultType
        )

        val serverFunction = finder.findFunctions(Shuttle.Server.serverFunction).single()
        val serverFault = finder.findFunctions(Shuttle.Server.serverFault).single()

        function.body = builder(function.symbol).irBlockBody {
            val functions = service.functions.map { serviceFunction ->
                irCall(serverFunction).apply {
                    arguments[0] = irString(serviceFunction.name.asString())
                    arguments[1] = irLong(
                        Signature.function(
                            serviceFunction.name.asString(),
                            serviceFunction.input,
                            serviceFunction.output
                        )
                    )
                    arguments[2] = call(
                        parent = function,
                        serverService = serverService,
                        instance = instance,
                        function = serviceFunction,
                        adapterTypes = types,
                        codec = codec
                    )
                }
            }

            val faults = service.faults.map { fault ->
                val model = fault.model.defaultType
                val type = serverFault.owner.returnType.classOrFail.typeWith(model)

                irCall(serverFault, type, 1).apply {
                    typeArguments[0] = model
                    arguments[0] = irString(fault.name.asString())
                    arguments[1] = irLong(Signature.fault(fault.name.asString(), fault.model))
                    arguments[2] = deconstruct(function, serverService, instance, fault)
                    arguments[3] = write(function, fault, types, codec)
                }
            }

            val created = irCallConstructor(constructor.symbol, emptyList()).apply {
                arguments[0] = irString(service.id)
                arguments[1] = irList(serverFunction.owner.returnType, functions, finder)
                arguments[2] = irList(serverFault.owner.returnType.starred(), faults, finder)
            }

            +irReturn(created)
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Functions
    ///////////////////////////////////////////////////////////////////////////

    // { reader, writer -> writer.write(service.name(reader.read(), ...)) }
    private fun IrBuilderWithScope.call(
        parent: IrDeclarationParent,
        serverService: IrClass,
        instance: IrValueParameter,
        function: IrServiceFunction,
        adapterTypes: AdapterTypes,
        codec: ServerCodec
    ): IrExpression {
        val types = function.input.parameterTypes()
        val implementation = serverService.implementation(function.name, types)

        val reader = ServerServiceNames.reader to adapterTypes.reader
        val writer = ServerServiceNames.writer to adapterTypes.writer

        return irLambda(parent, listOf(reader, writer), irBuiltIns.unitType, suspend = true) {
            val (arguments, results) = it

            val called = irCall(implementation.symbol).apply {
                this.arguments[0] = irGet(instance)

                types.forEachIndexed { index, type ->
                    this.arguments[index + 1] = with(codec) { read(type, arguments) }
                }
            }

            val output = function.output

            if (output == null) {
                +called
            } else {
                +with(codec) { write(called, output.defaultType, results) }
            }
        }
    }

    // A builtin input is a single parameter, a model input gives its constructor parameters.
    private fun IrClass?.parameterTypes(): List<IrType> = when {
        this == null -> emptyList()
        classId in KotlinBuiltins -> listOf(defaultType)
        else -> primaryConstructor!!.parameters.map { it.type }
    }

    // The function of the server service, or of its functions interface, taking these types.
    private fun IrClass.implementation(name: Name, types: List<IrType>): IrSimpleFunction =
        allFunctions().firstOrNull { candidate ->
            val parameters = candidate.parameters.filter { it.kind == IrParameterKind.Regular }

            candidate.name == name &&
                    parameters.size == types.size &&
                    parameters.zip(types).all { (parameter, type) -> parameter.type.sameAs(type) }
        } ?: error("${this.name} does not implement $name")

    ///////////////////////////////////////////////////////////////////////////
    // Faults
    ///////////////////////////////////////////////////////////////////////////

    // { throwable -> service.fault(throwable) }
    private fun IrBuilderWithScope.deconstruct(
        parent: IrDeclarationParent,
        serverService: IrClass,
        instance: IrValueParameter,
        fault: IrServiceFault
    ): IrExpression {
        val throwable = irBuiltIns.throwableType
        val implementation = serverService.implementation(fault.name, listOf(throwable))
        val model = fault.model.defaultType.makeNullable()

        return irLambda(
            parent = parent,
            parameters = listOf(ServerServiceNames.throwable to throwable),
            returnType = model,
            suspend = false
        ) { (parameter) ->
            val deconstructed = irCall(implementation.symbol).apply {
                arguments[0] = irGet(instance)
                arguments[1] = irGet(parameter)
            }

            +irReturn(deconstructed)
        }
    }

    // { model, writer -> writer.write(model.field) ... }
    private fun IrBuilderWithScope.write(
        parent: IrDeclarationParent,
        fault: IrServiceFault,
        adapterTypes: AdapterTypes,
        codec: ServerCodec
    ): IrExpression {
        val model = fault.model.defaultType

        val parameters = listOf(
            ServerServiceNames.model to model,
            ServerServiceNames.writer to adapterTypes.writer
        )

        return irLambda(parent, parameters, irBuiltIns.unitType, suspend = false) {
            val (value, results) = it
            +with(codec) { write(irGet(value), model, results) }
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Utilities
    ///////////////////////////////////////////////////////////////////////////

    private class AdapterTypes(val reader: IrType, val writer: IrType)

    private val IrDeclaration.isGenerated: Boolean
        get() = isGeneratedBy(ServerServiceDeclarationExtension.Key)

    private fun IrType.starred(): IrType = classOrFail.starProjectedType

    // Nullability and class only, generic arguments are not part of a function's identity here.
    private fun IrType.sameAs(other: IrType): Boolean =
        classifierOrNull == other.classifierOrNull && isMarkedNullable() == other.isMarkedNullable()

    private fun IrClass.allFunctions(): Sequence<IrSimpleFunction> {
        val superClasses = superTypes.asSequence().mapNotNull { it.classOrNull?.owner }
        return sequenceOf(this).plus(superClasses).flatMap { it.functions }
    }

    private fun IrBuilderWithScope.irLambda(
        parent: IrDeclarationParent,
        parameters: List<Pair<Name, IrType>>,
        returnType: IrType,
        suspend: Boolean,
        body: IrBlockBodyBuilder.(List<IrValueParameter>) -> Unit
    ): IrExpression {
        val lambda = pluginContext.irFactory.buildFun {
            name = SpecialNames.ANONYMOUS
            origin = IrDeclarationOrigin.LOCAL_FUNCTION_FOR_LAMBDA
            visibility = DescriptorVisibilities.LOCAL
            this.returnType = returnType
            isSuspend = suspend
        }

        lambda.parent = parent

        val values = parameters.map { (name, type) -> lambda.addValueParameter(name, type) }
        lambda.body = builder(lambda.symbol).irBlockBody { body(values) }

        val types = parameters.map { it.second } + returnType
        val arity = parameters.size

        val functionClass = if (suspend) {
            irBuiltIns.suspendFunctionN(arity)
        } else {
            irBuiltIns.functionN(arity)
        }

        return IrFunctionExpressionImpl(
            startOffset = startOffset,
            endOffset = endOffset,
            type = functionClass.typeWith(types),
            function = lambda,
            origin = IrStatementOrigin.LAMBDA
        )
    }

    private fun builder(symbol: IrSymbol) = DeclarationIrBuilder(pluginContext, symbol)
}
