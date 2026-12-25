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
package remex.compiler.fir.adapter

import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.declarations.hasAnnotation
import org.jetbrains.kotlin.fir.declarations.primaryConstructorIfAny
import org.jetbrains.kotlin.fir.extensions.predicate.DeclarationPredicate
import org.jetbrains.kotlin.fir.extensions.predicate.LookupPredicate
import org.jetbrains.kotlin.fir.resolve.fullyExpandedType
import org.jetbrains.kotlin.fir.resolve.providers.symbolProvider
import org.jetbrains.kotlin.fir.resolve.substitution.substitutorByMap
import org.jetbrains.kotlin.fir.resolve.toTypeParameterSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirClassSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirRegularClassSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirTypeParameterSymbol
import org.jetbrains.kotlin.fir.types.ConeClassLikeType
import org.jetbrains.kotlin.fir.types.ConeKotlinType
import org.jetbrains.kotlin.fir.types.ConeTypeParameterType
import org.jetbrains.kotlin.fir.types.ConeTypeProjection
import org.jetbrains.kotlin.fir.types.classId
import org.jetbrains.kotlin.fir.types.constructClassLikeType
import org.jetbrains.kotlin.fir.types.isMarkedNullable
import org.jetbrains.kotlin.fir.types.type
import org.jetbrains.kotlin.fir.types.typeContext
import org.jetbrains.kotlin.fir.types.withNullability
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.name.StandardClassIds
import remex.compiler.KotlinBuiltins
import remex.compiler.KotlinPrimitiveArrays
import remex.compiler.KotlinTuples
import remex.compiler.Kotlinx
import remex.compiler.Remex
import remex.compiler.fir.isObjectModel
import remex.compiler.fir.isSealedCase
import remex.compiler.fir.isSealedModel
import remex.compiler.fir.service.annotation
import remex.compiler.fir.service.automaticMapped
import remex.compiler.fir.service.compositeMapper
import remex.compiler.fir.service.isAutomaticMapper

internal sealed class Twin(
    val annotation: ClassId,
    val predicate: LookupPredicate,
    val parentPredicate: DeclarationPredicate,
) {

    /**
     * Twins a program builds, through an invoke operator on the model companion: those of
     * models. A program only catches a fault.
     */
    open val isConstructible: Boolean
        get() = false

    /**
     * What the companion of the model implements: ModelAdapter<Model, Twin>. A sealed model has
     * no twin of its own, its values are sealed references, so its companion is a
     * SealedAdapter<Model>. An abstract model is never read nor written, so its companion only
     * describes its twin. Only a fault may be abstract.
     */
    fun supertype(model: ClassId, abstract: Boolean, sealed: Boolean): ConeClassLikeType {
        val [modelType, twinType] = types(model)

        return when {
            sealed -> Remex.Adapter.Sealed.adapter.constructClassLikeType(arrayOf(modelType))
            abstract -> descriptorSupertype(twinType)
            else -> genericSupertype(modelType, twinType)
        }
    }

    /**
     * The single walk of the twin, which a sealed model lacks.
     */
    fun functions(model: ClassId, sealed: Boolean): List<TwinFunction> =
        if (sealed) emptyList() else listOf(fieldsFunction(types(model).second))

    /**
     * The twin of a model.
     */
    fun twinType(model: ClassId): ConeClassLikeType = types(model).second

    /**
     * The supertype and the functions of the adapter of a generic model, whose model and twin
     * types carry the type parameters of the adapter.
     */
    fun genericSupertype(model: ConeKotlinType, twin: ConeKotlinType): ConeClassLikeType =
        Remex.Adapter.modelAdapter.constructClassLikeType(arrayOf(model, twin))

    fun genericFunctions(model: ConeClassLikeType, twin: ConeClassLikeType): List<TwinFunction> =
        buildList {
            addAll(genericCodecFunctions(model))
            add(fieldsFunction(twin))
            addAll(equalityFunctions())
        }

    /**
     * The names of the functions of the adapter of a generic [model].
     */
    fun genericFunctionNames(model: ClassId): List<Name> {
        val [modelType, twinType] = types(model)
        return genericFunctions(modelType, twinType).map { it.name }
    }

    /**
     * The adapter the adapter of a generic model takes for a type argument, from its model and
     * twin types.
     */
    fun argumentAdapter(model: ConeKotlinType, twin: ConeKotlinType): ConeClassLikeType =
        Remex.Adapter.adapter.constructClassLikeType(arrayOf(model, twin))

    private fun types(model: ClassId): Pair<ConeClassLikeType, ConeClassLikeType> {
        val twin = model.createNestedClassId(Remex.Adapter.referenceName)
        return model.constructClassLikeType() to twin.constructClassLikeType()
    }

    // A defaulted field of a model that says so may be left out, so it travels like a nullable
    // one. A nullable one may also be given as null, so its optional value sits behind a
    // presence.
    private fun FirClassSymbol<*>.leavesOut(session: FirSession): Boolean =
        annotation(Remex.Annotation.Defaulted.classId, session) != null

    // An object has no fields, and reading its constructor would ask for its own members.
    // The type parameters of a generic model are the types its twin gives them.
    fun fields(
        model: FirClassSymbol<*>,
        session: FirSession,
        parameters: TypeParameters = TypeParameters.None
    ): Map<Name, ConeKotlinType> =
        model.takeIf { !it.isObjectModel }?.primaryConstructorIfAny(session)
            ?.valueParameterSymbols.orEmpty()
            .mapNotNull { parameter ->
                val type = parameter.resolvedReturnType
                val defaulted = model.leavesOut(session) && parameter.hasDefaultValue
                val nullable = type.isMarkedNullable

                val field = if (defaulted && !nullable) {
                    type.withNullability(true, session.typeContext)
                } else {
                    type
                }

                val mapped = (field(field, session, parameters) as? TwinField.Mapped)?.type
                    ?: return@mapNotNull null

                val twinType = if (defaulted && nullable) {
                    optional(mapped)
                } else {
                    mapped
                }

                parameter.name to twinType
            }
            .toMap()

    /**
     * A model holds a callback of the client, a fault none.
     */
    protected open fun callback(
        type: ConeClassLikeType,
        session: FirSession,
        parameters: TypeParameters
    ): TwinField = Unsupported

    fun field(
        type: ConeKotlinType,
        session: FirSession,
        parameters: TypeParameters = TypeParameters.None
    ): TwinField {
        typeParameter(type, session, parameters)?.let { return it }

        if (type !is ConeClassLikeType) {
            return Unsupported
        }

        // Aliases map like the types they stand for.
        val expanded = type.fullyExpandedType(session)
        val argument = expanded.typeArguments.singleOrNull()

        // A function type is a callback of the client, which only an input holds.
        if (expanded.isFunctionType) {
            return callback(expanded, session, parameters)
        }

        // A composite travels as its transfer, through the mapper its type carries.
        // A nullable one travels like a nullable model, behind a presence leaf.
        val mapper = session.compositeMapper(expanded.classId)

        if (mapper != null) {
            val composite = composite(expanded, mapper, session)

            if (!expanded.isMarkedNullable) {
                return TwinField.Mapped(composite)
            }

            return TwinField.Mapped(optional(composite))
        }

        sealed(expanded, session)?.let { return it }

        // A server handle stays on the server. A nullable one travels behind a presence leaf.
        if (expanded.classId == Remex.Handle.serverHandle && argument != null) {
            val handle = Remex.Reference.handle.constructClassLikeType(arrayOf(argument))
            return TwinField.Mapped(if (expanded.isMarkedNullable) optional(handle) else handle)
        }

        // A resource handle travels as the resource's id, in both directions.
        // A nullable one travels like a nullable model, behind a presence leaf.
        if (expanded.classId == Remex.Handle.resourceHandle && argument != null) {
            val resource = resource(argument)

            if (!expanded.isMarkedNullable) {
                return TwinField.Mapped(resource)
            }

            return TwinField.Mapped(optional(resource))
        }

        // A map travels whole, as its entries. A nullable one travels behind a presence leaf.
        if (expanded.classId == StandardClassIds.Map) {
            return map(expanded, session, parameters)
        }

        // A pair or a triple is like a model of its parts. A nullable one travels behind a
        // presence leaf.
        if (expanded.classId in KotlinTuples) {
            return tuple(expanded, session, parameters)
        }

        // A generic model has the twin of its type arguments. A nullable one travels behind a
        // presence leaf.
        if (session.isGenericModel(expanded.classId)) {
            val nonNull = expanded.classId.constructClassLikeType(expanded.typeArguments)
            val model = element(nonNull, session, parameters)
            val twin = (model as? TwinField.Mapped)?.type ?: return model

            return TwinField.Mapped(if (expanded.isMarkedNullable) optional(twin) else twin)
        }

        val plain = expanded.typeArguments.isEmpty()

        // A nullable model has the twin of its model, behind a presence leaf.
        if (expanded.isMarkedNullable && plain && expanded.classId !in Builtins) {
            val model = element(expanded.classId.constructClassLikeType(), session, parameters)
            val twin = (model as? TwinField.Mapped)?.type ?: return model

            return TwinField.Mapped(optional(twin))
        }

        if (argument == null) {
            return element(expanded, session, parameters)
        }

        Collections[expanded.classId]?.let { reference ->
            return collection(expanded, argument, reference, session, parameters)
        }

        // A nullable stream travels like a nullable model, behind a presence leaf.
        val stream = stream(expanded, argument, session, parameters)

        if (!expanded.isMarkedNullable || stream !is TwinField.Mapped) {
            return stream
        }

        return TwinField.Mapped(optional(stream.type))
    }

    // A collection travels whole in every twin, its elements like nested models.
    // A nullable one travels behind a presence leaf, like a nullable model.
    private fun collection(
        type: ConeClassLikeType,
        argument: ConeTypeProjection,
        reference: ClassId,
        session: FirSession,
        parameters: TypeParameters
    ): TwinField {
        val element = element(argument, session, parameters)

        if (element !is TwinField.Mapped) {
            return element
        }

        val collection = reference.constructClassLikeType(arrayOf(element.type))

        return TwinField.Mapped(if (type.isMarkedNullable) optional(collection) else collection)
    }

    // CompositeReference<Value, Mapper>, the transfer form of a composite.
    // The mapper of an enum or of a sealed hierarchy of objects is generic, like
    // EnumMapper<Status>, and a sealed hierarchy maps its root.
    private fun composite(
        type: ConeClassLikeType,
        mapper: ClassId,
        session: FirSession
    ): ConeClassLikeType {
        val value = type.classId.constructClassLikeType(type.typeArguments)

        val mapperType = if (mapper.isAutomaticMapper) {
            val mapped = session.automaticMapped(type.classId, mapper)
            mapper.constructClassLikeType(arrayOf(mapped.constructClassLikeType()))
        } else {
            mapper.constructClassLikeType()
        }

        val arguments = arrayOf(value, mapperType)

        return Remex.Reference.composite.constructClassLikeType(arguments)
    }

    // ResourceReference<Marker>, which travels as the resource's id.
    private fun resource(marker: ConeTypeProjection): ConeClassLikeType =
        Remex.Reference.resource.constructClassLikeType(arrayOf(marker))

    // The parts are mapped like the elements of a collection.
    private fun tuple(
        type: ConeClassLikeType,
        session: FirSession,
        parameters: TypeParameters
    ): TwinField {
        val parts = type.typeArguments.map { element(it, session, parameters) }
        val mapped = parts.filterIsInstance<TwinField.Mapped>()

        if (mapped.size < parts.size) {
            return parts.first { it !is TwinField.Mapped }
        }

        val arguments = mapped.map { it.type }.toTypedArray<ConeTypeProjection>()
        val tuple = KotlinTuples.getValue(type.classId).constructClassLikeType(arguments)

        return TwinField.Mapped(if (type.isMarkedNullable) optional(tuple) else tuple)
    }

    private fun map(
        type: ConeClassLikeType,
        session: FirSession,
        parameters: TypeParameters
    ): TwinField {
        val [key, value] = type.typeArguments.map { element(it, session, parameters) }

        if (key !is TwinField.Mapped) {
            return key
        }

        if (value !is TwinField.Mapped) {
            return value
        }

        val map = Remex.Reference.map.constructClassLikeType(arrayOf(key.type, value.type))
        return TwinField.Mapped(if (type.isMarkedNullable) optional(map) else map)
    }

    /**
     * Flows and flow collectors, which a model may hold and a fault may not.
     */
    protected open fun stream(
        type: ConeClassLikeType,
        argument: ConeTypeProjection,
        session: FirSession,
        parameters: TypeParameters
    ): TwinField = when (type.classId) {
        in Kotlinx.Coroutines.Flow.streams -> Stream
        in Kotlinx.Coroutines.Flow.hot -> HotFlow
        else -> Unsupported
    }

    internal fun element(
        type: ConeTypeProjection,
        session: FirSession,
        parameters: TypeParameters = TypeParameters.None
    ): TwinField {
        if (type is ConeKotlinType) {
            typeParameter(type, session, parameters)?.let { return it }
        }

        if (type !is ConeClassLikeType) {
            return Unsupported
        }

        val expanded = type.fullyExpandedType(session)
        val argument = expanded.typeArguments.singleOrNull()

        // A sealed element is one leaf, null for an absent value, like a nullable sealed field.
        sealed(expanded, session)?.let { return it }

        // A nullable element travels behind a presence leaf, like a nullable field. A nullable
        // builtin is its own optional.
        if (expanded.isMarkedNullable && expanded.classId !in Builtins) {
            val nonNull = expanded.classId.constructClassLikeType(expanded.typeArguments)
            val inner = element(nonNull, session, parameters)

            return if (inner is TwinField.Mapped) TwinField.Mapped(optional(inner.type)) else inner
        }

        // A composite travels as its transfer, a resource handle as its id, like a field.
        val mapper = session.compositeMapper(expanded.classId)

        if (mapper != null) {
            return TwinField.Mapped(composite(expanded, mapper, session))
        }

        if (expanded.classId == Remex.Handle.resourceHandle && argument != null) {
            return TwinField.Mapped(resource(argument))
        }

        if (expanded.classId == Remex.Handle.serverHandle && argument != null) {
            val handle = Remex.Reference.handle.constructClassLikeType(arrayOf(argument))
            return TwinField.Mapped(handle)
        }

        // A collection may hold collections and maps, each a leaf of its element.
        val reference = Collections[expanded.classId]

        if (reference != null && argument != null) {
            return collection(expanded, argument, reference, session, parameters)
        }

        if (expanded.classId == StandardClassIds.Map) {
            return map(expanded, session, parameters)
        }

        if (expanded.classId in KotlinTuples) {
            return tuple(expanded, session, parameters)
        }

        KotlinPrimitiveArrays[expanded.classId]?.let { element ->
            val builtin = Builtins.getValue(element).constructClassLikeType()
            val array = Remex.Reference.array.constructClassLikeType(arrayOf(builtin))

            return TwinField.Mapped(array)
        }

        if (session.isGenericModel(expanded.classId)) {
            return genericTwin(expanded, session, parameters)
        }

        if (expanded.typeArguments.isNotEmpty()) {
            return Unsupported
        }

        val builtin = Builtins[expanded.classId]?.constructClassLikeType()

        if (builtin != null) {
            val mapped = if (expanded.isMarkedNullable) {
                optional(builtin)
            } else {
                builtin
            }

            return TwinField.Mapped(mapped)
        }

        val symbol = session.symbolProvider.getClassLikeSymbolByClassId(expanded.classId)
            ?: return Unsupported

        // A model and a fault only hold models.
        if (!symbol.hasAnnotation(Remex.Annotation.Model.classId, session)) {
            return TwinField.Unannotated(expanded.classId)
        }

        return TwinField.Mapped(twinType(expanded.classId))
    }

    // The twin of a generic model, of the Kotlin type and the twin of each type argument, like
    // Page.Reference<User, User.Reference>.
    private fun genericTwin(
        type: ConeClassLikeType,
        session: FirSession,
        parameters: TypeParameters
    ): TwinField {
        val symbol = session.symbolProvider.getClassLikeSymbolByClassId(type.classId)
            ?: return Unsupported

        if (!symbol.hasAnnotation(Remex.Annotation.Model.classId, session)) {
            return TwinField.Unannotated(type.classId)
        }

        val arguments = type.typeArguments.map { element(it, session, parameters) }
        arguments.firstOrNull { it !is TwinField.Mapped }?.let { return it }

        val types = type.typeArguments.zip(arguments) { argument, mapped ->
            val kotlinType = argument.type ?: return Unsupported
            listOf(parameters.kotlinType(kotlinType, session), (mapped as TwinField.Mapped).type)
        }

        val twinId = type.classId.createNestedClassId(Remex.Adapter.referenceName)
        return TwinField.Mapped(twinId.constructClassLikeType(types.flatten().toTypedArray()))
    }

    /**
     * Whether the type is one of the type [parameters] of the model, nullable or not.
     */
    protected fun isTypeParameter(
        type: ConeKotlinType,
        session: FirSession,
        parameters: TypeParameters
    ): Boolean = (type as? ConeTypeParameterType)?.toTypeParameterSymbol(session) in parameters

    // A type parameter of a generic model is the type its twin gives it. A nullable one is an
    // optional of it, travelling behind a presence like a nullable model, whatever its argument.
    // Null for any other type.
    private fun typeParameter(
        type: ConeKotlinType,
        session: FirSession,
        parameters: TypeParameters
    ): TwinField? {
        val parameter = (type as? ConeTypeParameterType)?.toTypeParameterSymbol(session)
            ?: return null

        val mapped = parameters.twins[parameter] ?: return Unsupported

        return TwinField.Mapped(if (type.isMarkedNullable) optional(mapped) else mapped)
    }

    // A sealed model is one leaf, nullable or not, like SealedReference<SqlValue?>. A case of one
    // travels only as a value of its sealed class. Null for any other type.
    private fun sealed(type: ConeClassLikeType, session: FirSession): TwinField? {
        val symbol = session.symbolProvider.getClassLikeSymbolByClassId(type.classId)
            as? FirClassSymbol<*> ?: return null

        if (symbol.isSealedCase(session)) {
            return TwinField.Case(type.classId)
        }

        if (!symbol.isSealedModel(session)) {
            return null
        }

        if (!symbol.hasAnnotation(Remex.Annotation.Model.classId, session)) {
            return TwinField.Unannotated(type.classId)
        }

        val model = type.classId.constructClassLikeType(isMarkedNullable = type.isMarkedNullable)
        return TwinField.Mapped(Remex.Reference.sealed.constructClassLikeType(arrayOf(model)))
    }

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    companion object {

        val All: List<Twin>
            get() = listOf(ModelTwin, FaultTwin)
    }
}

///////////////////////////////////////////////////////////////////////////
// Sealed case
///////////////////////////////////////////////////////////////////////////

/**
 * SealedCaseType<Model, Twin>, which the companion of a case of a sealed model also implements,
 * with the twin that programs build and read the case as.
 */
internal fun caseSupertype(model: ClassId, twins: List<Twin>): ConeClassLikeType? {
    val twin = twins.firstOrNull()?.twinType(model) ?: return null
    val arguments = arrayOf<ConeTypeProjection>(model.constructClassLikeType(), twin)

    return Remex.Adapter.Sealed.caseType.constructClassLikeType(arguments)
}

///////////////////////////////////////////////////////////////////////////
// Types
///////////////////////////////////////////////////////////////////////////

// The reference of each Kotlin collection.
private val Collections = mapOf(
    StandardClassIds.List to Remex.Reference.list,
    StandardClassIds.Set to Remex.Reference.set,
    StandardClassIds.Array to Remex.Reference.array
)

// The reference of each Kotlin builtin.
private val Builtins = KotlinBuiltins.zip(Remex.Reference.builtins).toMap()

private fun optional(type: ConeKotlinType): ConeClassLikeType =
    Remex.Reference.optional.constructClassLikeType(arrayOf(type))

/**
 * The types a twin gives the type parameters of a generic model: the twin of each argument, which
 * types the values, and the Kotlin type of each argument, which types the callbacks.
 *
 * @property twins the twin standing for each type parameter
 * @property types the Kotlin type standing for each type parameter
 */
internal class TypeParameters(
    val twins: Map<FirTypeParameterSymbol, ConeKotlinType>,
    val types: Map<FirTypeParameterSymbol, ConeKotlinType>
) {

    /**
     * Whether [parameter] is one of the type parameters.
     */
    operator fun contains(parameter: FirTypeParameterSymbol?): Boolean = parameter in twins

    /**
     * The Kotlin type of [type], each type parameter replaced by the type standing for it.
     */
    fun kotlinType(type: ConeKotlinType, session: FirSession): ConeKotlinType =
        substitutorByMap(types, session).substituteOrSelf(type)

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    companion object {

        /**
         * The type parameters of a model that has none.
         */
        val None = TypeParameters(emptyMap(), emptyMap())
    }
}

// A model with type parameters, like Page<T>. Each use gives them their type.
private fun FirSession.isGenericModel(classId: ClassId): Boolean {
    val symbol = symbolProvider.getClassLikeSymbolByClassId(classId) as? FirRegularClassSymbol
        ?: return false

    return symbol.typeParameterSymbols.isNotEmpty() &&
            Twin.All.any { symbol.hasAnnotation(it.annotation, this) }
}

// A function type, suspend or not, like (Int) -> Unit.
private val ConeClassLikeType.isFunctionType: Boolean
    get() {
        val arity = typeArguments.size - 1
        return classId == StandardClassIds.FunctionN(arity) ||
                classId == StandardClassIds.SuspendFunctionN(arity)
    }
