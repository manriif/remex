package shuttle.plugins.compiler.fir.service

import org.jetbrains.kotlin.diagnostics.DiagnosticReporter
import org.jetbrains.kotlin.diagnostics.reportOn
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.analysis.checkers.context.CheckerContext
import org.jetbrains.kotlin.fir.analysis.checkers.declaration.FirDeclarationChecker
import org.jetbrains.kotlin.fir.analysis.checkers.unsubstitutedScope
import org.jetbrains.kotlin.fir.declarations.FirRegularClass
import org.jetbrains.kotlin.fir.declarations.hasAnnotation
import org.jetbrains.kotlin.fir.declarations.utils.isAbstract
import org.jetbrains.kotlin.fir.resolve.lookupSuperTypes
import org.jetbrains.kotlin.fir.resolve.providers.symbolProvider
import org.jetbrains.kotlin.fir.scopes.FirTypeScope
import org.jetbrains.kotlin.fir.symbols.impl.FirClassSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirNamedFunctionSymbol
import org.jetbrains.kotlin.fir.types.classId
import org.jetbrains.kotlin.fir.types.isSubtypeOf
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.name.StandardClassIds
import shuttle.plugins.compiler.Shuttle

// A client or server service implements both directions of every concrete fault, which the
// Faults interface of its service declares. A client service is abstract, so Kotlin does not
// report a missing one there. Reconstructions are checked wherever they are written, in a service
// or in an interface that implements the Faults interface, like one shared by both sides.
internal object ServiceFaultsChecker :
    FirDeclarationChecker<FirRegularClass>(Common) {

    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(declaration: FirRegularClass) {
        val session = context.session
        val services = declaration.implementedFaults(session)

        if (services.isEmpty()) {
            return
        }

        val client = declaration.hasAnnotation(Shuttle.Annotation.ClientService.classId, session)
        val scope = declaration.symbol.unsubstitutedScope()

        services.forEach { service ->
            // An abstract fault is never sent either way, so it is neither matched nor rebuilt.
            val faults = service.faults.filter { !it.abstract }

            if (client) {
                checkMissing(declaration, faults, scope)
            }

            checkParents(declaration, faults, scope)
        }
    }

    // The services whose Faults interface the class or interface implements.
    private fun FirRegularClass.implementedFaults(session: FirSession): List<ServiceDescription> {
        val supertypes = lookupSuperTypes(
            symbol = symbol,
            lookupInterfaces = true,
            deep = true,
            useSiteSession = session
        )

        return supertypes.mapNotNull { supertype ->
            val faults = supertype.lookupTag.classId
            val service = faults.outerClassId?.takeIf { ServiceNames.faults(it) == faults }
                ?: return@mapNotNull null

            session.symbolProvider.getClassLikeSymbolByClassId(service)
                ?.serviceDescription(session)
        }
    }

    context(context: CheckerContext, reporter: DiagnosticReporter)
    private fun checkMissing(
        declaration: FirRegularClass,
        faults: List<ServiceFault>,
        scope: FirTypeScope
    ) {
        faults.forEach { fault ->
            if (scope.matcher(fault) == null) {
                reporter.reportOn(
                    declaration.source,
                    ServiceFaultsErrors.MISSING_FAULT_MATCHER,
                    fault.name,
                    fault.model
                )
            }

            if (scope.reconstruction(fault) == null) {
                reporter.reportOn(
                    declaration.source,
                    ServiceFaultsErrors.MISSING_FAULT_RECONSTRUCTION,
                    fault.name,
                    fault.model
                )
            }
        }
    }

    // Programs catch along the fault tree, Kotlin code along the rebuilt types.
    // Both agree when a fault is rebuilt as a subtype of what its parent is rebuilt as.
    // A pair is reported once, where both reconstructions are first seen together: on the one
    // written there, the fault's first, or on the declaration that inherits both.
    context(context: CheckerContext, reporter: DiagnosticReporter)
    private fun checkParents(
        declaration: FirRegularClass,
        faults: List<ServiceFault>,
        scope: FirTypeScope
    ) {
        val symbols = context.session.symbolProvider

        val supertypes = declaration.symbol.resolvedSuperTypes.mapNotNull { supertype ->
            val classId = supertype.classId ?: return@mapNotNull null
            symbols.getClassLikeSymbolByClassId(classId) as? FirClassSymbol<*>
        }

        faults.forEach { fault ->
            val parent = faults.firstOrNull { it.model == fault.parent } ?: return@forEach
            val reconstruction = scope.reconstruction(fault) ?: return@forEach
            val parentReconstruction = scope.reconstruction(parent) ?: return@forEach

            val seenAbove = supertypes.any { supertype ->
                val above = supertype.unsubstitutedScope()
                above.reconstruction(fault) != null && above.reconstruction(parent) != null
            }

            val type = reconstruction.resolvedReturnType
            val parentType = parentReconstruction.resolvedReturnType

            if (seenAbove || type.isSubtypeOf(parentType, context.session)) {
                return@forEach
            }

            val own = listOf(reconstruction, parentReconstruction).firstOrNull {
                it.callableId.classId == declaration.symbol.classId
            }

            reporter.reportOn(
                own?.source ?: declaration.source,
                ServiceFaultsErrors.FAULT_RECONSTRUCTION_OUTSIDE_PARENT,
                fault.name,
                parent.name
            )
        }
    }

    // fun fault(throwable: Throwable): Model?
    private fun FirTypeScope.matcher(fault: ServiceFault): FirNamedFunctionSymbol? =
        implemented(fault.name, StandardClassIds.Throwable)

    // fun fault(model: Model, cause: Throwable?): Throwable
    private fun FirTypeScope.reconstruction(fault: ServiceFault): FirNamedFunctionSymbol? =
        implemented(fault.name, fault.model, StandardClassIds.Throwable)

    // The implemented function of this name whose parameters are of these classes.
    private fun FirTypeScope.implemented(
        name: Name,
        vararg parameters: ClassId
    ): FirNamedFunctionSymbol? {
        var found: FirNamedFunctionSymbol? = null

        processFunctionsByName(name) { function ->
            val classes = function.valueParameterSymbols.map { it.resolvedReturnType.classId }

            if (!function.isAbstract && classes == parameters.toList()) {
                found = function
            }
        }

        return found
    }
}
