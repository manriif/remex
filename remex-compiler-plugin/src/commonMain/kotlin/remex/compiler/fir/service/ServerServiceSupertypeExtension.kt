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
import org.jetbrains.kotlin.fir.declarations.FirClassLikeDeclaration
import org.jetbrains.kotlin.fir.declarations.FirRegularClass
import org.jetbrains.kotlin.fir.declarations.utils.isCompanion
import org.jetbrains.kotlin.fir.extensions.FirDeclarationPredicateRegistrar
import org.jetbrains.kotlin.fir.extensions.FirSupertypeGenerationExtension
import org.jetbrains.kotlin.fir.extensions.predicateBasedProvider
import org.jetbrains.kotlin.fir.resolve.fullyExpandedType
import org.jetbrains.kotlin.fir.resolve.providers.symbolProvider
import org.jetbrains.kotlin.fir.symbols.SymbolInternals
import org.jetbrains.kotlin.fir.symbols.impl.FirRegularClassSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirTypeAliasSymbol
import org.jetbrains.kotlin.fir.types.ConeClassLikeType
import org.jetbrains.kotlin.fir.types.ConeKotlinType
import org.jetbrains.kotlin.fir.types.FirResolvedTypeRef
import org.jetbrains.kotlin.fir.types.FirUserTypeRef
import org.jetbrains.kotlin.fir.types.classId
import org.jetbrains.kotlin.fir.types.constructClassLikeType
import org.jetbrains.kotlin.name.ClassId
import remex.compiler.Remex
import remex.compiler.Remex.Annotation.ServerService

/**
 * Gives a server service its functions, marker functions, handles and faults supertypes, and its
 * companion the definition supertype. The interfaces are declared by
 * ServerServiceDeclarationExtension. One the class writes itself, to delegate it, is not added
 * again. The service is not a supertype: Kotlin/Native fails on a suspend extension whose
 * receiver has a supertype annotated with nested annotations, like @Service. Its Faults interface
 * has no annotations.
 */
internal class ServerServiceSupertypeExtension(session: FirSession) :
    FirSupertypeGenerationExtension(session) {

    override fun FirDeclarationPredicateRegistrar.registerPredicates() {
        register(ServerService.predicate)
        register(ServerService.parentPredicate)
    }

    override fun needTransformSupertypes(declaration: FirClassLikeDeclaration): Boolean =
        declaration is FirRegularClass &&
                (declaration.isServerService || declaration.isServerServiceCompanion)

    override fun computeAdditionalSupertypes(
        classLikeDeclaration: FirClassLikeDeclaration,
        resolvedSupertypes: List<FirResolvedTypeRef>,
        typeResolver: TypeResolveService
    ): List<ConeKotlinType> {
        val classId = classLikeDeclaration.symbol.classId

        val existing = resolvedSupertypes.mapNotNull { it.named(typeResolver) }

        val supertypes = if (classLikeDeclaration.isServerService) {
            val markers = (classLikeDeclaration.symbol as? FirRegularClassSymbol)
                ?.implementedServiceNames(session)
                ?.markers
                .orEmpty()
                .map { ServerServiceNames.markerFunctions(classId, it) }
                .distinct()

            val interfaces = listOf(
                ServerServiceNames.functions(classId),
                ServerServiceNames.handles(classId)
            ) + markers

            val faults = typeResolver.faults(classLikeDeclaration, ServerService.classId, session)

            interfaces.map { it.constructClassLikeType() } + listOfNotNull(faults)
        } else {
            val serverService = classId.outerClassId ?: return emptyList()

            listOf(
                Remex.Server.Service.ServerServiceDefinition.classId.constructClassLikeType(
                    arrayOf(serverService.constructClassLikeType())
                )
            )
        }

        return supertypes.filter { it.classId !in existing }
    }

    // The class a written supertype names. A type alias may not be expanded yet, its written
    // type is resolved then.
    @OptIn(SymbolInternals::class)
    private fun FirResolvedTypeRef.named(typeResolver: TypeResolveService): ClassId? {
        val type = coneType as? ConeClassLikeType ?: return null
        val symbol = session.symbolProvider.getClassLikeSymbolByClassId(type.lookupTag.classId)
        val alias = symbol as? FirTypeAliasSymbol ?: return type.classId

        val expanded = when (val written = alias.fir.expandedTypeRef) {
            is FirResolvedTypeRef -> written.coneType
            is FirUserTypeRef -> typeResolver.resolveUserType(written).coneType
            else -> return null
        }

        return expanded.fullyExpandedType(session).classId
    }

    private val FirClassLikeDeclaration.isServerService: Boolean
        get() = session.predicateBasedProvider.matches(ServerService.predicate, this)

    private val FirClassLikeDeclaration.isServerServiceCompanion: Boolean
        get() = this is FirRegularClass && isCompanion &&
                session.predicateBasedProvider.matches(ServerService.parentPredicate, this)
}
