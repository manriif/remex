package shuttle.compiler.fir.adapter

import org.jetbrains.kotlin.KtSourceElement
import org.jetbrains.kotlin.fir.expressions.FirPropertyAccessExpression
import org.jetbrains.kotlin.fir.expressions.resolvedArgumentMapping
import org.jetbrains.kotlin.fir.expressions.unwrapArgument
import org.jetbrains.kotlin.fir.references.FirResolvedNamedReference
import org.jetbrains.kotlin.fir.resolve.toRegularClassSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirConstructorSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirRegularClassSymbol
import org.jetbrains.kotlin.fir.declarations.getSealedClassInheritors
import org.jetbrains.kotlin.descriptors.ClassKind.OBJECT
import org.jetbrains.kotlin.fir.types.isSubtypeOf
import shuttle.compiler.fir.heldFields
import shuttle.compiler.fir.isSealedModel
import shuttle.compiler.fir.isSealedCase
import org.jetbrains.kotlin.diagnostics.DiagnosticReporter
import org.jetbrains.kotlin.diagnostics.reportOn
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.analysis.checkers.context.CheckerContext
import org.jetbrains.kotlin.fir.analysis.checkers.declaration.FirDeclarationChecker
import org.jetbrains.kotlin.fir.declarations.FirRegularClass
import org.jetbrains.kotlin.fir.declarations.getAnnotationByClassId
import org.jetbrains.kotlin.fir.declarations.hasAnnotation
import org.jetbrains.kotlin.fir.declarations.primaryConstructorIfAny
import org.jetbrains.kotlin.fir.declarations.processAllDeclarations
import org.jetbrains.kotlin.fir.declarations.processAllDeclaredCallables
import org.jetbrains.kotlin.fir.declarations.utils.correspondingValueParameterFromPrimaryConstructor
import org.jetbrains.kotlin.fir.declarations.utils.isAbstract
import org.jetbrains.kotlin.fir.declarations.utils.isInner
import org.jetbrains.kotlin.fir.declarations.utils.isSealed
import org.jetbrains.kotlin.fir.resolve.fullyExpandedType
import org.jetbrains.kotlin.fir.resolve.providers.symbolProvider
import org.jetbrains.kotlin.fir.symbols.impl.FirClassSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirPropertySymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirValueParameterSymbol
import org.jetbrains.kotlin.fir.types.ConeClassLikeType
import org.jetbrains.kotlin.fir.types.ConeErrorType
import org.jetbrains.kotlin.fir.types.ConeKotlinType
import org.jetbrains.kotlin.fir.types.classId
import org.jetbrains.kotlin.fir.types.isNullableAny
import org.jetbrains.kotlin.fir.resolve.defaultType
import org.jetbrains.kotlin.fir.types.type
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.Name
import shuttle.compiler.Kotlinx
import shuttle.compiler.Shuttle
import shuttle.compiler.fir.faultParent
import shuttle.compiler.fir.service.visibleComposites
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

        fun annotationSource(twin: Twin) =
            declaration.getAnnotationByClassId(twin.annotation, session)?.source

        // Twins sharing a name would generate the same nested class.
        twins.groupBy { it.name }.values.filter { it.size > 1 }.forEach { (first, second) ->
            reporter.reportOn(
                annotationSource(second),
                AdapterErrors.CONFLICTING_MODEL_ANNOTATIONS,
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
                        annotationSource(twin),
                        AdapterErrors.CONFLICTING_MODEL_ANNOTATIONS,
                        transfer.annotation,
                        twin.annotation
                    )
                }
            } else if (present.size == replaced.size) {
                reporter.reportOn(
                    annotationSource(present.last()),
                    AdapterErrors.TRANSFER_MODEL_EXPECTED,
                    present.first().annotation,
                    present.last().annotation,
                    transfer.annotation
                )
            }
        }

        val constructor = declaration.symbol.primaryConstructorIfAny(session)
        val fault = FaultTwin in twins

        // A fault is mostly caught or rethrown, a resource in it would leak or close by surprise.
        if (fault && declaration.symbol.classId.holdsAny(Resources, session)) {
            reporter.reportOn(annotationSource(FaultTwin), AdapterErrors.RESOURCE_IN_FAULT)
        }

        // A fault travels as plain leaves, which a sealed value is not.
        if (fault && declaration.symbol.classId.holdsSealed(session, mutableSetOf())) {
            reporter.reportOn(annotationSource(FaultTwin), AdapterErrors.SEALED_IN_FAULT)
        }

        val sealed = declaration.symbol.isSealedModel(session)

        // A generic model is adapted by an instance its type arguments build, from the adapter
        // of each. It has a single twin, never imports a defaulted field, and its type
        // parameters stand for any type.
        if (declaration.typeParameters.isNotEmpty()) {
            val bounded = declaration.typeParameters.any { parameter ->
                parameter.symbol.resolvedBounds.any { !it.coneType.isNullableAny }
            }

            val unsupported = twins.size > 1 || bounded || sealed ||
                    FunctionInputTwin in twins || fault

            if (unsupported) {
                twins.forEach { twin ->
                    reporter.reportOn(
                        annotationSource(twin),
                        AdapterErrors.UNSUPPORTED_GENERIC_MODEL,
                        twin.annotation
                    )
                }

                return
            }
        }

        // A sealed model is checked through its cases.
        if (sealed && !declaration.isInner && declaration.typeParameters.isEmpty()) {
            checkSealed(declaration, annotationSource(twins.first()), twins, session)
            return
        }

        if (declaration.symbol.isSealedCase(session)) {
            checkCase(declaration, annotationSource(twins.first()), session)
        }

        // A fault may be abstract, as a group of faults. An object is a model without fields.
        val objectModel = declaration.classKind == OBJECT

        if (
            constructor == null && !objectModel ||
            declaration.classKind != CLASS && !objectModel ||
            (declaration.isAbstract || declaration.isSealed) && !fault ||
            declaration.isInner
        ) {
            twins.forEach { twin ->
                reporter.reportOn(
                    annotationSource(twin),
                    AdapterErrors.INVALID_MODEL,
                    twin.annotation
                )
            }

            return
        }

        // Every fault descends from the builtin Throwable fault, through faults only.
        if (fault && declaration.symbol.classId != Shuttle.Fault.throwable) {
            checkFaultParent(declaration, session)
        }

        val properties = mutableSetOf<FirValueParameterSymbol>()

        // A type parameter stands for itself, any type its uses give it.
        val typeParameters = declaration.symbol.typeParameterSymbols
            .associateWith { it.defaultType }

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
                    AdapterErrors.NON_PROPERTY_PARAMETER,
                    parameter.name,
                    twins.first().annotation
                )

                continue
            }

            val type = parameter.resolvedReturnType

            // The compiler already reports unresolved types.
            if (type is ConeErrorType) {
                continue
            }

            val source = parameter.resolvedReturnTypeRef.source
            val fields = twins.map { it to it.field(type, session, typeParameters) }

            val unsupported = fields.any { (_, field) ->
                field == Unsupported
            }

            if (unsupported) {
                reporter.reportOn(source, AdapterErrors.UNSUPPORTED_TYPE, type)
            }

            fields.forEach { (twin, field) ->
                when (field) {
                    Stream -> reporter.reportOn(
                        source,
                        AdapterErrors.STREAM_IN_OUTPUT,
                        twin.annotation
                    )

                    HotFlow -> reporter.reportOn(source, AdapterErrors.HOT_FLOW)

                    is Case -> {
                        reporter.reportOn(source, AdapterErrors.SEALED_CASE_FIELD, field.model)
                    }

                    is Unannotated -> reporter.reportOn(
                        source,
                        AdapterErrors.MISSING_MODEL_ANNOTATION,
                        field.model,
                        field.allowed.map { it.annotation }
                    )

                    is Mapped, Unsupported -> Unit
                }
            }

            // A server handle never leaves the server, nor do the models holding one.
            twins.filter { !it.keepsHandles }.forEach { twin ->
                if (type.holdsServerHandle(session, mutableSetOf())) {
                    reporter.reportOn(source, AdapterErrors.HANDLE_LEAVES_SERVER, twin.annotation)
                }
            }

            // Nor does a flow, which only inputs and program outputs hold. A flow field is reported
            // above, a flow of a nested model here.
            twins.filter { !it.holdsFlows }.forEach { twin ->
                if (type.nestsFlow(session, mutableSetOf())) {
                    reporter.reportOn(source, AdapterErrors.STREAM_IN_OUTPUT, twin.annotation)
                }
            }

            // A flow element is read from the flow, it has nothing to emit into.
            val element = flowElement(type, session)

            if (element != null && element.holdsCollector(session)) {
                reporter.reportOn(source, AdapterErrors.COLLECTOR_IN_FLOW_ELEMENT, element)
            }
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
                    AdapterErrors.MISSING_CASE_ANNOTATION,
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
                AdapterErrors.SEALED_CASE_OF_MANY,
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

    // Whether the type, its type arguments or its nested models hold a server handle.
    private fun ConeKotlinType.holdsServerHandle(
        session: FirSession,
        visited: MutableSet<ClassId>
    ): Boolean {
        val type = fullyExpandedType(session) as? ConeClassLikeType ?: return false
        val classId = type.classId

        if (classId == Shuttle.Handle.serverHandle) {
            return true
        }

        val arguments = type.typeArguments.mapNotNull { it.type }

        if (arguments.any { it.holdsServerHandle(session, visited) }) {
            return true
        }

        if (classId in KotlinBuiltins || !visited.add(classId)) {
            return false
        }

        return classId.heldFields(session).any {
            it.resolvedReturnType.holdsServerHandle(session, visited)
        }
    }

    // Whether a model the type holds, or one of its nested models, holds a flow.
    private fun ConeKotlinType.nestsFlow(
        session: FirSession,
        visited: MutableSet<ClassId>
    ): Boolean {
        val type = fullyExpandedType(session) as? ConeClassLikeType ?: return false
        val classId = type.classId

        if (classId in Kotlinx.Coroutines.Flow.streams) {
            return false
        }

        val arguments = type.typeArguments.mapNotNull { it.type }

        if (arguments.any { it.nestsFlow(session, visited) }) {
            return true
        }

        if (classId in KotlinBuiltins || !visited.add(classId)) {
            return false
        }

        return classId.heldFields(session).any { parameter ->
            val field = parameter.resolvedReturnType.fullyExpandedType(session)
            (field as? ConeClassLikeType)?.classId == Kotlinx.Coroutines.Flow.flow ||
                    field.nestsFlow(session, visited)
        }
    }

    // Whether the model or its nested models hold a sealed value.
    private fun ClassId.holdsSealed(session: FirSession, visited: MutableSet<ClassId>): Boolean {
        if (!visited.add(this)) {
            return false
        }

        return heldFields(session).any { parameter ->
            val type = parameter.resolvedReturnType.fullyExpandedType(session) as? ConeClassLikeType
            val types = listOfNotNull(type) + type?.typeArguments?.mapNotNull { it.type }.orEmpty()

            types.filterIsInstance<ConeClassLikeType>().any { field ->
                val fieldSymbol = session.symbolProvider.getClassLikeSymbolByClassId(field.classId)
                    as? FirClassSymbol<*>

                val nested = field.classId !in KotlinBuiltins &&
                        field.classId.holdsSealed(session, visited)

                fieldSymbol?.isSealedModel(session) == true || nested
            }
        }
    }

    // Whether the model or its nested models hold one of the types.
    private fun ClassId.holdsAny(
        types: Set<ClassId>,
        session: FirSession,
        visited: MutableSet<ClassId> = mutableSetOf()
    ): Boolean {
        if (!visited.add(this)) {
            return false
        }

        return heldFields(session).any { parameter ->
            val type = parameter.resolvedReturnType.fullyExpandedType(session) as? ConeClassLikeType

            when (val nested = type?.classId) {
                null -> false
                in types -> true
                in KotlinBuiltins, in session.visibleComposites() -> false
                else -> nested.holdsAny(types, session, visited)
            }
        }
    }

    // The element model of a flow or collection type, null for anything else or a builtin element.
    // A collection travels as a flow.
    private fun flowElement(type: ConeKotlinType, session: FirSession): ClassId? {
        val flow = type.fullyExpandedType(session) as? ConeClassLikeType ?: return null

        if (flow.classId != Kotlinx.Coroutines.Flow.flow && flow.classId !in KotlinCollections) {
            return null
        }

        val element = flow.typeArguments.singleOrNull()?.type as? ConeClassLikeType
        return element?.classId?.takeIf { it !in KotlinBuiltins }
    }

    // Whether the model, its nested models or the elements of its flows and collections hold a
    // collector.
    private fun ClassId.holdsCollector(
        session: FirSession,
        visited: MutableSet<ClassId> = mutableSetOf()
    ): Boolean {
        if (!visited.add(this)) {
            return false
        }

        return heldFields(session).any { parameter ->
            val type = parameter.resolvedReturnType.fullyExpandedType(session) as? ConeClassLikeType
            val nested = flowElement(parameter.resolvedReturnType, session) ?: type?.classId

            when {
                type == null -> false
                type.classId == Kotlinx.Coroutines.Flow.flowCollector -> true
                nested == null || nested in KotlinBuiltins -> false
                else -> nested.holdsCollector(session, visited)
            }
        }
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
                AdapterErrors.UNANNOTATED_FAULT_SUPERCLASS,
                superClass!!.classId
            )
        } else {
            reporter.reportOn(declaration.source, AdapterErrors.MISSING_FAULT_PARENT)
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

private val Resources = setOf(Shuttle.Resource.handle)
