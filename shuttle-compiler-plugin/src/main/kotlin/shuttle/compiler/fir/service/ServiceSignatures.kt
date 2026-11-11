package shuttle.compiler.fir.service

import org.jetbrains.kotlin.descriptors.ClassKind
import org.jetbrains.kotlin.descriptors.Modality
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.declarations.FirFile
import org.jetbrains.kotlin.fir.declarations.hasAnnotation
import org.jetbrains.kotlin.fir.declarations.DirectDeclarationsAccess
import org.jetbrains.kotlin.fir.declarations.FirCallableDeclaration
import org.jetbrains.kotlin.fir.declarations.FirNamedFunction
import org.jetbrains.kotlin.fir.declarations.FirProperty
import org.jetbrains.kotlin.fir.resolve.providers.symbolProvider
import org.jetbrains.kotlin.fir.expressions.FirAnnotation
import org.jetbrains.kotlin.fir.symbols.SymbolInternals
import org.jetbrains.kotlin.fir.symbols.impl.FirClassLikeSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirRegularClassSymbol
import org.jetbrains.kotlin.fir.types.ConeClassLikeType
import org.jetbrains.kotlin.fir.types.ConeKotlinType
import org.jetbrains.kotlin.fir.types.ConeTypeParameterType
import org.jetbrains.kotlin.fir.types.FirFunctionTypeRef
import org.jetbrains.kotlin.fir.types.FirResolvedTypeRef
import org.jetbrains.kotlin.fir.types.FirTypeProjectionWithVariance
import org.jetbrains.kotlin.fir.types.FirTypeRef
import org.jetbrains.kotlin.fir.types.FirUserTypeRef
import org.jetbrains.kotlin.fir.types.classId
import org.jetbrains.kotlin.fir.types.constructClassLikeType
import org.jetbrains.kotlin.fir.types.isMarkedNullable
import org.jetbrains.kotlin.fir.types.type
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.name.StandardClassIds
import shuttle.compiler.Kotlinx
import shuttle.compiler.Shuttle
import shuttle.compiler.fir.declaringFile
import shuttle.compiler.fir.resolveIn

// A function a service declares in its body, read as written. In the IDE, the service may not be
// resolved yet when declarations are generated, so its types are resolved here through the
// imports of its file, like class literals.
// A property has its receiver as only input. A flow function returns a Flow, which the server
// emits into a collector it takes last. An inline function is written by the client service, its
// type parameter read as AnyValue and its lambdas as function types.
internal class SignatureFunction(
    val name: Name,
    val receiver: SignatureType?,
    val parameters: List<Pair<Name, SignatureType>>,
    val output: SignatureType,
    val suspend: Boolean,
    val property: Boolean = false,
    val operator: Boolean = false,
    val inline: Boolean = false,
    val defaulted: Set<Name> = emptySet()
) {

    val flow: Boolean
        get() = output.classId == Kotlinx.Coroutines.Flow.flow && !output.nullable

    // What tells it apart from its overloads, the same on both sides of the plugin.
    val key: String
        get() {
            val property = if (property) "val " else ""
            val receiver = receiver?.let { "${it.canonical}." }.orEmpty()
            val types = parameters.joinToString(",", "(", ")") { it.second.canonical }

            return ServiceNames.key("$property$receiver$name$types")
        }

    // The collector the server emits the elements of a flow into.
    val collector: SignatureType
        get() = SignatureType(Kotlinx.Coroutines.Flow.flowCollector, false, output.arguments)

    // The input crosses like that of an annotated function: no nullable or generic type, at most
    // one parameter, and only an object receiver beside it. Models are passed as models only by
    // annotated functions. Other inputs cross the wire through a synthesized model.
    fun isPlainInput(session: FirSession): Boolean {
        if (flow || defaulted.isNotEmpty()) {
            return false
        }

        val inputs = listOfNotNull(receiver) + parameters.map { it.second }

        if (inputs.any { it.nullable || it.arguments.isNotEmpty() } || parameters.size > 1) {
            return false
        }

        if (inputs.any { session.isModel(it.classId) }) {
            return false
        }

        return receiver == null || parameters.isEmpty() || session.isObject(receiver.classId)
    }

    // The output crosses as it is when it has no nullable or generic type, through a synthesized
    // model wrapping it otherwise.
    val isPlainOutput: Boolean
        get() = !output.nullable && output.arguments.isEmpty()

    // The fields of the synthesized input: the receiver, unless it is an object, the
    // parameters, then the collector of a flow.
    fun inputFields(session: FirSession): List<Pair<Name, SignatureType>> {
        val receiverField = receiver
            ?.takeIf { !session.isObject(it.classId) }
            ?.let { ServiceNames.receiver to it }

        val collectorField = (ServiceNames.collector to collector).takeIf { flow }

        return listOfNotNull(receiverField) + parameters + listOfNotNull(collectorField)
    }
}

// A type with its nullability and its type arguments.
internal class SignatureType(
    val classId: ClassId,
    val nullable: Boolean,
    val arguments: List<SignatureType>
) {

    // The type as written, like kotlin/collections/List<kotlin/Int>?.
    val canonical: String
        get() {
            val arguments = arguments.takeIf { it.isNotEmpty() }
                ?.joinToString(",", "<", ">") { it.canonical }
                .orEmpty()

            return classId.asString() + arguments + if (nullable) "?" else ""
        }

    // Whether a marker is the type or one of its type arguments.
    fun holdsMarker(markers: List<ClassId>): Boolean =
        classId in markers || arguments.any { it.holdsMarker(markers) }

    // The type as it crosses the wire, a resource or handle marker held through its handle.
    fun wire(resources: List<ClassId>, handles: List<ClassId>): ConeClassLikeType {
        val handle = when (classId) {
            in resources -> Shuttle.Resource.handle
            in handles -> Shuttle.Handle.serverHandle
            else -> null
        }

        if (handle != null) {
            val marker = classId.constructClassLikeType()
            return handle.constructClassLikeType(arrayOf(marker), nullable)
        }

        return classId.constructClassLikeType(
            arguments.map { it.wire(resources, handles) }.toTypedArray(),
            nullable
        )
    }

    // The type the server function takes or returns: a marker on top is its bound concrete type,
    // like the parameter of an annotated function, and is held through its handle below.
    fun server(
        bindings: Map<ClassId, ClassId>,
        resources: List<ClassId>,
        handles: List<ClassId>
    ): ConeClassLikeType {
        val bound = bindings[classId] ?: return wire(resources, handles)
        return bound.constructClassLikeType(emptyArray(), nullable)
    }
}

// The abstract functions and properties of the service body, those whose types can be read, in
// declaration order, then the members of its resource and handle markers, called on the marker.
// Only raw parts are read, so the IDE never has to resolve the service first. A source member
// without body is abstract before its status is resolved.
internal fun FirClassLikeSymbol<*>.signatureFunctions(
    session: FirSession,
    markers: List<ClassId>
): List<SignatureFunction> {
    val members = markers.flatMap { marker ->
        val symbol = session.symbolProvider.getClassLikeSymbolByClassId(marker)
        val receiver = SignatureType(marker, nullable = false, arguments = emptyList())

        symbol?.members(receiver).orEmpty()
    }

    return (members(receiver = null) + members).filter { !it.inline }
}

// The inline functions of the service body, in declaration order.
internal fun FirClassLikeSymbol<*>.signatureInlines(): List<SignatureFunction> =
    members(receiver = null).filter { it.inline }

// A member of a marker has the marker as receiver, and no receiver of its own.
@OptIn(SymbolInternals::class, DirectDeclarationsAccess::class)
private fun FirClassLikeSymbol<*>.members(receiver: SignatureType?): List<SignatureFunction> {
    val declaration = (this as? FirRegularClassSymbol)?.fir ?: return emptyList()
    val file = declaringFile()

    return declaration.declarations.mapNotNull { member ->
        when (member) {
            is FirNamedFunction -> member.signature(file, receiver)
            is FirProperty -> member.signature(file, receiver)
            else -> null
        }
    }
}

// Only an inline function may have a type parameter, a single one.
private fun FirNamedFunction.signature(file: FirFile?, member: SignatureType?): SignatureFunction? {
    val modality = status.modality
    val abstract = modality == Modality.ABSTRACT || modality == null && body == null
    val inline = member == null && annotations.any { it.classIdIn(file) == InlineAnnotation }
    val generic = typeParameters.map { it.symbol.name }.toSet()

    if (!abstract || generic.size > (if (inline) 1 else 0)) {
        return null
    }

    val parameters = valueParameters.map { parameter ->
        val type = parameter.returnTypeRef.signatureType(file, generic) ?: return null
        parameter.name to type
    }

    return SignatureFunction(
        name = name,
        receiver = (receiver(file, member, generic) ?: return null).singleOrNull(),
        parameters = parameters,
        output = returnTypeRef.signatureType(file, generic) ?: return null,
        suspend = status.isSuspend,
        operator = status.isOperator,
        inline = inline,
        defaulted = valueParameters.filter { it.defaultValue != null }.map { it.name }.toSet()
    )
}

// The class of an annotation, read as written in source.
private fun FirAnnotation.classIdIn(file: FirFile?): ClassId? =
    when (val type = annotationTypeRef) {
        is FirResolvedTypeRef -> type.coneType.classId
        is FirUserTypeRef -> type.userType(file, generic = emptySet())?.classId
        else -> null
    }

private val InlineAnnotation = Shuttle.Annotation.Inline.classId

private fun FirProperty.signature(file: FirFile?, member: SignatureType?): SignatureFunction? {
    val modality = status.modality
    val bodyless = initializer == null && getter?.body == null
    val abstract = modality == Modality.ABSTRACT || modality == null && bodyless

    if (!abstract || isVar || typeParameters.isNotEmpty()) {
        return null
    }

    return SignatureFunction(
        name = name,
        receiver = (receiver(file, member) ?: return null).singleOrNull(),
        parameters = emptyList(),
        output = returnTypeRef.signatureType(file) ?: return null,
        suspend = false,
        property = true
    )
}

// The receiver as written, or the marker of a member, in a list of at most one. Null when it
// cannot be read. A member extension is not read.
private fun FirCallableDeclaration.receiver(
    file: FirFile?,
    member: SignatureType?,
    generic: Set<Name> = emptySet()
): List<SignatureType>? {
    val written = receiverParameter?.typeRef ?: return listOfNotNull(member)

    if (member != null) {
        return null
    }

    return written.signatureType(file, generic)?.let(::listOf)
}

// A type from a library is resolved already, a type from source is read from its file.
// A type parameter is read as AnyValue, a function type as the FunctionN class of its parameters
// and output. A function type with a receiver, or a suspending one, is not read.
private fun FirTypeRef.signatureType(
    file: FirFile?,
    generic: Set<Name> = emptySet()
): SignatureType? = when (this) {
    is FirResolvedTypeRef -> coneType.signatureType()
    is FirUserTypeRef -> userType(file, generic)
    is FirFunctionTypeRef -> functionType(file, generic)
    else -> null
}

private fun FirUserTypeRef.userType(file: FirFile?, generic: Set<Name>): SignatureType? {
    val names = qualifier.map { it.name }

    if (names.singleOrNull() in generic) {
        return SignatureType(AnyValue, isMarkedNullable, emptyList())
    }

    val classId = file?.let { names.resolveIn(it, it.moduleData.session) } ?: return null

    val arguments = qualifier.last().typeArgumentList.typeArguments.map { argument ->
        val typeRef = (argument as? FirTypeProjectionWithVariance)?.typeRef ?: return null
        typeRef.signatureType(file, generic) ?: return null
    }

    return SignatureType(classId, isMarkedNullable, arguments)
}

private fun FirFunctionTypeRef.functionType(file: FirFile?, generic: Set<Name>): SignatureType? {
    if (receiverTypeRef != null || isSuspend) {
        return null
    }

    val types = parameters.map { it.returnTypeRef } + returnTypeRef
    val arguments = types.map { it.signatureType(file, generic) ?: return null }

    return SignatureType(StandardClassIds.FunctionN(parameters.size), isMarkedNullable, arguments)
}

private fun ConeKotlinType.signatureType(): SignatureType? {
    if (this is ConeTypeParameterType) {
        return SignatureType(AnyValue, isMarkedNullable, emptyList())
    }

    val type = this as? ConeClassLikeType ?: return null
    val arguments = type.typeArguments.map { it.type?.signatureType() ?: return null }

    return SignatureType(type.lookupTag.classId, type.isMarkedNullable, arguments)
}

private val AnyValue = Shuttle.Annotation.TypeParameter.classId

private fun FirSession.isObject(classId: ClassId): Boolean {
    val symbol = symbolProvider.getClassLikeSymbolByClassId(classId) as? FirRegularClassSymbol
    return symbol?.classKind == ClassKind.OBJECT
}

private fun FirSession.isModel(classId: ClassId): Boolean {
    val symbol = symbolProvider.getClassLikeSymbolByClassId(classId) ?: return false

    return ModelAnnotations.any { symbol.hasAnnotation(it, this) }
}

private val ModelAnnotations = listOf(
    Shuttle.Annotation.FunctionInput.classId,
    Shuttle.Annotation.FunctionOutput.classId,
    Shuttle.Annotation.FunctionTransfer.classId
)
