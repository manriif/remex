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

import org.jetbrains.kotlin.backend.common.extensions.DeclarationFinder
import org.jetbrains.kotlin.backend.common.extensions.IrPluginContext
import org.jetbrains.kotlin.descriptors.Modality
import org.jetbrains.kotlin.ir.IrElement
import org.jetbrains.kotlin.ir.builders.IrBuilderWithScope
import org.jetbrains.kotlin.ir.builders.irBoolean
import org.jetbrains.kotlin.ir.builders.irCall
import org.jetbrains.kotlin.ir.builders.irCallConstructor
import org.jetbrains.kotlin.ir.builders.irGet
import org.jetbrains.kotlin.ir.builders.irGetObject
import org.jetbrains.kotlin.ir.builders.irInt
import org.jetbrains.kotlin.ir.builders.irLong
import org.jetbrains.kotlin.ir.builders.irNull
import org.jetbrains.kotlin.ir.builders.irReturn
import org.jetbrains.kotlin.ir.builders.irString
import org.jetbrains.kotlin.ir.builders.irTemporary
import org.jetbrains.kotlin.ir.declarations.IrClass
import org.jetbrains.kotlin.ir.declarations.IrConstructor
import org.jetbrains.kotlin.ir.declarations.IrDeclaration
import org.jetbrains.kotlin.ir.declarations.IrDeclarationOrigin
import org.jetbrains.kotlin.ir.declarations.IrDeclarationParent
import org.jetbrains.kotlin.ir.declarations.IrProperty
import org.jetbrains.kotlin.ir.declarations.IrSimpleFunction
import org.jetbrains.kotlin.ir.declarations.IrValueDeclaration
import org.jetbrains.kotlin.ir.declarations.IrValueParameter
import org.jetbrains.kotlin.ir.expressions.IrCall
import org.jetbrains.kotlin.ir.expressions.IrConst
import org.jetbrains.kotlin.ir.expressions.IrConstructorCall
import org.jetbrains.kotlin.ir.expressions.IrExpression
import org.jetbrains.kotlin.ir.expressions.IrGetField
import org.jetbrains.kotlin.ir.symbols.IrTypeParameterSymbol
import org.jetbrains.kotlin.ir.types.IrSimpleType
import org.jetbrains.kotlin.ir.types.IrType
import org.jetbrains.kotlin.ir.types.classOrFail
import org.jetbrains.kotlin.ir.types.classOrNull
import org.jetbrains.kotlin.ir.types.classifierOrNull
import org.jetbrains.kotlin.ir.types.isMarkedNullable
import org.jetbrains.kotlin.ir.types.makeNullable
import org.jetbrains.kotlin.ir.types.typeOrFail
import org.jetbrains.kotlin.ir.types.typeOrNull
import org.jetbrains.kotlin.ir.types.typeWith
import org.jetbrains.kotlin.ir.util.classId
import org.jetbrains.kotlin.ir.util.defaultType
import org.jetbrains.kotlin.ir.util.file
import org.jetbrains.kotlin.ir.util.functions
import org.jetbrains.kotlin.ir.util.getAnnotation
import org.jetbrains.kotlin.ir.util.getPropertyGetter
import org.jetbrains.kotlin.ir.util.overrides
import org.jetbrains.kotlin.ir.util.parentAsClass
import org.jetbrains.kotlin.ir.util.primaryConstructor
import org.jetbrains.kotlin.ir.util.properties
import org.jetbrains.kotlin.ir.util.resolveFakeOverride
import org.jetbrains.kotlin.ir.util.substitute
import org.jetbrains.kotlin.ir.visitors.IrVisitorVoid
import org.jetbrains.kotlin.ir.visitors.acceptChildrenVoid
import org.jetbrains.kotlin.ir.visitors.acceptVoid
import org.jetbrains.kotlin.name.CallableId
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.FqName
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.util.OperatorNameConventions
import remex.compiler.Kotlinx
import remex.compiler.Remex
import remex.compiler.Remex.Server.Service.ServerEntryRegistrars
import remex.compiler.fir.service.ServerServiceDeclarationExtension
import remex.compiler.fir.service.ServerServiceNames
import remex.compiler.fir.service.ServiceNames

/**
 * Implements what ServerServiceDeclarationExtension declares.
 * The register function of the companion registers each function and fault of the instance.
 */
internal class ServerServiceIrGenerator(
    private val pluginContext: IrPluginContext,
    private val caches: AdapterCaches
) {

    private val irBuiltIns = pluginContext.irBuiltIns

    fun generate(generated: List<IrDeclaration>) {
        val declarations = generated.filter { it.isGenerated }

        declarations.forEach { declaration ->
            when (declaration) {
                is IrConstructor -> declaration.delegateToAny(pluginContext)
                is IrSimpleFunction -> function(declaration)
                is IrProperty -> resource(declaration)
                else -> Unit
            }
        }
    }

    private fun function(function: IrSimpleFunction) {
        when {
            function.parentAsClass.isCompanion -> register(function)
            function.name == ServerServiceNames.asHandle -> asHandle(function)
        }
    }

    // fun Resource.asHandle(): ResourceHandle<Marker> = resourceHandle(this), or
    // fun Concrete.asHandle(): ServerHandle<Marker> = serverHandle(this) for a handle.
    private fun asHandle(function: IrSimpleFunction) {
        // A function of the service may have this name. It is abstract, the server service
        // implements it.
        if (function.modality == Modality.ABSTRACT) {
            return
        }

        val finder = pluginContext.finderForSource(function.file)
        val server = function.returnType.classOrFail.owner.classId == Remex.Handle.serverHandle
        val adapter = Remex.Server.Adapter
        val id = if (server) adapter.serverHandle else adapter.resourceHandle
        val helper = finder.findFunctions(id).single()
        val marker = (function.returnType as IrSimpleType).arguments.single().typeOrNull!!
        val receiver = function.parameters.single { it.kind == ExtensionReceiver }

        function.buildBody(pluginContext) {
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

        // A property of the service body is abstract, the server service implements it.
        if (getter.modality == Modality.ABSTRACT) {
            return
        }

        property.backingField = null

        val finder = pluginContext.finderForSource(getter.file)
        val type = getter.returnType
        val receiver = getter.parameters.single { it.kind == ExtensionReceiver }
        val server = receiver.type.classOrFail.owner.classId == Remex.Handle.serverHandle
        val id = if (server) Remex.Server.Adapter.handleValue else Remex.Server.Adapter.resource
        val helper = finder.findFunctions(id).single()

        getter.buildBody(pluginContext) {
            val resource = irCall(helper, type, 1).apply {
                typeArguments[0] = type
                arguments[0] = irGet(receiver)
                arguments[1] = irKClass(type.classOrFail.owner)
            }

            +irReturn(resource)
        }
    }

    // override fun register(registrars) {
    //     registrars.functions.register(receiver, name, signature) { service, reader, writer ->
    //         ...
    //     }
    //     registrars.faults.register(name, signature, Model::class, Parent::class, read, write,
    //         match, reconstruct)
    //     registrars.composites.register(key, { reader -> ... }, order)
    //     registrars.cases.register(key, Type::class, name, cases, names)
    //     registrars.models.register(key, Model::class, name, fields, names, order)
    //     registrars.dependencies.register(id)
    // }
    // Each call gets the instance of the service its session bound.
    private fun register(function: IrSimpleFunction) {
        val serverService = function.parentAsClass.parentAsClass
        val service = serverService.implementedService() ?: return
        val registrars = function.parameters.single { it.kind == Regular }
        val finder = pluginContext.finderForSource(function.file)
        val bindings = serverService.bindings()
        val composites = finder.stdlibComposites() + service.composites
        val codec = ServerCodec(
            pluginContext = pluginContext,
            finder = finder,
            composites = composites,
            bindings = bindings,
            file = function.file,
            prefix = serverService.name.asString()
        )

        val types = AdapterTypes(
            reader = finder.type(Remex.Adapter.leafReader),
            writer = finder.type(Remex.Adapter.leafWriter),
            blockingCall = finder.findClass(Remex.Server.Function.blockingCall)!!.owner,
            bindings = bindings
        )

        val registration = Registration(
            function = function,
            serverService = serverService,
            service = service,
            registrars = registrars,
            finder = finder,
            codec = codec,
            types = types
        )

        function.buildBody(pluginContext) {
            service.functions.forEach { function ->
                +registerFunction(registration, function)
                registerAliases(registration, function).forEach { +it }
            }
            service.faults.forEach { +registerFault(registration, it) }
            service.composites.keys.forEach { +registerComposite(registration, it) }
            val layouts = service.layouts(finder)

            layouts.cases.forEach { +registerCases(registrars, it, finder) }
            layouts.models.forEach { +registerModel(registration, it) }
            service.dependencies.forEach { +registerDependency(registrars, it) }
        }

        // A mapper that a call builds from constants is built once, not at each call.
        caches.cache(function)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Functions
    ///////////////////////////////////////////////////////////////////////////

    // registrars.functions.register(receiver, name, signature) { service, reader, writer -> ... }
    private fun IrBuilderWithScope.registerFunction(
        registration: Registration,
        serviceFunction: IrServiceFunction
    ): IrExpression = with(registration) {
        val called = serverService.called(serviceFunction, service, types, finder)
        val functions = registrar(registrars, ServerEntryRegistrars.functions)

        // The overload whose call lambda is suspend exactly when the implementation is,
        // or collects the flow it returns. A blocking implementation runs through
        // registerBlocking, off the program thread.
        val suspend = called.implementation.isSuspend || called.collect != null
        val blocking = serverService.blocking(called.implementation).takeUnless { suspend }

        val register = functions.type.classOrFail.owner.functions.single {
            val call = it.parameters.last().type.classifierOrNull
            val suspendCall = call == irBuiltIns.suspendFunctionN(3).symbol

            when {
                blocking != null -> it.name == Remex.Server.registerBlocking
                else -> it.name == Remex.Server.register && suspendCall == suspend
            }
        }

        val receiver = serviceFunction.receiver?.name?.asString()
        val name = serviceFunction.name.asString()

        irCall(register.symbol).apply {
            arguments[0] = functions
            arguments[1] = receiver?.let { irString(it) } ?: irNull()
            arguments[2] = irString(name)
            arguments[3] = irLong(called.signature)
            arguments[4] = call(
                parent = function,
                called = called,
                suspend = suspend,
                blocking = blocking,
                serverService = serverService,
                receiver = serviceFunction.objectReceiver,
                adapterTypes = types,
                codec = codec
            )
        }
    }

    // registrars.functions.alias(signature, alias, unknownInputs), the function as an older client
    // knows it, for each count of its last inputs that have defaults.
    private fun IrBuilderWithScope.registerAliases(
        registration: Registration,
        serviceFunction: IrServiceFunction
    ): List<IrExpression> = with(registration) {
        val declared = serviceFunction.declared
        val receiver = serviceFunction.receiver
        val name = serviceFunction.name
        val signature = declared.signature(receiver, name, service, finder)

        (1..declared.trailingDefaults).map { unknown ->
            val functions = registrar(registrars, ServerEntryRegistrars.functions)
            val owner = functions.type.classOrFail.owner
            val alias = owner.functions.single { it.name == Remex.Server.alias }
            val known = declared.signature(receiver, name, service, finder, unknownInputs = unknown)

            irCall(alias.symbol).apply {
                arguments[0] = functions
                arguments[1] = irLong(signature)
                arguments[2] = irLong(known)
                arguments[3] = irInt(unknown)
            }
        }
    }

    // How the server calls a function: the implementation, its inputs by name and wire type read
    // in order, their defaults, the lambdas read after them, and the wire type of its output, null
    // for Unit. A flow function reads its collector last, and collects the flow its
    // implementation returns into it. The wire types of a generic function hold its type
    // parameters, which read by the shapes of their arguments.
    private class CalledFunction(
        val implementation: IrSimpleFunction,
        val inputs: List<Pair<Name, IrType>>,
        val defaults: Map<Name, IrSimpleFunction>,
        val lambdas: List<IrType>,
        val output: IrType?,
        val collect: IrSimpleFunction?,
        val signature: Long,
        val typeParameters: List<IrTypeParameterSymbol>
    )

    // A function of the service body is implemented as declared, its markers bound on top.
    private fun IrClass.called(
        function: IrServiceFunction,
        service: IrService,
        types: AdapterTypes,
        finder: DeclarationFinder
    ): CalledFunction {
        val declared = function.declared
        val typeParameters = declared.function.typeParameters.map { it.symbol }

        // The implementation holds a value of a type parameter of a generic function as Any,
        // never knowing its type.
        val generics = typeParameters.associateWith { irBuiltIns.anyType }

        fun IrType.held(): IrType = if (generics.isEmpty()) this else substitute(generics)

        val inputs = declared.wireInputs(service, finder)

        val flow = finder.findClass(Kotlinx.Coroutines.Flow.flow)!!.owner
        val collect = flow.functions.single { it.name == Kotlinx.Coroutines.Flow.collect }
            .takeIf { declared.flowElement != null }

        // The collector is not passed, the implementation returns the flow instead.
        val passed = if (collect != null) inputs.dropLast(1) else inputs
        val unwrapped = passed.map { types.unwrapped(it.second.held()) }
        val lambdas = declared.wireLambdas(service, finder)

        // An object receiver is not read, the call passes the object.
        val receiver = function.objectReceiver?.defaultType
        val receives = receiver != null || declared.inputReceiver

        val implementation = implementation(
            name = function.name,
            types = buildList {
                addAll(listOfNotNull(receiver))
                addAll(unwrapped)
                lambdas.mapTo(this) { it.held() }
            },
            property = declared.property && !receives,
            setter = declared.setter
        )

        return CalledFunction(
            implementation = implementation,
            inputs = inputs,
            defaults = declared.defaults,
            lambdas = lambdas,
            output = declared.wireOutput(service, finder),
            collect = collect,
            signature = declared.signature(function.receiver, function.name, service, finder),
            typeParameters = typeParameters
        )
    }

    // { service, reader, writer -> writer.write(service.name(reader.read(), ...)) }
    // Suspend only when the implementation is, so a regular function is called directly.
    // A flow function is { service, reader, writer -> service.name(...).collect(collector) }.
    // A blocking one is { service, reader, writer, blocking -> writer.write(blocking.run {}) }:
    // only the implementation leaves the program thread, its arguments and result stay on it.
    private fun IrBuilderWithScope.call(
        parent: IrDeclarationParent,
        called: CalledFunction,
        suspend: Boolean,
        blocking: IrConstructorCall?,
        serverService: IrClass,
        receiver: IrClass?,
        adapterTypes: AdapterTypes,
        codec: ServerCodec
    ): IrExpression {
        val service = ServerServiceNames.service to serverService.defaultType
        val reader = ServerServiceNames.reader to adapterTypes.reader
        val writer = ServerServiceNames.writer to adapterTypes.writer
        val blockingCall = ServerServiceNames.blocking to adapterTypes.blockingCall.defaultType
        val optional = blockingCall.takeIf { blocking != null }
        val parameters = listOfNotNull(service, reader, writer, optional)
        val unit = irBuiltIns.unitType
        val suspends = suspend || blocking != null

        val lambda = irLambda(pluginContext, parent, parameters, unit, suspends) {
            val [instance, arguments, results] = it
            val blockingParameter = it.getOrNull(3)

            // The shape of each type argument of a generic function comes before its inputs.
            val shapes = called.typeParameters.associateWith { parameter ->
                val name = "${parameter.owner.name}Shape"
                irTemporary(with(codec) { readShape(arguments) }, name)
            }

            codec.withShapes(shapes) {
                // The function takes the resources of the handles its inputs hold at their top.
                val inputs = with(codec) {
                    val collects = called.collect != null
                    declaredArguments(called.inputs, called.defaults, collects, arguments)
                }

                val lambdas = called.lambdas.map { type ->
                    irGet(irTemporary(with(codec) { readLambda(type, arguments) }))
                }

                val collector = inputs.lastOrNull()?.takeIf { called.collect != null }
                val values = (if (collector != null) inputs.dropLast(1) else inputs) + lambdas

                val call = implementationCall(called.implementation, instance, receiver, values)

                val returned = if (blockingParameter != null && blocking != null) {
                    run(adapterTypes.blockingCall, blockingParameter, blocking.interruptible, call)
                } else {
                    call
                }

                when {
                    collector != null -> +irCall(called.collect!!.symbol).apply {
                        this.arguments[0] = returned
                        this.arguments[1] = collector
                    }

                    called.output == null -> +returned
                    else -> +with(codec) { writeReturned(returned, called.output, results) }
                }
            }
        }

        // The code holds the values of the type parameters as Any.
        return lambda.apply { with(codec) { erase(called.typeParameters) } }
    }

    // service.name(values...), with Any? for each type parameter of a generic implementation.
    private fun IrBuilderWithScope.implementationCall(
        implementation: IrSimpleFunction,
        instance: IrValueParameter,
        receiver: IrClass?,
        values: List<IrExpression>
    ): IrExpression {
        val typeParameters = implementation.typeParameters
        val anything = irBuiltIns.anyNType
        val held = typeParameters.associate { it.symbol to anything }
        val returnType = implementation.returnType.substitute(held)

        return irCall(implementation.symbol, returnType, typeParameters.size).apply {
            typeParameters.indices.forEach { typeArguments[it] = anything }
            arguments[0] = irGet(instance)

            if (receiver != null) {
                arguments[1] = irGetObject(receiver.symbol)
            }

            val first = if (receiver != null) 2 else 1

            values.forEachIndexed { index, value ->
                arguments[index + first] = value
            }
        }
    }

    // blocking.run(interruptible) { call }
    private fun IrBuilderWithScope.run(
        blockingCall: IrClass,
        blocking: IrValueDeclaration,
        interruptible: Boolean,
        call: IrExpression
    ): IrExpression {
        val run = blockingCall.functions.single { it.name == Remex.Server.Function.run }
        val type = call.type
        val parent = scope.getLocalDeclarationParent()

        val implementation = irLambda(pluginContext, parent, emptyList(), type, false) {
            +irReturn(call)
        }

        return irCall(run.symbol, type, 1).apply {
            typeArguments[0] = type
            arguments[0] = irGet(blocking)
            arguments[1] = irBoolean(interruptible)
            arguments[2] = implementation
        }
    }

    // The blocking mark of a function: its own, else the one of its server service. A member the
    // service delegates is marked by the declared class of its delegate too.
    private fun IrClass.blocking(implementation: IrSimpleFunction): IrConstructorCall? {
        val annotation = Remex.Annotation.Blocking.classId.asSingleFqName()
        val delegated = implementation.delegated()

        return implementation.getAnnotation(annotation)
            ?: delegated?.getAnnotation(annotation)
            ?: delegated?.parentAsClass?.getAnnotation(annotation)
            ?: getAnnotation(annotation)
    }

    // Whether a blocking mark interrupts the call when its program is cancelled.
    private val IrConstructorCall.interruptible: Boolean
        get() = (arguments.getOrNull(0) as? IrConst)?.value == true

    // The function a delegated member calls, found in the declared class of its delegate.
    private fun IrSimpleFunction.delegated(): IrSimpleFunction? {
        if (origin != IrDeclarationOrigin.DELEGATED_MEMBER) {
            return null
        }

        var call: IrCall? = null

        body?.acceptVoid(object : IrVisitorVoid() {

            override fun visitElement(element: IrElement) {
                if (call == null) {
                    element.acceptChildrenVoid(this)
                }
            }

            override fun visitCall(expression: IrCall) {
                call = call ?: expression
            }
        })

        val called = call ?: return null
        val field = called.arguments[0] as? IrGetField ?: return null
        val delegate = field.symbol.owner.type.classOrNull?.owner ?: return null
        val function = delegate.functions.firstOrNull { it.overrides(called.symbol.owner) }

        return function?.resolveFakeOverride() ?: function
    }

    // The function of the server service, or of its functions interface, taking these types,
    // its receiver first. A property without a receiver is read through its getter, and set
    // through its setter.
    private fun IrClass.implementation(
        name: Name,
        types: List<IrType>,
        property: Boolean,
        setter: Boolean
    ): IrSimpleFunction = allFunctions(property, setter).firstOrNull { [named, candidate] ->
        val parameters = candidate.parameters.filter { it.kind == Regular }
        val extension = candidate.parameters.any { it.kind == ExtensionReceiver }

        named == name &&
                !extension &&
                parameters.size == types.size &&
                parameters.zip(types).all { [parameter, type] -> parameter.type.sameAs(type) }
    }?.second ?: error("${this.name} does not implement $name")

    ///////////////////////////////////////////////////////////////////////////
    // Faults
    ///////////////////////////////////////////////////////////////////////////

    // registrars.faults.register(name, signature, Model::class, Parent::class, read, write, match,
    // reconstruct), or registerAbstract(name, signature, Model::class, Parent::class, write) for an
    // abstract fault.
    private fun IrBuilderWithScope.registerFault(
        registration: Registration,
        fault: IrServiceFault
    ): IrExpression = with(registration) {
        val model = fault.model.defaultType
        val faults = registrar(registrars, ServerEntryRegistrars.faults)

        // An abstract fault is never created or sent, so it is neither read nor matched.
        val name = if (fault.abstract) {
            Remex.Server.registerAbstract
        } else {
            Remex.Server.register
        }

        val register = faults.type.classOrFail.owner.functions.single { it.name == name }

        irCall(register.symbol, irBuiltIns.unitType, 1).apply {
            typeArguments[0] = model
            arguments[0] = faults
            arguments[1] = irString(fault.name.asString())
            arguments[2] = irLong(Signature(service).fault(fault.name.asString(), fault.model))
            arguments[3] = irKClass(fault.model)
            arguments[4] = fault.parent?.let { irKClass(it) } ?: irNull()

            if (fault.abstract) {
                arguments[5] = write(function, fault, types, codec)
            } else {
                arguments[5] = read(function, fault, types, codec)
                arguments[6] = write(function, fault, types, codec)
                arguments[7] = match(function, serverService, fault)
                arguments[8] = reconstruct(function, serverService, fault)
            }
        }
    }

    // { reader -> Model.read(reader) }, for the faults programs create.
    private fun IrBuilderWithScope.read(
        parent: IrDeclarationParent,
        fault: IrServiceFault,
        adapterTypes: AdapterTypes,
        codec: ServerCodec
    ): IrExpression {
        val model = fault.model.defaultType
        val parameters = listOf(ServerServiceNames.reader to adapterTypes.reader)

        return irLambda(pluginContext, parent, parameters, model, suspend = false) { [reader] ->
            +irReturn(with(codec) { read(model, reader) })
        }
    }

    // { service, throwable -> service.fault(throwable) }
    private fun IrBuilderWithScope.match(
        parent: IrDeclarationParent,
        serverService: IrClass,
        fault: IrServiceFault
    ): IrExpression {
        val matcher = serverService.matcher(fault.name, irBuiltIns)

        val parameters = listOf(
            ServerServiceNames.service to serverService.defaultType,
            ServiceNames.throwable to irBuiltIns.throwableType
        )

        return irLambda(
            pluginContext = pluginContext,
            parent = parent,
            parameters = parameters,
            returnType = fault.model.defaultType.makeNullable(),
            suspend = false
        ) { [instance, parameter] ->
            val matched = irCall(matcher.symbol).apply {
                arguments[0] = irGet(instance)
                arguments[1] = irGet(parameter)
            }

            +irReturn(matched)
        }
    }

    // { service, model, cause -> service.fault(model, cause) }
    private fun IrBuilderWithScope.reconstruct(
        parent: IrDeclarationParent,
        serverService: IrClass,
        fault: IrServiceFault
    ): IrExpression {
        val reconstruction = serverService.reconstruction(fault.name)

        val parameters = listOf(
            ServerServiceNames.service to serverService.defaultType,
            ServiceNames.model to fault.model.defaultType,
            ServiceNames.cause to irBuiltIns.throwableType.makeNullable()
        )

        return irLambda(
            pluginContext = pluginContext,
            parent = parent,
            parameters = parameters,
            returnType = irBuiltIns.throwableType,
            suspend = false
        ) { [instance, model, cause] ->
            val rebuilt = irCall(reconstruction.symbol).apply {
                arguments[0] = irGet(instance)
                arguments[1] = irGet(model)
                arguments[2] = irGet(cause)
            }

            +irReturn(rebuilt)
        }
    }

    // { model, writer -> Model.write(writer, model) }
    // An abstract fault has no codec, so its fields are written one by one.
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
            val [value, results] = it
            +with(codec) { write(irGet(value), model, results) }
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Composites
    ///////////////////////////////////////////////////////////////////////////

    // registrars.composites.register(key, { reader -> ... }, order)
    private fun IrBuilderWithScope.registerComposite(
        registration: Registration,
        type: IrClass
    ): IrExpression = with(registration) {
        val composites = registrar(registrars, ServerEntryRegistrars.composites)
        val owner = composites.type.classOrFail.owner
        val register = owner.functions.single { it.name == Remex.Server.register }

        irCall(register.symbol).apply {
            arguments[0] = composites
            arguments[1] = irLong(Signature(service).composite(type))
            arguments[2] = text(function, type, types, codec)

            arguments[3] = when {
                type.isComparable(irBuiltIns) -> order(function, type, types, codec, finder)
                else -> irNull()
            }
        }
    }

    // { reader -> reader.read<Type>().toString() }, the text of a composite like Kotlin's, its
    // value read back from its transfer.
    private fun IrBuilderWithScope.text(
        parent: IrDeclarationParent,
        type: IrClass,
        adapterTypes: AdapterTypes,
        codec: ServerCodec
    ): IrExpression {
        val parameters = listOf(ServerServiceNames.reader to adapterTypes.reader)
        val string = irBuiltIns.stringType

        // A class without a toString of its own inherits the one of Any.
        val toString = (type.functions + irBuiltIns.anyClass.owner.functions).first { function ->
            function.name == OperatorNameConventions.TO_STRING &&
                    function.parameters.none { it.kind == Regular }
        }

        return irLambda(pluginContext, parent, parameters, string, suspend = false) { [reader] ->
            val text = irCall(toString.symbol).apply {
                arguments[0] = with(codec) { read(type.defaultType, reader) }
            }

            +irReturn(text)
        }
    }

    // ValueOrder({ reader -> reader.read<Type>() }, naturalOrder()), the order of a composite or
    // of a model of a type comparable with itself, like Kotlin's compareTo, its values read back
    // from their leaves.
    private fun IrBuilderWithScope.order(
        parent: IrDeclarationParent,
        type: IrClass,
        adapterTypes: AdapterTypes,
        codec: ServerCodec,
        finder: DeclarationFinder
    ): IrExpression {
        val value = type.defaultType
        val parameters = listOf(ServerServiceNames.reader to adapterTypes.reader)

        val read = irLambda(pluginContext, parent, parameters, value, suspend = false) { [reader] ->
            +irReturn(with(codec) { read(value, reader) })
        }

        val naturalOrder = finder.findFunctions(NaturalOrder).single()
        val order = finder.findClass(Remex.Server.Service.valueOrder)!!.owner

        val comparatorType = naturalOrder.owner.returnType.classOrFail.typeWith(value)

        val comparator = irCall(naturalOrder, comparatorType, 1).apply {
            typeArguments[0] = value
        }

        return irCallConstructor(order.primaryConstructor!!.symbol, listOf(value)).apply {
            this.type = order.typeWith(value)
            arguments[0] = read
            arguments[1] = comparator
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Cases
    ///////////////////////////////////////////////////////////////////////////

    // registrars.cases.register(key, Type::class, name, listOf(keys), listOf(names)), the cases
    // of an enum or a sealed hierarchy in the order of their positions, which the handshake
    // matches with those of the client.
    private fun IrBuilderWithScope.registerCases(
        registrars: IrValueParameter,
        cases: IrLayout,
        finder: DeclarationFinder
    ): IrExpression = registerLayout(registrars, ServerEntryRegistrars.cases, cases, finder)

    // registrars.models.register(key, Model::class, name, listOf(keys), listOf(names), order),
    // the fields of a model in the order of its primary constructor, which the handshake matches
    // with those of the client, and its order when programs can order it.
    private fun IrBuilderWithScope.registerModel(
        registration: Registration,
        model: IrLayout
    ): IrExpression = with(registration) {
        val type = model.type

        registerLayout(registrars, ServerEntryRegistrars.models, model, finder).apply {
            arguments[6] = when {
                type.isOrderedModel(irBuiltIns) -> order(function, type, types, codec, finder)
                else -> irNull()
            }
        }
    }

    // registrars.dependencies.register(id), a service that this one lists in its dependencies,
    // whose faults the server then tries for the functions of this one too.
    private fun IrBuilderWithScope.registerDependency(
        registrars: IrValueParameter,
        id: String
    ): IrExpression {
        val dependencies = registrar(registrars, ServerEntryRegistrars.dependencies)
        val owner = dependencies.type.classOrFail.owner
        val register = owner.functions.single { it.name == Remex.Server.register }

        return irCall(register.symbol).apply {
            arguments[0] = dependencies
            arguments[1] = irString(id)
        }
    }

    // registrars.cases or registrars.models, given the key, the class that the generated code
    // names the layout by, the name, the keys and the names.
    private fun IrBuilderWithScope.registerLayout(
        registrars: IrValueParameter,
        property: Name,
        layout: IrLayout,
        finder: DeclarationFinder
    ): IrCall {
        val registrar = registrar(registrars, property)
        val owner = registrar.type.classOrFail.owner
        val register = owner.functions.single { it.name == Remex.Server.register }
        val keys = layout.entries.map { irLong(it.key) }
        val names = layout.entries.map { irString(it.name) }

        return irCall(register.symbol).apply {
            arguments[0] = registrar
            arguments[1] = irLong(layout.key)
            arguments[2] = irKClass(layout.type)
            arguments[3] = irString(layout.name)
            arguments[4] = irList(irBuiltIns.longType, keys, finder)
            arguments[5] = irList(irBuiltIns.stringType, names, finder)
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Utilities
    ///////////////////////////////////////////////////////////////////////////

    // The register function of a server service, and what its registrations are built from.
    private class Registration(
        val function: IrSimpleFunction,
        val serverService: IrClass,
        val service: IrService,
        val registrars: IrValueParameter,
        val finder: DeclarationFinder,
        val codec: ServerCodec,
        val types: AdapterTypes
    )

    private class AdapterTypes(
        val reader: IrType,
        val writer: IrType,
        val blockingCall: IrClass,
        val bindings: Map<IrClass, IrClass>
    ) {

        /**
         * The server implementation takes the concrete types bound to the markers.
         */
        fun unwrapped(type: IrType): IrType = type.serverType(bindings)
    }

    private fun DeclarationFinder.type(classId: ClassId): IrType =
        findClass(classId)!!.owner.defaultType

    private val IrDeclaration.isGenerated: Boolean
        get() = isGeneratedBy(ServerServiceDeclarationExtension.Key)

    // Nullability and class only, generic arguments are not part of a function's identity here.
    // A type parameter of a generic implementation stands for the Any its values are held as.
    private fun IrType.sameAs(other: IrType): Boolean {
        val classifier = classifierOrNull
        val held = if (classifier is IrTypeParameterSymbol) irBuiltIns.anyClass else classifier

        return held == other.classifierOrNull && isMarkedNullable() == other.isMarkedNullable()
    }

    // The functions of the class and of its supertypes, or the getters or setters of their
    // properties, by name.
    private fun IrClass.allFunctions(
        property: Boolean,
        setter: Boolean
    ): Sequence<Pair<Name, IrSimpleFunction>> {
        val superClasses = superTypes.asSequence().mapNotNull { it.classOrNull?.owner }

        return sequenceOf(this).plus(superClasses).flatMap { owner ->
            when {
                !property -> owner.functions.map { it.name to it }
                setter -> owner.properties.mapNotNull { it.setter?.let { set -> it.name to set } }
                else -> owner.properties.mapNotNull { it.getter?.let { get -> it.name to get } }
            }
        }
    }

    // registrars.functions, or any other registrar by its name, typed by the server service.
    private fun IrBuilderWithScope.registrar(
        registrars: IrValueParameter,
        property: Name
    ): IrExpression {
        val owner = registrars.type.classOrFail.owner
        val getter = owner.getPropertyGetter(property.asString())!!
        val serviceType = (registrars.type as IrSimpleType).arguments.single().typeOrFail

        val type = getter.owner.returnType.substitute(
            mapOf(owner.typeParameters.single().symbol to serviceType)
        )

        return irCall(getter, type).apply { arguments[0] = irGet(registrars) }
    }

}

private val NaturalOrder = CallableId(FqName("kotlin.comparisons"), Name.identifier("naturalOrder"))
