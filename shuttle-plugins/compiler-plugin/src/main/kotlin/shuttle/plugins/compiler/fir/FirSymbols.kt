package shuttle.plugins.compiler.fir

import org.jetbrains.kotlin.GeneratedDeclarationKey
import org.jetbrains.kotlin.fir.declarations.FirDeclarationOrigin
import org.jetbrains.kotlin.fir.symbols.impl.FirClassSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirRegularClassSymbol

// Whether the extension of this key generated it.
internal fun FirClassSymbol<*>.isGeneratedBy(key: GeneratedDeclarationKey): Boolean =
    (origin as? FirDeclarationOrigin.Plugin)?.key == key

// Reads the raw status, since resolving it would re-enter the generation phases.
internal val FirClassSymbol<*>.isCompanion: Boolean
    get() = this is FirRegularClassSymbol && rawStatus.isCompanion
