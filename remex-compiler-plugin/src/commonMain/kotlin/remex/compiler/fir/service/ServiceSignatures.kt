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
import org.jetbrains.kotlin.descriptors.Modality
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.declarations.DirectDeclarationsAccess
import org.jetbrains.kotlin.fir.declarations.FirCallableDeclaration
import org.jetbrains.kotlin.fir.declarations.FirDeclaration
import org.jetbrains.kotlin.fir.declarations.FirFile
import org.jetbrains.kotlin.fir.declarations.FirNamedFunction
import org.jetbrains.kotlin.fir.declarations.FirProperty
import org.jetbrains.kotlin.fir.declarations.FirValueParameter
import org.jetbrains.kotlin.fir.declarations.hasAnnotation
import org.jetbrains.kotlin.fir.expressions.FirAnnotation
import org.jetbrains.kotlin.fir.expressions.FirEnumEntryDeserializedAccessExpression
import org.jetbrains.kotlin.fir.expressions.FirLiteralExpression
import org.jetbrains.kotlin.fir.expressions.FirQualifiedAccessExpression
import org.jetbrains.kotlin.fir.references.FirNamedReference
import org.jetbrains.kotlin.fir.resolve.fullyExpandedType
import org.jetbrains.kotlin.fir.resolve.providers.symbolProvider
import org.jetbrains.kotlin.fir.symbols.SymbolInternals
import org.jetbrains.kotlin.fir.symbols.impl.FirClassLikeSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirRegularClassSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirTypeAliasSymbol
import org.jetbrains.kotlin.fir.types.ConeAttributes
import org.jetbrains.kotlin.fir.types.ConeClassLikeType
import org.jetbrains.kotlin.fir.types.ConeKotlinType
import org.jetbrains.kotlin.fir.types.ConeKotlinTypeProjectionIn
import org.jetbrains.kotlin.fir.types.ConeKotlinTypeProjectionOut
import org.jetbrains.kotlin.fir.types.ConeStarProjection
import org.jetbrains.kotlin.fir.types.ConeTypeParameterType
import org.jetbrains.kotlin.fir.types.FirFunctionTypeRef
import org.jetbrains.kotlin.fir.types.FirResolvedTypeRef
import org.jetbrains.kotlin.fir.types.FirStarProjection
import org.jetbrains.kotlin.fir.types.FirTypeProjectionWithVariance
import org.jetbrains.kotlin.fir.types.FirTypeRef
import org.jetbrains.kotlin.fir.types.FirUserTypeRef
import org.jetbrains.kotlin.fir.types.classId
import org.jetbrains.kotlin.fir.types.constructClassLikeType
import org.jetbrains.kotlin.fir.types.isExtensionFunctionType
import org.jetbrains.kotlin.fir.types.type
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.name.StandardClassIds
import org.jetbrains.kotlin.text
import org.jetbrains.kotlin.types.ConstantValueKind
import org.jetbrains.kotlin.types.Variance
import remex.compiler.KotlinCollections
import remex.compiler.KotlinPrimitiveArrays
import remex.compiler.KotlinTuples
import remex.compiler.Kotlinx
import remex.compiler.Remex
import remex.compiler.fir.declaringFile
import remex.compiler.fir.isSealedModel
import remex.compiler.fir.resolveIn

// The text of a parameter that defaults to null: it ends with `= null`.
private val NullDefault = Regex("""(?<![=!<>])=\s*null$""")

/**
 * A function a service declares in its body, read as written. In the IDE, the service may not be
 * resolved yet when declarations are generated, so its types are resolved here through the
 * imports of its file, like class literals.
 * A property has its receiver as only input. A flow function returns a Flow, its elements sent
 * through a collector its input takes last. An inline function is written by the client service,
 * its type parameters read by name and its lambdas as function types. Like Kotlin's trailing
 * lambdas, the function-typed parameters a normal function ends with take the lambdas of
 * programs, which the server calls. They cross no wire. A var property is its getter, then its
 * setter, which takes the value. A program-only function has no direct call. A vararg parameter
 * crosses as its array, like Kotlin's. A callback of the client is a value, never a lambda.
 */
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
    val annotations: List<ClassId> = emptyList(),
    val marker: ClassId? = null,
    val typeParameters: List<SignatureTypeParameter> = emptyList(),
    // The name the client service writes an inline function under, when the service gives one.
    val member: Name? = null,
    val crossinline: Set<Name> = emptySet(),
    val ignorable: Boolean = false,
    val infix: Boolean = false,
    val vararg: Name? = null,
    val callbacks: Set<Name> = emptySet(),
    // The declaration, where its diagnostics are reported. Absent for a compiled library.
    val source: KtSourceElement? = null
) {

    val flow: Boolean
        get() = output.classId == Kotlinx.Coroutines.Flow.flow && !output.nullable

    /**
     * The callback that is not suspend, which makes the server wait for the client.
     */
    val waitingCallback: Pair<Name, SignatureType>?
        get() = parameters.firstOrNull { [name, type] ->
            name in callbacks && type.isLambda && !type.isSuspendLambda
        }

    val lambdas: List<Pair<Name, SignatureType>>
        get() = parameters.takeLastWhile { [name, type] ->
            type.isLambda && name !in callbacks
        }

    /**
     * The parameters that cross the wire.
     */
    val values: List<Pair<Name, SignatureType>>
        get() = parameters.dropLast(lambdas.size)

    /**
     * The defaulted parameters that cross the wire. A lambda defaults to null, which no input
     * carries.
     */
    val defaultedValues: Set<Name>
        get() = defaulted - lambdas.map { it.first }.toSet()

    /**
     * What tells it apart from its overloads, the same on both sides of the plugin.
     */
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

    /**
     * The collector the elements of a flow cross the wire through.
     */
    val collector: SignatureType
        get() = SignatureType(Kotlinx.Coroutines.Flow.flowCollector, false, output.arguments)

    /**
     * Whether the input is one plain value: no nullable or generic type, at most one parameter,
     * and only an object receiver beside it. A model is one when programs hold it as a twin of
     * its own. Any other input crosses as arguments.
     */
    fun isPlainInput(session: FirSession): Boolean {
        if (flow || defaultedValues.isNotEmpty()) {
            return false
        }

        val inputs = listOfNotNull(receiver) + values.map { it.second }

        if (inputs.any { !it.isPlain || session.hasNoTwin(it.classId) } || values.size > 1) {
            return false
        }

        return receiver == null || values.isEmpty() || session.isObject(receiver.classId)
    }

    /**
     * Whether the output has no nullable or generic type, so that it crosses as it is.
     */
    val isPlainOutput: Boolean
        get() = output.isPlain

    /**
     * The arguments of an input that is not plain: the receiver, unless it is an object, the
     * parameters but the lambdas, then the collector of a flow.
     */
    fun inputFields(session: FirSession): List<Pair<Name, SignatureType>> {
        val receiverField = receiver
            ?.takeIf { !session.isObject(it.classId) }
            ?.let { ServiceNames.receiver to it }

        val collectorField = (ServiceNames.collector to collector).takeIf { flow }

        return buildList {
            addAll(listOfNotNull(receiverField))
            addAll(values)
            addAll(listOfNotNull(collectorField))
        }
    }
}

/**
 * A type with its nullability and its type arguments. A function type with a receiver has it as
 * its first argument, like Kotlin's FunctionN. A type parameter keeps its name. An argument keeps
 * its variance, like the in of MutableCollection<in T>, or is a star projection, like the one of
 * Comparable<*>, which only an inline function takes.
 */
internal class SignatureType(
    val classId: ClassId,
    val nullable: Boolean,
    val arguments: List<SignatureType>,
    val extension: Boolean = false,
    val parameter: Name? = null,
    val variance: Variance = Variance.INVARIANT,
    val star: Boolean = false
) {

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    companion object {

        val Star = SignatureType(AnyClass, nullable = true, arguments = emptyList(), star = true)
    }

    fun withVariance(variance: Variance): SignatureType =
        SignatureType(classId, nullable, arguments, extension, parameter, variance, star)

    fun nullableIf(nullable: Boolean): SignatureType = if (!nullable || this.nullable) {
        this
    } else {
        SignatureType(classId, true, arguments, extension, parameter, variance)
    }

    /**
     * The type without its nullability.
     */
    val nonNull: SignatureType
        get() = SignatureType(classId, false, arguments, extension, parameter, variance)

    /**
     * The type parameters replaced by their types, a nullable one keeping its nullability.
     */
    fun substituted(types: Map<Name, SignatureType>): SignatureType {
        if (star) {
            return this
        }

        parameter?.let { name ->
            val type = types[name] ?: return this
            return type.nullableIf(nullable).withVariance(variance)
        }

        val replaced = arguments.map { it.substituted(types) }
        return SignatureType(classId, nullable, replaced, extension, variance = variance)
    }

    /**
     * A type crossing as it is, like a builtin or a model, unlike a nullable or generic type, or a
     * primitive array, which crosses as the list of its elements.
     */
    val isPlain: Boolean
        get() = !nullable && arguments.isEmpty() && classId !in KotlinPrimitiveArrays

    /**
     * The type as written, like kotlin/collections/List<kotlin/Int>?.
     */
    val canonical: String
        get() {
            if (star) {
                return "*"
            }

            val arguments = arguments.takeIf { it.isNotEmpty() }
                ?.joinToString(",", "<", ">") { it.canonical }
                .orEmpty()

            return classId.asString() + arguments + if (nullable) "?" else ""
        }

    /**
     * A function type, suspend or not.
     */
    val isLambda: Boolean
        get() = isSuspendLambda || classId == StandardClassIds.FunctionN(arguments.size - 1)

    val isSuspendLambda: Boolean
        get() = arguments.isNotEmpty() &&
                classId == StandardClassIds.SuspendFunctionN(arguments.size - 1)

    val holdsLambda: Boolean
        get() = isLambda || arguments.any { it.holdsLambda }

    val holdsStar: Boolean
        get() = star || arguments.any { it.holdsStar }

    val holdsTypeParameter: Boolean
        get() = parameter != null || arguments.any { it.holdsTypeParameter }

    /**
     * Whether a marker is the type or one of its type arguments.
     */
    fun holdsMarker(markers: List<ClassId>): Boolean =
        classId in markers || arguments.any { it.holdsMarker(markers) }

    /**
     * The type as it crosses the wire, a resource or handle marker held through its handle.
     */
    fun wire(resources: List<ClassId>, handles: List<ClassId>): ConeClassLikeType {
        val handle = when (classId) {
            in resources -> Remex.Handle.resourceHandle
            in handles -> Remex.Handle.serverHandle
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

    /**
     * The type the server function takes or returns: a marker is its bound concrete type, in the
     * collections, maps, pairs, triples, flows and lambdas it is part of too. A model keeps its
     * handles, as declared. A type parameter of a generic function is the one of the server
     * function.
     */
    fun server(
        bindings: Map<ClassId, ClassId>,
        resources: List<ClassId>,
        handles: List<ClassId>,
        typeParameter: (name: Name, nullable: Boolean) -> ConeKotlinType = { name, _ ->
            error("Type parameter $name is not declared")
        }
    ): ConeKotlinType {
        parameter?.let { return typeParameter(it, nullable) }

        bindings[classId]?.let { return it.constructClassLikeType(emptyArray(), nullable) }

        // A generic model holding a type parameter, like Box<T>, takes the server's own.
        val container = isLambda ||
                classId in KotlinCollections ||
                classId in KotlinTuples ||
                classId == StandardClassIds.Map ||
                classId in Kotlinx.Coroutines.Flow.streams ||
                holdsTypeParameter

        if (!container) {
            return wire(resources, handles)
        }

        // An argument keeps its variance, like the out of the Array<out T> of a vararg.
        val types = arguments.map { argument ->
            val type = argument.server(bindings, resources, handles, typeParameter)

            when (argument.variance) {
                Variance.IN_VARIANCE -> ConeKotlinTypeProjectionIn(type)
                Variance.OUT_VARIANCE -> ConeKotlinTypeProjectionOut(type)
                Variance.INVARIANT -> type
            }
        }

        val attributes = if (isLambda && extension) ExtensionFunction else ConeAttributes.Empty

        return classId.constructClassLikeType(types.toTypedArray(), nullable, attributes)
    }
}

/**
 * A type parameter of a function and its bounds, the default Any? left out.
 */
internal class SignatureTypeParameter(val name: Name, val bounds: List<SignatureType>)

/**
 * The abstract functions and properties of the service body, those whose types can be read, in
 * declaration order, then the members of its resource and handle markers, called on the marker.
 * Only raw parts are read, so the IDE never has to resolve the service first. A source member
 * without body is abstract before its status is resolved. A program-only service makes the
 * members of its markers program-only too.
 */
@OptIn(SymbolInternals::class)
internal fun FirClassLikeSymbol<*>.signatureFunctions(
    session: FirSession,
    markers: List<ClassId>
): List<SignatureFunction> {
    val declaration = (this as? FirRegularClassSymbol)?.fir
    val programOnly = declaration?.isProgramOnly(declaringFile()) == true
    val deprecation = declaration?.annotations?.deprecation(declaringFile())
    val annotations = declaration?.annotationClasses(declaringFile()).orEmpty()

    val members = markers.filter { !it.isStandard }.flatMap { marker ->
        val symbol = session.symbolProvider.getClassLikeSymbolByClassId(marker)
        val receiver = SignatureType(marker, nullable = false, arguments = emptyList())

        symbol?.members(receiver, programOnly, deprecation, annotations).orEmpty()
    }

    return (members(receiver = null) + members).filter { !it.inline }
}

/**
 * The abstract properties of the service body with type parameters, which have no room for the
 * adapters of their type arguments, so its API leaves them out.
 */
@OptIn(SymbolInternals::class, DirectDeclarationsAccess::class)
internal fun FirClassLikeSymbol<*>.genericProperties(): List<FirProperty> {
    val declaration = (this as? FirRegularClassSymbol)?.fir ?: return emptyList()

    return declaration.declarations.filterIsInstance<FirProperty>()
        .filter { it.isAbstractMember && it.typeParameters.isNotEmpty() }
}

/**
 * The abstract members of the service body whose types cannot be read, like a star projection,
 * which its API would leave out. A generic property is reported on its own.
 */
@OptIn(SymbolInternals::class, DirectDeclarationsAccess::class)
internal fun FirClassLikeSymbol<*>.unreadableMembers(): List<FirCallableDeclaration> {
    val declaration = (this as? FirRegularClassSymbol)?.fir ?: return emptyList()
    val file = declaringFile()

    return declaration.declarations.filterIsInstance<FirCallableDeclaration>().filter { member ->
        when (member) {
            is FirNamedFunction -> {
                val readable = member.signature(file, null, false, null, emptyList()) != null
                member.isAbstractMember && !readable
            }

            is FirProperty -> {
                val readable = member.signatures(file, null, false, null, emptyList()).isNotEmpty()
                member.isAbstractMember && member.typeParameters.isEmpty() && !readable
            }

            else -> false
        }
    }
}

// Without body, like the members the service declares. A source member is abstract before its
// status is resolved.
private val FirCallableDeclaration.isAbstractMember: Boolean
    get() {
        val modality = status.modality

        val bodyless = when (this) {
            is FirNamedFunction -> body == null
            is FirProperty -> initializer == null && getter?.body == null && setter?.body == null
            else -> false
        }

        return modality == Modality.ABSTRACT || modality == null && bodyless
    }

/**
 * A marker from the Kotlin standard library, like MatchResult, has no members of its own. The
 * service mirrors the ones it needs, like for any Kotlin type.
 */
internal val ClassId.isStandard: Boolean
    get() = packageFqName.startsWith(StandardClassIds.BASE_KOTLIN_PACKAGE.shortName())

/**
 * The inline functions of the service body, in declaration order.
 */
internal fun FirClassLikeSymbol<*>.signatureInlines(): List<SignatureFunction> =
    members(receiver = null).filter { it.inline }

// A member of a marker has the marker as receiver, and no receiver of its own. A member is
// program-only when it is marked so, or its class is. Its deprecation is its own, else its
// class's, else the service's. It holds the annotation classes of its class and of the service too.
@OptIn(SymbolInternals::class, DirectDeclarationsAccess::class)
private fun FirClassLikeSymbol<*>.members(
    receiver: SignatureType?,
    programOnly: Boolean = false,
    serviceDeprecation: Deprecation? = null,
    serviceAnnotations: List<ClassId> = emptyList()
): List<SignatureFunction> {
    val declaration = (this as? FirRegularClassSymbol)?.fir ?: return emptyList()
    val file = declaringFile()
    val classProgramOnly = programOnly || declaration.isProgramOnly(file)
    val classDeprecation = declaration.annotations.deprecation(file) ?: serviceDeprecation
    val classAnnotations = serviceAnnotations + declaration.annotationClasses(file)

    return declaration.declarations.flatMap { member ->
        val memberProgramOnly = classProgramOnly || member.isProgramOnly(file)
        val deprecation = member.annotations.deprecation(file) ?: classDeprecation
        val annotations = (classAnnotations + member.annotationClasses(file)).distinct()

        when (member) {
            is FirNamedFunction -> listOfNotNull(
                member.signature(file, receiver, memberProgramOnly, deprecation, annotations)
            )

            is FirProperty -> {
                member.signatures(file, receiver, memberProgramOnly, deprecation, annotations)
            }

            else -> emptyList()
        }
    }
}

// The classes of the annotations, read as written.
private fun FirDeclaration.annotationClasses(file: FirFile?): List<ClassId> =
    annotations.mapNotNull { it.classIdIn(file) }

/**
 * A deprecation as written: its message, and its level when given, like ERROR.
 */
internal class Deprecation(val message: String, val level: String?)

/**
 * The @Deprecated among the annotations, read as written, so the IDE resolves nothing first.
 * An unresolved annotation still holds its arguments as written in its call.
 */
internal fun List<FirAnnotation>.deprecation(file: FirFile?): Deprecation? {
    val annotation = firstOrNull { it.classIdIn(file) == DeprecatedAnnotation } ?: return null
    val written = annotation.rawArgument(DeprecatedMessage, position = 0)
    val message = (written as? FirLiteralExpression)?.value as? String

    val level = when (val expression = annotation.rawArgument(DeprecatedLevel, position = 2)) {
        is FirEnumEntryDeserializedAccessExpression -> expression.enumEntryName.asString()

        is FirQualifiedAccessExpression ->
            (expression.calleeReference as? FirNamedReference)?.name?.asString()

        else -> null
    }

    return Deprecation(message.orEmpty(), level)
}

private val DeprecatedAnnotation = StandardClassIds.Annotations.Deprecated
private val DeprecatedMessage = Name.identifier("message")
private val DeprecatedLevel = Name.identifier("level")

// Whether the declaration is marked @ProgramOnly, read as written.
private fun FirDeclaration.isProgramOnly(file: FirFile?): Boolean =
    annotations.any { it.classIdIn(file) == ProgramOnlyAnnotation }

private fun FirNamedFunction.signature(
    file: FirFile?,
    member: SignatureType?,
    programOnly: Boolean,
    deprecation: Deprecation?,
    annotationClasses: List<ClassId>
): SignatureFunction? {
    val inline = member == null && annotations.any { it.classIdIn(file) == InlineAnnotation }
    val generic = typeParameters.map { it.symbol.name }.toSet()

    if (!isAbstractMember) {
        return null
    }

    val signatureTypeParameters = typeParameters.map { parameter ->
        val bounds = parameter.bounds.map { it.signatureType(file, generic) ?: return null }
        SignatureTypeParameter(parameter.symbol.name, bounds.filter { it.classId != AnyClass })
    }

    val crossinline = valueParameters.filter { parameter ->
        parameter.annotations.any { it.classIdIn(file) == CrossinlineAnnotation }
    }

    val nullDefaulted = valueParameters.filter { it.defaultsToNull }.map { it.name }

    val callbacks = valueParameters.filter { parameter ->
        parameter.annotations.any { it.classIdIn(file) == ClientCallbackAnnotation }
    }

    val parameters = valueParameters.map { parameter ->
        val written = parameter.returnTypeRef.signatureType(file, generic) ?: return null

        // Once resolved, the type of a vararg parameter is its array.
        val type = if (parameter.isVararg && parameter.returnTypeRef !is FirResolvedTypeRef) {
            written.varargArray()
        } else {
            written
        }

        parameter.name to type
    }

    val receiver = (receiver(file, member, generic) ?: return null).singleOrNull()
    val output = returnTypeRef.signatureType(file, generic) ?: return null

    // Only an inline function takes a star projection, which its client service writes.
    val types = listOfNotNull(receiver, output) + parameters.map { it.second }

    if (!inline && types.any { it.holdsStar }) {
        return null
    }

    return SignatureFunction(
        name = name,
        receiver = receiver,
        parameters = parameters,
        output = output,
        suspend = status.isSuspend,
        operator = status.isOperator,
        inline = inline,
        defaulted = valueParameters.filter { it.defaultValue != null }.map { it.name }.toSet(),
        nullDefaulted = nullDefaulted.toSet(),
        programOnly = programOnly,
        deprecation = deprecation,
        annotations = annotationClasses,
        marker = member?.classId,
        typeParameters = signatureTypeParameters,
        member = symbol.resolvedCompilerAnnotationsWithClassIds.inlineMember(file),
        crossinline = crossinline.map { it.name }.toSet(),
        ignorable = annotations.any { it.classIdIn(file) == IgnorableAnnotation },
        infix = status.isInfix,
        vararg = valueParameters.firstOrNull { it.isVararg }?.name,
        callbacks = callbacks.map { it.name }.toSet(),
        source = source
    )
}

/**
 * The type of the elements of the array of a vararg parameter: the argument of its Array, or the
 * builtin of its primitive array. Null for any other array, like the ByteArray of a vararg of
 * bytes, a builtin that crosses whole.
 */
internal val SignatureType.varargElement: SignatureType?
    get() = when (val element = KotlinPrimitiveArrays[classId]) {
        null -> arguments.singleOrNull()
        else -> SignatureType(element, nullable = false, arguments = emptyList())
    }

// The array a vararg parameter holds its elements in, like Kotlin's: a primitive or unsigned array
// for a non-null number, char or boolean, an Array<out T> otherwise.
private fun SignatureType.varargArray(): SignatureType {
    val array = StandardClassIds.primitiveArrayTypeByElementType[classId]
        ?: StandardClassIds.unsignedArrayTypeByElementType[classId]

    if (array != null && !nullable) {
        return SignatureType(array, nullable = false, arguments = emptyList())
    }

    val element = withVariance(Variance.OUT_VARIANCE)
    return SignatureType(StandardClassIds.Array, nullable = false, arguments = listOf(element))
}

// The member an @Inline names, read as written. Its only argument is the member. The IDE builds
// the arguments of an annotation late, unless the plugin registers it, like Inline, and the
// declaration reaches the phase of the compiler required annotations, as reading them asks.
private fun List<FirAnnotation>.inlineMember(file: FirFile?): Name? {
    val annotation = firstOrNull { it.classIdIn(file) == InlineAnnotation } ?: return null
    val argument = annotation.rawArgument(InlineMember, position = 0)
    val member = (argument as? FirLiteralExpression)?.value as? String

    return member?.takeIf { it.isNotEmpty() }?.let(Name::identifier)
}

// The IDE builds a default value lazily, without a source: until its function is resolved, only
// the parameter tells what is written. So a default is read from the text of its parameter too.
// Without that, a service described before its bodies are resolved is reported for defaulting a
// lambda to something else than null.
private val FirValueParameter.defaultsToNull: Boolean
    get() = when (val default = defaultValue) {
        null -> false
        is FirLiteralExpression -> default.kind == ConstantValueKind.Null
        else -> source.text?.let(NullDefault::containsMatchIn) == true
    }

// The class of an annotation, read as written in source.
private fun FirAnnotation.classIdIn(file: FirFile?): ClassId? =
    when (val type = annotationTypeRef) {
        is FirResolvedTypeRef -> type.coneType.classId
        is FirUserTypeRef -> type.userType(file, generic = emptySet())?.classId
        else -> null
    }

private val InlineAnnotation = Remex.Annotation.Inline.classId
private val InlineMember = Name.identifier("member")
private val CrossinlineAnnotation = Remex.Annotation.Crossinline.classId
private val ClientCallbackAnnotation = Remex.Annotation.ClientCallback.classId
private val IgnorableAnnotation = StandardClassIds.Annotations.IgnorableReturnValue
private val AnyClass = StandardClassIds.Any
private val ProgramOnlyAnnotation = Remex.Annotation.ProgramOnly.classId

// The getter, then the setter of a var, which takes the value like Kotlin's.
private fun FirProperty.signatures(
    file: FirFile?,
    member: SignatureType?,
    programOnly: Boolean,
    deprecation: Deprecation?,
    annotationClasses: List<ClassId>
): List<SignatureFunction> {
    if (!isAbstractMember || typeParameters.isNotEmpty()) {
        return emptyList()
    }

    val receiver = (receiver(file, member) ?: return emptyList()).singleOrNull()
    val type = returnTypeRef.signatureType(file) ?: return emptyList()

    // A property is never inline, so it takes no star projection.
    if (listOfNotNull(receiver, type).any { it.holdsStar }) {
        return emptyList()
    }

    val getter = SignatureFunction(
        name = name,
        receiver = receiver,
        parameters = emptyList(),
        output = type,
        suspend = false,
        property = true,
        programOnly = programOnly,
        deprecation = deprecation,
        annotations = annotationClasses,
        marker = member?.classId,
        source = source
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
        annotations = annotationClasses,
        marker = member?.classId,
        source = source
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
// A type parameter is read by its name, a function type as the FunctionN class of its receiver,
// parameters and output, or SuspendFunctionN. A type alias reads as the type it stands for, like
// IR reads it, so both sides key the function alike.
private fun FirTypeRef.signatureType(
    file: FirFile?,
    generic: Set<Name> = emptySet()
): SignatureType? = when (this) {
    is FirResolvedTypeRef -> coneType.signatureType(file?.moduleData?.session)
    is FirUserTypeRef -> userType(file, generic)
    is FirFunctionTypeRef -> functionType(file, generic)
    else -> null
}

private fun FirUserTypeRef.userType(file: FirFile?, generic: Set<Name>): SignatureType? {
    val names = qualifier.map { it.name }

    val single = names.singleOrNull()

    if (single in generic) {
        return SignatureType(TypeParameter, isMarkedNullable, emptyList(), parameter = single)
    }

    val classId = file?.let { names.resolveIn(it) } ?: return null

    val arguments = qualifier.last().typeArgumentList.typeArguments.map { argument ->
        if (argument is FirStarProjection) {
            return@map SignatureType.Star
        }

        val projection = argument as? FirTypeProjectionWithVariance ?: return null
        val type = projection.typeRef.signatureType(file, generic) ?: return null

        type.withVariance(projection.variance)
    }

    file.moduleData.session.expandedAlias(classId, arguments, isMarkedNullable)?.let { return it }

    return SignatureType(classId, isMarkedNullable, arguments)
}

// The type an alias stands for, its type parameters given by the arguments written. Null when
// the class is not an alias.
@OptIn(SymbolInternals::class)
private fun FirSession.expandedAlias(
    classId: ClassId,
    arguments: List<SignatureType>,
    nullable: Boolean
): SignatureType? {
    val alias = symbolProvider.getClassLikeSymbolByClassId(classId) as? FirTypeAliasSymbol
        ?: return null

    val parameters = alias.fir.typeParameters.map { it.symbol.name }

    val expanded = when (val written = alias.fir.expandedTypeRef) {
        is FirResolvedTypeRef -> written.coneType.signatureType(this)
        else -> written.signatureType(alias.declaringFile(), parameters.toSet())
    } ?: return null

    return expanded.substituted(parameters.zip(arguments).toMap()).nullableIf(nullable)
}

private fun FirFunctionTypeRef.functionType(file: FirFile?, generic: Set<Name>): SignatureType? {
    val types = buildList {
        addAll(listOfNotNull(receiverTypeRef))
        parameters.mapTo(this) { it.returnTypeRef }
        add(returnTypeRef)
    }

    val arguments = types.map { it.signatureType(file, generic) ?: return null }
    val arity = arguments.size - 1

    val classId = if (isSuspend) {
        StandardClassIds.SuspendFunctionN(arity)
    } else {
        StandardClassIds.FunctionN(arity)
    }

    return SignatureType(classId, isMarkedNullable, arguments, receiverTypeRef != null)
}

private fun ConeKotlinType.signatureType(session: FirSession?): SignatureType? {
    if (this is ConeTypeParameterType) {
        return SignatureType(
            classId = TypeParameter,
            nullable = isMarkedNullable,
            arguments = emptyList(),
            parameter = lookupTag.name
        )
    }

    val written = this as? ConeClassLikeType ?: return null
    val type = session?.let { written.fullyExpandedType(it) } ?: written

    val arguments = type.typeArguments.map { argument ->
        if (argument is ConeStarProjection) {
            return@map SignatureType.Star
        }

        val variance = when (argument) {
            is ConeKotlinTypeProjectionIn -> Variance.IN_VARIANCE
            is ConeKotlinTypeProjectionOut -> Variance.OUT_VARIANCE
            else -> Variance.INVARIANT
        }

        argument.type?.signatureType(session)?.withVariance(variance) ?: return null
    }

    return SignatureType(
        classId = type.lookupTag.classId,
        nullable = type.isMarkedNullable,
        arguments = arguments,
        extension = type.isExtensionFunctionType
    )
}

// The attributes of a function type with a receiver, like Row.(Int) -> Unit.
private val ExtensionFunction = ConeAttributes.WithExtensionFunctionType

private val TypeParameter = Remex.Annotation.TypeParameter.classId

private fun FirSession.isObject(classId: ClassId): Boolean {
    val symbol = symbolProvider.getClassLikeSymbolByClassId(classId) as? FirRegularClassSymbol
    return symbol?.classKind == ClassKind.OBJECT
}

// A model that programs hold otherwise than as a twin of its own: a sealed model, which is the
// leaf of its case, or an object, which has no fields.
private fun FirSession.hasNoTwin(classId: ClassId): Boolean {
    val symbol = symbolProvider.getClassLikeSymbolByClassId(classId) as? FirRegularClassSymbol

    return symbol != null && isModel(classId) &&
            (symbol.classKind == ClassKind.OBJECT || symbol.isSealedModel(this))
}

internal fun FirSession.isModel(classId: ClassId): Boolean {
    val symbol = symbolProvider.getClassLikeSymbolByClassId(classId) ?: return false

    return symbol.hasAnnotation(Remex.Annotation.Model.classId, this)
}
