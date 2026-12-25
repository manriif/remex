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
package remex.compiler.fir.service

import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.caches.FirCache
import org.jetbrains.kotlin.fir.caches.FirLazyValue
import org.jetbrains.kotlin.fir.caches.createCache
import org.jetbrains.kotlin.fir.caches.firCachesFactory
import org.jetbrains.kotlin.fir.extensions.FirExtensionSessionComponent
import org.jetbrains.kotlin.fir.symbols.impl.FirClassLikeSymbol
import org.jetbrains.kotlin.name.ClassId

/**
 * What the generators and checkers read of services, once per session. They read it for every
 * declaration they handle, and a service read from source resolves each of its types. The IDE
 * replaces a session when a declaration of its module changes.
 */
internal class ServiceCache(session: FirSession) : FirExtensionSessionComponent(session) {

    val descriptions: FirCache<FirClassLikeSymbol<*>, ServiceDescription?, Nothing?> =
        session.firCachesFactory.createCache { it.readServiceDescription(session) }

    val names: FirCache<FirClassLikeSymbol<*>, ServiceNames?, Nothing?> =
        session.firCachesFactory.createCache { it.readServiceNames(session) }

    val composites: FirLazyValue<Map<ClassId, ClassId>> =
        session.firCachesFactory.createLazyValue { session.readVisibleComposites() }
}

internal val FirSession.serviceCache: ServiceCache by FirSession.sessionComponentAccessor()
