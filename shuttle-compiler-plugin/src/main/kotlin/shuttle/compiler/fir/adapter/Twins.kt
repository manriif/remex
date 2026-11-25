package shuttle.compiler.fir.adapter

import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.extensions.predicate.DeclarationPredicate
import org.jetbrains.kotlin.fir.extensions.predicate.LookupPredicate
import org.jetbrains.kotlin.fir.types.ConeClassLikeType
import org.jetbrains.kotlin.fir.types.ConeKotlinType
import org.jetbrains.kotlin.fir.types.ConeTypeProjection
import org.jetbrains.kotlin.fir.types.classId
import org.jetbrains.kotlin.fir.types.constructClassLikeType
import org.jetbrains.kotlin.fir.types.type
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.StandardClassIds
import shuttle.compiler.Kotlinx
import shuttle.compiler.Shuttle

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
