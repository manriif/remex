package remex.compiler.fir.adapter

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
import remex.compiler.Kotlinx
import remex.compiler.Remex

///////////////////////////////////////////////////////////////////////////
// Import
///////////////////////////////////////////////////////////////////////////

internal sealed class ImportTwin(
    annotation: ClassId,
    predicate: LookupPredicate,
    parentPredicate: DeclarationPredicate,
    private val adapter: ClassId,
    private val importer: ClassId,
) : Twin(Remex.Adapter.importName, annotation, predicate, parentPredicate) {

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
            Remex.Reference.clientCallback.constructClassLikeType(arrayOf(type))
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
                Remex.Reference.flow to element(argument, session, parameters)
            }

            Kotlinx.Coroutines.Flow.flowCollector -> {
                Remex.Reference.flowCollector to collected.element(argument, session, parameters)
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
    annotation = Remex.Annotation.FunctionInput.classId,
    predicate = Remex.Annotation.FunctionInput.predicate,
    parentPredicate = Remex.Annotation.FunctionInput.parentPredicate,
    adapter = Remex.Adapter.ImportAdapter.classId,
    importer = Remex.Adapter.Importer.classId,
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
        super.supertypes(model, twin) + Remex.Adapter.Descriptor.classId.constructClassLikeType(
            arrayOf(twin)
        )

    override fun functions(model: ConeClassLikeType, twin: ConeClassLikeType): List<TwinFunction> =
        super.functions(model, twin) + descriptorFunction(twin)
}

internal data object ProgramInputTwin : ImportTwin(
    annotation = Remex.Annotation.ProgramInput.classId,
    predicate = Remex.Annotation.ProgramInput.predicate,
    parentPredicate = Remex.Annotation.ProgramInput.parentPredicate,
    adapter = Remex.Client.Adapter.ReferenceImportAdapter.classId,
    importer = Remex.Client.Adapter.ReferenceImporter.classId,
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
) : Twin(Remex.Adapter.exportName, annotation, predicate, parentPredicate) {

    override val nested: List<Twin>
        get() = listOf(FunctionOutputTwin, ProgramOutputTwin, FunctionTransferTwin)

    override fun supertypes(
        model: ConeClassLikeType,
        twin: ConeClassLikeType
    ): List<ConeClassLikeType> = listOf(
        Remex.Adapter.ExportAdapter.classId.constructClassLikeType(arrayOf(twin, model))
    )

    override fun functions(model: ConeClassLikeType, twin: ConeClassLikeType): List<TwinFunction> =
        exportFunctions(model, twin)

    override fun argumentAdapter(model: ConeKotlinType, twin: ConeKotlinType): ConeClassLikeType =
        Remex.Adapter.ExportAdapter.classId.constructClassLikeType(arrayOf(twin, model))
}

internal data object FunctionOutputTwin : ExportTwin(
    annotation = Remex.Annotation.FunctionOutput.classId,
    predicate = Remex.Annotation.FunctionOutput.predicate,
    parentPredicate = Remex.Annotation.FunctionOutput.parentPredicate,
) {

    override val keepsHandles: Boolean get() = true
}

internal data object ProgramOutputTwin : ExportTwin(
    annotation = Remex.Annotation.ProgramOutput.classId,
    predicate = Remex.Annotation.ProgramOutput.predicate,
    parentPredicate = Remex.Annotation.ProgramOutput.parentPredicate,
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

        val flow = Remex.Reference.flow.constructClassLikeType(arrayOf(element.type))
        return TwinField.Mapped(flow)
    }
}

// A fault model. It may be abstract, as a group that programs catch but never create.
// The server sends a concrete one and the client sends it back for its failing streams, so it is
// transferred both ways. Its nested models are transferred too.
internal data object FaultTwin : ExportTwin(
    annotation = Remex.Annotation.Fault.classId,
    predicate = Remex.Annotation.Fault.predicate,
    parentPredicate = Remex.Annotation.Fault.parentPredicate,
) {

    override val nested: List<Twin> get() = listOf(FunctionTransferTwin)

    override fun supertypes(
        model: ConeClassLikeType,
        twin: ConeClassLikeType
    ): List<ConeClassLikeType> = listOf(
        Remex.Adapter.TransferAdapter.classId.constructClassLikeType(arrayOf(model, twin))
    )

    override fun functions(model: ConeClassLikeType, twin: ConeClassLikeType): List<TwinFunction> {
        val create = createFunction(Remex.Adapter.Importer.classId, model, twin)
        return listOf(create, descriptorFunction(twin)) + exportFunctions(model, twin)
    }

    override fun abstractSupertypes(
        model: ConeClassLikeType,
        twin: ConeClassLikeType
    ): List<ConeClassLikeType> = listOf(
        Remex.Adapter.ExportDescriptor.classId.constructClassLikeType(arrayOf(twin))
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
) : Twin(Remex.Adapter.transferName, annotation, predicate, parentPredicate) {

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
    annotation = Remex.Annotation.FunctionTransfer.classId,
    predicate = Remex.Annotation.FunctionTransfer.predicate,
    parentPredicate = Remex.Annotation.FunctionTransfer.parentPredicate,
    adapter = Remex.Adapter.TransferAdapter.classId,
) {

    override val isConstructible: Boolean get() = true

    override val keepsHandles: Boolean get() = true

    override fun functions(model: ConeClassLikeType, twin: ConeClassLikeType): List<TwinFunction> {
        val create = createFunction(Remex.Adapter.Importer.classId, model, twin)
        return listOf(create, descriptorFunction(twin)) + exportFunctions(model, twin)
    }
}

internal data object ProgramTransferTwin : TransferTwin(
    annotation = Remex.Annotation.ProgramTransfer.classId,
    predicate = Remex.Annotation.ProgramTransfer.predicate,
    parentPredicate = Remex.Annotation.ProgramTransfer.parentPredicate,
    adapter = Remex.Client.Adapter.ReferenceTransferAdapter.classId,
) {

    override val isConstructible: Boolean get() = true

    override fun functions(model: ConeClassLikeType, twin: ConeClassLikeType): List<TwinFunction> =
        listOf(createFunction(Remex.Client.Adapter.ReferenceImporter.classId, model, twin)) +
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
    name = Remex.Adapter.ImportAdapter.create.callableName,
    receiver = importer.constructClassLikeType(arrayOf(model)),
    returnType = twin
)

// DescriptorScope<Twin>.describe()
private fun descriptorFunction(twin: ConeClassLikeType) = TwinFunction(
    name = Remex.Adapter.Descriptor.describe.callableName,
    receiver = Remex.Adapter.DescriptorScope.classId.constructClassLikeType(arrayOf(twin)),
    returnType = StandardClassIds.Unit.constructClassLikeType()
)

// Exporter<Twin>.describe(): Twin
private fun describeFunction(twin: ConeClassLikeType) = TwinFunction(
    name = Remex.Adapter.ExportDescriptor.describe.callableName,
    receiver = Remex.Adapter.Exporter.classId.constructClassLikeType(arrayOf(twin)),
    returnType = twin
)

// Exporter<Twin>.describe(): Twin and Converter.convert(export: Twin): Model
private fun exportFunctions(model: ConeClassLikeType, twin: ConeClassLikeType) = listOf(
    describeFunction(twin),
    TwinFunction(
        name = Remex.Adapter.ExportAdapter.convert.callableName,
        receiver = Remex.Adapter.Converter.classId.constructClassLikeType(),
        returnType = model,
        parameters = mapOf(Remex.Adapter.ExportAdapter.export to twin)
    )
)
