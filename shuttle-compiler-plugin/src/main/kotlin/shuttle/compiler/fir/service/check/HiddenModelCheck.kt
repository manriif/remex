package shuttle.compiler.fir.service.check

import org.jetbrains.kotlin.diagnostics.DiagnosticReporter
import org.jetbrains.kotlin.diagnostics.reportOn
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.analysis.checkers.context.CheckerContext
import org.jetbrains.kotlin.fir.declarations.hasAnnotation
import org.jetbrains.kotlin.fir.resolve.providers.symbolProvider
import org.jetbrains.kotlin.name.ClassId
import shuttle.compiler.fir.ShuttleErrors
import shuttle.compiler.fir.adapter.Twin
import shuttle.compiler.fir.service.ClientServiceNames
import shuttle.compiler.fir.service.ServiceDescription
import shuttle.compiler.fir.service.serviceDescription

// A top-level program function hides a model of the same name, which programs build through its
// companion invoke: the explicitly imported function wins. The models it is likely called beside
// are those the service and its dependencies reach through their signatures, nested ones
// included, whatever their package, and those of the service's package.
internal object HiddenModelCheck : ServiceCheck {

    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(service: CheckedService) {
        val session = service.session
        val description = service.description
        val reached = description.reachedModels(session)
        val packageName = service.declaration.symbol.classId.packageFqName

        val functions = description.functions
            .filter { !it.operator && it.objectReceiver == null && it.kind == Regular }
            .map { it.name to service.sourceOf(it.source, it.marker) }

        val inlines = description.inlines
            .filter { !it.extension }
            .map { it.name to service.sourceOf(it.source) }

        (functions + inlines).forEach { (name, source) ->
            val program = ClientServiceNames.program(name)
            val local = ClassId(packageName, program)
            val candidates = reached.filter { it.shortClassName == program } + local
            val hidden = candidates.firstOrNull { it.isConstructible(session) } ?: return@forEach

            reporter.reportOn(source, ShuttleErrors.HIDDEN_MODEL, name.asString(), hidden)
        }
    }

    // The classes the signatures of a service and of its dependencies reach, nested ones
    // included. An inline function holds no model, its types have references.
    private fun ServiceDescription.reachedModels(session: FirSession): Set<ClassId> {
        val dependencies = dependencies.mapNotNull { dependency ->
            session.symbolProvider.getClassLikeSymbolByClassId(dependency)
                ?.serviceDescription(session)
        }

        val functions = (dependencies + this).flatMap { it.functions }
        val held = functions.flatMap { it.inputTypes(session) + it.outputTypes(session) }

        return held.mapTo(mutableSetOf()) { it.classId }
    }

    // A model with a twin programs build, like a program model or a function input.
    private fun ClassId.isConstructible(session: FirSession): Boolean {
        val symbol = session.symbolProvider.getClassLikeSymbolByClassId(this) ?: return false
        return Twin.All.any { it.isConstructible && symbol.hasAnnotation(it.annotation, session) }
    }
}
