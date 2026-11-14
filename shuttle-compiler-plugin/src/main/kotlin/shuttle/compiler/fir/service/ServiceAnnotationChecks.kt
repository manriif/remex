package shuttle.compiler.fir.service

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
import shuttle.compiler.Shuttle
import shuttle.compiler.fir.ShuttleErrors
import shuttle.compiler.fir.adapter.KotlinBuiltins
import shuttle.compiler.Shuttle.Annotation.Composite as CompositeAnnotation
import shuttle.compiler.Shuttle.Annotation.Service as ServiceAnnotation

// The faults a service lists form a tree rooted in shuttle.stdlib.Throwable. A fault is named
// after its class, so two faults never share a name.
internal object FaultListCheck : ServiceCheck {

    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(service: CheckedService) {
        val session = service.session
        val faults = service.description.faults.associateBy { it.model }
        val entries = service.classEntries(ServiceAnnotation.faults, position = 1)

        entries.forEach { (model, source) ->
            val symbol = session.symbolProvider.getClassLikeSymbolByClassId(model)

            if (symbol?.hasAnnotation(Shuttle.Annotation.Fault.classId, session) != true) {
                reporter.reportOn(source, ShuttleErrors.NOT_A_FAULT, model)
                return@forEach
            }

            val parent = faults[model]?.parent ?: return@forEach
            val builtin = parent.packageFqName == Shuttle.Stdlib.fqn

            if (parent !in faults && !builtin) {
                reporter.reportOn(source, ShuttleErrors.FAULT_PARENT_NOT_LISTED, model, parent)
            }
        }

        entries.groupBy { (model, _) -> faultName(model.shortClassName) }.forEach { (name, same) ->
            same.drop(1).forEach { (_, source) ->
                reporter.reportOn(source, ShuttleErrors.DUPLICATE_FAULT_NAME, name)
            }
        }
    }
}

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

// The server functions of each marker are an interface named like it, so two markers never share
// a name.
internal object MarkerCheck : ServiceCheck {

    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(service: CheckedService) {
        val markers = service.classEntries(ServiceAnnotation.resources, position = 4) +
                service.classEntries(ServiceAnnotation.handles, position = 5)

        markers.groupBy { (marker, _) -> marker.shortClassName }.forEach { (name, same) ->
            same.drop(1).forEach { (_, source) ->
                reporter.reportOn(source, ShuttleErrors.MARKER_INTERFACE_CLASH, name)
            }
        }
    }
}
