package shuttle.plugins.compiler.fir

import org.jetbrains.kotlin.descriptors.ClassKind
import org.jetbrains.kotlin.descriptors.Modality
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.declarations.hasAnnotation
import org.jetbrains.kotlin.fir.declarations.utils.isAbstract
import org.jetbrains.kotlin.fir.declarations.utils.isSealed
import org.jetbrains.kotlin.fir.resolve.toRegularClassSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirClassLikeSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirClassSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirRegularClassSymbol
import org.jetbrains.kotlin.fir.types.ConeClassLikeType
import shuttle.plugins.compiler.Shuttle

// The superclass, as opposed to the implemented interfaces.
internal fun FirClassSymbol<*>.superClass(session: FirSession): FirRegularClassSymbol? =
    resolvedSuperTypes.firstNotNullOfOrNull { supertype ->
        (supertype as? ConeClassLikeType)?.toRegularClassSymbol(session)
            ?.takeIf { it.classKind == ClassKind.CLASS }
    }

// The parent of a fault is its superclass, when that superclass is a fault too.
internal fun FirClassSymbol<*>.faultParent(session: FirSession): FirRegularClassSymbol? =
    superClass(session)?.takeIf { it.hasAnnotation(Shuttle.Annotation.Fault.classId, session) }

// An abstract or sealed fault groups others. Programs catch it but never create it.
internal val FirClassLikeSymbol<*>.isAbstractFault: Boolean
    get() = isAbstract || isSealed

// Read from the raw status, which the declaration phases can read without resolving it.
internal val FirClassSymbol<*>.isAbstractModel: Boolean
    get() = this is FirRegularClassSymbol &&
            (rawStatus.modality == Modality.ABSTRACT || rawStatus.modality == Modality.SEALED)
