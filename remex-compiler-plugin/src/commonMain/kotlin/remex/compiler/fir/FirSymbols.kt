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
