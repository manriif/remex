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
import org.jetbrains.kotlin.fir.expressions.FirExpression
import org.jetbrains.kotlin.fir.references.FirNamedReference
import org.jetbrains.kotlin.fir.expressions.FirEnumEntryDeserializedAccessExpression
import org.jetbrains.kotlin.fir.expressions.FirQualifiedAccessExpression
import org.jetbrains.kotlin.fir.expressions.FirNamedArgumentExpression
import org.jetbrains.kotlin.fir.expressions.FirAnnotationCall
import org.jetbrains.kotlin.fir.expressions.FirLiteralExpression
import org.jetbrains.kotlin.fir.resolve.providers.symbolProvider
import org.jetbrains.kotlin.fir.expressions.FirAnnotation
import org.jetbrains.kotlin.fir.declarations.FirDeclaration
import org.jetbrains.kotlin.fir.symbols.SymbolInternals
import org.jetbrains.kotlin.fir.symbols.impl.FirClassLikeSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirRegularClassSymbol
import org.jetbrains.kotlin.fir.types.ConeAttributes
import org.jetbrains.kotlin.fir.types.ConeClassLikeType
import org.jetbrains.kotlin.fir.types.ConeKotlinType
import org.jetbrains.kotlin.fir.types.ConeTypeParameterType
import org.jetbrains.kotlin.fir.types.FirFunctionTypeRef
import org.jetbrains.kotlin.fir.types.FirResolvedTypeRef
import org.jetbrains.kotlin.fir.types.FirTypeProjectionWithVariance
import org.jetbrains.kotlin.fir.types.FirTypeRef
import org.jetbrains.kotlin.fir.types.FirUserTypeRef
import org.jetbrains.kotlin.fir.types.isExtensionFunctionType
import org.jetbrains.kotlin.fir.types.classId
import org.jetbrains.kotlin.fir.types.constructClassLikeType
import org.jetbrains.kotlin.fir.types.isMarkedNullable
import org.jetbrains.kotlin.fir.types.type
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.name.StandardClassIds
import org.jetbrains.kotlin.types.ConstantValueKind
import shuttle.compiler.Kotlinx
import shuttle.compiler.Shuttle
import shuttle.compiler.fir.declaringFile
import shuttle.compiler.fir.resolveIn

// A function a service declares in its body, read as written. In the IDE, the service may not be
// resolved yet when declarations are generated, so its types are resolved here through the
// imports of its file, like class literals.
// A property has its receiver as only input. A flow function returns a Flow, which the server
// emits into a collector it takes last. An inline function is written by the client service, its
// type parameter read as AnyValue and its lambdas as function types. Like Kotlin's trailing
// lambdas, the function-typed parameters a normal function ends with take the lambdas of
// programs, which the server calls. They cross no wire. A var property is its getter, then its
// setter, which takes the value. A program-only function has no direct call.
internal class SignatureFunction(
    val name: Name,
    val receiver: SignatureType?,
    val parameters: List<Pair<Name, SignatureType>>,
    val output: SignatureType,
    val suspend: Boolean,
    val property: Boolean = false,
    val operator: Boolean = false,
    val inline: Boolean = false,
    val defaulted: Set<Name> = emptySet(),
    val setter: Boolean = false,
    val nullDefaulted: Set<Name> = emptySet(),
    val programOnly: Boolean = false,
    val deprecation: Deprecation? = null,
    val marker: ClassId? = null
) {

    val flow: Boolean
        get() = output.classId == Kotlinx.Coroutines.Flow.flow && !output.nullable

    val lambdas: List<Pair<Name, SignatureType>>
        get() = parameters.takeLastWhile { it.second.isLambda }

    // The parameters that cross the wire.
    val values: List<Pair<Name, SignatureType>>
        get() = parameters.dropLast(lambdas.size)

    // The defaulted parameters that cross the wire. A lambda defaults to null, which no input
    // carries.
    val defaultedValues: Set<Name>
        get() = defaulted - lambdas.map { it.first }.toSet()

    // What tells it apart from its overloads, the same on both sides of the plugin.
    val key: String
        get() {
            val property = when {
                setter -> "set "
                property -> "val "
                else -> ""
            }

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
        if (flow || defaultedValues.isNotEmpty()) {
            return false
        }

        val inputs = listOfNotNull(receiver) + values.map { it.second }

        if (inputs.any { it.nullable || it.arguments.isNotEmpty() } || values.size > 1) {
            return false
        }

        if (inputs.any { session.isModel(it.classId) }) {
            return false
        }

        return receiver == null || values.isEmpty() || session.isObject(receiver.classId)
    }

    // The output crosses as it is when it has no nullable or generic type, through a synthesized
    // model wrapping it otherwise.
    val isPlainOutput: Boolean
        get() = !output.nullable && output.arguments.isEmpty()

    // The fields of the synthesized input: the receiver, unless it is an object, the
    // parameters but the lambdas, then the collector of a flow.
    fun inputFields(session: FirSession): List<Pair<Name, SignatureType>> {
        val receiverField = receiver
            ?.takeIf { !session.isObject(it.classId) }
            ?.let { ServiceNames.receiver to it }

        val collectorField = (ServiceNames.collector to collector).takeIf { flow }

        return listOfNotNull(receiverField) + values + listOfNotNull(collectorField)
    }
}

// A type with its nullability and its type arguments. A function type with a receiver has it as
// its first argument, like Kotlin's FunctionN.
internal class SignatureType(
    val classId: ClassId,
    val nullable: Boolean,
    val arguments: List<SignatureType>,
    val extension: Boolean = false
) {

    // The type as written, like kotlin/collections/List<kotlin/Int>?.
    val canonical: String
        get() {
            val arguments = arguments.takeIf { it.isNotEmpty() }
                ?.joinToString(",", "<", ">") { it.canonical }
                .orEmpty()

            return classId.asString() + arguments + if (nullable) "?" else ""
        }

    // A function type, suspend or not.
    val isLambda: Boolean
        get() = isSuspendLambda || classId == StandardClassIds.FunctionN(arguments.size - 1)

    val isSuspendLambda: Boolean
        get() = arguments.isNotEmpty() &&
                classId == StandardClassIds.SuspendFunctionN(arguments.size - 1)

    val holdsLambda: Boolean
        get() = isLambda || arguments.any { it.holdsLambda }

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
    // The values and result of a lambda are on top too.
    fun server(
        bindings: Map<ClassId, ClassId>,
        resources: List<ClassId>,
        handles: List<ClassId>
    ): ConeClassLikeType {
        if (isLambda) {
            val types = arguments.map { it.server(bindings, resources, handles) }
            val attributes = if (extension) ExtensionFunction else ConeAttributes.Empty

            return classId.constructClassLikeType(types.toTypedArray(), nullable, attributes)
        }

        val bound = bindings[classId] ?: return wire(resources, handles)
        return bound.constructClassLikeType(emptyArray(), nullable)
    }
}

// The abstract functions and properties of the service body, those whose types can be read, in
// declaration order, then the members of its resource and handle markers, called on the marker.
// Only raw parts are read, so the IDE never has to resolve the service first. A source member
// without body is abstract before its status is resolved. A program-only service makes the
// members of its markers program-only too.
@OptIn(SymbolInternals::class)
internal fun FirClassLikeSymbol<*>.signatureFunctions(
    session: FirSession,
    markers: List<ClassId>
): List<SignatureFunction> {
    val programOnly = (this as? FirRegularClassSymbol)?.fir?.isProgramOnly(declaringFile()) == true

    val members = markers.flatMap { marker ->
        val symbol = session.symbolProvider.getClassLikeSymbolByClassId(marker)
        val receiver = SignatureType(marker, nullable = false, arguments = emptyList())

        symbol?.members(receiver, programOnly).orEmpty()
    }

    return (members(receiver = null) + members).filter { !it.inline }
}

// The inline functions of the service body, in declaration order.
internal fun FirClassLikeSymbol<*>.signatureInlines(): List<SignatureFunction> =
    members(receiver = null).filter { it.inline }

// A member of a marker has the marker as receiver, and no receiver of its own. A member is
// program-only when it is marked so, or its class is.
@OptIn(SymbolInternals::class, DirectDeclarationsAccess::class)
private fun FirClassLikeSymbol<*>.members(
    receiver: SignatureType?,
    programOnly: Boolean = false
): List<SignatureFunction> {
    val declaration = (this as? FirRegularClassSymbol)?.fir ?: return emptyList()
    val file = declaringFile()
    val classProgramOnly = programOnly || declaration.isProgramOnly(file)
    val classDeprecation = declaration.annotations.deprecation(file)

    return declaration.declarations.flatMap { member ->
        val memberProgramOnly = classProgramOnly || member.isProgramOnly(file)
        val deprecation = member.annotations.deprecation(file) ?: classDeprecation

        when (member) {
            is FirNamedFunction -> {
                listOfNotNull(member.signature(file, receiver, memberProgramOnly, deprecation))
            }

            is FirProperty -> member.signatures(file, receiver, memberProgramOnly, deprecation)
            else -> emptyList()
        }
    }
}

// A deprecation as written: its message, and its level when given, like ERROR.
internal class Deprecation(val message: String, val level: String?)

// The @Deprecated among the annotations, read as written, so the IDE resolves nothing first.
// An unresolved annotation still holds its arguments as written in its call.
internal fun List<FirAnnotation>.deprecation(file: FirFile?): Deprecation? {
    val annotation = firstOrNull { it.classIdIn(file) == DeprecatedAnnotation } ?: return null
    val arguments = annotation.writtenArguments()
    val message = (arguments[DeprecatedMessage] as? FirLiteralExpression)?.value as? String

    val level = when (val expression = arguments[DeprecatedLevel]) {
        is FirEnumEntryDeserializedAccessExpression -> expression.enumEntryName.asString()
        is FirQualifiedAccessExpression -> {
            (expression.calleeReference as? FirNamedReference)?.name?.asString()
        }

        else -> null
    }

    return Deprecation(message.orEmpty(), level)
}

private fun FirAnnotation.writtenArguments(): Map<Name, FirExpression> {
    if (argumentMapping.mapping.isNotEmpty()) {
        return argumentMapping.mapping
    }

    val arguments = (this as? FirAnnotationCall)?.argumentList?.arguments.orEmpty()

    return arguments.mapIndexedNotNull { index, argument ->
        when (argument) {
            is FirNamedArgumentExpression -> argument.name to argument.expression
            else -> DeprecatedParameters.getOrNull(index)?.let { it to argument }
        }
    }.toMap()
}

private val DeprecatedAnnotation = StandardClassIds.Annotations.Deprecated
private val DeprecatedMessage = Name.identifier("message")
private val DeprecatedLevel = Name.identifier("level")

private val DeprecatedParameters = listOf(
    DeprecatedMessage,
    Name.identifier("replaceWith"),
    DeprecatedLevel
)

// Whether the declaration is marked @ProgramOnly, read as written.
private fun FirDeclaration.isProgramOnly(file: FirFile?): Boolean =
    annotations.any { it.classIdIn(file) == ProgramOnlyAnnotation }

// Only an inline function may have a type parameter, a single one.
private fun FirNamedFunction.signature(
    file: FirFile?,
    member: SignatureType?,
    programOnly: Boolean,
    deprecation: Deprecation?
): SignatureFunction? {
    val modality = status.modality
    val abstract = modality == Modality.ABSTRACT || modality == null && body == null
    val inline = member == null && annotations.any { it.classIdIn(file) == InlineAnnotation }
    val generic = typeParameters.map { it.symbol.name }.toSet()

    if (!abstract || generic.size > (if (inline) 1 else 0)) {
        return null
    }

    val nullDefaulted = valueParameters.filter { it.defaultValue.isNullLiteral }.map { it.name }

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
        defaulted = valueParameters.filter { it.defaultValue != null }.map { it.name }.toSet(),
        nullDefaulted = nullDefaulted.toSet(),
        programOnly = programOnly,
        deprecation = deprecation,
        marker = member?.classId
    )
}

private val FirExpression?.isNullLiteral: Boolean
    get() = (this as? FirLiteralExpression)?.kind == ConstantValueKind.Null

// The class of an annotation, read as written in source.
private fun FirAnnotation.classIdIn(file: FirFile?): ClassId? =
    when (val type = annotationTypeRef) {
        is FirResolvedTypeRef -> type.coneType.classId
        is FirUserTypeRef -> type.userType(file, generic = emptySet())?.classId
        else -> null
    }

private val InlineAnnotation = Shuttle.Annotation.Inline.classId
private val ProgramOnlyAnnotation = Shuttle.Annotation.ProgramOnly.classId

// The getter, then the setter of a var, which takes the value like Kotlin's.
private fun FirProperty.signatures(
    file: FirFile?,
    member: SignatureType?,
    programOnly: Boolean,
    deprecation: Deprecation?
): List<SignatureFunction> {
    val modality = status.modality
    val bodyless = initializer == null && getter?.body == null && setter?.body == null
    val abstract = modality == Modality.ABSTRACT || modality == null && bodyless

    if (!abstract || typeParameters.isNotEmpty()) {
        return emptyList()
    }

    val receiver = (receiver(file, member) ?: return emptyList()).singleOrNull()
    val type = returnTypeRef.signatureType(file) ?: return emptyList()

    val getter = SignatureFunction(
        name = name,
        receiver = receiver,
        parameters = emptyList(),
        output = type,
        suspend = false,
        property = true,
        programOnly = programOnly,
        deprecation = deprecation,
        marker = member?.classId
    )

    val setter = SignatureFunction(
        name = name,
        receiver = receiver,
        parameters = listOf(ServiceNames.value to type),
        output = SignatureType(StandardClassIds.Unit, nullable = false, arguments = emptyList()),
        suspend = false,
        property = true,
        setter = true,
        programOnly = programOnly,
        deprecation = deprecation,
        marker = member?.classId
    )

    return listOfNotNull(getter, setter.takeIf { isVar })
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
// A type parameter is read as AnyValue, a function type as the FunctionN class of its receiver,
// parameters and output, or SuspendFunctionN.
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
    val types = listOfNotNull(receiverTypeRef) + parameters.map { it.returnTypeRef } + returnTypeRef
    val arguments = types.map { it.signatureType(file, generic) ?: return null }
    val arity = arguments.size - 1

    val classId = if (isSuspend) {
        StandardClassIds.SuspendFunctionN(arity)
    } else {
        StandardClassIds.FunctionN(arity)
    }

    return SignatureType(classId, isMarkedNullable, arguments, receiverTypeRef != null)
}

private fun ConeKotlinType.signatureType(): SignatureType? {
    if (this is ConeTypeParameterType) {
        return SignatureType(AnyValue, isMarkedNullable, emptyList())
    }

    val type = this as? ConeClassLikeType ?: return null
    val arguments = type.typeArguments.map { it.type?.signatureType() ?: return null }

    return SignatureType(
        classId = type.lookupTag.classId,
        nullable = type.isMarkedNullable,
        arguments = arguments,
        extension = type.isExtensionFunctionType
    )
}

// The attributes of a function type with a receiver, like Row.(Int) -> Unit.
private val ExtensionFunction = ConeAttributes.WithExtensionFunctionType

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
