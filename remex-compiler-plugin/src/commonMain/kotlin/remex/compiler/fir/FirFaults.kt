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

import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.declarations.hasAnnotation
import org.jetbrains.kotlin.fir.resolve.toRegularClassSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirClassSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirRegularClassSymbol
import org.jetbrains.kotlin.fir.types.ConeClassLikeType
import remex.compiler.Remex

/**
 * The superclass, as opposed to the implemented interfaces.
 */
internal fun FirClassSymbol<*>.superClass(session: FirSession): FirRegularClassSymbol? =
    resolvedSuperTypes.firstNotNullOfOrNull { supertype ->
        (supertype as? ConeClassLikeType)?.toRegularClassSymbol(session)
            ?.takeIf { it.classKind == CLASS }
    }

/**
 * The parent of a fault is its superclass, when that superclass is a fault too.
 */
internal fun FirClassSymbol<*>.faultParent(session: FirSession): FirRegularClassSymbol? =
    superClass(session)?.takeIf { it.hasAnnotation(Remex.Annotation.Fault.classId, session) }

/**
 * An abstract or sealed model is never created, like a fault group programs only catch.
 * The status is read raw, so the declaration phases can read it without resolving it.
 */
internal val FirClassSymbol<*>.isAbstractModel: Boolean
    get() = this is FirRegularClassSymbol &&
            (rawStatus.modality == ABSTRACT || rawStatus.modality == SEALED)
