package shuttle.compiler.ir

import org.jetbrains.kotlin.backend.common.extensions.DeclarationFinder
import org.jetbrains.kotlin.backend.common.extensions.IrPluginContext
import org.jetbrains.kotlin.backend.common.lower.DeclarationIrBuilder
import org.jetbrains.kotlin.descriptors.DescriptorVisibilities
import org.jetbrains.kotlin.ir.IrElement
import org.jetbrains.kotlin.ir.builders.IrBuilderWithScope
import org.jetbrains.kotlin.ir.builders.declarations.addValueParameter
import org.jetbrains.kotlin.ir.builders.declarations.buildFun
import org.jetbrains.kotlin.ir.builders.irBlockBody
import org.jetbrains.kotlin.ir.builders.irBoolean
import org.jetbrains.kotlin.ir.builders.irCall
import org.jetbrains.kotlin.ir.builders.irCallConstructor
import org.jetbrains.kotlin.ir.builders.irDelegatingConstructorCall
import org.jetbrains.kotlin.ir.builders.irExprBody
import org.jetbrains.kotlin.ir.builders.irGet
import org.jetbrains.kotlin.ir.builders.irGetField
import org.jetbrains.kotlin.ir.builders.irGetObjectValue
import org.jetbrains.kotlin.ir.builders.irLong
import org.jetbrains.kotlin.ir.builders.irNull
import org.jetbrains.kotlin.ir.builders.irReturn
import org.jetbrains.kotlin.ir.builders.irString
import org.jetbrains.kotlin.ir.declarations.IrClass
import org.jetbrains.kotlin.ir.declarations.IrConstructor
import org.jetbrains.kotlin.ir.declarations.IrDeclaration
import org.jetbrains.kotlin.ir.declarations.IrDeclarationOrigin
import org.jetbrains.kotlin.ir.declarations.IrField
import org.jetbrains.kotlin.ir.declarations.IrModuleFragment
import org.jetbrains.kotlin.ir.declarations.IrSimpleFunction
import org.jetbrains.kotlin.ir.declarations.IrValueParameter
import org.jetbrains.kotlin.ir.expressions.IrExpression
import org.jetbrains.kotlin.ir.expressions.IrStatementOrigin
import org.jetbrains.kotlin.ir.expressions.IrTypeOperator
import org.jetbrains.kotlin.ir.expressions.impl.IrFunctionExpressionImpl
import org.jetbrains.kotlin.ir.expressions.impl.IrTypeOperatorCallImpl
import org.jetbrains.kotlin.ir.symbols.IrSymbol
import org.jetbrains.kotlin.ir.types.IrType
import org.jetbrains.kotlin.ir.types.classOrFail
import org.jetbrains.kotlin.ir.types.makeNullable
import org.jetbrains.kotlin.ir.types.typeWith
import org.jetbrains.kotlin.ir.util.classId
import org.jetbrains.kotlin.ir.util.companionObject
import org.jetbrains.kotlin.ir.util.defaultType
import org.jetbrains.kotlin.ir.util.file
import org.jetbrains.kotlin.ir.util.functions
import org.jetbrains.kotlin.ir.util.getPropertyGetter
import org.jetbrains.kotlin.ir.util.parentAsClass
import org.jetbrains.kotlin.ir.util.primaryConstructor
import org.jetbrains.kotlin.ir.util.properties
import org.jetbrains.kotlin.ir.visitors.IrVisitorVoid
import org.jetbrains.kotlin.ir.visitors.acceptChildrenVoid
import org.jetbrains.kotlin.ir.visitors.acceptVoid
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.name.SpecialNames
import shuttle.compiler.Shuttle
import shuttle.compiler.Shuttle.Client.Service.ClientServiceRegistrars
import shuttle.compiler.fir.adapter.KotlinBuiltins
import shuttle.compiler.fir.service.ClientServiceDeclarationExtension
import shuttle.compiler.fir.service.ClientServiceNames
import shuttle.compiler.fir.service.ServiceNames

// Implements what ClientServiceDeclarationExtension declares.
// The generated API sources read the Invocable and Catchable properties of each Stub.
internal class ClientServiceIrGenerator(private val pluginContext: IrPluginContext) {

    private val irBuiltIns = pluginContext.irBuiltIns

    private val stubs = mutableListOf<IrClass>()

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
            .filter { it.name == ClientServiceNames.stub }
            .forEach { stub ->
                stubs += stub
                properties(stub)
            }

        declarations.forEach { declaration ->
            when (declaration) {
                is IrConstructor -> constructor(declaration)
                is IrSimpleFunction -> function(declaration)
                else -> Unit
            }
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Stub
    ///////////////////////////////////////////////////////////////////////////

    // The client service instance, then the invocables and catchables registered for it.
    private fun properties(stub: IrClass) {
        val clientService = stub.parentAsClass
        val finder = pluginContext.finderForSource(stub.file)
        val service = clientService.implementedService(finder) ?: return
        val parameters = stub.primaryConstructor!!.parameters.filter { it.kind == Regular }
        val (instance, registrars) = parameters
        val composites = finder.stdlibComposites() + service.composites

        stub.initializeProperty(ClientServiceNames.service) { field ->
            builder(field.symbol).irGet(instance)
        }

        service.functions.forEach { function ->
            val property = ClientServiceNames.property(function.name, function.key)

            if (function.declared.function.typeParameters.isNotEmpty()) {
                stub.initializeProperty(property) { field ->
                    builder(field.symbol).registerGeneric(registrars, function, service, finder)
                }

                return@forEach
            }

            val types = FunctionTypes(
                function = function,
                service = service,
                composites = composites,
                finder = finder
            )

            stub.initializeProperty(property) { field ->
                builder(field.symbol).registerFunction(field, registrars, function, types, finder)
            }
        }

        service.faults.forEachIndexed { index, fault ->
            val property = ClientServiceNames.property(fault.name, index.toString())

            stub.initializeProperty(property) { field ->
                builder(field.symbol).registerFault(field, stub, registrars, fault, service, finder)
            }
        }
    }

    // registrars.functions.create(receiver, name, signature, adapters...)
    private fun IrBuilderWithScope.registerFunction(
        field: IrField,
        registrars: IrValueParameter,
        function: IrServiceFunction,
        types: FunctionTypes,
        finder: DeclarationFinder
    ): IrExpression {
        val functionsRegistrar = registrar(registrars, ClientServiceRegistrars.functions)

        val output = function.output?.let { output ->
            if (function.wrapsOutput) {
                valueAdapter(field, output, types, finder)
            } else {
                adapter(output, types, finder)
            }
        }

        val adapters = listOfNotNull(
            function.input?.let { adapter(it, types, finder) },
            function.input?.let { adapter(it, types, finder) },
            output
        )

        // The overload taking the adapters of the function. Only a function with an input imports.
        val create = functionsRegistrar.type.classOrFail.owner.functions.single { candidate ->
            val parameters = candidate.parameters
            val regular = parameters.count { it.kind == Regular }
            val imports = parameters.any { it.name.asString() == "importAdapter" }

            candidate.name == Shuttle.Client.FunctionRegistrar.create &&
                    regular == 4 + adapters.size &&
                    imports == (function.input != null)
        }

        val typeArguments = listOfNotNull(
            types.input.takeIf { function.input != null },
            types.import.takeIf { function.input != null },
            types.export.takeIf { function.output != null },
            types.output.takeIf { function.output != null }
        )

        val receiver = function.receiver?.name?.asString()
        val name = function.name.asString()
        val declared = function.declared
        val signature = declared.signature(function.name, types.service, finder)

        return irCall(create.symbol, types.invocable(finder), typeArguments.size).apply {
            typeArguments.forEachIndexed { index, type ->
                this.typeArguments[index] = type
            }

            arguments[0] = functionsRegistrar
            arguments[1] = receiver?.let { irString(it) } ?: irNull()
            arguments[2] = irString(name)
            arguments[3] = irLong(signature)
            arguments[4] = irBoolean(declared.function.isSuspend || declared.flowElement != null)

            adapters.forEachIndexed { index, adapter ->
                arguments[5 + index] = adapter
            }
        }
    }

    // registrars.functions.createGeneric(receiver, name, signature, suspend), for a function with
    // type parameters, whose adapters each call makes from those of its type arguments.
    private fun IrBuilderWithScope.registerGeneric(
        registrars: IrValueParameter,
        function: IrServiceFunction,
        service: IrService,
        finder: DeclarationFinder
    ): IrExpression {
        val functionsRegistrar = registrar(registrars, ClientServiceRegistrars.functions)
        val owner = functionsRegistrar.type.classOrFail.owner
        val createGeneric = Shuttle.Client.FunctionRegistrar.createGeneric
        val create = owner.functions.single { it.name == createGeneric }
        val declared = function.declared

        return irCall(create.symbol).apply {
            arguments[0] = functionsRegistrar
            arguments[1] = function.receiver?.name?.asString()?.let(::irString) ?: irNull()
            arguments[2] = irString(function.name.asString())
            arguments[3] = irLong(declared.signature(function.name, service, finder))
            arguments[4] = irBoolean(declared.function.isSuspend || declared.flowElement != null)
        }
    }

    // ValueExportAdapter(Wrapper, { wrapper -> wrapper.value }), for the output model of a function
    // of the service body, which wraps the value it returns.
    private fun IrBuilderWithScope.valueAdapter(
        field: IrField,
        wrapper: IrClass,
        types: FunctionTypes,
        finder: DeclarationFinder
    ): IrExpression {
        val adapter = finder.findClass(Shuttle.Client.Adapter.ValueExportAdapter.classId)!!
        val value = types.output
        val getter = wrapper.getPropertyGetter(ClientServiceNames.value.asString())!!
        val companion = wrapper.companionObject()!!

        val unwrap = irLambda(
            pluginContext = pluginContext,
            parent = field,
            parameters = listOf(ClientServiceNames.model to wrapper.defaultType),
            returnType = value,
            suspend = false
        ) { (model) ->
            +irReturn(irCall(getter).apply { arguments[0] = irGet(model) })
        }

        val typeArguments = listOf(types.export, wrapper.defaultType, value)

        return irCallConstructor(adapter.owner.primaryConstructor!!.symbol, typeArguments).apply {
            arguments[0] = irGetObjectValue(companion.defaultType, companion.symbol)
            arguments[1] = unwrap
        }
    }

    // registrars.faults.create(name, signature, Model::class, Parent::class, Model, reconstructor,
    // matcher). An abstract fault is never sent either way, so createAbstract takes neither
    // an adapter, a reconstruction nor a matcher.
    private fun IrBuilderWithScope.registerFault(
        field: IrField,
        stub: IrClass,
        registrars: IrValueParameter,
        fault: IrServiceFault,
        service: IrService,
        finder: DeclarationFinder
    ): IrExpression {
        val model = fault.model
        val export = model.export(finder)

        val companion = model.companionObject()!!
        val faultsRegistrar = registrar(registrars, ClientServiceRegistrars.faults)

        val name = if (fault.abstract) {
            Shuttle.Client.Fault.FaultRegistrar.createAbstract
        } else {
            Shuttle.Client.Fault.FaultRegistrar.create
        }

        val create = faultsRegistrar.type.classOrFail.owner.functions.single { it.name == name }

        return irCall(create.symbol, field.type, 2).apply {
            typeArguments[0] = model.defaultType
            typeArguments[1] = export.defaultType
            arguments[0] = faultsRegistrar
            arguments[1] = irString(fault.name.asString())
            arguments[2] = irLong(Signature(service.composites).fault(fault.name.asString(), model))
            arguments[3] = irKClass(pluginContext, model)
            arguments[4] = fault.parent?.let { irKClass(pluginContext, it) } ?: irNull()
            arguments[5] = irGetObjectValue(companion.defaultType, companion.symbol)

            if (!fault.abstract) {
                val reconstruction = stub.parentAsClass.reconstruction(fault.name)
                arguments[6] = reconstructor(field, stub, model, reconstruction, finder)
                arguments[7] = matcher(field, stub, fault)
            }
        }
    }

    // FaultReconstructor { model, cause -> this@Stub.service.fault(model, cause) }
    private fun IrBuilderWithScope.reconstructor(
        field: IrField,
        stub: IrClass,
        model: IrClass,
        reconstruction: IrSimpleFunction,
        finder: DeclarationFinder
    ): IrExpression {
        val reconstructor = finder.findClass(Shuttle.Client.Fault.reconstructor)!!
        val throwable = irBuiltIns.throwableType
        val cause = throwable.makeNullable()

        val lambda = pluginContext.irFactory.buildFun {
            name = SpecialNames.ANONYMOUS
            origin = IrDeclarationOrigin.LOCAL_FUNCTION_FOR_LAMBDA
            visibility = DescriptorVisibilities.LOCAL
            returnType = throwable
        }.apply {
            parent = field

            val modelParameter = addValueParameter(ClientServiceNames.model, model.defaultType)
            val causeParameter = addValueParameter(ClientServiceNames.cause, cause)

            body = DeclarationIrBuilder(pluginContext, symbol).irBlockBody {
                val rebuilt = irCall(reconstruction.symbol).apply {
                    arguments[0] = service(stub)
                    arguments[1] = irGet(modelParameter)
                    arguments[2] = irGet(causeParameter)
                }

                +irReturn(rebuilt)
            }
        }

        val functionType = irBuiltIns.functionN(2).typeWith(model.defaultType, cause, throwable)
        val reconstructorType = reconstructor.typeWith(model.defaultType)

        return IrTypeOperatorCallImpl(
            startOffset = startOffset,
            endOffset = endOffset,
            type = reconstructorType,
            operator = IrTypeOperator.SAM_CONVERSION,
            typeOperand = reconstructorType,
            argument = IrFunctionExpressionImpl(
                startOffset = startOffset,
                endOffset = endOffset,
                type = functionType,
                function = lambda,
                origin = IrStatementOrigin.LAMBDA
            )
        )
    }

    // { throwable -> this@Stub.service.fault(throwable) }
    private fun IrBuilderWithScope.matcher(
        field: IrField,
        stub: IrClass,
        fault: IrServiceFault
    ): IrExpression {
        val throwable = irBuiltIns.throwableType
        val matcher = stub.parentAsClass.matcher(fault.name, irBuiltIns)

        return irLambda(
            pluginContext = pluginContext,
            parent = field,
            parameters = listOf(ServiceNames.throwable to throwable),
            returnType = fault.model.defaultType.makeNullable(),
            suspend = false
        ) { (parameter) ->
            val matched = irCall(matcher.symbol).apply {
                arguments[0] = service(stub)
                arguments[1] = irGet(parameter)
            }

            +irReturn(matched)
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Constructors
    ///////////////////////////////////////////////////////////////////////////

    // The stub and the generated companion delegate to Any.
    private fun constructor(constructor: IrConstructor) {
        val owner = constructor.parentAsClass

        constructor.body = builder(constructor.symbol).irBlockBody {
            +irDelegatingConstructorCall(irBuiltIns.anyClass.owner.primaryConstructor!!)
            +irInstanceInitializerCall(owner)
        }
    }

    // this@Stub.service, the client service instance
    private fun IrBuilderWithScope.service(stub: IrClass): IrExpression {
        val getter = stub.getPropertyGetter(ClientServiceNames.service.asString())!!
        return irCall(getter).apply { arguments[0] = irGet(stub.thisReceiver!!) }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Functions
    ///////////////////////////////////////////////////////////////////////////

    private fun function(function: IrSimpleFunction) {
        if (function.body != null || function.modality == ABSTRACT) {
            return
        }

        val parent = function.parent
        val isCreate = function.name == Shuttle.Client.Service.ClientServiceFactory.create

        if (parent is IrClass && isCreate) {
            create(function, parent)
        }
    }

    // override fun create(service, registrars): Stub {
    //     registrars.composites.create(key, Mapper)
    //     return Stub(service, registrars)
    // }
    private fun create(function: IrSimpleFunction, companion: IrClass) {
        val stub = stubs.single { it.parentAsClass == companion.parentAsClass }
        val (service, registrars) = function.parameters.filter { it.kind == Regular }
        val finder = pluginContext.finderForSource(function.file)
        val declared = companion.parentAsClass.implementedService(finder)

        function.body = builder(function.symbol).irBlockBody {
            declared?.composites?.keys?.forEach { type ->
                +registerComposite(registrars, type, declared)
            }

            val created = irCallConstructor(stub.primaryConstructor!!.symbol, emptyList()).apply {
                arguments[0] = irGet(service)
                arguments[1] = irGet(registrars)
            }

            +irReturn(created)
        }
    }

    // registrars.composites.create(key, Mapper), so programs ask the server for its text.
    private fun IrBuilderWithScope.registerComposite(
        registrars: IrValueParameter,
        type: IrClass,
        service: IrService
    ): IrExpression {
        val composites = registrar(registrars, ClientServiceRegistrars.composites)
        val owner = composites.type.classOrFail.owner
        val create = owner.functions.single { it.name == Shuttle.Client.CompositeRegistrar.create }
        val mapper = service.composites.getValue(type)

        return irCall(create.symbol).apply {
            arguments[0] = composites
            arguments[1] = irLong(Signature(service.composites).composite(type))
            arguments[2] = irGetObjectValue(mapper.defaultType, mapper.symbol)
        }
    }

    // The FIR-declared Stub property, initialized here and read through a default getter.
    private fun IrClass.initializeProperty(name: Name, initializer: (IrField) -> IrExpression) {
        val property = properties.single { it.name == name }
        val field = property.backingField!!
        val getter = property.getter!!

        field.initializer = builder(field.symbol).irExprBody(initializer(field))

        getter.body = builder(getter.symbol).irBlockBody {
            +irReturn(irGetField(irGet(getter.dispatchReceiverParameter!!), field))
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Types
    ///////////////////////////////////////////////////////////////////////////

    // A resource is held by its handle and passed as its reference.
    // A composite is held as itself and passed as its reference, which carries its mapper.
    // A function of the service body outputs the wire type of its declared output, which its
    // synthesized output wraps.
    private inner class FunctionTypes(
        function: IrServiceFunction,
        val service: IrService,
        val composites: Map<IrClass, IrClass>,
        finder: DeclarationFinder
    ) {

        val resources: List<IrClass> = service.resources
        val handles: List<IrClass> = service.handles

        val input: IrType = function.input?.let { value(it, finder) } ?: irBuiltIns.unitType

        val output: IrType = function.declared.wireOutput(service, finder)
            ?.takeIf { function.wrapsOutput }
            ?: function.output?.let { value(it, finder) }
            ?: irBuiltIns.unitType

        val import: IrType =
            function.input?.let { twin(it, finder, export = false) } ?: irBuiltIns.unitType

        val export: IrType =
            function.output?.let { twin(it, finder, export = true) } ?: irBuiltIns.unitType

        fun invocable(finder: DeclarationFinder): IrType {
            val invocable = finder.findClass(Shuttle.Client.Invocable.classId)!!
            return invocable.typeWith(input, import, export, output)
        }

        private fun value(type: IrClass, finder: DeclarationFinder): IrType = when (type) {
            in resources -> type.wrapped(Shuttle.Resource.handle, finder)
            in handles -> type.wrapped(Shuttle.Handle.serverHandle, finder)
            else -> type.defaultType
        }

        // The twin a builtin or model is transferred as: its reference, or Import and Export.
        private fun twin(type: IrClass, finder: DeclarationFinder, export: Boolean): IrType {
            val builtin = KotlinBuiltins.indexOf(type.classId)

            if (builtin >= 0) {
                return finder.findClass(Shuttle.Reference.builtins[builtin])!!.owner.defaultType
            }

            if (type in resources) {
                return type.wrapped(Shuttle.Reference.resource, finder)
            }

            if (type in handles) {
                return type.wrapped(Shuttle.Reference.handle, finder)
            }

            val mapper = composites.mapperOf(type, finder)

            if (mapper != null) {
                val composite = finder.findClass(Shuttle.Reference.composite)!!
                return composite.typeWith(type.defaultType, mapper.mapperType(type.defaultType))
            }

            return if (export) type.export(finder).defaultType else type.import(finder).defaultType
        }
    }

    // Wrapper<Type>, like ResourceHandle<Connection>.
    private fun IrClass.wrapped(wrapper: ClassId, finder: DeclarationFinder): IrType =
        finder.findClass(wrapper)!!.typeWith(defaultType)

    // BuiltinAdapters.Int for a builtin, ResourceAdapter.of<Type>() for a resource,
    // HandleAdapter.of<Type>() for a handle,
    // CompositeAdapter(Mapper, transfer adapter) for a composite, the companion of a model
    // otherwise.
    private fun IrBuilderWithScope.adapter(
        type: IrClass,
        types: FunctionTypes,
        finder: DeclarationFinder
    ): IrExpression {
        types.composites.mapperOf(type, finder)?.let { mapper ->
            return irCompositeAdapter(type.defaultType, mapper, finder)
        }

        if (type in types.handles) {
            val adapter = finder.findClass(Shuttle.Reference.HandleAdapter.classId)!!.owner
            val companion = adapter.companionObject()!!
            val of = companion.functions.single { it.name.asString() == "of" }
            val adapterType = adapter.symbol.typeWith(type.defaultType)

            return irCall(of.symbol, adapterType, 1).apply {
                typeArguments[0] = type.defaultType
                arguments[0] = irGetObjectValue(companion.defaultType, companion.symbol)
            }
        }

        if (type in types.resources) {
            val adapter = finder.findClass(Shuttle.Reference.ResourceAdapter.classId)!!.owner
            val companion = adapter.companionObject()!!
            val of = companion.functions.single { it.name == Shuttle.Reference.ResourceAdapter.of }
            val adapterType = adapter.symbol.typeWith(type.defaultType)

            return irCall(of.symbol, adapterType, 1).apply {
                typeArguments[0] = type.defaultType
                arguments[0] = irGetObjectValue(companion.defaultType, companion.symbol)
            }
        }

        if (type.classId in KotlinBuiltins) {
            val adapters = finder.findClass(Shuttle.Reference.BuiltinAdapters.classId)!!.owner
            val getter = adapters.getPropertyGetter(type.name.asString())!!

            return irCall(getter).apply {
                arguments[0] = irGetObjectValue(adapters.defaultType, adapters.symbol)
            }
        }

        val companion = type.companionObject()!!
        return irGetObjectValue(companion.defaultType, companion.symbol)
    }

    private fun IrClass.import(finder: DeclarationFinder): IrClass =
        twin(finder, Shuttle.Adapter.importName)

    private fun IrClass.export(finder: DeclarationFinder): IrClass =
        twin(finder, Shuttle.Adapter.exportName)

    // A transfer model has a single twin for both directions.
    private fun IrClass.twin(finder: DeclarationFinder, name: Name): IrClass {
        val classId = classId!!

        val twin = finder.findClass(classId.createNestedClassId(name))
            ?: finder.findClass(classId.createNestedClassId(Shuttle.Adapter.transferName))

        return twin!!.owner
    }

    ///////////////////////////////////////////////////////////////////////////
    // Utilities
    ///////////////////////////////////////////////////////////////////////////

    private val IrDeclaration.isGenerated: Boolean
        get() = isGeneratedBy(ClientServiceDeclarationExtension.Key)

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
