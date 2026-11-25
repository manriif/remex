package shuttle.compiler.fir.adapter

import shuttle.compiler.fir.isObjectModel
import shuttle.compiler.fir.isSealedModel
import shuttle.compiler.fir.isSealedCase
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.declarations.hasAnnotation
import org.jetbrains.kotlin.fir.declarations.primaryConstructorIfAny
import org.jetbrains.kotlin.fir.extensions.predicate.DeclarationPredicate
import org.jetbrains.kotlin.fir.extensions.predicate.LookupPredicate
import org.jetbrains.kotlin.fir.resolve.fullyExpandedType
import org.jetbrains.kotlin.fir.resolve.providers.symbolProvider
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
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.name.StandardClassIds
import shuttle.compiler.KotlinBuiltins
import shuttle.compiler.KotlinPrimitiveArrays
import shuttle.compiler.KotlinTuples
import shuttle.compiler.Kotlinx
import shuttle.compiler.Shuttle
import shuttle.compiler.fir.service.automaticMapped
import shuttle.compiler.fir.service.compositeMapper
import shuttle.compiler.fir.service.isAutomaticMapper

internal sealed class Twin(
    val name: Name,
    val annotation: ClassId,
    val predicate: LookupPredicate,
    val parentPredicate: DeclarationPredicate,
) {

    // Twins whose models may be nested in this twin's model.
    protected abstract val nested: List<Twin>

    // Twins a program builds, through an invoke operator on the model companion: those of
    // programs, and the inputs it passes to functions.
    open val isConstructible: Boolean get() = false

    // Twins that never leave the server, so they may hold server handles: those of functions.
    // AdapterChecker reports a handle in any other.
    open val keepsHandles: Boolean get() = false

    // Twins whose models may hold flows, through their nested models too: inputs and program
    // outputs. AdapterChecker reports a flow in any other.
    open val holdsFlows: Boolean get() = false

    protected abstract fun supertypes(
        model: ConeClassLikeType,
        twin: ConeClassLikeType
    ): List<ConeClassLikeType>

    protected abstract fun functions(
        model: ConeClassLikeType,
        twin: ConeClassLikeType
    ): List<TwinFunction>

    // An abstract model is never converted, so its companion only describes the twin.
    // Only a fault may be abstract.
    protected open fun abstractSupertypes(
        model: ConeClassLikeType,
        twin: ConeClassLikeType
    ): List<ConeClassLikeType> = supertypes(model, twin)

    protected open fun abstractFunctions(
        model: ConeClassLikeType,
        twin: ConeClassLikeType
    ): List<TwinFunction> = functions(model, twin)

    // A sealed model has no twin of its own, its values are sealed references.
    fun supertypes(model: ClassId, abstract: Boolean, sealed: Boolean): List<ConeClassLikeType> {
        val (modelType, twinType) = types(model, sealed)

        return if (abstract && !sealed) {
            abstractSupertypes(modelType, twinType)
        } else {
            supertypes(modelType, twinType)
        }
    }

    fun functions(model: ClassId, abstract: Boolean, sealed: Boolean): List<TwinFunction> {
        val (modelType, twinType) = types(model, sealed)

        return if (abstract && !sealed) {
            abstractFunctions(modelType, twinType)
        } else {
            functions(modelType, twinType)
        }
    }

    // The twin of a model, the sealed reference of a sealed one.
    fun twinType(model: ClassId, sealed: Boolean): ConeClassLikeType = types(model, sealed).second

    // The supertypes and functions of the adapter of a generic model, whose model and twin types
    // carry the type parameters of the adapter.
    fun genericSupertypes(model: ConeClassLikeType, twin: ConeClassLikeType) =
        supertypes(model, twin)

    fun genericFunctions(model: ConeClassLikeType, twin: ConeClassLikeType) =
        functions(model, twin)

    // The adapter the adapter of a generic model takes for a type argument, from its model and
    // twin types.
    abstract fun argumentAdapter(model: ConeKotlinType, twin: ConeKotlinType): ConeClassLikeType

    private fun types(model: ClassId, sealed: Boolean): Pair<ConeClassLikeType, ConeClassLikeType> {
        val modelType = model.constructClassLikeType()

        if (sealed) {
            return modelType to Shuttle.Reference.sealed.constructClassLikeType(arrayOf(modelType))
        }

        return modelType to model.createNestedClassId(name).constructClassLikeType()
    }

    // A defaulted field of a function input may be left out, so it travels like a nullable one.
    // A nullable one may also be given as null, so its optional value sits behind a presence.
    protected open val defaultedOptional: Boolean get() = false

    // An object has no fields, and reading its constructor would ask for its own members.
    // The type parameters of a generic model are the types its twin gives them.
    fun fields(
        model: FirClassSymbol<*>,
        session: FirSession,
        parameters: TypeParameters = emptyMap()
    ): Map<Name, ConeKotlinType> =
        model.takeIf { !it.isObjectModel }?.primaryConstructorIfAny(session)
            ?.valueParameterSymbols.orEmpty()
            .mapNotNull { parameter ->
                val type = parameter.resolvedReturnType
                val defaulted = defaultedOptional && parameter.hasDefaultValue
                val nullable = type.isMarkedNullable

                val field = if (defaulted && !nullable && type is ConeClassLikeType) {
                    type.lookupTag.classId.constructClassLikeType(type.typeArguments, true)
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

    // Only an input holds a callback of the client.
    protected open fun callback(type: ConeClassLikeType, session: FirSession): TwinField =
        Unsupported

    fun field(
        type: ConeKotlinType,
        session: FirSession,
        parameters: TypeParameters = emptyMap()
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
            return callback(expanded, session)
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
        if (expanded.classId == Shuttle.Handle.serverHandle && argument != null) {
            val handle = Shuttle.Reference.handle.constructClassLikeType(arrayOf(argument))
            return TwinField.Mapped(if (expanded.isMarkedNullable) optional(handle) else handle)
        }

        // A resource handle travels as the resource's id, in both directions.
        // A nullable one travels like a nullable model, behind a presence leaf.
        if (expanded.classId == Shuttle.Resource.handle && argument != null) {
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

        // A nullable model has the twin of its model, behind a presence leaf.
        if (expanded.isMarkedNullable && argument == null && expanded.classId !in Builtins) {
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

        // A nullable stream or collection travels like a nullable model, behind a presence leaf.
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

        return Shuttle.Reference.composite.constructClassLikeType(arguments)
    }

    // ResourceReference<Marker>, which travels as the resource's id.
    private fun resource(marker: ConeTypeProjection): ConeClassLikeType =
        Shuttle.Reference.resource.constructClassLikeType(arrayOf(marker))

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
        val (key, value) = type.typeArguments.map { element(it, session, parameters) }

        if (key !is TwinField.Mapped) {
            return key
        }

        if (value !is TwinField.Mapped) {
            return value
        }

        val map = Shuttle.Reference.map.constructClassLikeType(arrayOf(key.type, value.type))
        return TwinField.Mapped(if (type.isMarkedNullable) optional(map) else map)
    }

    // Flows and flow collectors. Only inputs may hold them, and program outputs flows.
    protected open fun stream(
        type: ConeClassLikeType,
        argument: ConeTypeProjection,
        session: FirSession,
        parameters: TypeParameters
    ): TwinField = when (type.classId) {
        in Streams -> Stream
        in Kotlinx.Coroutines.Flow.hot -> HotFlow
        else -> Unsupported
    }

    internal fun element(
        type: ConeTypeProjection,
        session: FirSession,
        parameters: TypeParameters = emptyMap()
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

        if (expanded.classId == Shuttle.Resource.handle && argument != null) {
            return TwinField.Mapped(resource(argument))
        }

        if (expanded.classId == Shuttle.Handle.serverHandle && argument != null) {
            val handle = Shuttle.Reference.handle.constructClassLikeType(arrayOf(argument))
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
            val array = Shuttle.Reference.array.constructClassLikeType(arrayOf(builtin))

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

        val twin = nested.firstOrNull { symbol.hasAnnotation(it.annotation, session) }
            ?: return TwinField.Unannotated(expanded.classId, nested)

        return TwinField.Mapped(
            expanded.classId.createNestedClassId(twin.name).constructClassLikeType()
        )
    }

    // The twin of a generic model, of the twins of its type arguments, like
    // Page.Export<User.Export>.
    private fun genericTwin(
        type: ConeClassLikeType,
        session: FirSession,
        parameters: TypeParameters
    ): TwinField {
        val symbol = session.symbolProvider.getClassLikeSymbolByClassId(type.classId)
            ?: return Unsupported

        val twin = nested.firstOrNull { symbol.hasAnnotation(it.annotation, session) }
            ?: return TwinField.Unannotated(type.classId, nested)

        val arguments = type.typeArguments.map { element(it, session, parameters) }
        arguments.firstOrNull { it !is TwinField.Mapped }?.let { return it }

        val types = arguments.map { (it as TwinField.Mapped).type }
        val twinId = type.classId.createNestedClassId(twin.name)

        return TwinField.Mapped(twinId.constructClassLikeType(types.toTypedArray()))
    }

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

        val mapped = parameters[parameter] ?: return Unsupported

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

        if (nested.none { symbol.hasAnnotation(it.annotation, session) }) {
            return TwinField.Unannotated(type.classId, nested)
        }

        val model = type.classId.constructClassLikeType(isMarkedNullable = type.isMarkedNullable)
        return TwinField.Mapped(Shuttle.Reference.sealed.constructClassLikeType(arrayOf(model)))
    }

    companion object {

        val All: List<Twin>
            get() = listOf(
                FunctionInputTwin,
                ProgramInputTwin,
                FunctionOutputTwin,
                ProgramOutputTwin,
                FaultTwin,
                FunctionTransferTwin,
                ProgramTransferTwin
            )
    }
}

///////////////////////////////////////////////////////////////////////////
// Primary twin
///////////////////////////////////////////////////////////////////////////

// The twin programs build and read a model as: that of a program, else the input a function takes,
// else the first. A case of a sealed model narrows to it.
private fun primaryTwin(twins: List<Twin>): Twin? {
    val constructible = twins.filter { it.isConstructible }
    val functions = setOf(FunctionInputTwin, FunctionTransferTwin)

    return constructible.firstOrNull { it !in functions } ?: constructible.firstOrNull()
        ?: twins.firstOrNull()
}

// The sealed types a model companion implements: SealedType for a sealed model, SealedCaseType of
// its primary twin for a case.
internal fun sealedSupertypes(
    model: ClassId,
    twins: List<Twin>,
    sealed: Boolean,
    case: Boolean
): List<ConeClassLikeType> {
    val modelType = model.constructClassLikeType()

    return when {
        sealed -> listOf(Shuttle.Adapter.Sealed.type.constructClassLikeType(arrayOf(modelType)))

        case -> {
            val twin = primaryTwin(twins)?.twinType(model, sealed = false) ?: return emptyList()
            val arguments = arrayOf<ConeTypeProjection>(modelType, twin)

            listOf(Shuttle.Adapter.Sealed.caseType.constructClassLikeType(arguments))
        }

        else -> emptyList()
    }
}

///////////////////////////////////////////////////////////////////////////
// Types
///////////////////////////////////////////////////////////////////////////

// The reference of each Kotlin collection.
private val Collections = mapOf(
    StandardClassIds.List to Shuttle.Reference.list,
    StandardClassIds.Set to Shuttle.Reference.set,
    StandardClassIds.Array to Shuttle.Reference.array
)

// The reference of each Kotlin builtin.
private val Builtins = KotlinBuiltins.zip(Shuttle.Reference.builtins).toMap()

private fun optional(type: ConeKotlinType): ConeClassLikeType =
    Shuttle.Reference.optional.constructClassLikeType(arrayOf(type))

private val Streams = Kotlinx.Coroutines.Flow.streams

// The type a twin gives each type parameter of a generic model.
internal typealias TypeParameters = Map<FirTypeParameterSymbol, ConeKotlinType>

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
