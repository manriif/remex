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
import org.jetbrains.kotlin.fir.declarations.FirClassLikeDeclaration
import org.jetbrains.kotlin.fir.declarations.FirDeclarationDataKey
import org.jetbrains.kotlin.fir.declarations.FirDeclarationDataRegistry
import org.jetbrains.kotlin.fir.declarations.FirRegularClass
import org.jetbrains.kotlin.fir.extensions.FirDeclarationPredicateRegistrar
import org.jetbrains.kotlin.fir.extensions.FirSupertypeGenerationExtension
import org.jetbrains.kotlin.fir.extensions.predicateBasedProvider
import org.jetbrains.kotlin.fir.types.ConeKotlinType
import org.jetbrains.kotlin.fir.types.FirResolvedTypeRef
import org.jetbrains.kotlin.fir.types.classId
import org.jetbrains.kotlin.name.ClassId
import remex.compiler.Remex
import remex.compiler.Remex.Annotation.ServerEnvironment
import remex.compiler.fir.classLiterals
import remex.compiler.fir.service.withDependencies

/**
 * Adds no supertype. It reads the services of an environment and their dependencies in the
 * supertype phase, the only one that resolves class literals before any call needs the
 * companion invoke.
 * An untyped declaration calling invoke resolves before annotation arguments are.
 */
internal class ServerEnvironmentSupertypeExtension(session: FirSession) :
    FirSupertypeGenerationExtension(session) {

    override fun FirDeclarationPredicateRegistrar.registerPredicates() {
        register(ServerEnvironment.predicate)
    }

    override fun needTransformSupertypes(declaration: FirClassLikeDeclaration): Boolean =
        declaration is FirRegularClass &&
                session.predicateBasedProvider.matches(ServerEnvironment.predicate, declaration)

    override fun computeAdditionalSupertypes(
        classLikeDeclaration: FirClassLikeDeclaration,
        resolvedSupertypes: List<FirResolvedTypeRef>,
        typeResolver: TypeResolveService
    ): List<ConeKotlinType> {
        val listed = typeResolver.classLiterals(
            declaration = classLikeDeclaration,
            annotation = ServerEnvironment.classId,
            session = session
        ).mapNotNull { it.classId }

        val services = session.withDependencies(
            listed = listed,
            annotation = Remex.Annotation.ServerService.classId
        )

        // The services the listed ones depend on come with them, and before them: a trailing
        // lambda then gives the last listed service.
        val [own, dependencies] = services.partition { it in listed }
        classLikeDeclaration.serverServices = dependencies + own

        return emptyList()
    }
}

private object ServerServicesKey : FirDeclarationDataKey()

/**
 * The server services of an environment, in the order of its invoke: those the listed ones depend
 * on, then the listed ones.
 */
internal var FirClassLikeDeclaration.serverServices: List<ClassId>?
        by FirDeclarationDataRegistry.data(ServerServicesKey)
