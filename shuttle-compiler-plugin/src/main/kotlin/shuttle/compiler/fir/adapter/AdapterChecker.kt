package shuttle.compiler.fir.adapter

import org.jetbrains.kotlin.KtSourceElement
import org.jetbrains.kotlin.descriptors.ClassKind.OBJECT
import org.jetbrains.kotlin.diagnostics.DiagnosticReporter
import org.jetbrains.kotlin.diagnostics.KtDiagnosticFactory1
import org.jetbrains.kotlin.diagnostics.reportOn
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.analysis.checkers.context.CheckerContext
import org.jetbrains.kotlin.fir.analysis.checkers.declaration.FirDeclarationChecker
import org.jetbrains.kotlin.fir.declarations.FirRegularClass
import org.jetbrains.kotlin.fir.declarations.getAnnotationByClassId
import org.jetbrains.kotlin.fir.declarations.getSealedClassInheritors
import org.jetbrains.kotlin.fir.declarations.hasAnnotation
import org.jetbrains.kotlin.fir.declarations.primaryConstructorIfAny
import org.jetbrains.kotlin.fir.declarations.processAllDeclarations
import org.jetbrains.kotlin.fir.declarations.processAllDeclaredCallables
import org.jetbrains.kotlin.fir.declarations.utils.correspondingValueParameterFromPrimaryConstructor
import org.jetbrains.kotlin.fir.declarations.utils.isAbstract
import org.jetbrains.kotlin.fir.declarations.utils.isInner
import org.jetbrains.kotlin.fir.declarations.utils.isSealed
import org.jetbrains.kotlin.fir.expressions.FirPropertyAccessExpression
import org.jetbrains.kotlin.fir.expressions.resolvedArgumentMapping
import org.jetbrains.kotlin.fir.expressions.unwrapArgument
import org.jetbrains.kotlin.fir.references.FirResolvedNamedReference
import org.jetbrains.kotlin.fir.resolve.defaultType
import org.jetbrains.kotlin.fir.resolve.fullyExpandedType
import org.jetbrains.kotlin.fir.resolve.providers.symbolProvider
import org.jetbrains.kotlin.fir.resolve.toRegularClassSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirClassSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirConstructorSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirPropertySymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirRegularClassSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirValueParameterSymbol
import org.jetbrains.kotlin.fir.types.ConeClassLikeType
import org.jetbrains.kotlin.fir.types.ConeErrorType
import org.jetbrains.kotlin.fir.types.ConeKotlinType
import org.jetbrains.kotlin.fir.types.classId
import org.jetbrains.kotlin.fir.types.isNullableAny
import org.jetbrains.kotlin.fir.types.isSubtypeOf
import org.jetbrains.kotlin.fir.types.type
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.name.StandardClassIds
import shuttle.compiler.Kotlinx
import shuttle.compiler.Shuttle
import shuttle.compiler.fir.HeldType
import shuttle.compiler.fir.ShuttleErrors
import shuttle.compiler.fir.faultParent
import shuttle.compiler.fir.flattens
import shuttle.compiler.fir.heldTypes
import shuttle.compiler.fir.isSealedCase
import shuttle.compiler.fir.isSealedModel
import shuttle.compiler.fir.superClass

// Reports the model fields that Twin cannot map, so generation never sees them.
internal object AdapterChecker : FirDeclarationChecker<FirRegularClass>(Common) {

    private val transfers = mapOf(
        FunctionTransferTwin to listOf(FunctionInputTwin, FunctionOutputTwin),
        ProgramTransferTwin to listOf(ProgramInputTwin, ProgramOutputTwin)
    )

    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(declaration: FirRegularClass) {
        val session = context.session
        val twins = Twin.All.filter { declaration.hasAnnotation(it.annotation, session) }

        if (twins.isEmpty()) {
            return
        }

        checkAnnotations(declaration, twins, session)

        val fault = FaultTwin in twins
        val sealed = declaration.symbol.isSealedModel(session)

        // A generic model is adapted by an instance its type arguments build, from the adapter
        // of each. It has a single twin, never imports a defaulted field, and its type
        // parameters stand for any type.
        if (declaration.unsupportedGeneric(twins, sealed, fault)) {
            reportOnTwins(declaration, twins, ShuttleErrors.UNSUPPORTED_GENERIC_MODEL, session)
            return
        }

        val firstSource = declaration.annotationSource(twins.first(), session)

        // A sealed model is checked through its cases.
        if (sealed && !declaration.isInner && declaration.typeParameters.isEmpty()) {
            checkSealed(declaration, firstSource, twins, session)
            return
        }

        if (declaration.symbol.isSealedCase(session)) {
            checkCase(declaration, firstSource, session)
        }

        val constructor = declaration.symbol.primaryConstructorIfAny(session)

        if (declaration.invalidKind(constructor, fault)) {
            reportOnTwins(declaration, twins, ShuttleErrors.INVALID_MODEL, session)
            return
        }

        // Every fault descends from the builtin Throwable fault, through faults only.
        if (fault && declaration.symbol.classId != Shuttle.Stdlib.throwable) {
            checkFaultParent(declaration, session)
        }

        checkParameters(declaration, constructor, twins, fault, session)
    }

    context(context: CheckerContext, reporter: DiagnosticReporter)
    private fun checkAnnotations(
        declaration: FirRegularClass,
        twins: List<Twin>,
        session: FirSession
    ) {
        // Twins sharing a name would generate the same nested class.
        twins.groupBy { it.name }.values.filter { it.size > 1 }.forEach { (first, second) ->
            reporter.reportOn(
                declaration.annotationSource(second, session),
                ShuttleErrors.CONFLICTING_MODEL_ANNOTATIONS,
                first.annotation,
                second.annotation
            )
        }

        // A transfer replaces the input and output of its kind.
        transfers.forEach { (transfer, replaced) ->
            val present = replaced.filter { it in twins }

            if (transfer in twins) {
                present.forEach { twin ->
                    reporter.reportOn(
                        declaration.annotationSource(twin, session),
                        ShuttleErrors.CONFLICTING_MODEL_ANNOTATIONS,
                        transfer.annotation,
                        twin.annotation
                    )
                }
            } else if (present.size == replaced.size) {
                reporter.reportOn(
                    declaration.annotationSource(present.last(), session),
                    ShuttleErrors.TRANSFER_MODEL_EXPECTED,
                    present.first().annotation,
                    present.last().annotation,
                    transfer.annotation
                )
            }
        }
    }

    private fun FirRegularClass.unsupportedGeneric(
        twins: List<Twin>,
        sealed: Boolean,
        fault: Boolean
    ): Boolean {
        if (typeParameters.isEmpty()) {
            return false
        }

        val bounded = typeParameters.any { parameter ->
            parameter.symbol.resolvedBounds.any { !it.coneType.isNullableAny }
        }

        return twins.size > 1 || bounded || sealed || FunctionInputTwin in twins || fault
    }

    // A fault may be abstract, as a group of faults. An object is a model without fields.
    private fun FirRegularClass.invalidKind(
        constructor: FirConstructorSymbol?,
        fault: Boolean
    ): Boolean {
        val objectModel = classKind == OBJECT

        return constructor == null && !objectModel ||
                classKind != CLASS && !objectModel ||
                (isAbstract || isSealed) && !fault ||
                isInner
    }

    // Each constructor parameter must be a property, of a type every twin maps.
    context(context: CheckerContext, reporter: DiagnosticReporter)
    private fun checkParameters(
        declaration: FirRegularClass,
        constructor: FirConstructorSymbol?,
        twins: List<Twin>,
        fault: Boolean,
        session: FirSession
    ) {
        val properties = mutableSetOf<FirValueParameterSymbol>()

        declaration.processAllDeclarations(session) { symbol ->
            (symbol as? FirPropertySymbol)?.correspondingValueParameterFromPrimaryConstructor?.let(
                properties::add
            )
        }

        // A fault parameter may be passed unchanged to the parent parameter of its name, which
        // the parent holds as a property. It is read back through it, so its type may be wider.
        val inherited = if (fault) declaration.symbol.inheritedProperties(session) else emptyMap()
        val passed = constructor?.passedToParent().orEmpty()

        for (parameter in constructor?.valueParameterSymbols.orEmpty()) {
            val inheritedType = inherited[parameter.name]

            val property = parameter in properties ||
                    passed[parameter] == parameter.name &&
                    inheritedType != null &&
                    parameter.resolvedReturnType.isSubtypeOf(inheritedType, session)

            if (!property) {
                reporter.reportOn(
                    parameter.source,
                    ShuttleErrors.NON_PROPERTY_PARAMETER,
                    parameter.name,
                    twins.first().annotation
                )

                continue
            }

            // The compiler already reports unresolved types.
            if (parameter.resolvedReturnType !is ConeErrorType) {
                checkField(declaration, parameter, twins, fault, session)
            }
        }
    }

    context(context: CheckerContext, reporter: DiagnosticReporter)
    private fun checkField(
        declaration: FirRegularClass,
        parameter: FirValueParameterSymbol,
        twins: List<Twin>,
        fault: Boolean,
        session: FirSession
    ) {
        val type = parameter.resolvedReturnType
        val source = parameter.resolvedReturnTypeRef.source

        // A type parameter stands for itself, any type its uses give it.
        val typeParameters = declaration.symbol.typeParameterSymbols
            .associateWith { it.defaultType }

        val fields = twins.map { it to it.field(type, session, typeParameters) }

        val unsupported = fields.any { (_, field) ->
            field == Unsupported
        }

        if (unsupported) {
            reporter.reportOn(source, ShuttleErrors.UNSUPPORTED_TYPE, type)
        }

        fields.forEach { (twin, field) ->
            when (field) {
                Stream -> reporter.reportOn(
                    source,
                    ShuttleErrors.STREAM_IN_OUTPUT,
                    twin.annotation
                )

                HotFlow -> reporter.reportOn(source, ShuttleErrors.HOT_FLOW)

                is Case -> {
                    reporter.reportOn(source, ShuttleErrors.SEALED_CASE_FIELD, field.model)
                }

                is Unannotated -> reporter.reportOn(
                    source,
                    ShuttleErrors.MISSING_MODEL_ANNOTATION,
                    field.model,
                    field.allowed.map { it.annotation }
                )

                is Mapped, Unsupported -> Unit
            }
        }

        // A model crosses as the leaves of all its fields, so one holding itself through them
        // never ends.
        if (type.flattens(declaration.symbol.classId, session)) {
            reporter.reportOn(
                source,
                ShuttleErrors.RECURSIVE_MODEL_FIELD,
                declaration.symbol.classId
            )
        }

        checkHeldTypes(type, source, twins, fault, session)
    }

    context(context: CheckerContext, reporter: DiagnosticReporter)
    private fun reportOnTwins(
        declaration: FirRegularClass,
        twins: List<Twin>,
        error: KtDiagnosticFactory1<ClassId>,
        session: FirSession
    ) {
        twins.forEach { twin ->
            reporter.reportOn(declaration.annotationSource(twin, session), error, twin.annotation)
        }
    }

    private fun FirRegularClass.annotationSource(twin: Twin, session: FirSession) =
        getAnnotationByClassId(twin.annotation, session)?.source

    // What a field holds through its type arguments and nested models, at any depth.
    context(context: CheckerContext, reporter: DiagnosticReporter)
    private fun checkHeldTypes(
        type: ConeKotlinType,
        source: KtSourceElement?,
        twins: List<Twin>,
        fault: Boolean,
        session: FirSession
    ) {
        val held = type.heldTypes(session)

        // A server handle never leaves the server, nor do the models holding one.
        if (held.any { it.classId == Shuttle.Handle.serverHandle }) {
            twins.filter { !it.keepsHandles }.forEach { twin ->
                reporter.reportOn(source, ShuttleErrors.HANDLE_LEAVES_SERVER, twin.annotation)
            }
        }

        // Nor does a flow, which only inputs and program outputs hold. A flow field is reported
        // with its type, the flow of a nested model here. A stream element is read from its
        // stream, so the flows it holds are opened from it.
        val nestedFlow = held.any { field ->
            field.field && field.classId == Kotlinx.Coroutines.Flow.flow &&
                    field.holders.none { it in Kotlinx.Coroutines.Flow.streams }
        }

        if (nestedFlow) {
            twins.filter { !it.holdsFlows }.forEach { twin ->
                reporter.reportOn(source, ShuttleErrors.STREAM_IN_OUTPUT, twin.annotation)
            }
        }

        // A flow element is read from the flow, it has nothing to emit into.
        val element = flowElement(type, session)

        val emitting = element?.heldTypes(session).orEmpty().any { held ->
            held.holders.isNotEmpty() && held.classId == Kotlinx.Coroutines.Flow.flowCollector
        }

        if (element != null && emitting) {
            reporter.reportOn(source, ShuttleErrors.COLLECTOR_IN_FLOW_ELEMENT, element.classId)
        }

        // A fault outlives the call raising it, so neither it nor its nested models hold a
        // resource.
        if (fault && held.any { it.classId == Shuttle.Resource.handle }) {
            reporter.reportOn(source, ShuttleErrors.RESOURCE_IN_FAULT)
        }
    }

    // Every class below a sealed model holds the annotations of the model, so each twin has its
    // cases. A sealed class below it is checked like it.
    context(context: CheckerContext, reporter: DiagnosticReporter)
    private fun checkSealed(
        declaration: FirRegularClass,
        source: KtSourceElement?,
        twins: List<Twin>,
        session: FirSession
    ) {
        val inheritors = declaration.getSealedClassInheritors(session)

        inheritors.forEach { inheritor ->
            val symbol = session.symbolProvider.getClassLikeSymbolByClassId(inheritor)
                ?: return@forEach

            val missing = twins.filter { !symbol.hasAnnotation(it.annotation, session) }

            if (missing.isNotEmpty()) {
                reporter.reportOn(
                    source,
                    ShuttleErrors.MISSING_CASE_ANNOTATION,
                    inheritor,
                    missing.map { it.annotation }
                )
            }
        }
    }

    // A case belongs to a single sealed model, which numbers it among its cases.
    context(context: CheckerContext, reporter: DiagnosticReporter)
    private fun checkCase(
        declaration: FirRegularClass,
        source: KtSourceElement?,
        session: FirSession
    ) {
        val parents = declaration.symbol.resolvedSuperTypes.mapNotNull { supertype ->
            (supertype as? ConeClassLikeType)?.toRegularClassSymbol(session)
                ?.takeIf { it.isSealedModel(session) }
        }

        val roots = parents.map { it.sealedRoot(session) }.distinct()

        if (roots.size > 1) {
            reporter.reportOn(
                source,
                ShuttleErrors.SEALED_CASE_OF_MANY,
                roots.map { it.classId }
            )
        }
    }

    // The topmost sealed model above a sealed model, or itself.
    private fun FirRegularClassSymbol.sealedRoot(session: FirSession): FirRegularClassSymbol {
        val parent = resolvedSuperTypes.firstNotNullOfOrNull { supertype ->
            (supertype as? ConeClassLikeType)?.toRegularClassSymbol(session)
                ?.takeIf { it.isSealedModel(session) }
        }

        return parent?.sealedRoot(session) ?: this
    }

    // The element type of a flow or collection type, null for anything else or a builtin element.
    // A collection travels as a flow.
    private fun flowElement(type: ConeKotlinType, session: FirSession): ConeClassLikeType? {
        val flow = type.fullyExpandedType(session) as? ConeClassLikeType ?: return null

        if (flow.classId != Kotlinx.Coroutines.Flow.flow && flow.classId !in KotlinCollections) {
            return null
        }

        val element = flow.typeArguments.singleOrNull()?.type as? ConeClassLikeType
        return element?.takeIf { it.classId !in KotlinBuiltins }
    }

    // A superclass that is not a fault, with a fault above it, would hide part of the tree.
    context(context: CheckerContext, reporter: DiagnosticReporter)
    private fun checkFaultParent(declaration: FirRegularClass, session: FirSession) {
        val superClass = declaration.symbol.superClass(session)

        if (superClass != null && declaration.symbol.faultParent(session) != null) {
            return
        }

        val unannotated = generateSequence(superClass) { it.superClass(session) }
            .any { it.hasAnnotation(Shuttle.Annotation.Fault.classId, session) }

        if (unannotated) {
            reporter.reportOn(
                declaration.source,
                ShuttleErrors.UNANNOTATED_FAULT_SUPERCLASS,
                superClass!!.classId
            )
        } else {
            reporter.reportOn(declaration.source, ShuttleErrors.MISSING_FAULT_PARENT)
        }
    }

    // The parameters passed unchanged to the superclass constructor, with the name of the parent
    // parameter each one fills.
    private fun FirConstructorSymbol.passedToParent(): Map<FirValueParameterSymbol, Name> {
        val mapping = resolvedDelegatedConstructorCall?.resolvedArgumentMapping
            ?: return emptyMap()

        return mapping.entries.mapNotNull { (argument, parent) ->
            val access = argument.unwrapArgument() as? FirPropertyAccessExpression
            val reference = access?.calleeReference as? FirResolvedNamedReference
            val parameter = reference?.resolvedSymbol as? FirValueParameterSymbol

            parameter?.let { it to parent.name }
        }.toMap()
    }

    // The properties of the superclasses, by name.
    private fun FirClassSymbol<*>.inheritedProperties(
        session: FirSession
    ): Map<Name, ConeKotlinType> = buildMap {
        var current = superClass(session)

        while (current != null) {
            current.processAllDeclaredCallables(session) { symbol ->
                if (symbol is FirPropertySymbol) {
                    putIfAbsent(symbol.name, symbol.resolvedReturnType)
                }
            }

            current = current.superClass(session)
        }
    }
}
