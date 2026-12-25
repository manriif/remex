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
import org.jetbrains.kotlin.descriptors.Visibilities
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.declarations.hasAnnotation
import org.jetbrains.kotlin.fir.extensions.FirDeclarationGenerationExtension
import org.jetbrains.kotlin.fir.extensions.FirDeclarationPredicateRegistrar
import org.jetbrains.kotlin.fir.extensions.MemberGenerationContext
import org.jetbrains.kotlin.fir.extensions.NestedClassGenerationContext
import org.jetbrains.kotlin.fir.extensions.predicateBasedProvider
import org.jetbrains.kotlin.fir.plugin.createCompanionObject
import org.jetbrains.kotlin.fir.plugin.createConstructor
import org.jetbrains.kotlin.fir.plugin.createDefaultPrivateConstructor
import org.jetbrains.kotlin.fir.plugin.createMemberFunction
import org.jetbrains.kotlin.fir.plugin.createNestedClass
import org.jetbrains.kotlin.fir.resolve.providers.symbolProvider
import org.jetbrains.kotlin.fir.symbols.impl.FirClassLikeSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirClassSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirConstructorSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirNamedFunctionSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirRegularClassSymbol
import org.jetbrains.kotlin.fir.types.ConeClassLikeType
import org.jetbrains.kotlin.fir.types.classId
import org.jetbrains.kotlin.fir.types.constructClassLikeType
import org.jetbrains.kotlin.name.CallableId
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.name.SpecialNames.DEFAULT_NAME_FOR_COMPANION_OBJECT
import org.jetbrains.kotlin.name.SpecialNames.INIT
import org.jetbrains.kotlin.util.OperatorNameConventions
import remex.compiler.Remex
import remex.compiler.Remex.Annotation.ClientEnvironment
import remex.compiler.Remex.Client.ClientEnvironmentFactory
import remex.compiler.fir.getsCompanion
import remex.compiler.fir.isCompanion
import remex.compiler.fir.isGeneratedBy
import remex.compiler.fir.outerClass
import remex.compiler.fir.service.ClientServiceNames

/**
 * Declares the Impl of an environment, with one get per client service stub, and on its companion
 * operator fun invoke(clientService, ...): ClientEnvironmentFactory, with one parameter per client
 * service, the listed ones then those they depend on. The builtin ones are created without
 * arguments.
 */
internal class ClientEnvironmentDeclarationExtension(session: FirSession) :
    FirDeclarationGenerationExtension(session) {

    override fun FirDeclarationPredicateRegistrar.registerPredicates() {
        register(ClientEnvironment.predicate)
    }

    override fun getNestedClassifiersNames(
        classSymbol: FirClassSymbol<*>,
        context: NestedClassGenerationContext
    ): Set<Name> {
        if (classSymbol !is FirRegularClassSymbol || !classSymbol.isEnvironment) {
            return emptySet()
        }

        val names = mutableSetOf(ClientEnvironmentNames.impl)

        if (classSymbol.getsCompanion(Key)) {
            names += DEFAULT_NAME_FOR_COMPANION_OBJECT
        }

        return names
    }

    override fun generateNestedClassLikeDeclaration(
        owner: FirClassSymbol<*>,
        name: Name,
        context: NestedClassGenerationContext
    ): FirClassLikeSymbol<*>? {
        if (owner !is FirRegularClassSymbol || !owner.isEnvironment) {
            return null
        }

        val environment = owner.classId.constructClassLikeType()

        val classLike = when (name) {
            ClientEnvironmentNames.impl -> createNestedClass(owner, name, Key) {
                visibility = Visibilities.Internal
                superType(environment)
            }

            DEFAULT_NAME_FOR_COMPANION_OBJECT -> createCompanionObject(owner, Key)
            else -> return null
        }

        return classLike.symbol
    }

    override fun getCallableNamesForClass(
        classSymbol: FirClassSymbol<*>,
        context: MemberGenerationContext
    ): Set<Name> {
        if (classSymbol.environment == null) {
            return emptySet()
        }

        val isImpl = classSymbol.isGenerated && classSymbol.name == ClientEnvironmentNames.impl

        return when {
            classSymbol.isCompanion -> {
                val constructor = INIT.takeIf { classSymbol.isGenerated }
                setOfNotNull(constructor, OperatorNameConventions.INVOKE)
            }

            isImpl -> setOf(INIT, ClientServiceNames.get)
            else -> emptySet()
        }
    }

    override fun generateConstructors(
        context: MemberGenerationContext
    ): List<FirConstructorSymbol> {
        val owner = context.owner.takeIf { it.isGenerated } ?: return emptyList()
        val environment = owner.environment ?: return emptyList()

        val constructor = when {
            owner.isCompanion -> createDefaultPrivateConstructor(owner, Key)

            owner.name == ClientEnvironmentNames.impl -> createConstructor(
                owner = owner,
                key = Key,
                isPrimary = true,
                generateDelegatedNoArgConstructorCall = true
            ) {
                environment.clientServices().forEachIndexed { index, clientService ->
                    valueParameter(ClientEnvironmentNames.service(index), clientService.stub)
                }
            }

            else -> return emptyList()
        }

        return listOf(constructor.symbol)
    }

    override fun generateFunctions(
        callableId: CallableId,
        context: MemberGenerationContext?
    ): List<FirNamedFunctionSymbol> {
        val owner = context?.owner ?: return emptyList()
        val environment = owner.environment ?: return emptyList()
        val environmentType = environment.classId.constructClassLikeType()

        val isInvoke = callableId.callableName == OperatorNameConventions.INVOKE

        // operator fun invoke(clientService, ...): ClientEnvironmentFactory<Environment>
        if (owner.isCompanion && isInvoke) {
            val returnType = ClientEnvironmentFactory.classId
                .constructClassLikeType(arrayOf(environmentType))

            val invoke = createMemberFunction(owner, Key, callableId.callableName, returnType) {
                status { isOperator = true }

                environment.listedClientServices().forEach { clientService ->
                    valueParameter(
                        name = environmentParameter(clientService),
                        type = clientService.constructClassLikeType(),
                        hasDefaultValue = session.isConstructible(clientService)
                    )
                }
            }

            return listOf(invoke.symbol)
        }

        // override operator fun get(key: Service.Companion): Service.Stub, once per client service
        if (!owner.isGenerated || callableId.callableName != ClientServiceNames.get) {
            return emptyList()
        }

        return environment.clientServices().map { clientService ->
            val companion = clientService.createNestedClassId(DEFAULT_NAME_FOR_COMPANION_OBJECT)

            createMemberFunction(owner, Key, ClientServiceNames.get, clientService.stub) {
                status {
                    isOverride = true
                    isOperator = true
                }

                valueParameter(ClientServiceNames.key, companion.constructClassLikeType())
            }.symbol
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Utilities
    ///////////////////////////////////////////////////////////////////////////

    // The client services of an environment, in the order of its Provider supertypes.
    private fun FirRegularClassSymbol.clientServices(): List<ClassId> =
        resolvedSuperTypes.mapNotNull { supertype ->
            val provider = (supertype as? ConeClassLikeType)?.classId ?: return@mapNotNull null
            val clientService = provider.outerClassId ?: return@mapNotNull null

            val symbol = session.symbolProvider.getClassLikeSymbolByClassId(clientService)
                ?: return@mapNotNull null

            clientService.takeIf {
                provider.shortClassName == ClientServiceNames.provider &&
                        symbol.hasAnnotation(Remex.Annotation.ClientService.classId, session)
            }
        }

    // The client services its invoke takes: the listed ones and those they depend on.
    private fun FirRegularClassSymbol.listedClientServices(): List<ClassId> =
        clientServices() - Remex.Client.Service.builtinClientServices.toSet()

    private val ClassId.stub: ConeClassLikeType
        get() = createNestedClassId(ClientServiceNames.stub).constructClassLikeType()

    private val FirClassSymbol<*>.isEnvironment: Boolean
        get() = session.predicateBasedProvider.matches(ClientEnvironment.predicate, this)

    private val FirClassSymbol<*>.isGenerated: Boolean
        get() = isGeneratedBy(Key)

    // The environment owning this generated declaration or companion.
    private val FirClassSymbol<*>.environment: FirRegularClassSymbol?
        get() = outerClass(session)?.takeIf { it.isEnvironment }

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    companion object Key : GeneratedDeclarationKey()
}
