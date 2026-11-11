package shuttle.compiler.ir

import org.jetbrains.kotlin.backend.common.extensions.DeclarationFinder
import org.jetbrains.kotlin.backend.common.extensions.IrPluginContext
import org.jetbrains.kotlin.backend.common.lower.DeclarationIrBuilder
import org.jetbrains.kotlin.ir.IrElement
import org.jetbrains.kotlin.ir.builders.IrBuilderWithScope
import org.jetbrains.kotlin.ir.builders.irBlockBody
import org.jetbrains.kotlin.ir.builders.irCall
import org.jetbrains.kotlin.ir.builders.irDelegatingConstructorCall
import org.jetbrains.kotlin.ir.builders.irGet
import org.jetbrains.kotlin.ir.builders.irGetObject
import org.jetbrains.kotlin.ir.builders.irLong
import org.jetbrains.kotlin.ir.builders.irNull
import org.jetbrains.kotlin.ir.builders.irReturn
import org.jetbrains.kotlin.ir.builders.irString
import org.jetbrains.kotlin.ir.declarations.IrClass
import org.jetbrains.kotlin.ir.declarations.IrConstructor
import org.jetbrains.kotlin.ir.declarations.IrDeclaration
import org.jetbrains.kotlin.ir.declarations.IrDeclarationParent
import org.jetbrains.kotlin.ir.declarations.IrModuleFragment
import org.jetbrains.kotlin.ir.declarations.IrProperty
import org.jetbrains.kotlin.ir.declarations.IrSimpleFunction
import org.jetbrains.kotlin.ir.declarations.IrValueParameter
import org.jetbrains.kotlin.ir.expressions.IrExpression
import org.jetbrains.kotlin.ir.symbols.IrClassSymbol
import org.jetbrains.kotlin.ir.symbols.IrSymbol
import org.jetbrains.kotlin.ir.types.IrSimpleType
import org.jetbrains.kotlin.ir.types.IrType
import org.jetbrains.kotlin.ir.types.classOrFail
import org.jetbrains.kotlin.ir.types.isUnit
import org.jetbrains.kotlin.ir.types.typeWith
import org.jetbrains.kotlin.ir.types.classOrNull
import org.jetbrains.kotlin.ir.types.classifierOrNull
import org.jetbrains.kotlin.ir.types.isMarkedNullable
import org.jetbrains.kotlin.ir.types.makeNullable
import org.jetbrains.kotlin.ir.types.typeOrNull
import org.jetbrains.kotlin.ir.types.typeWith
import org.jetbrains.kotlin.ir.util.classId
import org.jetbrains.kotlin.ir.util.defaultType
import org.jetbrains.kotlin.ir.util.file
import org.jetbrains.kotlin.ir.util.functions
import org.jetbrains.kotlin.ir.util.properties
import org.jetbrains.kotlin.ir.util.getPropertyGetter
import org.jetbrains.kotlin.ir.util.parentAsClass
import org.jetbrains.kotlin.ir.util.primaryConstructor
import org.jetbrains.kotlin.ir.visitors.IrVisitorVoid
import org.jetbrains.kotlin.ir.visitors.acceptChildrenVoid
import org.jetbrains.kotlin.ir.visitors.acceptVoid
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.Name
import shuttle.compiler.Shuttle
import shuttle.compiler.Shuttle.Server.Service.ServerServiceFactory
import shuttle.compiler.Shuttle.Server.Service.ServerServiceRegistrars
import shuttle.compiler.fir.adapter.KotlinBuiltins
import shuttle.compiler.fir.service.ServerServiceDeclarationExtension
import shuttle.compiler.fir.service.ServerServiceNames
import shuttle.compiler.fir.service.ServiceNames

// Implements what ServerServiceDeclarationExtension declares.
// The companion install registers each function and fault of the instance.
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
                is IrSimpleFunction -> function(declaration)
                is IrProperty -> resource(declaration)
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

    private fun function(function: IrSimpleFunction) {
        when {
            function.parentAsClass.isCompanion -> install(function)
            function.name == ServerServiceNames.asHandle -> asHandle(function)
        }
    }

    // fun Resource.asHandle(): ResourceHandle<Marker> = resourceHandle(this), or
    // fun Concrete.asHandle(): ServerHandle<Marker> = serverHandle(this) for a handle.
    private fun asHandle(function: IrSimpleFunction) {
        val finder = pluginContext.finderForSource(function.file)
        val server = function.returnType.classOrFail.owner.classId == Shuttle.Handle.serverHandle
        val adapter = Shuttle.Server.Adapter
        val id = if (server) adapter.serverHandle else adapter.resourceHandle
        val helper = finder.findFunctions(id).single()
        val marker = (function.returnType as IrSimpleType).arguments.single().typeOrNull!!
        val receiver = function.parameters.single { it.kind == ExtensionReceiver }

        function.body = builder(function.symbol).irBlockBody {
            val handle = irCall(helper, function.returnType, 1).apply {
                typeArguments[0] = marker
                arguments[0] = irGet(receiver)
            }

            +irReturn(handle)
        }
    }

    // val ResourceHandle<Marker>.resource: Resource get() = resource(this, Resource::class), or
    // val ServerHandle<Marker>.value: Concrete get() = handleValue(this, Concrete::class).
    // An interface holds no field, the getter computes the object.
    private fun resource(property: IrProperty) {
        val getter = property.getter ?: return
        property.backingField = null

        val finder = pluginContext.finderForSource(getter.file)
        val type = getter.returnType
        val receiver = getter.parameters.single { it.kind == ExtensionReceiver }
        val server = receiver.type.classOrFail.owner.classId == Shuttle.Handle.serverHandle
        val id = if (server) Shuttle.Server.Adapter.handleValue else Shuttle.Server.Adapter.resource
        val helper = finder.findFunctions(id).single()

        getter.body = builder(getter.symbol).irBlockBody {
            val resource = irCall(helper, type, 1).apply {
                typeArguments[0] = type
                arguments[0] = irGet(receiver)
                arguments[1] = irKClass(pluginContext, type.classOrFail.owner)
            }

            +irReturn(resource)
        }
    }

    // override fun install(registrars, service) {
    //     registrars.functions.create(receiver, name, signature) { reader, writer -> ... }
    //     registrars.faults.create(name, signature, leaves, deconstruct, write)
    // }
    private fun install(function: IrSimpleFunction) {
        if (function.name != ServerServiceFactory.install) {
            return
        }

        val serverService = function.parentAsClass.parentAsClass
        val service = serverService.implementedService() ?: return
        val parameters = function.parameters.filter { it.kind == Regular }
        val (registrars, instance) = parameters
        val finder = pluginContext.finderForSource(function.file)
        val bindings = serverService.bindings()
        val composites = finder.coreComposites() + service.composites
        val codec = ServerCodec(pluginContext, finder, composites, bindings)

        val types = AdapterTypes(
            functionReader = finder.type(Shuttle.Server.Adapter.functionArgumentReader),
            reader = finder.type(Shuttle.Server.Adapter.argumentReader),
            functionWriter = finder.type(Shuttle.Server.Adapter.functionResultWriter),
            writer = finder.type(Shuttle.Server.Adapter.resultWriter),
            handle = finder.findClass(Shuttle.Resource.handle)!!,
            serverHandle = finder.findClass(Shuttle.Handle.serverHandle)!!,
            bindings = bindings
        )

        function.body = builder(function.symbol).irBlockBody {
            service.functions.forEach { serviceFunction ->
                val called = serverService.called(serviceFunction, service, types, finder)
                val functions = registrar(registrars, ServerServiceRegistrars.functions)

                // The overload whose call lambda is suspend exactly when the implementation is.
                val suspend = called.implementation.isSuspend

                val create = functions.type.classOrFail.owner.functions.single {
                    val call = it.parameters.last().type.classifierOrNull
                    val suspendCall = call == irBuiltIns.suspendFunctionN(2).symbol

                    it.name == Shuttle.Server.create && suspendCall == suspend
                }

                val receiver = serviceFunction.receiver?.name?.asString()
                val name = serviceFunction.name.asString()

                +irCall(create.symbol).apply {
                    arguments[0] = functions
                    arguments[1] = receiver?.let { irString(it) } ?: irNull()
                    arguments[2] = irString(name)
                    arguments[3] = irLong(called.signature)
                    arguments[4] = call(
                        parent = function,
                        called = called,
                        suspend = suspend,
                        instance = instance,
                        receiver = serviceFunction.objectReceiver,
                        adapterTypes = types,
                        codec = codec
                    )
                }
            }

            service.faults.forEach { fault ->
                val model = fault.model.defaultType
                val faults = registrar(registrars, ServerServiceRegistrars.faults)

                // An abstract fault is never created or sent, so it is neither read nor matched.
                val name = if (fault.abstract) {
                    Shuttle.Server.createAbstract
                } else {
                    Shuttle.Server.create
                }

                val create = faults.type.classOrFail.owner.functions.single { it.name == name }

                +irCall(create.symbol, irBuiltIns.unitType, 1).apply {
                    typeArguments[0] = model
                    arguments[0] = faults
                    arguments[1] = irString(fault.name.asString())
                    arguments[2] = irLong(Signature.fault(fault.name.asString(), fault.model))
                    arguments[3] = irKClass(pluginContext, fault.model)
                    arguments[4] = fault.parent?.let { irKClass(pluginContext, it) } ?: irNull()

                    if (fault.abstract) {
                        arguments[5] = write(function, fault, types, codec)
                    } else {
                        arguments[5] = read(function, fault, types, codec)
                        arguments[6] = write(function, fault, types, codec)
                        arguments[7] = match(function, serverService, instance, fault)
                        arguments[8] = reconstruct(function, serverService, instance, fault)
                    }
                }
            }
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Functions
    ///////////////////////////////////////////////////////////////////////////

    // How the server calls a function: the implementation, its inputs by name and wire type read
    // in order, their defaults, and the wire type of its output, null for Unit.
    private class CalledFunction(
        val implementation: IrSimpleFunction,
        val inputs: List<Pair<Name, IrType>>,
        val defaults: Map<Name, IrSimpleFunction>,
        val output: IrType?,
        val signature: Long
    )

    // A function of the service body is implemented as declared, its markers bound on top.
    private fun IrClass.called(
        function: IrServiceFunction,
        service: IrService,
        types: AdapterTypes,
        finder: DeclarationFinder
    ): CalledFunction {
        val declared = function.declared
        val inputs = declared.wireInputs(service, finder)
        val unwrapped = inputs.map { types.unwrapped(it.second) }

        val implementation = when {
            function.objectReceiver != null -> implementation(
                name = function.name,
                receiver = function.objectReceiver.defaultType,
                types = unwrapped,
                property = declared.property
            )

            declared.inputReceiver -> implementation(
                name = function.name,
                receiver = unwrapped.first(),
                types = unwrapped.drop(1),
                property = declared.property
            )

            else -> implementation(
                name = function.name,
                receiver = null,
                types = unwrapped,
                property = declared.property
            )
        }

        return CalledFunction(
            implementation = implementation,
            inputs = inputs,
            defaults = declared.defaults,
            output = declared.wireOutput(service, finder),
            signature = declared.signature(function.name, service, finder)
        )
    }

    // { reader, writer -> writer.write(service.name(reader.read(), ...)) }
    // Suspend only when the implementation is, so a regular function is called directly.
    private fun IrBuilderWithScope.call(
        parent: IrDeclarationParent,
        called: CalledFunction,
        suspend: Boolean,
        instance: IrValueParameter,
        receiver: IrClass?,
        adapterTypes: AdapterTypes,
        codec: ServerCodec
    ): IrExpression {
        val reader = ServerServiceNames.reader to adapterTypes.functionReader
        val writer = ServerServiceNames.writer to adapterTypes.functionWriter
        val parameters = listOf(reader, writer)
        val unit = irBuiltIns.unitType

        return irLambda(pluginContext, parent, parameters, unit, suspend) {
            val (arguments, results) = it

            // The function takes the resources of the handles its inputs hold at their top.
            val values = with(codec) {
                declaredArguments(called.inputs, called.defaults, arguments)
            }

            val call = irCall(called.implementation.symbol).apply {
                this.arguments[0] = irGet(instance)

                if (receiver != null) {
                    this.arguments[1] = irGetObject(receiver.symbol)
                }

                val first = if (receiver != null) 2 else 1

                values.forEachIndexed { index, value ->
                    this.arguments[index + first] = value
                }
            }

            when (val output = called.output) {
                null -> +call
                else -> +with(codec) { writeReturned(call, output, results) }
            }
        }
    }

    // The function of the server service, or of its functions interface, taking these types.
    // A function called on an object has it as receiver.
    // A property is implemented as one, and read through its getter.
    private fun IrClass.implementation(
        name: Name,
        receiver: IrType?,
        types: List<IrType>,
        property: Boolean = false
    ): IrSimpleFunction = allFunctions(property).firstOrNull { (candidateName, candidate) ->
        val parameters = candidate.parameters.filter { it.kind == Regular }
        val extension = candidate.parameters.firstOrNull { it.kind == ExtensionReceiver }

        val receives = if (receiver == null) {
            extension == null
        } else {
            extension != null && extension.type.sameAs(receiver)
        }

        candidateName == name &&
                receives &&
                parameters.size == types.size &&
                parameters.zip(types).all { (parameter, type) -> parameter.type.sameAs(type) }
    }?.second ?: error("${this.name} does not implement $name")

    ///////////////////////////////////////////////////////////////////////////
    // Faults
    ///////////////////////////////////////////////////////////////////////////

    // { reader -> Model(reader.read(), ...) }, for the faults programs create.
    private fun IrBuilderWithScope.read(
        parent: IrDeclarationParent,
        fault: IrServiceFault,
        adapterTypes: AdapterTypes,
        codec: ServerCodec
    ): IrExpression {
        val model = fault.model.defaultType
        val parameters = listOf(ServerServiceNames.reader to adapterTypes.reader)

        return irLambda(pluginContext, parent, parameters, model, suspend = false) { (reader) ->
            +irReturn(with(codec) { read(model, reader) })
        }
    }

    // { throwable -> service.fault(throwable) }
    private fun IrBuilderWithScope.match(
        parent: IrDeclarationParent,
        serverService: IrClass,
        instance: IrValueParameter,
        fault: IrServiceFault
    ): IrExpression {
        val throwable = irBuiltIns.throwableType
        val matcher = serverService.matcher(fault.name, irBuiltIns)

        return irLambda(
            pluginContext = pluginContext,
            parent = parent,
            parameters = listOf(ServiceNames.throwable to throwable),
            returnType = fault.model.defaultType.makeNullable(),
            suspend = false
        ) { (parameter) ->
            val matched = irCall(matcher.symbol).apply {
                arguments[0] = irGet(instance)
                arguments[1] = irGet(parameter)
            }

            +irReturn(matched)
        }
    }

    // { model, cause -> service.fault(model, cause) }
    private fun IrBuilderWithScope.reconstruct(
        parent: IrDeclarationParent,
        serverService: IrClass,
        instance: IrValueParameter,
        fault: IrServiceFault
    ): IrExpression {
        val reconstruction = serverService.reconstruction(fault.name)

        val parameters = listOf(
            ServiceNames.model to fault.model.defaultType,
            ServiceNames.cause to irBuiltIns.throwableType.makeNullable()
        )

        return irLambda(
            pluginContext = pluginContext,
            parent = parent,
            parameters = parameters,
            returnType = irBuiltIns.throwableType,
            suspend = false
        ) { (model, cause) ->
            val rebuilt = irCall(reconstruction.symbol).apply {
                arguments[0] = irGet(instance)
                arguments[1] = irGet(model)
                arguments[2] = irGet(cause)
            }

            +irReturn(rebuilt)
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

        return irLambda(pluginContext, parent, parameters, irBuiltIns.unitType, suspend = false) {
            val (value, results) = it
            +with(codec) { write(irGet(value), model, results) }
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Utilities
    ///////////////////////////////////////////////////////////////////////////

    // A function call reads streams and resources too, a fault only reads plain leaves.
    private class AdapterTypes(
        val functionReader: IrType,
        val reader: IrType,
        val functionWriter: IrType,
        val writer: IrType,
        val handle: IrClassSymbol,
        val serverHandle: IrClassSymbol,
        val bindings: Map<IrClass, IrClass>
    ) {

        // The server implementation takes the concrete type bound to the handle's marker.
        fun unwrapped(type: IrType): IrType = when (type.classifierOrNull) {
            handle, serverHandle -> {
                val marker = (type as IrSimpleType).arguments.single().typeOrNull!!
                val resource = bindings.getValue(marker.classOrFail.owner).defaultType

                if (type.isMarkedNullable()) resource.makeNullable() else resource
            }

            else -> type
        }
    }

    private fun DeclarationFinder.type(classId: ClassId): IrType =
        findClass(classId)!!.owner.defaultType

    private val IrDeclaration.isGenerated: Boolean
        get() = isGeneratedBy(ServerServiceDeclarationExtension.Key)

    // Nullability and class only, generic arguments are not part of a function's identity here.
    private fun IrType.sameAs(other: IrType): Boolean =
        classifierOrNull == other.classifierOrNull && isMarkedNullable() == other.isMarkedNullable()

    // The functions of the class and of its supertypes, or the getters of their properties, by
    // name.
    private fun IrClass.allFunctions(
        property: Boolean
    ): Sequence<Pair<Name, IrSimpleFunction>> {
        val superClasses = superTypes.asSequence().mapNotNull { it.classOrNull?.owner }

        return sequenceOf(this).plus(superClasses).flatMap { owner ->
            if (property) {
                owner.properties.mapNotNull { it.getter?.let { getter -> it.name to getter } }
            } else {
                owner.functions.map { it.name to it }
            }
        }
    }

    // registrars.functions or registrars.faults
    private fun IrBuilderWithScope.registrar(
        registrars: IrValueParameter,
        property: Name
    ): IrExpression {
        val getter = registrars.type.classOrFail.owner.getPropertyGetter(property.asString())!!
        return irCall(getter).apply { arguments[0] = irGet(registrars) }
    }

    private fun builder(symbol: IrSymbol) = DeclarationIrBuilder(pluginContext, symbol)
}
