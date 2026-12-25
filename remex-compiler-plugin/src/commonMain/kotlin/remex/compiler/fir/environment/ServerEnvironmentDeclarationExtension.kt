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

import org.jetbrains.kotlin.GeneratedDeclarationKey
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.declarations.FirTypeParameterRef
import org.jetbrains.kotlin.fir.extensions.FirDeclarationGenerationExtension
import org.jetbrains.kotlin.fir.extensions.FirDeclarationPredicateRegistrar
import org.jetbrains.kotlin.fir.extensions.MemberGenerationContext
import org.jetbrains.kotlin.fir.extensions.NestedClassGenerationContext
import org.jetbrains.kotlin.fir.extensions.predicateBasedProvider
import org.jetbrains.kotlin.fir.plugin.createCompanionObject
import org.jetbrains.kotlin.fir.plugin.createDefaultPrivateConstructor
import org.jetbrains.kotlin.fir.plugin.createMemberFunction
import org.jetbrains.kotlin.fir.scopes.impl.toConeType
import org.jetbrains.kotlin.fir.symbols.SymbolInternals
import org.jetbrains.kotlin.fir.symbols.impl.FirClassLikeSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirClassSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirConstructorSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirNamedFunctionSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirRegularClassSymbol
import org.jetbrains.kotlin.fir.types.ConeKotlinType
import org.jetbrains.kotlin.fir.types.constructClassLikeType
import org.jetbrains.kotlin.name.CallableId
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.name.SpecialNames.DEFAULT_NAME_FOR_COMPANION_OBJECT
import org.jetbrains.kotlin.name.SpecialNames.INIT
import org.jetbrains.kotlin.name.StandardClassIds
import org.jetbrains.kotlin.util.OperatorNameConventions
import remex.compiler.Remex
import remex.compiler.Remex.Annotation.ServerEnvironment
import remex.compiler.fir.getsCompanion
import remex.compiler.fir.isCompanion
import remex.compiler.fir.isGeneratedBy
import remex.compiler.fir.outerClass

/**
 * Declares operator fun invoke(serverService, ...): ServerEnvironmentDefinition on the companion
 * of an environment, with one parameter per server service, those the listed ones depend on then
 * the listed ones: how a session gets its instance from the metadata of its connection.
 */
internal class ServerEnvironmentDeclarationExtension(session: FirSession) :
    FirDeclarationGenerationExtension(session) {

    override fun FirDeclarationPredicateRegistrar.registerPredicates() {
        register(ServerEnvironment.predicate)
    }

    override fun getNestedClassifiersNames(
        classSymbol: FirClassSymbol<*>,
        context: NestedClassGenerationContext
    ): Set<Name> {
        val needsCompanion = classSymbol is FirRegularClassSymbol &&
                classSymbol.isEnvironment &&
                classSymbol.getsCompanion(Key)

        return if (needsCompanion) setOf(DEFAULT_NAME_FOR_COMPANION_OBJECT) else emptySet()
    }

    override fun generateNestedClassLikeDeclaration(
        owner: FirClassSymbol<*>,
        name: Name,
        context: NestedClassGenerationContext
    ): FirClassLikeSymbol<*>? {
        if (owner !is FirRegularClassSymbol || !owner.isEnvironment) {
            return null
        }

        if (name != DEFAULT_NAME_FOR_COMPANION_OBJECT) {
            return null
        }

        return createCompanionObject(owner, Key).symbol
    }

    override fun getCallableNamesForClass(
        classSymbol: FirClassSymbol<*>,
        context: MemberGenerationContext
    ): Set<Name> {
        if (!classSymbol.isCompanion || classSymbol.environment == null) {
            return emptySet()
        }

        return setOfNotNull(INIT.takeIf { classSymbol.isGenerated }, OperatorNameConventions.INVOKE)
    }

    override fun generateConstructors(
        context: MemberGenerationContext
    ): List<FirConstructorSymbol> {
        val owner = context.owner

        if (!owner.isGenerated || owner.environment == null) {
            return emptyList()
        }

        return listOf(createDefaultPrivateConstructor(owner, Key).symbol)
    }

    @OptIn(SymbolInternals::class)
    override fun generateFunctions(
        callableId: CallableId,
        context: MemberGenerationContext?
    ): List<FirNamedFunctionSymbol> {
        val owner = context?.owner ?: return emptyList()
        val environment = owner.environment ?: return emptyList()

        if (!owner.isCompanion || callableId.callableName != OperatorNameConventions.INVOKE) {
            return emptyList()
        }

        // Resolving the supertypes reads the services, see ServerEnvironmentSupertypeExtension.
        val _ = environment.resolvedSuperTypes
        val serverServices = environment.fir.serverServices.orEmpty()
        val definition = Remex.Server.ServerEnvironmentDefinition

        // operator fun <M> invoke(service: (M) -> Service = ...): ServerEnvironmentDefinition<M>
        val invoke = createMemberFunction(owner, Key, callableId.callableName, { parameters ->
            definition.classId.constructClassLikeType(arrayOf(parameters.single().metadata))
        }) {
            status { isOperator = true }
            typeParameter(ServerEnvironmentNames.metadata)

            serverServices.forEach { serverService ->
                val service = serverService.constructClassLikeType()

                valueParameter(
                    environmentParameter(serverService),
                    { provider(it.single().metadata, service) },
                    hasDefaultValue = session.isConstructible(serverService)
                )
            }
        }

        return listOf(invoke.symbol)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Utilities
    ///////////////////////////////////////////////////////////////////////////

    private val FirTypeParameterRef.metadata: ConeKotlinType
        get() = symbol.toConeType()

    // How a session gets its instance of the service: (M) -> Service.
    private fun provider(metadata: ConeKotlinType, service: ConeKotlinType): ConeKotlinType =
        StandardClassIds.FunctionN(1).constructClassLikeType(arrayOf(metadata, service))

    private val FirClassSymbol<*>.isEnvironment: Boolean
        get() = session.predicateBasedProvider.matches(ServerEnvironment.predicate, this)

    private val FirClassSymbol<*>.isGenerated: Boolean
        get() = isGeneratedBy(Key)

    // The environment owning this companion.
    private val FirClassSymbol<*>.environment: FirRegularClassSymbol?
        get() = outerClass(session)?.takeIf { it.isEnvironment }

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    companion object Key : GeneratedDeclarationKey()
}
