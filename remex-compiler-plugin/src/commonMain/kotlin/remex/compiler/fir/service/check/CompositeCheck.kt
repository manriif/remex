package remex.compiler.fir.service.check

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
import remex.compiler.KotlinBuiltins
import remex.compiler.Remex
import remex.compiler.fir.Crossing
import remex.compiler.fir.RemexErrors
import remex.compiler.fir.service.ancestorMapper
import remex.compiler.fir.service.classPair
import remex.compiler.Remex.Annotation.Composite as CompositeAnnotation
import remex.compiler.Remex.Annotation.Service as ServiceAnnotation

/**
 * A composite is mapped by an object to a builtin or to a model of plain data, since it crosses
 * wherever a builtin does. A builtin has no composite, it crosses as it is. A subtype of a
 * composite needs no composite of its own, the mapper of its supertype maps it already.
 */
internal object CompositeCheck : ServiceCheck {

    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(service: CheckedService) {
        val session = service.session
        val composites = service.description.composites

        service.entries(ServiceAnnotation.composites, position = 3).forEach { entry ->
            val [type, mapper] = entry
                .classPair(CompositeAnnotation.type, CompositeAnnotation.mapper, service.file)
                ?: return@forEach

            if (type in KotlinBuiltins) {
                reporter.reportOn(entry.source, RemexErrors.BUILTIN_COMPOSITE, type)
                return@forEach
            }

            val ancestor = session.ancestorMapper(type, composites)

            if (ancestor != null) {
                reporter.reportOn(entry.source, RemexErrors.COMPOSITE_SUBTYPE, type, ancestor)
            }

            if (!mapper.maps(type, session)) {
                reporter.reportOn(entry.source, RemexErrors.INVALID_MAPPER, type, mapper)
            }
        }
    }

    // An object mapping the composite to a builtin or to a model of plain data.
    private fun ClassId.maps(type: ClassId, session: FirSession): Boolean {
        val mapper = session.symbolProvider.getClassLikeSymbolByClassId(this) as? FirClassSymbol<*>
            ?: return false

        val supertype = mapper.resolvedSuperTypes.firstOrNull { supertype ->
            supertype.classId == Remex.Adapter.Mapper.classId
        } ?: return false

        val [mapped, transfer] = supertype.typeArguments.map { it.type }
        val transferId = transfer?.classId

        val model = transferId?.let { classId ->
            session.symbolProvider.getClassLikeSymbolByClassId(classId)
                ?.hasAnnotation(Remex.Annotation.Model.classId, session)
        } == true

        val transferable = transferId in KotlinBuiltins ||
                model && Crossing.Data.refuses(transfer, session) == null

        return mapper.classKind == ClassKind.OBJECT && mapped?.classId == type && transferable
    }
}
