/**
 * Copyright (C) 2026 Maanrifa Bacar Ali
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package remex.compiler.fir.service.check

import org.jetbrains.kotlin.diagnostics.DiagnosticReporter
import org.jetbrains.kotlin.diagnostics.reportOn
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.analysis.checkers.context.CheckerContext
import org.jetbrains.kotlin.fir.analysis.checkers.declaration.FirDeclarationChecker
import org.jetbrains.kotlin.fir.analysis.checkers.unsubstitutedScope
import org.jetbrains.kotlin.fir.declarations.FirRegularClass
import org.jetbrains.kotlin.fir.declarations.utils.isAbstract
import org.jetbrains.kotlin.fir.resolve.lookupSuperTypes
import org.jetbrains.kotlin.fir.resolve.providers.symbolProvider
import org.jetbrains.kotlin.fir.scopes.FirTypeScope
import org.jetbrains.kotlin.fir.symbols.impl.FirClassSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirNamedFunctionSymbol
import org.jetbrains.kotlin.fir.types.classId
import org.jetbrains.kotlin.fir.types.isSubtypeOf
import org.jetbrains.kotlin.name.StandardClassIds
import remex.compiler.fir.RemexErrors
import remex.compiler.fir.service.ServiceDescription
import remex.compiler.fir.service.ServiceFault
import remex.compiler.fir.service.ServiceNames
import remex.compiler.fir.service.serviceDescription

/**
 * A client or server service implements both directions of every concrete fault, which the
 * Faults interface of its service declares, and Kotlin reports a missing one. Reconstructions
 * are checked wherever they are written, in a service or in an interface that implements the
 * Faults interface, like one shared by both sides.
 */
internal object ServiceFaultsChecker :
    FirDeclarationChecker<FirRegularClass>(Common) {

    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(declaration: FirRegularClass) {
        val session = context.session
        val services = declaration.implementedFaults(session)

        if (services.isEmpty()) {
            return
        }

        val scope = declaration.symbol.unsubstitutedScope()

        services.forEach { service ->
            // An abstract fault is never sent either way, so it is neither matched nor rebuilt.
            checkParents(declaration, service.faults.filter { !it.abstract }, scope)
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
                RemexErrors.FAULT_RECONSTRUCTION_OUTSIDE_PARENT,
                fault.name,
                parent.name
            )
        }
    }

    // The implemented fun fault(model: Model, cause: Throwable?): Throwable, found by the classes
    // of its parameters.
    private fun FirTypeScope.reconstruction(fault: ServiceFault): FirNamedFunctionSymbol? {
        val parameters = listOf(fault.model, StandardClassIds.Throwable)
        var found: FirNamedFunctionSymbol? = null

        processFunctionsByName(fault.name) { function ->
            val classes = function.valueParameterSymbols.map { it.resolvedReturnType.classId }

            if (!function.isAbstract && classes == parameters) {
                found = function
            }
        }

        return found
    }
}
