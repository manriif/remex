package shuttle.compiler.fir.service

import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.caches.FirCache
import org.jetbrains.kotlin.fir.caches.FirLazyValue
import org.jetbrains.kotlin.fir.caches.createCache
import org.jetbrains.kotlin.fir.caches.firCachesFactory
import org.jetbrains.kotlin.fir.extensions.FirExtensionSessionComponent
import org.jetbrains.kotlin.fir.symbols.impl.FirClassLikeSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirClassSymbol
import org.jetbrains.kotlin.name.ClassId

// What the generators and checkers read of services, once per session. They read it for every
// declaration they handle, and a service read from source resolves each of its types. The IDE
// replaces a session when a declaration of its module changes.
internal class ServiceCache(session: FirSession) : FirExtensionSessionComponent(session) {

    val descriptions: FirCache<FirClassLikeSymbol<*>, ServiceDescription?, Nothing?> =
        session.firCachesFactory.createCache { it.readServiceDescription(session) }

    // A client or server service owns the models synthesized for the functions it implements.
    val implementations: FirCache<FirClassSymbol<*>, ServiceDescription?, Nothing?> =
        session.firCachesFactory.createCache { implementation ->
            val service = implementation.serviceSymbol(session)
            service?.readServiceDescription(session, owner = implementation.classId)
        }

    val names: FirCache<FirClassLikeSymbol<*>, ServiceNames?, Nothing?> =
        session.firCachesFactory.createCache { it.readServiceNames(session) }

    val composites: FirLazyValue<Map<ClassId, ClassId>> =
        session.firCachesFactory.createLazyValue { session.readVisibleComposites() }
}

internal val FirSession.serviceCache: ServiceCache by FirSession.sessionComponentAccessor()
