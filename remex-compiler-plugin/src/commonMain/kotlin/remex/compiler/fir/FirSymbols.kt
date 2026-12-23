package remex.compiler.fir

import org.jetbrains.kotlin.GeneratedDeclarationKey
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.declarations.FirDeclarationOrigin
import org.jetbrains.kotlin.fir.resolve.providers.symbolProvider
import org.jetbrains.kotlin.fir.symbols.SymbolInternals
import org.jetbrains.kotlin.fir.symbols.impl.FirClassSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirRegularClassSymbol

/**
 * Whether the extension of this key generated it.
 */
internal fun FirClassSymbol<*>.isGeneratedBy(key: GeneratedDeclarationKey): Boolean =
    (origin as? FirDeclarationOrigin.Plugin)?.key == key

/**
 * Whether an extension of this key gives the class its companion: none is declared, or the
 * extension generated it. A session of another fragment asks again once it exists.
 * Reads the companion directly. Resolving it would re-enter the companion generation phase.
 */
@OptIn(SymbolInternals::class)
internal fun FirClassSymbol<*>.getsCompanion(key: GeneratedDeclarationKey): Boolean {
    val companion = (this as? FirRegularClassSymbol)?.companionObjectSymbol ?: return true
    return companion.isGeneratedBy(key)
}

/**
 * Reads the raw status, since resolving it would re-enter the generation phases.
 */
internal val FirClassSymbol<*>.isCompanion: Boolean
    get() = this is FirRegularClassSymbol && rawStatus.isCompanion

/**
 * The class this one is nested in, or null.
 */
internal fun FirClassSymbol<*>.outerClass(session: FirSession): FirRegularClassSymbol? {
    val outer = classId.outerClassId ?: return null
    return session.symbolProvider.getClassLikeSymbolByClassId(outer) as? FirRegularClassSymbol
}
