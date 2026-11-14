package shuttle.compiler.fir

import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.analysis.checkers.declaration.DeclarationCheckers
import org.jetbrains.kotlin.fir.analysis.checkers.declaration.FirDeclarationChecker
import org.jetbrains.kotlin.fir.analysis.extensions.FirAdditionalCheckersExtension
import org.jetbrains.kotlin.fir.declarations.FirRegularClass
import shuttle.compiler.fir.adapter.AdapterChecker
import shuttle.compiler.fir.service.BindingChecker
import shuttle.compiler.fir.service.BlockingChecker
import shuttle.compiler.fir.service.DependencyChecker
import shuttle.compiler.fir.service.ServiceChecker
import shuttle.compiler.fir.service.ServiceFaultsChecker

internal class ShuttleCheckersExtension(session: FirSession) :
    FirAdditionalCheckersExtension(session) {

    override val declarationCheckers: DeclarationCheckers = object : DeclarationCheckers() {
        override val regularClassCheckers: Set<FirDeclarationChecker<FirRegularClass>> = setOf(
            AdapterChecker,
            ServiceChecker,
            ServiceFaultsChecker,
            DependencyChecker,
            BindingChecker,
            BlockingChecker
        )
    }
}
