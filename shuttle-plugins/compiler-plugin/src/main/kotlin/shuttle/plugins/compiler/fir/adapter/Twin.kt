package shuttle.plugins.compiler.fir.adapter

import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.declarations.hasAnnotation
import org.jetbrains.kotlin.fir.declarations.primaryConstructorIfAny
import org.jetbrains.kotlin.fir.extensions.predicate.DeclarationPredicate
import org.jetbrains.kotlin.fir.extensions.predicate.LookupPredicate
import org.jetbrains.kotlin.fir.resolve.fullyExpandedType
import org.jetbrains.kotlin.fir.resolve.providers.symbolProvider
import org.jetbrains.kotlin.fir.symbols.impl.FirClassSymbol
import org.jetbrains.kotlin.fir.types.ConeClassLikeType
import org.jetbrains.kotlin.fir.types.ConeKotlinType
import org.jetbrains.kotlin.fir.types.ConeTypeProjection
import org.jetbrains.kotlin.fir.types.classId
import org.jetbrains.kotlin.fir.types.constructClassLikeType
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.name.StandardClassIds
import shuttle.plugins.compiler.Kotlinx
import shuttle.plugins.compiler.Shuttle
import shuttle.plugins.compiler.fir.service.visibleComposites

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

// Imported as flows, so an existing model keeps its collections.
internal val KotlinCollections = setOf(
    StandardClassIds.List,
    StandardClassIds.Set,
    StandardClassIds.Array
)

internal class TwinTypes(
    builtins: List<ClassId>,
    val optional: ClassId,
    val flow: ClassId,
    val flowCollector: ClassId,
    val resource: ClassId,
    val composite: ClassId,
) {

    val builtins = KotlinBuiltins.zip(builtins).toMap()

    companion object {

        val Primitives = TwinTypes(
            builtins = Shuttle.Primitive.builtins,
            optional = Shuttle.Primitive.optional,
            flow = Shuttle.Primitive.flow,
            flowCollector = Shuttle.Primitive.flowCollector,
            resource = Shuttle.Primitive.resource,
            composite = Shuttle.Primitive.composite,
        )

        val References = TwinTypes(
            builtins = Shuttle.Client.Dsl.Reference.builtins,
            optional = Shuttle.Client.Dsl.Reference.optional,
            flow = Shuttle.Client.Dsl.Reference.flow,
            flowCollector = Shuttle.Client.Dsl.Reference.flowCollector,
            resource = Shuttle.Client.Dsl.Reference.resource,
            composite = Shuttle.Client.Dsl.Reference.composite,
        )
    }
}

private val Streams = setOf(Kotlinx.Coroutines.Flow.flow, Kotlinx.Coroutines.Flow.flowCollector)

internal class TwinFunction(
    val name: Name,
    val receiver: ConeKotlinType,
    val returnType: ConeKotlinType,
    val parameters: Map<Name, ConeKotlinType> = emptyMap(),
)

// How a model field maps to a twin field. Anything but Mapped is reported by AdapterChecker.
internal sealed interface TwinField {

    data class Mapped(val type: ConeClassLikeType) : TwinField

    data object Unsupported : TwinField

    // A stream in a twin that cannot hold one.
    data object Stream : TwinField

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
    protected val types: TwinTypes,
) {

    // Twins whose models may be nested in this twin's model.
    protected abstract val nested: List<Twin>

    // Twins a program builds, through an invoke operator on the model companion: those of
    // programs, and the inputs it passes to functions.
    open val isConstructible: Boolean get() = false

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

    fun supertypes(model: ClassId, abstract: Boolean): List<ConeClassLikeType> {
        val (modelType, twinType) = types(model)

        return if (abstract) {
            abstractSupertypes(modelType, twinType)
        } else {
            supertypes(modelType, twinType)
        }
    }

    fun functions(model: ClassId, abstract: Boolean): List<TwinFunction> {
        val (modelType, twinType) = types(model)

        return if (abstract) {
            abstractFunctions(modelType, twinType)
        } else {
            functions(modelType, twinType)
        }
    }

    private fun types(model: ClassId): Pair<ConeClassLikeType, ConeClassLikeType> =
        model.constructClassLikeType() to model.createNestedClassId(name).constructClassLikeType()

    // A defaulted field of a function input may be left out, so it travels like a nullable one.
    // A nullable one may also be given as null, so its optional value sits behind a presence.
    protected open val defaultedOptional: Boolean get() = false

    fun fields(model: FirClassSymbol<*>, session: FirSession): Map<Name, ConeClassLikeType> =
        model.primaryConstructorIfAny(session)?.valueParameterSymbols.orEmpty()
            .mapNotNull { parameter ->
                val type = parameter.resolvedReturnType as? ConeClassLikeType
                    ?: return@mapNotNull null

                val defaulted = defaultedOptional && parameter.hasDefaultValue
                val nullable = type.isMarkedNullable

                val field = if (defaulted && !nullable) {
                    type.lookupTag.classId.constructClassLikeType(type.typeArguments, true)
                } else {
                    type
                }

                val mapped = (field(field, session) as? TwinField.Mapped)?.type
                    ?: return@mapNotNull null

                val optional = if (defaulted && nullable) {
                    types.optional.constructClassLikeType(arrayOf(mapped))
                } else {
                    mapped
                }

                parameter.name to optional
            }
            .toMap()

    // The parameters of the companion invoke: the fields, but a nullable field of a program twin,
    // which holds an optional reference, takes any optional, so a bare value or Null fits it.
    fun invokeParameters(
        model: FirClassSymbol<*>,
        session: FirSession
    ): Map<Name, ConeClassLikeType> = fields(model, session).mapValues { invokeType(it.value) }

    private fun invokeType(type: ConeClassLikeType): ConeClassLikeType {
        if (types !== TwinTypes.References || type.lookupTag.classId != types.optional) {
            return type
        }

        return Shuttle.Primitive.optional.constructClassLikeType(type.typeArguments)
    }

    fun field(type: ConeKotlinType, session: FirSession): TwinField {
        if (type !is ConeClassLikeType) {
            return Unsupported
        }

        // Aliases map like the types they stand for.
        val expanded = type.fullyExpandedType(session)
        val argument = expanded.typeArguments.singleOrNull()

        // A composite travels as its transfer, through the mapper its type carries.
        // A nullable one travels like a nullable model, behind a presence leaf.
        val mapper = session.visibleComposites()[expanded.classId]

        if (mapper != null) {
            val value = expanded.classId.constructClassLikeType(expanded.typeArguments)
            val arguments = arrayOf(value, mapper.constructClassLikeType())
            val composite = types.composite.constructClassLikeType(arguments)

            if (!expanded.isMarkedNullable) {
                return TwinField.Mapped(composite)
            }

            return TwinField.Mapped(types.optional.constructClassLikeType(arrayOf(composite)))
        }

        // A resource handle travels as the resource's id, in both directions.
        // A nullable one travels like a nullable model, behind a presence leaf.
        if (expanded.classId == Shuttle.Resource.handle && argument != null) {
            val resource = types.resource.constructClassLikeType(arrayOf(argument))

            if (!expanded.isMarkedNullable) {
                return TwinField.Mapped(resource)
            }

            return TwinField.Mapped(types.optional.constructClassLikeType(arrayOf(resource)))
        }

        // A nullable model has the twin of its model, behind a presence leaf.
        if (expanded.isMarkedNullable && argument == null && expanded.classId !in types.builtins) {
            val model = element(expanded.classId.constructClassLikeType(), session)
            val twin = (model as? TwinField.Mapped)?.type ?: return model

            return TwinField.Mapped(types.optional.constructClassLikeType(arrayOf(twin)))
        }

        if (expanded.isMarkedNullable || argument == null) {
            return element(expanded, session)
        }

        return stream(expanded, argument, session)
    }

    // Flows and flow collectors. Only inputs may hold them.
    protected open fun stream(
        type: ConeClassLikeType,
        argument: ConeTypeProjection,
        session: FirSession
    ): TwinField = if (type.classId in Streams) Stream else Unsupported

    internal fun element(type: ConeTypeProjection, session: FirSession): TwinField {
        if (type !is ConeClassLikeType) {
            return Unsupported
        }

        val expanded = type.fullyExpandedType(session)

        if (expanded.typeArguments.isNotEmpty()) {
            return Unsupported
        }

        val builtin = types.builtins[expanded.classId]?.constructClassLikeType()

        if (builtin != null) {
            val mapped = if (expanded.isMarkedNullable) {
                types.optional.constructClassLikeType(arrayOf(builtin))
            } else {
                builtin
            }

            return TwinField.Mapped(mapped)
        }

        if (expanded.isMarkedNullable) {
            return Unsupported
        }

        val symbol = session.symbolProvider.getClassLikeSymbolByClassId(expanded.classId)
            ?: return Unsupported

        val twin = nested.firstOrNull { symbol.hasAnnotation(it.annotation, session) }
            ?: return TwinField.Unannotated(expanded.classId, nested)

        return TwinField.Mapped(
            expanded.classId.createNestedClassId(twin.name).constructClassLikeType()
        )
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
    types: TwinTypes,
    private val adapter: ClassId,
    private val importer: ClassId,
) : Twin(Shuttle.Adapter.importName, annotation, predicate, parentPredicate, types) {

    // The twin of the elements a flow collector field holds.
    protected abstract val collected: Twin

    // The collections imported as flows. A function would have to buffer them on the server.
    protected open val collections: Set<ClassId> get() = emptySet()

    // Collected elements flow out of the invocation.
    override fun stream(
        type: ConeClassLikeType,
        argument: ConeTypeProjection,
        session: FirSession
    ): TwinField {
        val (wrapper, element) = when (type.classId) {
            Kotlinx.Coroutines.Flow.flow, in collections -> {
                types.flow to element(argument, session)
            }

            Kotlinx.Coroutines.Flow.flowCollector -> {
                types.flowCollector to collected.element(argument, session)
            }

            else -> return Unsupported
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
}

internal data object FunctionInputTwin : ImportTwin(
    annotation = Shuttle.Annotation.FunctionInput.classId,
    predicate = Shuttle.Annotation.FunctionInput.predicate,
    parentPredicate = Shuttle.Annotation.FunctionInput.parentPredicate,
    types = TwinTypes.Primitives,
    adapter = Shuttle.Adapter.ImportAdapter.classId,
    importer = Shuttle.Adapter.Importer.classId,
) {

    override val nested: List<Twin> get() = listOf(FunctionInputTwin, FunctionTransferTwin)

    override val isConstructible: Boolean get() = true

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
    types = TwinTypes.References,
    adapter = Shuttle.Client.Adapter.ReferenceImportAdapter.classId,
    importer = Shuttle.Client.Adapter.ReferenceImporter.classId,
) {

    override val nested: List<Twin> get() = listOf(ProgramInputTwin, ProgramTransferTwin)

    override val collected: Twin get() = ProgramOutputTwin

    override val collections: Set<ClassId> get() = KotlinCollections

    override val isConstructible: Boolean get() = true
}

///////////////////////////////////////////////////////////////////////////
// Export
///////////////////////////////////////////////////////////////////////////

internal sealed class ExportTwin(
    annotation: ClassId,
    predicate: LookupPredicate,
    parentPredicate: DeclarationPredicate,
) : Twin(Shuttle.Adapter.exportName, annotation, predicate, parentPredicate, TwinTypes.Primitives) {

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
}

internal data object FunctionOutputTwin : ExportTwin(
    annotation = Shuttle.Annotation.FunctionOutput.classId,
    predicate = Shuttle.Annotation.FunctionOutput.predicate,
    parentPredicate = Shuttle.Annotation.FunctionOutput.parentPredicate,
)

internal data object ProgramOutputTwin : ExportTwin(
    annotation = Shuttle.Annotation.ProgramOutput.classId,
    predicate = Shuttle.Annotation.ProgramOutput.predicate,
    parentPredicate = Shuttle.Annotation.ProgramOutput.parentPredicate,
) {

    override val nested: List<Twin> get() = super.nested + ProgramTransferTwin

    override val isConstructible: Boolean get() = true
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
    types: TwinTypes,
    private val adapter: ClassId,
) : Twin(Shuttle.Adapter.transferName, annotation, predicate, parentPredicate, types) {

    override val nested: List<Twin> get() = listOf(this)

    override fun supertypes(
        model: ConeClassLikeType,
        twin: ConeClassLikeType
    ): List<ConeClassLikeType> = listOf(
        adapter.constructClassLikeType(arrayOf(model, twin))
    )
}

internal data object FunctionTransferTwin : TransferTwin(
    annotation = Shuttle.Annotation.FunctionTransfer.classId,
    predicate = Shuttle.Annotation.FunctionTransfer.predicate,
    parentPredicate = Shuttle.Annotation.FunctionTransfer.parentPredicate,
    types = TwinTypes.Primitives,
    adapter = Shuttle.Adapter.TransferAdapter.classId,
) {

    override val isConstructible: Boolean get() = true

    override fun functions(model: ConeClassLikeType, twin: ConeClassLikeType): List<TwinFunction> {
        val create = createFunction(Shuttle.Adapter.Importer.classId, model, twin)
        return listOf(create, descriptorFunction(twin)) + exportFunctions(model, twin)
    }
}

internal data object ProgramTransferTwin : TransferTwin(
    annotation = Shuttle.Annotation.ProgramTransfer.classId,
    predicate = Shuttle.Annotation.ProgramTransfer.predicate,
    parentPredicate = Shuttle.Annotation.ProgramTransfer.parentPredicate,
    types = TwinTypes.References,
    adapter = Shuttle.Client.Adapter.ReferenceTransferAdapter.classId,
) {

    override val isConstructible: Boolean get() = true

    override fun functions(model: ConeClassLikeType, twin: ConeClassLikeType): List<TwinFunction> =
        listOf(createFunction(Shuttle.Client.Adapter.ReferenceImporter.classId, model, twin)) +
                exportFunctions(model, twin)
}
