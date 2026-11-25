package shuttle.compiler.fir.service.check

import org.jetbrains.kotlin.descriptors.ClassKind
import org.jetbrains.kotlin.diagnostics.DiagnosticReporter
import org.jetbrains.kotlin.diagnostics.reportOn
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.analysis.checkers.context.CheckerContext
import org.jetbrains.kotlin.fir.declarations.hasAnnotation
import org.jetbrains.kotlin.fir.resolve.providers.symbolProvider
import org.jetbrains.kotlin.fir.symbols.impl.FirClassSymbol
import org.jetbrains.kotlin.fir.types.classId
import org.jetbrains.kotlin.fir.types.type
import org.jetbrains.kotlin.name.ClassId
import shuttle.compiler.KotlinBuiltins
import shuttle.compiler.Shuttle
import shuttle.compiler.fir.ShuttleErrors
import shuttle.compiler.Shuttle.Annotation.Composite as CompositeAnnotation
import shuttle.compiler.Shuttle.Annotation.Service as ServiceAnnotation
import shuttle.compiler.fir.service.ancestorMapper
import shuttle.compiler.fir.service.classLiteral

// A composite is mapped by an object to a builtin or to a @FunctionTransfer model. A subtype of a
// composite needs no composite of its own, the mapper of its supertype maps it already.
internal object CompositeCheck : ServiceCheck {

    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(service: CheckedService) {
        val session = service.session
        val composites = service.description.composites

        service.entries(ServiceAnnotation.composites, position = 3).forEach { entry ->
            val type = entry.classLiteral(CompositeAnnotation.type, position = 0, service.file)
            val mapper = entry.classLiteral(CompositeAnnotation.mapper, position = 1, service.file)

            if (type == null || mapper == null) {
                return@forEach
            }

            val ancestor = session.ancestorMapper(type, composites)

            if (ancestor != null) {
                reporter.reportOn(entry.source, ShuttleErrors.COMPOSITE_SUBTYPE, type, ancestor)
            }

            if (!mapper.maps(type, session)) {
                reporter.reportOn(entry.source, ShuttleErrors.INVALID_MAPPER, type, mapper)
            }
        }
    }

    // An object mapping the composite to a builtin or to a @FunctionTransfer model.
    private fun ClassId.maps(type: ClassId, session: FirSession): Boolean {
        val mapper = session.symbolProvider.getClassLikeSymbolByClassId(this) as? FirClassSymbol<*>
            ?: return false

        val supertype = mapper.resolvedSuperTypes.firstOrNull { supertype ->
            supertype.classId == Shuttle.Adapter.Mapper.classId
        } ?: return false

        val (mapped, transfer) = supertype.typeArguments.map { it.type?.classId }

        val transferable = transfer in KotlinBuiltins || transfer?.let { classId ->
            session.symbolProvider.getClassLikeSymbolByClassId(classId)
                ?.hasAnnotation(Shuttle.Annotation.FunctionTransfer.classId, session)
        } == true

        return mapper.classKind == ClassKind.OBJECT && mapped == type && transferable
    }
}
