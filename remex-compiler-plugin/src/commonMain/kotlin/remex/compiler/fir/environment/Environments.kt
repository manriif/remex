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
