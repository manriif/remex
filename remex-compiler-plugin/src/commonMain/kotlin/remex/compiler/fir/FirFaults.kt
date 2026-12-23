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
