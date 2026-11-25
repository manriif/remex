package shuttle.compiler.ir

import org.jetbrains.kotlin.backend.common.extensions.DeclarationFinder
import org.jetbrains.kotlin.ir.IrBuiltIns
import org.jetbrains.kotlin.ir.declarations.IrClass
import org.jetbrains.kotlin.ir.declarations.IrParameterKind.ExtensionReceiver
import org.jetbrains.kotlin.ir.declarations.IrParameterKind.Regular
import org.jetbrains.kotlin.ir.declarations.IrSimpleFunction
import org.jetbrains.kotlin.ir.declarations.IrProperty
import org.jetbrains.kotlin.ir.expressions.IrClassReference
import org.jetbrains.kotlin.ir.expressions.IrConst
import org.jetbrains.kotlin.ir.expressions.IrConstructorCall
import org.jetbrains.kotlin.ir.expressions.IrExpression
import org.jetbrains.kotlin.ir.expressions.IrVararg
import org.jetbrains.kotlin.ir.symbols.IrTypeParameterSymbol
import org.jetbrains.kotlin.ir.types.IrSimpleType
import org.jetbrains.kotlin.ir.types.IrType
import org.jetbrains.kotlin.ir.types.isUnit
import org.jetbrains.kotlin.ir.types.makeNullable
import org.jetbrains.kotlin.ir.types.typeWith
import org.jetbrains.kotlin.ir.types.classOrFail
import org.jetbrains.kotlin.ir.types.classOrNull
import org.jetbrains.kotlin.ir.types.isMarkedNullable
import org.jetbrains.kotlin.ir.types.typeOrNull
import org.jetbrains.kotlin.ir.util.classId
import org.jetbrains.kotlin.ir.util.defaultType
import org.jetbrains.kotlin.ir.util.functions
import org.jetbrains.kotlin.ir.util.getAnnotation
import org.jetbrains.kotlin.ir.util.hasAnnotation
import org.jetbrains.kotlin.ir.util.isFunction
import org.jetbrains.kotlin.ir.util.isSuspendFunction
import org.jetbrains.kotlin.ir.util.parentAsClass
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.name.StandardClassIds
import shuttle.compiler.fir.service.isStandard
import shuttle.compiler.KotlinPrimitiveArrays
import shuttle.compiler.Kotlinx
import shuttle.compiler.Shuttle
import shuttle.compiler.fir.service.ClientServiceNames
import shuttle.compiler.fir.service.ServiceNames
import shuttle.compiler.fir.service.faultName

// The @Service of a client service, read from IR. Unit inputs and outputs are null.
// An extension or a property has the type it is called on as receiver.
// The object receiver crosses nothing, the server function is called on it.
// A function declared in the service body keeps its declaration. Its input or output may be a
// model synthesized for it, found only by a client service, and a wrapped output gives the value
// it wraps.
internal class IrServiceFunction(
    val receiver: IrClass?,
    val name: Name,
    val input: IrClass?,
    val output: IrClass?,
    val objectReceiver: IrClass?,
    val declared: IrDeclaredFunction,
    val wrapsOutput: Boolean,
    val key: String
)

// A function or property of the service body, or a member of one of its markers, by its declared
// types. Its inputs are named like the fields of its synthesized input: the receiver unless it is
// an object, then the parameters. A flow function returns no output, its elements cross through a
// collector its input takes last. The server implements a property as one.
// A defaulted parameter left out takes the default its generated function computes from the
// earlier inputs that function takes. Its trailing function-typed parameters take the lambdas of
// programs, which cross no wire and come after the inputs.
internal class IrDeclaredFunction(
    val function: IrSimpleFunction,
    val inputReceiver: Boolean,
    val inputs: List<Pair<Name, IrType>>,
    val lambdas: List<IrType>,
    val output: IrType?,
    val flowElement: IrType?,
    val property: Boolean,
    val setter: Boolean,
    val defaults: Map<Name, IrSimpleFunction>
) {

    // The inputs as they cross the wire, the collector of a flow last.
    fun wireInputs(service: IrService, finder: DeclarationFinder): List<Pair<Name, IrType>> {
        val collector = flowElement?.let { element ->
            val type = finder.findClass(Kotlinx.Coroutines.Flow.flowCollector)!!
                .typeWith(element.wire(service, finder))

            ServiceNames.collector to type
        }

        return inputs.map { (name, type) -> name to type.wire(service, finder) } +
                listOfNotNull(collector)
    }

    fun wireOutput(service: IrService, finder: DeclarationFinder): IrType? =
        output?.wire(service, finder)

    // The lambdas by the wire types of their values and results.
    fun wireLambdas(service: IrService, finder: DeclarationFinder): List<IrType> =
        lambdas.map { it.wire(service, finder) }

    // The key of a function in its service, by its receiver, its name and its wire types. A
    // defaulted input is marked, it travels behind a presence. The lambdas follow the inputs.
    fun signature(
        receiver: IrClass?,
        name: Name,
        service: IrService,
        finder: DeclarationFinder
    ): Long {
        val inputs = wireInputs(service, finder).map { (field, type) ->
            type to (field in defaults)
        } + wireLambdas(service, finder).map { it to false }

        val qualified = receiver?.let { "${it.name}.$name" } ?: name.asString()
        val output = wireOutput(service, finder)

        return Signature(service.composites).function(qualified, inputs, output)
    }
}

// A fault model, its parent fault, and whether it is an abstract group.
internal class IrServiceFault(
    val name: Name,
    val model: IrClass,
    val parent: IrClass?,
    val abstract: Boolean
)

// The resources and composites, by type with their mapper object, include the dependencies'.
internal class IrService(
    val id: String,
    val functions: List<IrServiceFunction>,
    val faults: List<IrServiceFault>,
    val resources: List<IrClass>,
    val handles: List<IrClass>,
    val composites: Map<IrClass, IrClass>
)

// The service a class declares, for the code generated in its own module.
internal fun IrClass.declaredService(): IrService? = service()

// Every service may use the stdlib composites, every environment holds the stdlib service.
internal fun DeclarationFinder.stdlibComposites(): Map<IrClass, IrClass> =
    findClass(Shuttle.Stdlib.service)?.owner?.service()?.composites.orEmpty()

// The matcher of a fault in a client or server service, from the Faults interface of the service.
// A service implements it itself or through an interface it implements.
internal fun IrClass.matcher(name: Name, irBuiltIns: IrBuiltIns): IrSimpleFunction =
    functions.single { candidate ->
        val parameters = candidate.parameters.filter { it.kind == Regular }

        candidate.name == name &&
                parameters.singleOrNull()?.type?.classOrNull == irBuiltIns.throwableClass
    }

// The reconstruction of a fault, which takes its model and its cause, from the same interface.
internal fun IrClass.reconstruction(name: Name): IrSimpleFunction = functions.single { candidate ->
    candidate.name == name && candidate.parameters.count { it.kind == Regular } == 2
}

// The service a client or server service names in its annotation. A client service finds the
// models synthesized for the functions of the service body with the finder.
internal fun IrClass.implementedService(finder: DeclarationFinder? = null): IrService? {
    val annotation = getAnnotation(Shuttle.Annotation.ServerService.classId.asSingleFqName())
        ?: getAnnotation(Shuttle.Annotation.ClientService.classId.asSingleFqName())
        ?: return null

    val signatures = classId?.let(ClientServiceNames::signatures)
    val service = annotation.type(Shuttle.Annotation.ServerService.service)

    return service?.service(signatures = signatures, finder = finder)
}

// The resources are those of the service and of the services it depends on.
// A dependency cycle stops at the service seen first.
private fun IrClass.service(
    visited: Set<IrClass> = emptySet(),
    signatures: ClassId? = null,
    finder: DeclarationFinder? = null
): IrService? {
    val annotation = getAnnotation(Shuttle.Annotation.Service.classId.asSingleFqName())
        ?: return null

    val ownResources = annotation.classes(Shuttle.Annotation.Service.resources)
    val ownHandles = annotation.classes(Shuttle.Annotation.Service.handles)
    val dependencies = annotation.classes(Shuttle.Annotation.Service.dependencies)

    val compositeEntries = annotation.annotations(Shuttle.Annotation.Service.composites)

    val ownComposites = compositeEntries.mapNotNull { composite ->
        val type = composite.type(Shuttle.Annotation.Composite.type) ?: return@mapNotNull null
        val mapper = composite.type(Shuttle.Annotation.Composite.mapper) ?: return@mapNotNull null

        type to mapper
    }.toMap()

    val dependencyServices = dependencies.filter { it !in visited }.mapNotNull { dependency ->
        dependency.service(visited + this)
    }

    val resources = ownResources + dependencyServices.flatMap { it.resources }
    val handles = ownHandles + dependencyServices.flatMap { it.handles }

    val composites = dependencyServices.fold(ownComposites) { all, service ->
        all + service.composites
    }

    val synthesized = SynthesizedModels(signatures, finder)
    val functions = declaredFunctions(ownResources + ownHandles, synthesized)

    val faults = annotation.classes(Shuttle.Annotation.Service.faults).map { model ->
        IrServiceFault(
            name = faultName(model.name),
            model = model,
            parent = model.faultParent(),
            abstract = model.modality == ABSTRACT || model.modality == SEALED
        )
    }

    return IrService(
        id = annotation.string(Shuttle.Annotation.Service.id),
        functions = functions,
        faults = faults,
        resources = resources,
        handles = handles,
        composites = composites
    )
}

// The concrete types a server service binds resource and handle markers to, its dependencies'
// included. A dependency cycle stops at the server service seen first.
internal fun IrClass.bindings(visited: Set<IrClass> = emptySet()): Map<IrClass, IrClass> {
    val annotation = getAnnotation(Shuttle.Annotation.ServerService.classId.asSingleFqName())
        ?: return emptyMap()

    val resources = annotation.annotations(Shuttle.Annotation.ServerService.resources).mapNotNull {
        val resource = it.type(Shuttle.Annotation.ResourceBinding.resource)
        val type = it.type(Shuttle.Annotation.ResourceBinding.type)

        if (resource == null || type == null) null else resource to type
    }

    val handles = annotation.annotations(Shuttle.Annotation.ServerService.handles).mapNotNull {
        val handle = it.type(Shuttle.Annotation.HandleBinding.handle)
        val type = it.type(Shuttle.Annotation.HandleBinding.type)

        if (handle == null || type == null) null else handle to type
    }

    val dependencies = annotation.classes(Shuttle.Annotation.ServerService.dependencies)
    val own = (resources + handles).toMap()

    return dependencies.filter { it !in visited }.fold(own) { all, dependency ->
        dependency.bindings(visited + this) + all
    }
}

// The functions and properties of the service body, in declaration order, then the members of
// its resource and handle markers, read like the FIR description reads them. An input that is
// not a single plain type crosses as a synthesized model, and so does an output that is not.
private fun IrClass.declaredFunctions(
    markers: List<IrClass>,
    synthesized: SynthesizedModels
): List<IrServiceFunction> {
    val members = members(memberOf = null) + markers
        .filter { it.classId?.isStandard != true }
        .flatMap { it.members(memberOf = it) }

    val defaults = declarations.filterIsInstance<IrClass>().firstOrNull {
        it.classId == classId?.let(ServiceNames::defaults)
    }

    return members.map { it.serviceFunction(synthesized, defaults) }
}

// An abstract function, or the getter of an abstract property, then the setter of a var, with
// the marker it is a member of. A member extension of a marker is not read, nor an inline
// function, which never crosses.
private class DeclaredMember(
    val name: Name,
    val function: IrSimpleFunction,
    val memberOf: IrClass?,
    val property: Boolean,
    val setter: Boolean = false
)

private fun IrClass.members(memberOf: IrClass?): List<DeclaredMember> =
    declarations.flatMap { declaration ->
        val members = when (declaration) {
            is IrSimpleFunction -> {
                listOf(DeclaredMember(declaration.name, declaration, memberOf, property = false))
            }

            is IrProperty -> listOfNotNull(
                declaration.getter?.let { getter ->
                    DeclaredMember(declaration.name, getter, memberOf, property = true)
                },
                declaration.setter?.takeIf { declaration.isVar }?.let { setter ->
                    DeclaredMember(declaration.name, setter, memberOf, true, setter = true)
                }
            )

            else -> emptyList()
        }

        members.filter { member ->
            val function = member.function
            val abstract = function.modality == ABSTRACT && !function.isFakeOverride
            val extension = function.parameters.any { it.kind == ExtensionReceiver }
            val inline = function.hasAnnotation(Shuttle.Annotation.Inline.classId.asSingleFqName())

            val memberExtension = memberOf != null && extension

            abstract && !inline && !memberExtension
        }
    }

// What tells it apart from its overloads, as the FIR description computes it from the declaration.
private val DeclaredMember.key: String
    get() {
        val extension = function.parameters.firstOrNull { it.kind == ExtensionReceiver }
        val receiverType = memberOf?.defaultType ?: extension?.type
        val regular = function.parameters.filter { it.kind == Regular }

        val prefix = when {
            setter -> "set "
            property -> "val "
            else -> ""
        }

        val receiver = receiverType?.let { "${it.canonical}." }.orEmpty()
        val types = regular.joinToString(",", "(", ")") { it.type.canonical }

        return ServiceNames.key("$prefix$receiver$name$types")
    }

// The type as written, like kotlin/collections/List<kotlin/Int>?. A type parameter is written as
// the marker the FIR description reads it as.
private val IrType.canonical: String
    get() {
        val type = this as IrSimpleType

        if (type.classifier is IrTypeParameterSymbol) {
            val nullable = if (type.isMarkedNullable()) "?" else ""
            return Shuttle.Annotation.TypeParameter.classId.asString() + nullable
        }

        val arguments = type.arguments.takeIf { it.isNotEmpty() }
            ?.joinToString(",", "<", ">") { it.typeOrNull!!.canonical }
            .orEmpty()

        val nullable = if (type.isMarkedNullable()) "?" else ""
        return type.classOrFail.owner.classId!!.asString() + arguments + nullable
    }

private fun DeclaredMember.serviceFunction(
    synthesized: SynthesizedModels,
    defaults: IrClass?
): IrServiceFunction {
    val extension = function.parameters.firstOrNull { it.kind == ExtensionReceiver }
    val parameters = function.parameters.filter { it.kind == Regular }
    val callback = Shuttle.Annotation.ClientCallback.classId.asSingleFqName()

    // A callback of the client is an input, never a lambda.
    val lambdas = parameters.takeLastWhile { it.type.isLambda && !it.hasAnnotation(callback) }
    val regular = parameters.dropLast(lambdas.size)
    val receiverType = memberOf?.defaultType ?: extension?.type
    val written = receiverType?.classOrFail?.owner
    val objectReceiver = written?.takeIf { it.kind == OBJECT }
    val composite = objectReceiver?.takeIf { it.isCompanion }?.parentAsClass
    val returnType = function.returnType
    val flow = !returnType.isMarkedNullable() && returnType.classOrNull?.owner?.classId == Flow
    val inputTypes = listOfNotNull(receiverType) + regular.map { it.type }

    val plainInput = !flow && regular.none { it.defaultValue != null } &&
            inputTypes.all { it.isPlain() && it.classOrNull?.owner?.isModel() != true } &&
            regular.size <= 1 &&
            (written == null || regular.isEmpty() || objectReceiver != null)

    val plainOutput = flow || returnType.isPlain()

    // A plain input or output of a type parameter has no class: a generic function registers no
    // adapter of its own, each call makes them.
    val input = if (plainInput) {
        val plain = regular.singleOrNull()?.type ?: receiverType
        plain?.classOrNull?.owner?.takeIf { it.kind != OBJECT }
    } else {
        synthesized.input(name, key)
    }

    val output = when {
        flow -> null
        plainOutput -> returnType.classOrNull?.owner?.takeIf { it.classId != StandardClassIds.Unit }
        else -> synthesized.output(name, key)
    }

    val receiverInput = receiverType?.takeIf { objectReceiver == null }

    val defaultFunctions = regular.filter { it.defaultValue != null }.associate { parameter ->
        val defaultName = ServiceNames.default(name, key, parameter.name)
        val default = defaults?.functions?.firstOrNull { it.name == defaultName }

        parameter.name to (default ?: error("No default function $defaultName for $name"))
    }

    val declared = IrDeclaredFunction(
        function = function,
        inputReceiver = receiverInput != null,
        inputs = listOfNotNull(receiverInput?.let { ServiceNames.receiver to it }) +
                regular.map { (if (setter) ServiceNames.value else it.name) to it.type },
        lambdas = lambdas.map { it.type },
        output = returnType.takeIf { !flow && !it.isUnit() },
        flowElement = (returnType as IrSimpleType).arguments.singleOrNull()?.typeOrNull
            ?.takeIf { flow },
        property = property,
        setter = setter,
        defaults = defaultFunctions
    )

    return IrServiceFunction(
        receiver = composite ?: written,
        name = name,
        input = input,
        output = output,
        objectReceiver = objectReceiver,
        declared = declared,
        wrapsOutput = !plainOutput,
        key = key
    )
}

// A sealed output is one leaf of its case, a field of the synthesized model. A primitive array
// crosses as the list of its elements, like a generic type.
private fun IrType.isPlain(): Boolean =
    this is IrSimpleType && !isMarkedNullable() && arguments.isEmpty() &&
            classOrNull?.owner?.isSealedModel != true &&
            classOrNull?.owner?.classId !in KotlinPrimitiveArrays

private val Flow = Kotlinx.Coroutines.Flow.flow

// A function type, suspend or not, which a trailing parameter takes a lambda with.
internal val IrType.isLambda: Boolean
    get() = isFunction() || isSuspendFunction()

// The models a client service synthesizes, named by function and key.
private class SynthesizedModels(
    private val signatures: ClassId?,
    private val finder: DeclarationFinder?
) {

    fun input(name: Name, key: String): IrClass? =
        find { ClientServiceNames.signatureInput(it, name, key) }

    fun output(name: Name, key: String): IrClass? =
        find { ClientServiceNames.signatureOutput(it, name, key) }

    private fun find(model: (ClassId) -> ClassId): IrClass? {
        val signatures = signatures ?: return null
        return finder?.findClass(model(signatures))?.owner
    }
}

// The type as it crosses the wire, a resource or handle marker held through its handle. A type
// parameter of a generic function stays itself, its values crossing as they are.
internal fun IrType.wire(service: IrService, finder: DeclarationFinder): IrType {
    val type = this as IrSimpleType

    if (type.classifier is IrTypeParameterSymbol) {
        return type
    }

    val owner = type.classOrFail.owner

    val handle = when (owner) {
        in service.resources -> Shuttle.Resource.handle
        in service.handles -> Shuttle.Handle.serverHandle
        else -> null
    }

    val wired = if (handle != null) {
        finder.findClass(handle)!!.typeWith(owner.defaultType)
    } else {
        owner.symbol.typeWith(type.arguments.map { it.typeOrNull!!.wire(service, finder) })
    }

    return if (type.isMarkedNullable()) wired.makeNullable() else wired
}

private fun IrClass.isModel(): Boolean = listOf(
    Shuttle.Annotation.FunctionInput.classId,
    Shuttle.Annotation.FunctionOutput.classId,
    Shuttle.Annotation.FunctionTransfer.classId
).any { hasAnnotation(it.asSingleFqName()) }

private fun IrConstructorCall.argument(name: Name): IrExpression? {
    val index = symbol.owner.parameters.indexOfFirst { it.name == name }
    return arguments.getOrNull(index)
}

private fun IrConstructorCall.annotations(name: Name): List<IrConstructorCall> =
    (argument(name) as? IrVararg)?.elements?.filterIsInstance<IrConstructorCall>().orEmpty()

private fun IrConstructorCall.classes(name: Name): List<IrClass> =
    (argument(name) as? IrVararg)?.elements.orEmpty().map { element ->
        (element as IrClassReference).classType.classOrFail.owner
    }

// The superclass of a fault, when it is a fault too.
internal fun IrClass.faultParent(): IrClass? =
    superTypes.firstNotNullOfOrNull { type ->
        type.classOrNull?.owner?.takeIf { superclass ->
            superclass.kind == CLASS &&
                    superclass.hasAnnotation(Shuttle.Annotation.Fault.classId.asSingleFqName())
        }
    }

private fun IrConstructorCall.string(name: Name): String =
    (argument(name) as IrConst).value as String

// The class of a class literal argument, or null for Unit and an omitted argument.
private fun IrConstructorCall.type(name: Name): IrClass? {
    val reference = (argument(name) as IrClassReference?) ?: return null
    val owner = reference.classType.classOrFail.owner

    return owner.takeIf { it.classId != StandardClassIds.Unit }
}
