package shuttle.plugins.compiler.fir.adapter

import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.analysis.checkers.declaration.DeclarationCheckers
import org.jetbrains.kotlin.fir.analysis.checkers.declaration.FirDeclarationChecker
import org.jetbrains.kotlin.fir.analysis.extensions.FirAdditionalCheckersExtension
import org.jetbrains.kotlin.fir.declarations.FirRegularClass
import shuttle.plugins.compiler.fir.service.ClientServiceChecker
import shuttle.plugins.compiler.fir.service.DependencyChecker
import shuttle.plugins.compiler.fir.service.ResourceBindingChecker
import shuttle.plugins.compiler.fir.service.ServiceChecker

internal class AdapterCheckersExtension(session: FirSession) :
    FirAdditionalCheckersExtension(session) {

    override val declarationCheckers: DeclarationCheckers = object : DeclarationCheckers() {
        override val regularClassCheckers: Set<FirDeclarationChecker<FirRegularClass>> = setOf(
            AdapterChecker,
            ServiceChecker,
            ClientServiceChecker,
            DependencyChecker,
            ResourceBindingChecker
        )
    }
}
