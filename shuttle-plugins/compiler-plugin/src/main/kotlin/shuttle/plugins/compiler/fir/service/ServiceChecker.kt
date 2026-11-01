package shuttle.plugins.compiler.fir.service

import org.jetbrains.kotlin.KtSourceElement
import org.jetbrains.kotlin.diagnostics.DiagnosticReporter
import org.jetbrains.kotlin.diagnostics.reportOn
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.analysis.checkers.MppCheckerKind
import org.jetbrains.kotlin.fir.analysis.checkers.context.CheckerContext
import org.jetbrains.kotlin.fir.analysis.checkers.declaration.FirDeclarationChecker
import org.jetbrains.kotlin.fir.declarations.FirRegularClass
import org.jetbrains.kotlin.fir.declarations.getAnnotationByClassId
import org.jetbrains.kotlin.fir.declarations.hasAnnotation
import org.jetbrains.kotlin.fir.declarations.primaryConstructorIfAny
import org.jetbrains.kotlin.fir.resolve.fullyExpandedType
import org.jetbrains.kotlin.fir.resolve.providers.symbolProvider
import org.jetbrains.kotlin.fir.symbols.impl.FirClassSymbol
import org.jetbrains.kotlin.fir.types.ConeClassLikeType
import org.jetbrains.kotlin.fir.types.classId
import org.jetbrains.kotlin.fir.types.type
import org.jetbrains.kotlin.name.ClassId
import shuttle.plugins.compiler.Kotlinx
import shuttle.plugins.compiler.Shuttle
import shuttle.plugins.compiler.fir.adapter.KotlinBuiltins
import shuttle.plugins.compiler.Shuttle.Annotation.Service as ServiceAnnotation

// The faults a service lists form a tree rooted in shuttle.fault.Throwable.
internal object ServiceChecker : FirDeclarationChecker<FirRegularClass>(MppCheckerKind.Common) {

    private val Streams = setOf(Kotlinx.Coroutines.Flow.flow, Kotlinx.Coroutines.Flow.flowCollector)

    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(declaration: FirRegularClass) {
        val session = context.session
        val annotation = declaration.getAnnotationByClassId(ServiceAnnotation.classId, session)
            ?: return

        val service = declaration.symbol.serviceDescription(session) ?: return
        val models = service.faults.map { it.model }.toSet()

        service.faults.forEach { fault ->
            val symbol = session.symbolProvider.getClassLikeSymbolByClassId(fault.model)

            if (symbol?.hasAnnotation(Shuttle.Annotation.Fault.classId, session) != true) {
                reporter.reportOn(annotation.source, ServiceErrors.NOT_A_FAULT, fault.model)
                return@forEach
            }

            val parent = fault.parent ?: return@forEach
            val builtin = parent.packageFqName == Shuttle.Fault.fqn

            if (parent !in models && !builtin) {
                reporter.reportOn(
                    annotation.source,
                    ServiceErrors.FAULT_PARENT_NOT_LISTED,
                    fault.model,
                    parent
                )
            }
        }

        service.faults.groupBy { it.name }.filterValues { it.size > 1 }.keys.forEach { name ->
            reporter.reportOn(annotation.source, ServiceErrors.DUPLICATE_FAULT_NAME, name)
        }

        service.functions.forEach { function ->
            checkStreams(function, annotation.source, session)
        }
    }

    // Streams in an input are collected or emitted to, which suspends.
    // Streams nested in the elements of a stream are not supported yet.
    context(context: CheckerContext, reporter: DiagnosticReporter)
    private fun checkStreams(
        function: ServiceFunction,
        source: KtSourceElement?,
        session: FirSession
    ) {
        val input = function.input as? ServiceType.Model ?: return
        val streams = input.model.streams(session)

        if (streams.isNotEmpty() && !function.suspend) {
            reporter.reportOn(source, ServiceErrors.STREAM_INPUT_NOT_SUSPEND, function.name)
        }

        val nested = streams.any { it.classId.streams(session).isNotEmpty() }

        if (nested) {
            reporter.reportOn(source, ServiceErrors.NESTED_STREAM_INPUT, function.name)
        }
    }

    // The element types of the streams a model holds, its nested models included.
    // A model reached twice, through a cycle, holds nothing more.
    private fun ClassId.streams(
        session: FirSession,
        visited: MutableSet<ClassId> = mutableSetOf()
    ): List<ConeClassLikeType> {
        if (!visited.add(this)) {
            return emptyList()
        }

        val symbol = session.symbolProvider.getClassLikeSymbolByClassId(this) as? FirClassSymbol<*>
            ?: return emptyList()

        val types = symbol.primaryConstructorIfAny(session)?.valueParameterSymbols.orEmpty()
            .mapNotNull { it.resolvedReturnType.fullyExpandedType(session) as? ConeClassLikeType }

        return types.flatMap { type ->
            val element = type.typeArguments.singleOrNull()?.type as? ConeClassLikeType

            when (type.classId) {
                in Streams -> listOfNotNull(element)
                in KotlinBuiltins -> emptyList()
                else -> type.classId.streams(session, visited)
            }
        }
    }
}
