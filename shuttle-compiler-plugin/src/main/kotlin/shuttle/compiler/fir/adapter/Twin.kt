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
import org.jetbrains.kotlin.fir.types.type
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.name.StandardClassIds
import shuttle.compiler.Kotlinx
import shuttle.compiler.Shuttle
import shuttle.compiler.fir.service.automaticMapped
import shuttle.compiler.fir.service.compositeMapper
import shuttle.compiler.fir.service.isAutomaticMapper

///////////////////////////////////////////////////////////////////////////
// Types
///////////////////////////////////////////////////////////////////////////

internal val KotlinBuiltins = listOf(
    StandardClassIds.Boolean,
    StandardClassIds.Byte,
    StandardClassIds.Short,
    StandardClassIds.Int,
    StandardClassIds.Long,
    StandardClassIds.Float,
    StandardClassIds.Double,
    StandardClassIds.Char,
    StandardClassIds.String,
    StandardClassIds.primitiveArrayTypeByElementType.getValue(StandardClassIds.Byte),
)

// The primitive arrays but ByteArray, a builtin, each with the builtin of its elements. Each is
// an array of references, like Array<Int>.
internal val KotlinPrimitiveArrays: Map<ClassId, ClassId> = listOf(
    StandardClassIds.Boolean,
    StandardClassIds.Short,
    StandardClassIds.Int,
    StandardClassIds.Long,
    StandardClassIds.Float,
    StandardClassIds.Double,
    StandardClassIds.Char
).associateBy { StandardClassIds.primitiveArrayTypeByElementType.getValue(it) }

// An existing model keeps its collections. Each travels whole, as the list of its elements.
internal val KotlinCollections = setOf(
    StandardClassIds.List,
    StandardClassIds.Set,
    StandardClassIds.Array
) + KotlinPrimitiveArrays.keys

// Kotlin's Pair and Triple, which travel as the leaves of their parts, like a model.
internal val KotlinPair = ClassId(StandardClassIds.BASE_KOTLIN_PACKAGE, Name.identifier("Pair"))

internal val KotlinTriple =
    ClassId(StandardClassIds.BASE_KOTLIN_PACKAGE, Name.identifier("Triple"))

internal val KotlinTuples = mapOf(
    KotlinPair to Shuttle.Reference.pair,
    KotlinTriple to Shuttle.Reference.triple
)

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
internal fun FirSession.isGenericModel(classId: ClassId): Boolean {
    val symbol = symbolProvider.getClassLikeSymbolByClassId(classId) as? FirRegularClassSymbol
        ?: return false

    return symbol.typeParameterSymbols.isNotEmpty() &&
            Twin.All.any { symbol.hasAnnotation(it.annotation, this) }
}

internal class TwinFunction(
    val name: Name,
    val receiver: ConeKotlinType,
    val returnType: ConeKotlinType,
    val parameters: Map<Name, ConeKotlinType> = emptyMap(),
)

// How a model field maps to a twin field. Anything but Mapped is reported by AdapterChecker.
internal sealed interface TwinField {

    data class Mapped(val type: ConeKotlinType) : TwinField

    data object Unsupported : TwinField

    // A stream in a twin that cannot hold one.
    data object Stream : TwinField

    // A StateFlow or a SharedFlow, which no twin holds.
    data object HotFlow : TwinField

    // A case of a sealed model, which travels only as a value of its sealed class.
    data class Case(val model: ClassId) : TwinField

    // A model without one of the annotations its position allows.
    data class Unannotated(val model: ClassId, val allowed: List<Twin>) : TwinField
}

///////////////////////////////////////////////////////////////////////////
// Twin
///////////////////////////////////////////////////////////////////////////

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
internal fun primaryTwin(twins: List<Twin>): Twin? {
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
// Functions
///////////////////////////////////////////////////////////////////////////

// Importer<Model>.create(): Twin
private fun createFunction(
    importer: ClassId,
    model: ConeClassLikeType,
    twin: ConeClassLikeType
) = TwinFunction(
    name = Shuttle.Adapter.ImportAdapter.create.callableName,
    receiver = importer.constructClassLikeType(arrayOf(model)),
    returnType = twin
)

// DescriptorScope<Twin>.describe()
private fun descriptorFunction(twin: ConeClassLikeType) = TwinFunction(
    name = Shuttle.Adapter.Descriptor.describe.callableName,
    receiver = Shuttle.Adapter.DescriptorScope.classId.constructClassLikeType(arrayOf(twin)),
    returnType = StandardClassIds.Unit.constructClassLikeType()
)

// Exporter<Twin>.describe(): Twin
private fun describeFunction(twin: ConeClassLikeType) = TwinFunction(
    name = Shuttle.Adapter.ExportDescriptor.describe.callableName,
    receiver = Shuttle.Adapter.Exporter.classId.constructClassLikeType(arrayOf(twin)),
    returnType = twin
)

// Exporter<Twin>.describe(): Twin and Converter.convert(export: Twin): Model
private fun exportFunctions(model: ConeClassLikeType, twin: ConeClassLikeType) = listOf(
    describeFunction(twin),
    TwinFunction(
        name = Shuttle.Adapter.ExportAdapter.convert.callableName,
        receiver = Shuttle.Adapter.Converter.classId.constructClassLikeType(),
        returnType = model,
        parameters = mapOf(Shuttle.Adapter.ExportAdapter.export to twin)
    )
)

///////////////////////////////////////////////////////////////////////////
// Import
///////////////////////////////////////////////////////////////////////////

internal sealed class ImportTwin(
    annotation: ClassId,
    predicate: LookupPredicate,
    parentPredicate: DeclarationPredicate,
    private val adapter: ClassId,
    private val importer: ClassId,
) : Twin(Shuttle.Adapter.importName, annotation, predicate, parentPredicate) {

    // The twin of the elements a flow collector field holds.
    protected abstract val collected: Twin

    override val holdsFlows: Boolean get() = true

    // A callback of the client, which the server calls back. Its values leave the server like an
    // output, and its result comes in like an input.
    override fun callback(type: ConeClassLikeType, session: FirSession): TwinField {
        val arguments = type.typeArguments.map { it.type ?: return Unsupported }
        val result = arguments.last()
        val unit = (result as? ConeClassLikeType)?.lookupTag?.classId == StandardClassIds.Unit

        val values = arguments.dropLast(1)

        val supported = values.all { FunctionOutputTwin.field(it, session) is Mapped } &&
                (unit || FunctionInputTwin.field(result, session) is Mapped)

        if (!supported) {
            return Unsupported
        }

        return TwinField.Mapped(
            Shuttle.Reference.clientCallback.constructClassLikeType(arrayOf(type))
        )
    }

    // Collected elements flow out of the invocation.
    override fun stream(
        type: ConeClassLikeType,
        argument: ConeTypeProjection,
        session: FirSession,
        parameters: TypeParameters
    ): TwinField {
        val (wrapper, element) = when (type.classId) {
            Kotlinx.Coroutines.Flow.flow -> {
                Shuttle.Reference.flow to element(argument, session, parameters)
            }

            Kotlinx.Coroutines.Flow.flowCollector -> {
                Shuttle.Reference.flowCollector to collected.element(argument, session, parameters)
            }

            else -> return super.stream(type, argument, session, parameters)
        }

        if (element !is Mapped) {
            return element
        }

        return TwinField.Mapped(wrapper.constructClassLikeType(arrayOf(element.type)))
    }

    override fun supertypes(
        model: ConeClassLikeType,
        twin: ConeClassLikeType
    ): List<ConeClassLikeType> = listOf(
        adapter.constructClassLikeType(arrayOf(model, twin))
    )

    override fun functions(model: ConeClassLikeType, twin: ConeClassLikeType): List<TwinFunction> =
        listOf(createFunction(importer, model, twin))

    override fun argumentAdapter(model: ConeKotlinType, twin: ConeKotlinType): ConeClassLikeType =
        adapter.constructClassLikeType(arrayOf(model, twin))
}

internal data object FunctionInputTwin : ImportTwin(
    annotation = Shuttle.Annotation.FunctionInput.classId,
    predicate = Shuttle.Annotation.FunctionInput.predicate,
    parentPredicate = Shuttle.Annotation.FunctionInput.parentPredicate,
    adapter = Shuttle.Adapter.ImportAdapter.classId,
    importer = Shuttle.Adapter.Importer.classId,
) {

    override val nested: List<Twin> get() = listOf(FunctionInputTwin, FunctionTransferTwin)

    override val isConstructible: Boolean get() = true

    override val keepsHandles: Boolean get() = true

    override val defaultedOptional: Boolean get() = true

    override val collected: Twin get() = FunctionOutputTwin

    override fun supertypes(
        model: ConeClassLikeType,
        twin: ConeClassLikeType
    ): List<ConeClassLikeType> =
        super.supertypes(model, twin) + Shuttle.Adapter.Descriptor.classId.constructClassLikeType(
            arrayOf(twin)
        )

    override fun functions(model: ConeClassLikeType, twin: ConeClassLikeType): List<TwinFunction> =
        super.functions(model, twin) + descriptorFunction(twin)
}

internal data object ProgramInputTwin : ImportTwin(
    annotation = Shuttle.Annotation.ProgramInput.classId,
    predicate = Shuttle.Annotation.ProgramInput.predicate,
    parentPredicate = Shuttle.Annotation.ProgramInput.parentPredicate,
    adapter = Shuttle.Client.Adapter.ReferenceImportAdapter.classId,
    importer = Shuttle.Client.Adapter.ReferenceImporter.classId,
) {

    override val nested: List<Twin> get() = listOf(ProgramInputTwin, ProgramTransferTwin)

    override val collected: Twin get() = ProgramOutputTwin

    override val isConstructible: Boolean get() = true
}

///////////////////////////////////////////////////////////////////////////
// Export
///////////////////////////////////////////////////////////////////////////

internal sealed class ExportTwin(
    annotation: ClassId,
    predicate: LookupPredicate,
    parentPredicate: DeclarationPredicate,
) : Twin(Shuttle.Adapter.exportName, annotation, predicate, parentPredicate) {

    override val nested: List<Twin>
        get() = listOf(FunctionOutputTwin, ProgramOutputTwin, FunctionTransferTwin)

    override fun supertypes(
        model: ConeClassLikeType,
        twin: ConeClassLikeType
    ): List<ConeClassLikeType> = listOf(
        Shuttle.Adapter.ExportAdapter.classId.constructClassLikeType(arrayOf(twin, model))
    )

    override fun functions(model: ConeClassLikeType, twin: ConeClassLikeType): List<TwinFunction> =
        exportFunctions(model, twin)

    override fun argumentAdapter(model: ConeKotlinType, twin: ConeKotlinType): ConeClassLikeType =
        Shuttle.Adapter.ExportAdapter.classId.constructClassLikeType(arrayOf(twin, model))
}

internal data object FunctionOutputTwin : ExportTwin(
    annotation = Shuttle.Annotation.FunctionOutput.classId,
    predicate = Shuttle.Annotation.FunctionOutput.predicate,
    parentPredicate = Shuttle.Annotation.FunctionOutput.parentPredicate,
) {

    override val keepsHandles: Boolean get() = true
}

internal data object ProgramOutputTwin : ExportTwin(
    annotation = Shuttle.Annotation.ProgramOutput.classId,
    predicate = Shuttle.Annotation.ProgramOutput.predicate,
    parentPredicate = Shuttle.Annotation.ProgramOutput.parentPredicate,
) {

    override val nested: List<Twin> get() = super.nested + ProgramTransferTwin

    override val isConstructible: Boolean get() = true

    override val holdsFlows: Boolean get() = true

    // A program returns flows, which the server runs again at each collection.
    override fun stream(
        type: ConeClassLikeType,
        argument: ConeTypeProjection,
        session: FirSession,
        parameters: TypeParameters
    ): TwinField {
        if (type.classId != Kotlinx.Coroutines.Flow.flow) {
            return super.stream(type, argument, session, parameters)
        }

        val element = element(argument, session, parameters)

        if (element !is TwinField.Mapped) {
            return element
        }

        val flow = Shuttle.Reference.flow.constructClassLikeType(arrayOf(element.type))
        return TwinField.Mapped(flow)
    }
}

// A fault model. It may be abstract, as a group that programs catch but never create.
// The server sends a concrete one and the client sends it back for its failing streams, so it is
// transferred both ways. Its nested models are transferred too.
internal data object FaultTwin : ExportTwin(
    annotation = Shuttle.Annotation.Fault.classId,
    predicate = Shuttle.Annotation.Fault.predicate,
    parentPredicate = Shuttle.Annotation.Fault.parentPredicate,
) {

    override val nested: List<Twin> get() = listOf(FunctionTransferTwin)

    override fun supertypes(
        model: ConeClassLikeType,
        twin: ConeClassLikeType
    ): List<ConeClassLikeType> = listOf(
        Shuttle.Adapter.TransferAdapter.classId.constructClassLikeType(arrayOf(model, twin))
    )

    override fun functions(model: ConeClassLikeType, twin: ConeClassLikeType): List<TwinFunction> {
        val create = createFunction(Shuttle.Adapter.Importer.classId, model, twin)
        return listOf(create, descriptorFunction(twin)) + exportFunctions(model, twin)
    }

    override fun abstractSupertypes(
        model: ConeClassLikeType,
        twin: ConeClassLikeType
    ): List<ConeClassLikeType> = listOf(
        Shuttle.Adapter.ExportDescriptor.classId.constructClassLikeType(arrayOf(twin))
    )

    override fun abstractFunctions(
        model: ConeClassLikeType,
        twin: ConeClassLikeType
    ): List<TwinFunction> = listOf(describeFunction(twin))
}

///////////////////////////////////////////////////////////////////////////
// Transfer
///////////////////////////////////////////////////////////////////////////

// A single twin for a model that is both imported and exported. It cannot hold streams.
internal sealed class TransferTwin(
    annotation: ClassId,
    predicate: LookupPredicate,
    parentPredicate: DeclarationPredicate,
    private val adapter: ClassId,
) : Twin(Shuttle.Adapter.transferName, annotation, predicate, parentPredicate) {

    override val nested: List<Twin> get() = listOf(this)

    override fun supertypes(
        model: ConeClassLikeType,
        twin: ConeClassLikeType
    ): List<ConeClassLikeType> = listOf(
        adapter.constructClassLikeType(arrayOf(model, twin))
    )

    override fun argumentAdapter(model: ConeKotlinType, twin: ConeKotlinType): ConeClassLikeType =
        adapter.constructClassLikeType(arrayOf(model, twin))
}

internal data object FunctionTransferTwin : TransferTwin(
    annotation = Shuttle.Annotation.FunctionTransfer.classId,
    predicate = Shuttle.Annotation.FunctionTransfer.predicate,
    parentPredicate = Shuttle.Annotation.FunctionTransfer.parentPredicate,
    adapter = Shuttle.Adapter.TransferAdapter.classId,
) {

    override val isConstructible: Boolean get() = true

    override val keepsHandles: Boolean get() = true

    override fun functions(model: ConeClassLikeType, twin: ConeClassLikeType): List<TwinFunction> {
        val create = createFunction(Shuttle.Adapter.Importer.classId, model, twin)
        return listOf(create, descriptorFunction(twin)) + exportFunctions(model, twin)
    }
}

internal data object ProgramTransferTwin : TransferTwin(
    annotation = Shuttle.Annotation.ProgramTransfer.classId,
    predicate = Shuttle.Annotation.ProgramTransfer.predicate,
    parentPredicate = Shuttle.Annotation.ProgramTransfer.parentPredicate,
    adapter = Shuttle.Client.Adapter.ReferenceTransferAdapter.classId,
) {

    override val isConstructible: Boolean get() = true

    override fun functions(model: ConeClassLikeType, twin: ConeClassLikeType): List<TwinFunction> =
        listOf(createFunction(Shuttle.Client.Adapter.ReferenceImporter.classId, model, twin)) +
                exportFunctions(model, twin)
}

// A function type, suspend or not, like (Int) -> Unit.
private val ConeClassLikeType.isFunctionType: Boolean
    get() {
        val arity = typeArguments.size - 1
        return classId == StandardClassIds.FunctionN(arity) ||
                classId == StandardClassIds.SuspendFunctionN(arity)
    }
