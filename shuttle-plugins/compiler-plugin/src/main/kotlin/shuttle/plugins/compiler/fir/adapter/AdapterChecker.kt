package shuttle.plugins.compiler.fir.adapter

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
import org.jetbrains.kotlin.fir.types.isMarkedNullable
import org.jetbrains.kotlin.fir.types.type
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.Name
import shuttle.plugins.compiler.Kotlinx
import shuttle.plugins.compiler.Shuttle
import shuttle.plugins.compiler.fir.faultParent
import shuttle.plugins.compiler.fir.service.visibleComposites
import shuttle.plugins.compiler.fir.superClass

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

        // A fault may be abstract, as a group of faults.
        if (
            constructor == null ||
            declaration.classKind != CLASS ||
            (declaration.isAbstract || declaration.isSealed) && !fault ||
            declaration.isInner ||
            declaration.typeParameters.isNotEmpty()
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

        declaration.processAllDeclarations(session) { symbol ->
            (symbol as? FirPropertySymbol)?.correspondingValueParameterFromPrimaryConstructor?.let(
                properties::add
            )
        }

        // A fault parameter may be passed to a parent, which then holds the property.
        val inherited = if (fault) declaration.symbol.inheritedProperties(session) else emptyMap()

        for (parameter in constructor.valueParameterSymbols) {
            val property = parameter in properties ||
                    inherited[parameter.name] == parameter.resolvedReturnType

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
            val fields = twins.map { it to it.field(type, session) }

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

                    is Unannotated -> reporter.reportOn(
                        source,
                        AdapterErrors.MISSING_MODEL_ANNOTATION,
                        field.model,
                        field.allowed.map { it.annotation }
                    )

                    is Mapped, Unsupported -> Unit
                }
            }

            // A flow element is read from the flow, it has nothing to emit into.
            val element = flowElement(type, session)

            if (element != null && element.holdsCollector(session)) {
                reporter.reportOn(source, AdapterErrors.COLLECTOR_IN_FLOW_ELEMENT, element)
            }

            // Every leaf of a nullable model crosses nullable, a stream cannot.
            val model = nullableModel(type, session)

            if (model != null && model.holdsAny(NullableUnsupported, session)) {
                reporter.reportOn(source, AdapterErrors.UNSUPPORTED_IN_NULLABLE_MODEL, model)
            }
        }
    }

    // The model of a nullable model type, null for anything else.
    private fun nullableModel(type: ConeKotlinType, session: FirSession): ClassId? {
        val expanded = type.fullyExpandedType(session) as? ConeClassLikeType ?: return null
        val model = expanded.classId

        val excluded = !expanded.isMarkedNullable || expanded.typeArguments.isNotEmpty() ||
                model in KotlinBuiltins || model in session.visibleComposites()

        return model.takeUnless { excluded }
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

        val symbol = session.symbolProvider.getClassLikeSymbolByClassId(this) as? FirClassSymbol<*>
        val parameters = symbol?.primaryConstructorIfAny(session)?.valueParameterSymbols.orEmpty()

        return parameters.any { parameter ->
            val type = parameter.resolvedReturnType.fullyExpandedType(session) as? ConeClassLikeType
            val nested = type?.classId

            when {
                nested == null -> false
                nested in types -> true
                nested in KotlinBuiltins || nested in session.visibleComposites() -> false
                else -> nested.holdsAny(types, session, visited)
            }
        }
    }

    // The element model of a flow type, null for anything else or a builtin element.
    private fun flowElement(type: ConeKotlinType, session: FirSession): ClassId? {
        val flow = type.fullyExpandedType(session) as? ConeClassLikeType ?: return null

        if (flow.classId != Kotlinx.Coroutines.Flow.flow) {
            return null
        }

        val element = flow.typeArguments.singleOrNull()?.type as? ConeClassLikeType
        return element?.classId?.takeIf { it !in KotlinBuiltins }
    }

    // Whether the model, its nested models or the elements of its flows hold a collector.
    private fun ClassId.holdsCollector(
        session: FirSession,
        visited: MutableSet<ClassId> = mutableSetOf()
    ): Boolean {
        if (!visited.add(this)) {
            return false
        }

        val symbol = session.symbolProvider.getClassLikeSymbolByClassId(this) as? FirClassSymbol<*>
        val parameters = symbol?.primaryConstructorIfAny(session)?.valueParameterSymbols.orEmpty()

        return parameters.any { parameter ->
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

// Below a nullable model, every leaf crosses nullable, which a stream cannot.
private val NullableUnsupported = KotlinCollections + setOf(
    Kotlinx.Coroutines.Flow.flow,
    Kotlinx.Coroutines.Flow.flowCollector
)

private val Resources = setOf(Shuttle.Resource.handle)
