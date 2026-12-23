package remex.compiler.ir

import org.jetbrains.kotlin.backend.common.extensions.DeclarationFinder
import org.jetbrains.kotlin.backend.common.extensions.IrPluginContext
import org.jetbrains.kotlin.backend.common.lower.DeclarationIrBuilder
import org.jetbrains.kotlin.descriptors.DescriptorVisibilities
import org.jetbrains.kotlin.ir.builders.IrBuilderWithScope
import org.jetbrains.kotlin.ir.builders.declarations.addValueParameter
import org.jetbrains.kotlin.ir.builders.declarations.buildFun
import org.jetbrains.kotlin.ir.builders.irBoolean
import org.jetbrains.kotlin.ir.builders.irCall
import org.jetbrains.kotlin.ir.builders.irCallConstructor
import org.jetbrains.kotlin.ir.builders.irDelegatingConstructorCall
import org.jetbrains.kotlin.ir.builders.irExprBody
import org.jetbrains.kotlin.ir.builders.irGet
import org.jetbrains.kotlin.ir.builders.irGetField
import org.jetbrains.kotlin.ir.builders.irGetObject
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
import org.jetbrains.kotlin.ir.declarations.IrSimpleFunction
import org.jetbrains.kotlin.ir.declarations.IrValueParameter
import org.jetbrains.kotlin.ir.expressions.IrExpression
import org.jetbrains.kotlin.ir.expressions.IrStatementOrigin
import org.jetbrains.kotlin.ir.expressions.IrTypeOperator
import org.jetbrains.kotlin.ir.expressions.impl.IrFunctionExpressionImpl
import org.jetbrains.kotlin.ir.expressions.impl.IrTypeOperatorCallImpl
import org.jetbrains.kotlin.ir.symbols.IrSymbol
import org.jetbrains.kotlin.ir.types.IrSimpleType
import org.jetbrains.kotlin.ir.types.IrType
import org.jetbrains.kotlin.ir.types.classOrFail
import org.jetbrains.kotlin.ir.types.isUnit
import org.jetbrains.kotlin.ir.types.makeNullable
import org.jetbrains.kotlin.ir.types.typeOrFail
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
import org.jetbrains.kotlin.name.CallableId
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.name.SpecialNames
import remex.compiler.Remex
import remex.compiler.Remex.Client.Service.ClientEntryRegistrars
import remex.compiler.fir.service.ClientServiceDeclarationExtension
import remex.compiler.fir.service.ClientServiceNames
import remex.compiler.fir.service.ServiceNames

/**
 * Implements what ClientServiceDeclarationExtension declares.
 * The generated API sources read the Invocable and Catchable properties of each Stub.
 */
internal class ClientServiceIrGenerator(private val pluginContext: IrPluginContext) {

    private val irBuiltIns = pluginContext.irBuiltIns

    private val stubs = mutableListOf<IrClass>()

    fun generate(generated: List<IrDeclaration>) {
        val declarations = generated.filter { it.isGenerated }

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
        val service = clientService.implementedService() ?: return
        val parameters = stub.primaryConstructor!!.parameters.filter { it.kind == Regular }
        val [instance, registrars] = parameters

        val registration = Registration(
            service = service,
            signatures = ClientServiceNames.signatures(clientService.classId!!),
            finder = finder
        )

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

            stub.initializeProperty(property) { field ->
                builder(field.symbol).registerFunction(field, registrars, function, registration)
            }
        }

        service.faults.forEachIndexed { index, fault ->
            val property = ClientServiceNames.property(fault.name, index.toString())

            stub.initializeProperty(property) { field ->
                builder(field.symbol).registerFault(field, stub, registrars, fault, service, finder)
            }
        }
    }

    // registrars.functions.register(receiver, name, signature, suspend, input, output), with the
    // types of the Invocable<Input, Import, Export, Output> that the stub declares.
    private fun IrBuilderWithScope.registerFunction(
        field: IrField,
        registrars: IrValueParameter,
        function: IrServiceFunction,
        registration: Registration
    ): IrExpression {
        val functionsRegistrar = registrar(registrars, ClientEntryRegistrars.functions)
        val finder = registration.finder
        val typeArguments = (field.type as IrSimpleType).arguments.map { it.typeOrFail }
        val [_, import, export, _] = typeArguments
        val signatures = registration.signatures
        val name = function.name
        val key = function.key

        val adapters = listOf(
            adapter(import, ClientServiceNames.signatureInput(signatures, name, key), registration),
            adapter(export, ClientServiceNames.signatureOutput(signatures, name, key), registration)
        )

        val register = functionsRegistrar.type.classOrFail.owner.functions.single { candidate ->
            candidate.name == Remex.Client.FunctionRegistrar.register
        }

        val receiver = function.receiver?.name?.asString()
        val declared = function.declared
        val signature = declared.signature(function.receiver, name, registration.service, finder)

        return irCall(register.symbol, field.type, typeArguments.size).apply {
            typeArguments.forEachIndexed { index, type ->
                this.typeArguments[index] = type
            }

            arguments[0] = functionsRegistrar
            arguments[1] = receiver?.let { irString(it) } ?: irNull()
            arguments[2] = irString(name.asString())
            arguments[3] = irLong(signature)
            arguments[4] = irBoolean(declared.function.isSuspend || declared.flowElement != null)

            adapters.forEachIndexed { index, adapter ->
                arguments[5 + index] = adapter
            }
        }
    }

    // registrars.functions.registerGeneric(receiver, name, signature, suspend), for a function with
    // type parameters, whose adapters each call makes from those of its type arguments.
    private fun IrBuilderWithScope.registerGeneric(
        registrars: IrValueParameter,
        function: IrServiceFunction,
        service: IrService,
        finder: DeclarationFinder
    ): IrExpression {
        val functionsRegistrar = registrar(registrars, ClientEntryRegistrars.functions)
        val owner = functionsRegistrar.type.classOrFail.owner
        val name = Remex.Client.FunctionRegistrar.registerGeneric
        val register = owner.functions.single { it.name == name }
        val declared = function.declared
        val signature = declared.signature(function.receiver, function.name, service, finder)

        return irCall(register.symbol).apply {
            arguments[0] = functionsRegistrar
            arguments[1] = function.receiver?.name?.asString()?.let(::irString) ?: irNull()
            arguments[2] = irString(function.name.asString())
            arguments[3] = irLong(signature)
            arguments[4] = irBoolean(declared.function.isSuspend || declared.flowElement != null)
        }
    }

    // registrars.faults.register(name, signature, Model::class, Parent::class, Model,
    // reconstructor, matcher). An abstract fault is never sent either way, so registerAbstract
    // takes neither an adapter, a reconstruction nor a matcher.
    private fun IrBuilderWithScope.registerFault(
        field: IrField,
        stub: IrClass,
        registrars: IrValueParameter,
        fault: IrServiceFault,
        service: IrService,
        finder: DeclarationFinder
    ): IrExpression {
        val model = fault.model
        val export = model.twin(finder)

        val companion = model.companionObject()!!
        val faultsRegistrar = registrar(registrars, ClientEntryRegistrars.faults)

        val name = if (fault.abstract) {
            Remex.Client.Fault.FaultRegistrar.registerAbstract
        } else {
            Remex.Client.Fault.FaultRegistrar.register
        }

        val register = faultsRegistrar.type.classOrFail.owner.functions.single { it.name == name }

        return irCall(register.symbol, field.type, 2).apply {
            typeArguments[0] = model.defaultType
            typeArguments[1] = export.defaultType
            arguments[0] = faultsRegistrar
            arguments[1] = irString(fault.name.asString())
            arguments[2] = irLong(Signature(service).fault(fault.name.asString(), model))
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
        val reconstructor = finder.findClass(Remex.Client.Fault.reconstructor)!!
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

            buildBody(pluginContext) {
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
        ) { [parameter] ->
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

        constructor.buildBody(pluginContext) {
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
        val isCreate = function.name == Remex.Client.Service.ClientStubFactory.create

        if (parent is IrClass && isCreate) {
            create(function, parent)
        }
    }

    // override fun create(service, registrars): Stub {
    //     registrars.composites.register(key, name, Mapper)
    //     registrars.cases.register(key, listOf(keys))
    //     registrars.models.register(key, name, listOf(keys))
    //     return Stub(service, registrars)
    // }
    private fun create(function: IrSimpleFunction, companion: IrClass) {
        val stub = stubs.single { it.parentAsClass == companion.parentAsClass }
        val [service, registrars] = function.parameters.filter { it.kind == Regular }
        val finder = pluginContext.finderForSource(function.file)
        val declared = companion.parentAsClass.implementedService()

        function.buildBody(pluginContext) {
            declared?.composites?.keys?.forEach { type ->
                +registerComposite(registrars, type, declared)
            }

            val layouts = declared?.layouts(finder)

            layouts?.cases?.forEach { +registerCases(registrars, it, finder) }
            layouts?.models?.forEach { +registerModel(registrars, it, finder) }

            val created = irCallConstructor(stub.primaryConstructor!!.symbol, emptyList()).apply {
                arguments[0] = irGet(service)
                arguments[1] = irGet(registrars)
            }

            +irReturn(created)
        }
    }

    // registrars.composites.register(key, Mapper), so programs ask the server for its text.
    private fun IrBuilderWithScope.registerComposite(
        registrars: IrValueParameter,
        type: IrClass,
        service: IrService
    ): IrExpression {
        val composites = registrar(registrars, ClientEntryRegistrars.composites)
        val owner = composites.type.classOrFail.owner
        val name = Remex.Client.CompositeRegistrar.register
        val register = owner.functions.single { it.name == name }
        val mapper = service.composites.getValue(type)

        return irCall(register.symbol).apply {
            arguments[0] = composites
            arguments[1] = irLong(Signature(service).composite(type))
            arguments[2] = irString(type.relativeName)
            arguments[3] = irGetObjectValue(mapper.defaultType, mapper.symbol)
        }
    }

    // registrars.cases.register(key, listOf(keys)), the cases of an enum or a sealed hierarchy in
    // the order of their positions, which the server matches with its own.
    private fun IrBuilderWithScope.registerCases(
        registrars: IrValueParameter,
        cases: IrLayout,
        finder: DeclarationFinder
    ): IrExpression {
        val registrar = registrar(registrars, ClientEntryRegistrars.cases)
        val owner = registrar.type.classOrFail.owner
        val register = owner.functions.single { it.name == Remex.Client.CaseRegistrar.register }
        val keys = cases.entries.map { irLong(it.key) }

        return irCall(register.symbol).apply {
            arguments[0] = registrar
            arguments[1] = irLong(cases.key)
            arguments[2] = irList(irBuiltIns.longType, keys, finder)
        }
    }

    // registrars.models.register(key, name, listOf(keys)), the fields of a model in the order of
    // its primary constructor, which the server matches with its own.
    private fun IrBuilderWithScope.registerModel(
        registrars: IrValueParameter,
        model: IrLayout,
        finder: DeclarationFinder
    ): IrExpression {
        val registrar = registrar(registrars, ClientEntryRegistrars.models)
        val owner = registrar.type.classOrFail.owner
        val register = owner.functions.single { it.name == Remex.Client.ModelRegistrar.register }
        val keys = model.entries.map { irLong(it.key) }

        return irCall(register.symbol).apply {
            arguments[0] = registrar
            arguments[1] = irLong(model.key)
            arguments[2] = irString(model.name)
            arguments[3] = irList(irBuiltIns.longType, keys, finder)
        }
    }

    // The FIR-declared Stub property, initialized here and read through a default getter.
    private fun IrClass.initializeProperty(name: Name, initializer: (IrField) -> IrExpression) {
        val property = properties.single { it.name == name }
        val field = property.backingField!!
        val getter = property.getter!!

        field.initializer = builder(field.symbol).irExprBody(initializer(field))

        getter.buildBody(pluginContext) {
            +irReturn(irGetField(irGet(getter.dispatchReceiverParameter!!), field))
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Adapters
    ///////////////////////////////////////////////////////////////////////////

    // What registering the functions of a client service reads: its service, and the signatures
    // object that its generated API declares.
    private class Registration(
        val service: IrService,
        val signatures: ClassId,
        val finder: DeclarationFinder
    ) {

        val adapters: IrClass? = finder.findClass(signatures)?.owner
        val references = ReferenceAdapters(finder)
    }

    // The adapter that the signatures object holds for the arguments or the value of a function.
    // Without one, the function takes or gives one plain value, whose adapter its [reference]
    // type tells: UnitAdapter for nothing, BuiltinAdapters.Int for a builtin,
    // ResourceAdapter.of<Type>() for a resource, the companion of a model.
    private fun IrBuilderWithScope.adapter(
        reference: IrType,
        signature: CallableId,
        registration: Registration
    ): IrExpression {
        val adapters = registration.adapters
        val property = adapters?.properties?.firstOrNull { it.name == signature.callableName }
        val getter = property?.getter
        val finder = registration.finder

        if (getter != null) {
            return irCall(getter.symbol).apply { arguments[0] = irGetObject(adapters.symbol) }
        }

        if (reference.isUnit()) {
            return irGetObject(finder.findClass(Remex.Adapter.unitAdapter)!!)
        }

        val plain = registration.references.of(reference) ?: error(
            "No adapter ${signature.callableName} in ${signature.classId}. " +
                    "The generated API of the client service is missing or out of date."
        )

        return irAdapter(plain, finder)
    }

    // The twin of a model, its Reference.
    private fun IrClass.twin(finder: DeclarationFinder): IrClass =
        finder.findClass(classId!!.createNestedClassId(Remex.Adapter.referenceName))!!.owner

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
