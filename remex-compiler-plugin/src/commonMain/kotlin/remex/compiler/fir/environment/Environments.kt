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
package remex.compiler.fir.environment

import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.declarations.processAllDeclarations
import org.jetbrains.kotlin.fir.resolve.providers.symbolProvider
import org.jetbrains.kotlin.fir.symbols.impl.FirConstructorSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirRegularClassSymbol
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.Name

/**
 * The invoke parameter of a client or server service, like `intServerService`.
 */
internal fun environmentParameter(service: ClassId): Name = Name.identifier(
    service.shortClassName.asString().replaceFirstChar(Char::lowercaseChar)
)

/**
 * A service built without arguments, its parameters all defaulted, is a default the caller of
 * invoke may leave out.
 */
internal fun FirSession.isConstructible(service: ClassId): Boolean {
    val symbol = symbolProvider.getClassLikeSymbolByClassId(service) as? FirRegularClassSymbol
        ?: return false

    val constructors = mutableListOf<FirConstructorSymbol>()

    symbol.processAllDeclarations(this) { declaration ->
        (declaration as? FirConstructorSymbol)?.let(constructors::add)
    }

    return constructors.any { constructor ->
        constructor.valueParameterSymbols.all { it.hasDefaultValue }
    }
}
