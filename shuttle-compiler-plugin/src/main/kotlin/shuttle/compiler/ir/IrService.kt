package shuttle.compiler.ir

import org.jetbrains.kotlin.backend.common.extensions.DeclarationFinder
import org.jetbrains.kotlin.ir.IrBuiltIns
import org.jetbrains.kotlin.ir.declarations.IrClass
import org.jetbrains.kotlin.ir.declarations.IrParameterKind.Regular
import org.jetbrains.kotlin.ir.declarations.IrSimpleFunction
import org.jetbrains.kotlin.ir.expressions.IrClassReference
import org.jetbrains.kotlin.ir.expressions.IrConst
import org.jetbrains.kotlin.ir.expressions.IrConstructorCall
import org.jetbrains.kotlin.ir.expressions.IrExpression
import org.jetbrains.kotlin.ir.expressions.IrVararg
import org.jetbrains.kotlin.ir.types.IrSimpleType
import org.jetbrains.kotlin.ir.types.classOrFail
import org.jetbrains.kotlin.ir.types.classOrNull
import org.jetbrains.kotlin.ir.types.typeOrNull
import org.jetbrains.kotlin.ir.util.classId
import org.jetbrains.kotlin.ir.util.companionObject
import org.jetbrains.kotlin.ir.util.functions
import org.jetbrains.kotlin.ir.util.getAnnotation
import org.jetbrains.kotlin.ir.util.hasAnnotation
import org.jetbrains.kotlin.ir.util.primaryConstructor
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.name.StandardClassIds
import shuttle.compiler.Shuttle
import shuttle.compiler.fir.service.faultName

// The @Service of a client service, read from IR. Unit inputs and outputs are null.
// An extension or a property has the type it is called on as receiver.
// The object receiver crosses nothing, the server function is called on it.
internal class IrServiceFunction(
    val receiver: IrClass?,
    val name: Name,
    val input: IrClass?,
    val output: IrClass?,
    val objectReceiver: IrClass?
)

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

// Every service may use the core composites, every environment holds the core service.
internal fun DeclarationFinder.coreComposites(): Map<IrClass, IrClass> =
    findClass(Shuttle.Service.core)?.owner?.service()?.composites.orEmpty()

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

// The service a client or server service names in its annotation.
internal fun IrClass.implementedService(): IrService? {
    val annotation = getAnnotation(Shuttle.Annotation.ServerService.classId.asSingleFqName())
        ?: getAnnotation(Shuttle.Annotation.ClientService.classId.asSingleFqName())
        ?: return null

    return annotation.type(Shuttle.Annotation.ServerService.service)?.service()
}

// The resources are those of the service and of the services it depends on.
// A dependency cycle stops at the service seen first.
private fun IrClass.service(visited: Set<IrClass> = emptySet()): IrService? {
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

    val serviceFunctions = annotation.annotations(Shuttle.Annotation.Service.functions)
        .map { it.function(receiver = null) }

    // An extension is called on the object it names, on its input, or on the first field of its
    // input model.
    val extensions = annotation.annotations(Shuttle.Annotation.Service.extensions).map {
        val named = it.type(Shuttle.Annotation.Function.receiver)
        it.function(named ?: it.type(Shuttle.Annotation.Function.input)?.leading())
    }

    val properties = annotation.annotations(Shuttle.Annotation.Service.properties).map {
        it.function(
            receiver = it.type(Shuttle.Annotation.Property.receiver),
            name = Shuttle.Annotation.Property.name,
            input = Shuttle.Annotation.Property.receiver,
            output = Shuttle.Annotation.Property.output
        )
    }

    // Factories have their composite as receiver, and are called on its companion.
    val factories = compositeEntries.flatMap { composite ->
        val receiver = composite.type(Shuttle.Annotation.Composite.type)

        composite.annotations(Shuttle.Annotation.Composite.factories).map {
            it.function(receiver, objectReceiver = receiver?.companionObject())
        }
    }

    val functions = buildList {
        addAll(serviceFunctions)
        addAll(extensions)
        addAll(properties)
        addAll(factories)
    }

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

// The input itself, or the class of the first field of an input model.
// A resource handle field stands for its marker.
private fun IrClass.leading(): IrClass {
    val model = Shuttle.Annotation.FunctionInput.classId.asSingleFqName()
    val transfer = Shuttle.Annotation.FunctionTransfer.classId.asSingleFqName()

    if (!hasAnnotation(model) && !hasAnnotation(transfer)) {
        return this
    }

    val first = primaryConstructor?.parameters?.firstOrNull()?.type as? IrSimpleType ?: return this
    val owner = first.classOrFail.owner

    if (owner.classId == Shuttle.Resource.handle) {
        return first.arguments.single().typeOrNull!!.classOrFail.owner
    }

    return owner
}

// An object input, like Clock.System, crosses nothing. It is only the receiver.
private fun IrConstructorCall.function(
    receiver: IrClass?,
    name: Name = Shuttle.Annotation.Function.name,
    input: Name = Shuttle.Annotation.Function.input,
    output: Name = Shuttle.Annotation.Function.output,
    objectReceiver: IrClass? = receiver?.takeIf { it.kind == OBJECT }
): IrServiceFunction = IrServiceFunction(
    receiver = receiver,
    name = Name.identifier(string(name)),
    input = type(input)?.takeIf { it.kind != OBJECT },
    output = type(output),
    objectReceiver = objectReceiver
)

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
