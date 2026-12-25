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
package remex.compiler.fir.service

import org.jetbrains.kotlin.KtSourceElement
import org.jetbrains.kotlin.descriptors.ClassKind
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.caches.getValue
import org.jetbrains.kotlin.fir.declarations.DirectDeclarationsAccess
import org.jetbrains.kotlin.fir.declarations.FirClassLikeDeclaration
import org.jetbrains.kotlin.fir.declarations.FirFile
import org.jetbrains.kotlin.fir.declarations.hasAnnotation
import org.jetbrains.kotlin.fir.declarations.toAnnotationClassIdSafe
import org.jetbrains.kotlin.fir.expressions.FirAnnotation
import org.jetbrains.kotlin.fir.expressions.FirCall
import org.jetbrains.kotlin.fir.expressions.FirCollectionLiteral
import org.jetbrains.kotlin.fir.expressions.FirExpression
import org.jetbrains.kotlin.fir.expressions.FirGetClassCall
import org.jetbrains.kotlin.fir.expressions.FirNamedArgumentExpression
import org.jetbrains.kotlin.fir.expressions.FirQualifiedAccessExpression
import org.jetbrains.kotlin.fir.expressions.FirResolvedQualifier
import org.jetbrains.kotlin.fir.expressions.FirVarargArgumentsExpression
import org.jetbrains.kotlin.fir.expressions.impl.FirResolvedArgumentList
import org.jetbrains.kotlin.fir.extensions.FirSupertypeGenerationExtension.TypeResolveService
import org.jetbrains.kotlin.fir.extensions.predicateBasedProvider
import org.jetbrains.kotlin.fir.references.FirNamedReference
import org.jetbrains.kotlin.fir.resolve.fullyExpandedType
import org.jetbrains.kotlin.fir.resolve.providers.symbolProvider
import org.jetbrains.kotlin.fir.symbols.impl.FirClassLikeSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirClassSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirEnumEntrySymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirRegularClassSymbol
import org.jetbrains.kotlin.fir.types.ConeClassLikeType
import org.jetbrains.kotlin.fir.types.ConeKotlinType
import org.jetbrains.kotlin.fir.types.FirUserTypeRef
import org.jetbrains.kotlin.fir.types.classId
import org.jetbrains.kotlin.fir.types.constructClassLikeType
import org.jetbrains.kotlin.fir.types.type
import org.jetbrains.kotlin.name.CallableId
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.name.StandardClassIds
import org.jetbrains.kotlin.types.Variance.INVARIANT
import remex.compiler.KotlinBuiltins
import remex.compiler.KotlinPrimitiveArrays
import remex.compiler.Remex
import remex.compiler.fir.classIdIn
import remex.compiler.fir.classLiteral
import remex.compiler.fir.declaringFile
import remex.compiler.fir.faultParent
import remex.compiler.fir.heldFields
import remex.compiler.fir.isAbstractModel
import remex.compiler.fir.isCompanion
import remex.compiler.fir.isSealedCase
import remex.compiler.fir.isSealedModel
import remex.compiler.fir.namedClassId
import remex.compiler.fir.resolveIn
import remex.compiler.fir.sealedObjectRoot
import remex.compiler.fir.sealedObjects
import remex.compiler.Remex.Annotation.Composite as CompositeAnnotation
import remex.compiler.Remex.Annotation.HandleBinding as HandleBindingAnnotation
import remex.compiler.Remex.Annotation.ResourceBinding as ResourceBindingAnnotation
import remex.compiler.Remex.Annotation.ServerService as ServerServiceAnnotation
import remex.compiler.Remex.Annotation.Service as ServiceAnnotation

///////////////////////////////////////////////////////////////////////////
// Types
///////////////////////////////////////////////////////////////////////////

/**
 * What a function takes: nothing, one plain value, or its arguments.
 */
internal sealed interface ServiceInput

/**
 * What a function gives: nothing, one plain value, or a value of any other type.
 */
internal sealed interface ServiceOutput

/**
 * What a function takes when that is not one plain value: its receiver, unless it is an object,
 * its parameters but the lambdas, then the collector of a flow. Each crosses by itself, through
 * the adapter of its type.
 *
 * @property fields the wire type of each, by its name
 * @property defaults the default of each defaulted parameter, which its generated function
 * computes
 * @property written the type of each as declared, where a type parameter keeps its name
 */
internal class ServiceArguments(
    val fields: List<Pair<Name, ConeClassLikeType>>,
    val defaults: Map<Name, ServiceDefault>,
    val written: List<Pair<Name, SignatureType>>
) : ServiceInput

/**
 * A result that is no single plain type, like a list, a nullable value or a sealed one, which
 * crosses through the adapter of its wire [type].
 */
internal data class ServiceValue(val type: ConeClassLikeType) : ServiceOutput

/**
 * How one plain value is passed: nothing, a builtin, a model with its twin, a resource the server
 * keeps, or a composite crossing as its transfer.
 */
internal sealed interface ServiceType : ServiceInput, ServiceOutput {

    data object None : ServiceType

    data class Builtin(val value: ClassId, val reference: ClassId) : ServiceType

    /**
     * A model, which a program holds as its twin.
     */
    data class Model(val model: ClassId) : ServiceType {

        val twin: ClassId
            get() = model.createNestedClassId(Remex.Adapter.referenceName)
    }

    /**
     * The client holds a handle, the server the resource itself.
     */
    data class Resource(val type: ClassId) : ServiceType

    /**
     * An object the server owns. Only programs hold it, it never leaves the server.
     */
    data class Handle(val type: ClassId) : ServiceType

    /**
     * A value of a type parameter of a generic function, of any type the call gives it. The server
     * holds it without knowing its type.
     */
    data class Generic(val parameter: Name) : ServiceType

    /**
     * Both sides hold the value itself, its mapper turns it into a transfer and back. The mapper
     * of a sealed hierarchy of objects maps its root, which a subtype crosses as.
     */
    data class Composite(
        val type: ClassId,
        val mapper: ClassId,
        val mapped: ClassId = type
    ) : ServiceType

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    companion object {

        private val Builtins = KotlinBuiltins.indices.associate { index ->
            val value = KotlinBuiltins[index]
            value to Builtin(value, Remex.Reference.builtins[index])
        }

        fun of(
            classId: ClassId,
            resources: List<ClassId>,
            handles: List<ClassId>,
            composites: Map<ClassId, ClassId>,
            session: FirSession
        ): ServiceType = when (classId) {
            StandardClassIds.Unit -> None
            in resources -> Resource(classId)
            in handles -> Handle(classId)
            in composites -> Composite(classId, composites.getValue(classId))

            else -> Builtins[classId]
                ?: ancestor(classId, composites, session)
                ?: automatic(classId, session)
                ?: Model(classId)
        }

        // A subtype of a composite crosses through the mapper of its closest one.
        private fun ancestor(
            classId: ClassId,
            composites: Map<ClassId, ClassId>,
            session: FirSession
        ): Composite? = session.ancestorMapper(classId, composites)?.let { Composite(classId, it) }

        // An enum or a sealed hierarchy of objects no composite maps crosses as a position.
        private fun automatic(classId: ClassId, session: FirSession): Composite? =
            session.automaticMapper(classId)?.let { mapper ->
                Composite(classId, mapper, session.automaticMapped(classId, mapper))
            }
    }
}

///////////////////////////////////////////////////////////////////////////
// Description
///////////////////////////////////////////////////////////////////////////

/**
 * A function of the service, or of the type that receives it.
 * A factory has its composite as receiver, though its input does not start with it.
 * The object receiver crosses nothing: an object like Clock.System, or a composite's companion
 * for a factory. The server takes it as its first parameter, like any receiver.
 * The function keeps its signature as declared, from which the server function is made.
 */
internal class ServiceFunction(
    val receiver: ClassId?,
    val name: Name,
    val input: ServiceInput,
    val output: ServiceOutput,
    val suspend: Boolean,
    val kind: FunctionKind,
    val operator: Boolean,
    val flow: Boolean,
    val objectReceiver: ClassId?,
    val signature: SignatureFunction
) {

    val key: String
        get() = signature.key

    val source: KtSourceElement?
        get() = signature.source

    val marker: ClassId?
        get() = signature.marker
}

/**
 * The function computing the default of a parameter, generated in the Defaults object of the
 * service, and the earlier inputs it reads. Those holding a resource or handle are not read,
 * neither side has them as declared. It is generic in the type parameters of its function that
 * its types hold, in declaration order.
 */
internal class ServiceDefault(
    val parameter: Name,
    val function: CallableId,
    val parameters: List<Name>,
    val typeParameters: List<Name>
)

/**
 * How programs call a function. An extension is called on its input, or on the first of its
 * arguments. A property is read on its input. A factory is called on its composite's companion
 * and creates it.
 */
internal sealed interface FunctionKind {

    data object Regular : FunctionKind

    data object Extension : FunctionKind

    data object Property : FunctionKind

    data object Factory : FunctionKind
}

/**
 * A fault model, its parent fault, and whether it is an abstract group.
 */
internal class ServiceFault(
    val name: Name,
    val model: ClassId,
    val parent: ClassId?,
    val abstract: Boolean
) {

    // Programs only catch an abstract fault, they also create a concrete one.
    fun catchable(): ClassId =
        if (abstract) Remex.Client.Fault.catchable else Remex.Client.Fault.concreteCatchable
}

/**
 * The resources, handles and composites, by type with their mapper, are those of the service and
 * of the services it depends on. The declared ones are the service's own.
 */
internal class ServiceDescription(
    val functions: List<ServiceFunction>,
    val inlines: List<ServiceInline>,
    val faults: List<ServiceFault>,
    val resources: List<ClassId>,
    val declaredResources: List<ClassId>,
    val handles: List<ClassId>,
    val declaredHandles: List<ClassId>,
    val composites: Map<ClassId, ClassId>,
    val declaredComposites: Map<ClassId, ClassId>,
    val dependencies: List<ClassId>
)

/**
 * The id of the service a client or server service names in its annotation, read as written.
 */
internal fun FirClassSymbol<*>.implementedServiceId(session: FirSession): ClassId? {
    val annotations = listOf(
        Remex.Annotation.ServerService.classId,
        Remex.Annotation.ClientService.classId
    )

    return annotations.firstNotNullOfOrNull { annotation ->
        annotationClasses(
            annotation = annotation,
            argument = Remex.Annotation.ServerService.service,
            position = 0,
            session = session
        ).singleOrNull()
    }
}

/**
 * The Faults interface of the service a client or server service names, in the supertype phase.
 */
internal fun TypeResolveService.faults(
    declaration: FirClassLikeDeclaration,
    annotation: ClassId,
    session: FirSession
): ConeKotlinType? {
    val service = classLiteral(
        declaration = declaration,
        annotation = annotation,
        argument = Remex.Annotation.ServerService.service,
        position = 0,
        session = session
    )

    return service?.classId?.let { ServiceNames.faults(it).constructClassLikeType() }
}

/**
 * The service a client or server service names in its annotation.
 */
internal fun FirClassSymbol<*>.serviceSymbol(session: FirSession): FirClassLikeSymbol<*>? {
    val service = implementedServiceId(session) ?: return null

    return session.symbolProvider.getClassLikeSymbolByClassId(service)
        ?.takeIf { it.hasAnnotation(ServiceAnnotation.classId, session) }
}

internal fun FirClassSymbol<*>.implementedService(session: FirSession): ServiceDescription? =
    serviceSymbol(session)?.serviceDescription(session)

/**
 * The names of the implemented service, readable before its annotation arguments are resolved.
 */
internal fun FirClassSymbol<*>.implementedServiceNames(session: FirSession): ServiceNames? =
    serviceSymbol(session)?.serviceNames(session)

internal fun FirClassLikeSymbol<*>.serviceNames(session: FirSession): ServiceNames? =
    session.serviceCache.names.getValue(this)

internal fun FirClassLikeSymbol<*>.readServiceNames(session: FirSession): ServiceNames? {
    val service = annotation(ServiceAnnotation.classId, session) ?: return null
    val file = declaringFile()

    val resources = service.elements(ServiceAnnotation.resources, position = 4)
    val handles = service.elements(ServiceAnnotation.handles, position = 5)
    val markers = (resources + handles).mapNotNull { it.classIdIn(file) }

    val signatures = signatureFunctions(session, markers)
    val functions = signatures.map { it.name to it.key }

    val members = signatures.groupBy { it.marker }.mapValues { [_, declared] ->
        declared.mapTo(mutableSetOf()) { it.name }
    }

    val faults = service.elements(ServiceAnnotation.faults, position = 1)
        .mapNotNull { it.className() }
        .map(::faultName)

    return ServiceNames(functions, faults, markers, members)
}

internal fun FirClassLikeSymbol<*>.serviceDescription(session: FirSession): ServiceDescription? =
    session.serviceCache.descriptions.getValue(this)

/**
 * Annotations are read as written, their class literals resolved in the file declaring them.
 * Resolving their arguments would break the IDE, which resolves declarations lazily.
 * A dependency cycle stops at the service seen first.
 */
internal fun FirClassLikeSymbol<*>.readServiceDescription(
    session: FirSession,
    visited: Set<ClassId> = emptySet()
): ServiceDescription? {
    val service = annotation(ServiceAnnotation.classId, session) ?: return null
    val file = declaringFile()

    val dependencies = service.elements(ServiceAnnotation.dependencies, position = 2)
        .mapNotNull { it.classIdIn(file) }

    val ownResources = service.elements(ServiceAnnotation.resources, position = 4)
        .mapNotNull { it.classIdIn(file) }

    val ownHandles = service.elements(ServiceAnnotation.handles, position = 5)
        .mapNotNull { it.classIdIn(file) }

    val ownComposites = service.elements(ServiceAnnotation.composites, position = 3)
        .mapNotNull { it.classPair(CompositeAnnotation.type, CompositeAnnotation.mapper, file) }
        .toMap()

    val dependencyDescriptions = dependencies.filter { it !in visited }.mapNotNull { dependency ->
        val symbol = session.symbolProvider.getClassLikeSymbolByClassId(dependency)
        symbol?.readServiceDescription(session, visited + classId)
    }

    // Every service may use the stdlib composites, every environment holds the stdlib service.
    val stdlibComposites = if (classId == Remex.Stdlib.service) {
        emptyMap()
    } else {
        session.stdlibComposites()
    }

    val resources = ownResources + dependencyDescriptions.flatMap { it.resources }
    val handles = ownHandles + dependencyDescriptions.flatMap { it.handles }

    val serviceComposites = dependencyDescriptions.fold(ownComposites) { all, description ->
        all + description.composites
    }

    val composites = stdlibComposites + serviceComposites
    val types = ServiceTypes(session, resources, handles, composites)

    val inlines = signatureInlines().map { it.serviceInline(types) }

    val faults = service.elements(ServiceAnnotation.faults, position = 1)
        .mapNotNull { it.serviceFault(session, file) }

    val markers = ownResources + ownHandles
    val functions = signatureFunctions(session, markers).map { it.serviceFunction(types, classId) }

    return ServiceDescription(
        functions = functions,
        inlines = inlines,
        faults = faults,
        resources = resources,
        declaredResources = ownResources,
        handles = handles,
        declaredHandles = ownHandles,
        composites = composites,
        declaredComposites = ownComposites,
        dependencies = dependencies
    )
}

///////////////////////////////////////////////////////////////////////////
// Resource bindings
///////////////////////////////////////////////////////////////////////////

/**
 * The concrete types a server service binds resource markers to, its dependencies' included.
 * A dependency cycle stops at the server service seen first.
 */
internal fun FirClassLikeSymbol<*>.resourceBindings(session: FirSession): Map<ClassId, ClassId> =
    bindings(
        session = session,
        visited = emptySet(),
        argument = ServerServiceAnnotation.resources,
        position = 2,
        marker = ResourceBindingAnnotation.resource,
        type = ResourceBindingAnnotation.type
    )

/**
 * The concrete types a server service binds handle markers to, its dependencies' included.
 */
internal fun FirClassLikeSymbol<*>.handleBindings(session: FirSession): Map<ClassId, ClassId> =
    bindings(
        session = session,
        visited = emptySet(),
        argument = ServerServiceAnnotation.handles,
        position = 3,
        marker = HandleBindingAnnotation.handle,
        type = HandleBindingAnnotation.type
    )

private fun FirClassLikeSymbol<*>.bindings(
    session: FirSession,
    visited: Set<ClassId>,
    argument: Name,
    position: Int,
    marker: Name,
    type: Name
): Map<ClassId, ClassId> {
    val serverService = annotation(ServerServiceAnnotation.classId, session) ?: return emptyMap()
    val file = declaringFile()

    val own = serverService.elements(argument, position)
        .mapNotNull { it.classPair(marker, type, file) }
        .toMap()

    val dependencies = annotationClasses(
        annotation = ServerServiceAnnotation.classId,
        argument = ServerServiceAnnotation.dependencies,
        position = 1,
        session = session
    )

    return dependencies.filter { it !in visited }.fold(own) { all, dependency ->
        val symbol = session.symbolProvider.getClassLikeSymbolByClassId(dependency)
        val bound = symbol?.bindings(session, visited + classId, argument, position, marker, type)

        bound.orEmpty() + all
    }
}

///////////////////////////////////////////////////////////////////////////
// Dependencies
///////////////////////////////////////////////////////////////////////////

/**
 * The classes of an annotation argument of a declaration, which may come from another file.
 */
internal fun FirClassLikeSymbol<*>.annotationClasses(
    annotation: ClassId,
    argument: Name,
    position: Int,
    session: FirSession,
    vararg: Boolean = false
): List<ClassId> {
    val file = declaringFile()
    val entries = annotationEntries(annotation, argument, position, session, vararg)

    return entries.mapNotNull { it.classIdIn(file) }
}

/**
 * The expressions of an annotation argument, as written, like each class literal of an array.
 * A vararg argument is several arguments as written.
 */
internal fun FirClassLikeSymbol<*>.annotationEntries(
    annotation: ClassId,
    argument: Name,
    position: Int,
    session: FirSession,
    vararg: Boolean = false
): List<FirExpression> {
    val call = annotation(annotation, session) ?: return emptyList()
    val unresolved = call.argumentMapping.mapping.isEmpty()

    if (vararg && unresolved) {
        val arguments = (call as? FirCall)?.argumentList?.arguments.orEmpty()
        val written = arguments.drop(position).filter { it !is FirNamedArgumentExpression }

        if (written.isNotEmpty()) {
            return written
        }
    }

    return when (val value = call.rawArgument(argument, position)) {
        null -> emptyList()
        is FirCollectionLiteral -> value.argumentList.arguments
        is FirVarargArgumentsExpression -> value.arguments
        else -> listOf(value)
    }
}

/**
 * The client or server services an environment lists, then those they depend on, each once.
 */
internal fun FirSession.withDependencies(
    listed: List<ClassId>,
    annotation: ClassId
): List<ClassId> {
    val services = linkedSetOf<ClassId>()
    val pending = ArrayDeque(listed)

    while (pending.isNotEmpty()) {
        val classId = pending.removeFirst()

        if (!services.add(classId)) {
            continue
        }

        val symbol = symbolProvider.getClassLikeSymbolByClassId(classId) ?: continue
        pending += symbol.annotationClasses(
            annotation = annotation,
            argument = ImplementationDependencies,
            position = 1,
            session = this
        )
    }

    return services.toList()
}

// The dependencies argument, the same in @ClientService and @ServerService.
private val ImplementationDependencies = Remex.Annotation.ClientService.dependencies

///////////////////////////////////////////////////////////////////////////
// Functions
///////////////////////////////////////////////////////////////////////////

// Reads the types of functions with the resources and composites the service sees.
// An object, like Clock.System, crosses nothing. It is only a receiver. Unit receives nothing.
private class ServiceTypes(
    val session: FirSession,
    val resources: List<ClassId>,
    val handles: List<ClassId>,
    val composites: Map<ClassId, ClassId>
) {

    fun of(classId: ClassId): ServiceType = if (isObject(classId)) {
        None
    } else {
        ServiceType.of(classId, resources, handles, composites, session)
    }

    // A type parameter of a generic function stands for any type.
    fun of(type: SignatureType): ServiceType =
        type.parameter?.let(ServiceType::Generic) ?: of(type.classId)

    fun isObject(classId: ClassId): Boolean {
        val symbol = session.symbolProvider.getClassLikeSymbolByClassId(classId)
        val kind = (symbol as? FirRegularClassSymbol)?.classKind

        return kind == ClassKind.OBJECT && classId != StandardClassIds.Unit
    }

    fun isCompanion(classId: ClassId): Boolean {
        val symbol = session.symbolProvider.getClassLikeSymbolByClassId(classId)
        return (symbol as? FirRegularClassSymbol)?.isCompanion == true
    }

    // A class marked @Model that a signature names. A case is passed as its sealed class.
    fun isDeclaredModel(classId: ClassId): Boolean {
        val symbol = session.symbolProvider.getClassLikeSymbolByClassId(classId)

        return symbol is FirClassSymbol<*> && session.isModel(classId) &&
                !symbol.isSealedCase(session)
    }
}

// A function or property of the service body. An extension takes its receiver as input, unless
// it is called on an object, which crosses nothing. A factory is called on the companion of the
// composite it creates. An input that is not one plain value crosses as arguments, an output
// that is no single plain type as a value. A flow function emits into the collector its input
// ends with, and outputs nothing.
private fun SignatureFunction.serviceFunction(
    types: ServiceTypes,
    service: ClassId
): ServiceFunction {
    val session = types.session

    fun SignatureType.wire() = wire(types.resources, types.handles)

    val arguments = if (isPlainInput(session)) {
        null
    } else {
        val fields = inputFields(session)

        val defaults = fields.filter { it.first in defaulted }.associate { [parameter, type] ->
            val earlier = fields.takeWhile { it.first != parameter }
                .filter { !it.second.holdsMarker(types.resources + types.handles) }

            val function = CallableId(
                ServiceNames.defaults(service),
                ServiceNames.default(name, key, parameter)
            )

            val held = heldTypeParameters(earlier.map { it.second } + type)
            parameter to ServiceDefault(parameter, function, earlier.map { it.first }, held)
        }

        ServiceArguments(
            fields = fields.map { [name, type] -> name to type.wire() },
            defaults = defaults,
            written = fields
        )
    }

    // A sealed output is one leaf of its case, which crosses through its companion.
    val outputSymbol = session.symbolProvider.getClassLikeSymbolByClassId(output.classId)
    val sealedOutput = (outputSymbol as? FirClassSymbol<*>)?.isSealedModel(session) == true

    val written = receiver?.classId
    val objectReceiver = written?.takeIf(types::isObject)

    val composite = objectReceiver?.takeIf { types.isCompanion(it) }?.outerClassId
        ?.takeIf { it in types.composites }

    val receiver = composite ?: written
    val plainInput = values.singleOrNull()?.second ?: this.receiver

    val input = arguments ?: plainInput?.let(types::of) ?: ServiceType.None

    val output = when {
        flow -> ServiceType.None
        isPlainOutput && !sealedOutput -> types.of(output)
        else -> ServiceValue(output.wire())
    }

    // The setter of a property without receiver takes the value like a regular function.
    val kind: FunctionKind = when {
        setter && receiver == null -> Regular
        property -> Property
        composite != null -> Factory
        receiver != null -> Extension
        else -> Regular
    }

    return ServiceFunction(
        receiver = receiver,
        name = name,
        input = input,
        output = output,
        suspend = suspend || flow,
        kind = kind,
        operator = operator,
        flow = flow,
        objectReceiver = objectReceiver,
        signature = this
    )
}

// The type parameters of the function the types hold, in declaration order.
private fun SignatureFunction.heldTypeParameters(types: List<SignatureType>): List<Name> {
    fun SignatureType.held(): List<Name> =
        listOfNotNull(parameter) + arguments.flatMap { it.held() }

    val held = types.flatMap { it.held() }.toSet()
    return typeParameters.map { it.name }.filter { it in held }
}

// An inline function of the service body. Its lambdas must come last, like Kotlin's trailing
// lambdas. A defaulted lambda is a nullable one, null when the program leaves it out.
private fun SignatureFunction.serviceInline(types: ServiceTypes): ServiceInline {
    // The trailing lambdas by their function type, a vararg of them by the type of its elements.
    val lambdaParameters = buildList {
        for ([name, type] in parameters.asReversed()) {
            val lambda = if (name == vararg) type.varargElement else type

            if (lambda == null || !lambda.isFunction) {
                break
            }

            add(0, name to lambda)
        }
    }

    val valueParameters = parameters.dropLast(lambdaParameters.size)
    val inputs = listOfNotNull(receiver?.let { ServiceNames.receiver to it }) + valueParameters

    val values = inputs.mapAll { [name, type] ->
        val element = if (name == vararg) {
            type.varargElement?.let { it.inlineType(types) ?: return@mapAll null }
        } else {
            null
        }

        type.takeIf { !it.isFunction }?.inlineType(types)?.let { inline ->
            InlineValue(name, inline, defaulted = name in defaulted, vararg = element)
        }
    }

    val lambdas = lambdaParameters.map { [name, type] ->
        ServiceLambda(
            name = name,
            values = type.arguments.dropLast(1).mapAll { it.inlineType(types) },
            output = type.arguments.last().inlineType(types),
            crossinline = name in crossinline || name == vararg,
            nullable = type.nullable,
            vararg = name == vararg
        )
    }

    // A Number bound is the reference of a number of that type, like NumberReference<N>.
    val inlineTypeParameters = typeParameters.mapAll { parameter ->
        val bounds = parameter.bounds.mapAll { bound ->
            if (bound.classId == StandardClassIds.Number) {
                val self = InlineType.Parameter(parameter.name, false)
                val argument = InlineArgument.Typed(self, INVARIANT)

                InlineType.Container(Remex.Reference.number, listOf(argument), nullable = false)
            } else {
                bound.inlineType(types)
            }
        }

        bounds?.let { InlineTypeParameter(parameter.name, it) }
    }

    return ServiceInline(
        name = name,
        typeParameters = inlineTypeParameters,
        values = values,
        output = output.inlineType(types),
        lambdas = lambdas,
        extension = receiver != null,
        member = member ?: name,
        ignorable = ignorable,
        infix = infix,
        key = key,
        source = source
    )
}

// The reference programs hold for a type, null when it has none.
private fun SignatureType.inlineType(types: ServiceTypes): InlineType? {
    parameter?.let { return InlineType.Parameter(it, nullable) }

    if (classId == StandardClassIds.Unit) {
        return InlineType.Unit.takeIf { !nullable }
    }

    // Whatever it is compared with, like Comparable<R>, programs order the value by its type.
    if (classId == StandardClassIds.Comparable) {
        return InlineType.Comparable(nullable)
    }

    // A variance the reference already declares is left out, it would be redundant.
    InlineContainers[classId]?.let { reference ->
        val symbol = types.session.symbolProvider.getClassLikeSymbolByClassId(reference)
        val declared = (symbol as? FirRegularClassSymbol)?.typeParameterSymbols.orEmpty()

        val inlineArguments = arguments.withIndex().toList().mapAll { [index, argument] ->
            val redundant = declared.getOrNull(index)?.variance == argument.variance
            val variance = if (redundant) INVARIANT else argument.variance

            when {
                argument.star -> InlineArgument.Star
                else -> argument.inlineType(types)?.let { InlineArgument.Typed(it, variance) }
            }
        }

        return inlineArguments?.let { InlineType.Container(reference, it, nullable) }
    }

    // A primitive array is an array of references, like Array<Int>.
    KotlinPrimitiveArrays[classId]?.let { element ->
        val builtin = SignatureType(element, nullable = false, emptyList()).inlineType(types)
        val argument = InlineArgument.Typed(builtin ?: return null, INVARIANT)

        return InlineType.Container(Remex.Reference.array, listOf(argument), nullable)
    }

    if (arguments.isNotEmpty() || isFunction) {
        return null
    }

    return when (val type = types.of(classId)) {
        is Builtin, is ServiceType.Composite, is ServiceType.Resource, is ServiceType.Handle -> {
            InlineType.Value(type, nullable)
        }

        is ServiceType.Model -> {
            InlineType.Model(classId.constructClassLikeType(isMarkedNullable = nullable))
                .takeIf { types.isDeclaredModel(classId) }
        }

        None, is ServiceType.Generic -> null
    }
}

private val SignatureType.isFunction: Boolean
    get() = classId.packageFqName == StandardClassIds.BASE_KOTLIN_PACKAGE &&
            classId.shortClassName.asString().startsWith("Function")

// The modality is read raw, the fault may not have its status resolved yet.
private fun FirExpression.serviceFault(
    session: FirSession,
    file: FirFile?
): ServiceFault? {
    val model = classIdIn(file) ?: return null
    val symbol = session.symbolProvider.getClassLikeSymbolByClassId(model) as? FirClassSymbol<*>

    return ServiceFault(
        name = faultName(model.shortClassName),
        model = model,
        parent = symbol?.faultParent(session)?.classId,
        abstract = symbol?.isAbstractModel == true
    )
}

/**
 * A fault is named after its class, like `paymentRefused` for PaymentRefused.
 * A leading acronym is lowered like Kotlin does, `sqLiteException` for SQLiteException.
 */
internal fun faultName(className: Name): Name {
    val name = className.asString()
    val capitals = name.takeWhile(Char::isUpperCase).length

    // The last capital of an acronym starts the next word.
    val lowered = if (capitals > 1 && capitals < name.length) capitals - 1 else capitals

    return Name.identifier(name.take(lowered).lowercase() + name.drop(lowered))
}

// The class name of a class literal, readable before the literal is resolved.
private fun FirExpression.className(): Name? {
    val argument = (this as? FirGetClassCall)?.argument ?: return null

    return when (argument) {
        is FirResolvedQualifier -> argument.namedClassId?.shortClassName
        is FirQualifiedAccessExpression -> (argument.calleeReference as? FirNamedReference)?.name
        else -> classIdIn(file = null)?.shortClassName
    }
}

/**
 * The annotation as written. Remex's annotations resolve with the compiler required ones, so
 * reading them never resolves a declaration further than an early phase allows.
 */
internal fun FirClassLikeSymbol<*>.annotation(
    classId: ClassId,
    session: FirSession
): FirAnnotation? = resolvedCompilerAnnotationsWithClassIds.firstOrNull { annotation ->
    annotation.classIdOn(this, session) == classId
}

// The class of an annotation. The IDE may leave an annotation unresolved at this phase.
// Its written name is then resolved through the imports of the declaring file.
private fun FirAnnotation.classIdOn(
    declaration: FirClassLikeSymbol<*>,
    session: FirSession
): ClassId? {
    toAnnotationClassIdSafe(session)?.let { return it }

    val names = (annotationTypeRef as? FirUserTypeRef)?.qualifier?.map { it.name }
        ?: return null

    val file = declaration.declaringFile() ?: return null
    return names.resolveIn(file)
}

/**
 * An argument of an annotation by its name, or by its position while a source annotation is not
 * resolved yet. Once resolved, only the mapping tells the arguments apart, their positions no
 * longer match.
 */
internal fun FirExpression.rawArgument(name: Name, position: Int): FirExpression? {
    if (this is FirAnnotation && argumentMapping.mapping.isNotEmpty()) {
        return argumentMapping.mapping[name]
    }

    val argumentList = (this as? FirCall)?.argumentList ?: return null

    if (argumentList is FirResolvedArgumentList) {
        val argument = argumentList.mapping.entries.firstOrNull { it.value.name == name }?.key
        return (argument as? FirNamedArgumentExpression)?.expression ?: argument
    }

    val arguments = argumentList.arguments

    arguments.firstNotNullOfOrNull { argument ->
        (argument as? FirNamedArgumentExpression)?.takeIf { it.name == name }?.expression
    }?.let { return it }

    // An argument without a name stands at the place of its parameter: Kotlin lets a named one
    // come before it only at its own place.
    return arguments.getOrNull(position)?.takeIf { it !is FirNamedArgumentExpression }
}

internal fun FirExpression.elements(name: Name, position: Int): List<FirExpression> =
    (rawArgument(name, position) as? FirCollectionLiteral)?.argumentList?.arguments.orEmpty()

/**
 * A class literal argument, resolved in the scope of the file declaring the annotation.
 */
internal fun FirExpression.classLiteral(
    name: Name,
    position: Int,
    file: FirFile?
): ClassId? = rawArgument(name, position)?.classIdIn(file)

/**
 * The two class literals of an entry of an annotation array, like the marker and the type of a
 * binding. Null when one of them cannot be read.
 */
internal fun FirExpression.classPair(
    first: Name,
    second: Name,
    file: FirFile?
): Pair<ClassId, ClassId>? {
    val one = classLiteral(first, position = 0, file) ?: return null
    val other = classLiteral(second, position = 1, file) ?: return null

    return one to other
}

internal fun ClassId.type(vararg arguments: ConeClassLikeType): ConeClassLikeType =
    constructClassLikeType(arrayOf(*arguments))

/**
 * The Kotlin type of a function input or output. The client holds a resource by its handle.
 */
internal fun ServiceType.value(): ConeClassLikeType = when (this) {
    None -> StandardClassIds.Unit.type()
    is ServiceType.Generic -> error("A generic function has no invocable of its own")
    is Builtin -> value.type()
    is Model -> model.type()
    is Resource -> Remex.Handle.resourceHandle.type(type.type())
    is Handle -> Remex.Handle.serverHandle.type(type.type())
    is Composite -> type.type()
}

///////////////////////////////////////////////////////////////////////////
// Composites
///////////////////////////////////////////////////////////////////////////

// The composites a module sees, by type with their mapper: those of the services it declares,
// implements or lists in an environment, of the services they depend on, and of the stdlib service.
// Twins have no service of their own, so this is how they tell a composite field.
private fun FirSession.visibleComposites(): Map<ClassId, ClassId> =
    serviceCache.composites.getValue()

internal fun FirSession.readVisibleComposites(): Map<ClassId, ClassId> {
    val declared = predicateBasedProvider.getSymbolsByPredicate(ServiceAnnotation.predicate)
        .filterIsInstance<FirClassLikeSymbol<*>>()
        .map { it.classId }

    // Each side: its implementation annotation, and the environments listing implementations.
    val sides = listOf(
        Triple(
            Remex.Annotation.ClientService.predicate,
            Remex.Annotation.ClientService.classId,
            Remex.Annotation.ClientEnvironment.predicate to
                    Remex.Annotation.ClientEnvironment.classId
        ),
        Triple(
            Remex.Annotation.ServerService.predicate,
            Remex.Annotation.ServerService.classId,
            Remex.Annotation.ServerEnvironment.predicate to
                    Remex.Annotation.ServerEnvironment.classId
        )
    )

    val implemented = sides.flatMap { [predicate, annotation, environments] ->
        val [environmentPredicate, environment] = environments

        val declaredImplementations = predicateBasedProvider.getSymbolsByPredicate(predicate)
            .filterIsInstance<FirClassLikeSymbol<*>>()
            .map { it.classId }

        val listedImplementations = predicateBasedProvider
            .getSymbolsByPredicate(environmentPredicate)
            .filterIsInstance<FirClassLikeSymbol<*>>()
            .flatMap { symbol ->
                symbol.annotationClasses(
                    annotation = environment,
                    argument = Remex.Annotation.ClientEnvironment.services,
                    position = 0,
                    session = this,
                    vararg = true
                )
            }

        val implementing = declaredImplementations + listedImplementations

        withDependencies(implementing, annotation).flatMap { implementation ->
            val symbol = symbolProvider.getClassLikeSymbolByClassId(implementation)

            symbol?.annotationClasses(
                annotation = annotation,
                argument = Remex.Annotation.ClientService.service,
                position = 0,
                session = this
            ).orEmpty()
        }
    }

    val services = buildList {
        addAll(declared)
        addAll(implemented)
        add(Remex.Stdlib.service)
    }.distinct()

    return services.fold(emptyMap()) { all, service ->
        val symbol = symbolProvider.getClassLikeSymbolByClassId(service)
        all + symbol?.serviceDescription(this)?.composites.orEmpty()
    }
}

/**
 * The mapper of a composite the module sees, the one of its closest declared supertype, or the
 * automatic mapper of an enum or of a sealed hierarchy of objects no composite maps.
 */
internal fun FirSession.compositeMapper(classId: ClassId): ClassId? =
    declaredMapper(classId) ?: automaticMapper(classId)

/**
 * The mapper of a composite the module sees, or the one of its closest declared supertype.
 */
internal fun FirSession.declaredMapper(classId: ClassId): ClassId? {
    val composites = visibleComposites()
    return composites[classId] ?: ancestorMapper(classId, composites)
}

/**
 * The composites of the stdlib, which every service may use.
 */
internal fun FirSession.stdlibComposites(): Map<ClassId, ClassId> {
    val stdlib = symbolProvider.getClassLikeSymbolByClassId(Remex.Stdlib.service)
    return stdlib?.serviceDescription(this)?.declaredComposites.orEmpty()
}

/**
 * Whether a callback of the client crosses a value of [classId] through [mapper]. Its adapter is
 * built with the model holding it, which no service owns, so it knows only the composites of the
 * stdlib and the automatic mappers of an enum or of a sealed hierarchy of objects.
 */
internal fun FirSession.mapsInCallbacks(classId: ClassId, mapper: ClassId?): Boolean {
    val stdlib = stdlibComposites()
    val known = stdlib[classId] ?: ancestorMapper(classId, stdlib) ?: automaticMapper(classId)

    return mapper != null && mapper == known
}

/**
 * The mapper of the closest supertype mapped by a composite, so a subtype crosses like it, as
 * Kotlin passes a subtype where its supertype is expected. Two composites at the same distance
 * leave it unmapped. A builtin is never mapped through a supertype.
 */
internal fun FirSession.ancestorMapper(
    classId: ClassId,
    composites: Map<ClassId, ClassId>
): ClassId? {
    if (classId in KotlinBuiltins) {
        return null
    }

    val visited = mutableSetOf(classId)
    var level = directSupertypes(classId)

    while (level.isNotEmpty()) {
        val mappers = level.mapNotNull { composites[it] }.distinct()

        if (mappers.isNotEmpty()) {
            return mappers.singleOrNull()
        }

        level = level.filter(visited::add).flatMap(::directSupertypes)
    }

    return null
}

private fun FirSession.directSupertypes(classId: ClassId): List<ClassId> {
    val symbol = symbolProvider.getClassLikeSymbolByClassId(classId) as? FirClassSymbol<*>
    return symbol?.resolvedSuperTypes.orEmpty().mapNotNull { it.classId }
}

/**
 * EnumMapper for an enum, SealedObjectMapper for a sealed hierarchy of objects. Remex builds
 * both from the type, so they are generic.
 */
internal fun FirSession.automaticMapper(classId: ClassId): ClassId? = when {
    isEnum(classId) -> Remex.Adapter.EnumMapper.classId
    sealedObjects(classId) != null -> Remex.Adapter.SealedObjectMapper.classId
    else -> null
}

/**
 * The type an automatic mapper maps: the enum itself, or the root of a sealed hierarchy of
 * objects.
 */
internal fun FirSession.automaticMapped(classId: ClassId, mapper: ClassId): ClassId =
    if (mapper == Remex.Adapter.SealedObjectMapper.classId) sealedObjectRoot(classId) else classId

internal val ClassId.isAutomaticMapper: Boolean
    get() = this == Remex.Adapter.EnumMapper.classId ||
            this == Remex.Adapter.SealedObjectMapper.classId

/**
 * Read from its raw kind, which needs no resolution.
 */
internal fun FirSession.isEnum(classId: ClassId): Boolean {
    val symbol = symbolProvider.getClassLikeSymbolByClassId(classId)
    return (symbol as? FirRegularClassSymbol)?.classKind == ClassKind.ENUM_CLASS
}

/**
 * An enum whose values never exist, since it declares no entry.
 */
@OptIn(DirectDeclarationsAccess::class)
internal fun FirSession.isEnumWithoutEntries(classId: ClassId): Boolean {
    val symbol = symbolProvider.getClassLikeSymbolByClassId(classId) as? FirRegularClassSymbol
    return isEnum(classId) && symbol?.declarationSymbols?.none { it is FirEnumEntrySymbol } == true
}

/**
 * The transfer of a mapper implementing Mapper<Type, Transfer>.
 */
internal fun ClassId.mapperTransfer(session: FirSession): ClassId? {
    val mapper = session.symbolProvider.getClassLikeSymbolByClassId(this) as? FirClassSymbol<*>

    val supertype = mapper?.resolvedSuperTypes?.firstOrNull { supertype ->
        supertype.classId == Remex.Adapter.Mapper.classId
    }

    return supertype?.typeArguments?.getOrNull(1)?.type?.classId
}

///////////////////////////////////////////////////////////////////////////
// Handles
///////////////////////////////////////////////////////////////////////////

/**
 * Whether a value of the type holds a handle, anywhere in its models, sealed cases, collections
 * and maps. Only programs pass it, since it never leaves the server.
 */
internal fun ServiceType.holdsHandle(session: FirSession): Boolean = when (this) {
    is Handle -> true
    is Model -> model.holdsHandle(session, emptySet())
    else -> false
}

private fun ClassId.holdsHandle(session: FirSession, visited: Set<ClassId>): Boolean {
    if (this == Remex.Handle.serverHandle) {
        return true
    }

    if (this in visited) {
        return false
    }

    return heldFields(session).any { parameter ->
        parameter.resolvedReturnType.fullyExpandedType(session).holdsHandle(session, visited + this)
    }
}

internal fun ConeKotlinType.holdsHandle(session: FirSession): Boolean =
    holdsHandle(session, emptySet())

private fun ConeKotlinType.holdsHandle(session: FirSession, visited: Set<ClassId>): Boolean {
    val classId = classId ?: return false
    val arguments = typeArguments.mapNotNull { it.type }

    return classId.holdsHandle(session, visited) ||
            arguments.any { it.fullyExpandedType(session).holdsHandle(session, visited) }
}
