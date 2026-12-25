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

import org.jetbrains.kotlin.GeneratedDeclarationKey
import org.jetbrains.kotlin.descriptors.Visibilities
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.declarations.FirTypeParameterRef
import org.jetbrains.kotlin.fir.declarations.builder.buildValueParameterCopy
import org.jetbrains.kotlin.fir.extensions.ExperimentalTopLevelDeclarationsGenerationApi
import org.jetbrains.kotlin.fir.extensions.FirDeclarationGenerationExtension
import org.jetbrains.kotlin.fir.extensions.FirDeclarationPredicateRegistrar
import org.jetbrains.kotlin.fir.extensions.MemberGenerationContext
import org.jetbrains.kotlin.fir.extensions.predicateBasedProvider
import org.jetbrains.kotlin.fir.plugin.createMemberFunction
import org.jetbrains.kotlin.fir.plugin.createTopLevelClass
import org.jetbrains.kotlin.fir.scopes.impl.toConeType
import org.jetbrains.kotlin.fir.symbols.impl.FirClassLikeSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirClassSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirNamedFunctionSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirRegularClassSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirValueParameterSymbol
import org.jetbrains.kotlin.fir.types.ConeAttributes
import org.jetbrains.kotlin.fir.types.ConeKotlinType
import org.jetbrains.kotlin.fir.types.ConeKotlinTypeProjectionIn
import org.jetbrains.kotlin.fir.types.ConeKotlinTypeProjectionOut
import org.jetbrains.kotlin.fir.types.ConeStarProjection
import org.jetbrains.kotlin.fir.types.ConeTypeProjection
import org.jetbrains.kotlin.fir.types.constructClassLikeType
import org.jetbrains.kotlin.fir.types.typeContext
import org.jetbrains.kotlin.fir.types.withNullability
import org.jetbrains.kotlin.name.CallableId
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.name.StandardClassIds
import org.jetbrains.kotlin.types.Variance
import remex.compiler.Remex
import remex.compiler.Remex.Annotation.ClientService
import remex.compiler.Remex.Annotation.Inline
import remex.compiler.fir.isGeneratedBy

/**
 * Declares the interface of the inline functions a client service writes, which it implements:
 * context(provider: Provider) fun <Return> BlockScope<Return>.name(values, lambdas): Output,
 * abstract. It exists from the first compilation, so the client service overrides it without the
 * API task. Top-level, since an interface nested in the client service could not be its supertype.
 */
internal class ClientServiceInlinesExtension(session: FirSession) :
    FirDeclarationGenerationExtension(session) {

    // The IDE builds annotation arguments lazily, and early only for registered annotations, so
    // the member that an Inline names reads as written only once Inline is registered.
    override fun FirDeclarationPredicateRegistrar.registerPredicates() {
        register(ClientService.predicate)
        register(Inline.predicate)
    }

    // Declared for every client service, even without inline functions, which cannot be read
    // this early.
    @OptIn(ExperimentalTopLevelDeclarationsGenerationApi::class)
    override fun getTopLevelClassIds(): Set<ClassId> =
        clientServices().mapTo(mutableSetOf()) { ClientServiceNames.inlines(it.classId) }

    // Internal like an internal client service, public otherwise.
    @OptIn(ExperimentalTopLevelDeclarationsGenerationApi::class)
    override fun generateTopLevelClassLikeDeclaration(classId: ClassId): FirClassLikeSymbol<*>? {
        val clientService = clientServices().firstOrNull {
            ClientServiceNames.inlines(it.classId) == classId
        } ?: return null

        val internal = clientService.rawStatus.visibility == Visibilities.Internal

        return createTopLevelClass(classId, Key, INTERFACE) {
            modality = ABSTRACT
            visibility = if (internal) Visibilities.Internal else Visibilities.Public
        }.symbol
    }

    // Names only, read from the service body as written.
    override fun getCallableNamesForClass(
        classSymbol: FirClassSymbol<*>,
        context: MemberGenerationContext
    ): Set<Name> {
        val clientService = classSymbol.inlinesOf ?: return emptySet()
        val service = clientService.serviceSymbol(session) ?: return emptySet()

        return service.signatureInlines().mapTo(mutableSetOf()) { it.member ?: it.name }
    }

    override fun generateFunctions(
        callableId: CallableId,
        context: MemberGenerationContext?
    ): List<FirNamedFunctionSymbol> {
        val owner = context?.owner ?: return emptyList()
        val clientService = owner.inlinesOf ?: return emptyList()
        val service = clientService.implementedService(session) ?: return emptyList()

        return service.inlines
            .filter { it.member == callableId.callableName }
            .mapNotNull { member(owner, clientService.classId, it) }
    }

    // Null when a type has no reference, which the service checker reports. Named by the member
    // the service gives, which tells apart overloads Kotlin/Wasm mixes up, like sum on
    // Iterable<Byte> and on Iterable<Int>.
    private fun member(
        owner: FirClassSymbol<*>,
        clientService: ClassId,
        inline: ServiceInline
    ): FirNamedFunctionSymbol? {
        if (!inline.supported) {
            return null
        }

        val typeParameters = inline.typeParameters!!
        val values = inline.values!!
        val output = inline.output!!
        val provider = clientService.createNestedClassId(ClientServiceNames.provider)

        val function = createMemberFunction(owner, Key, inline.member, { parameters ->
            Types(parameters).reference(output)
        }) {
            modality = ABSTRACT
            typeParameter(ReturnTypeName)

            typeParameters.forEach { parameter ->
                typeParameter(parameter.name) {
                    parameter.bounds.forEach { bound ->
                        bound { Types(it).reference(bound) }
                    }
                }
            }

            contextReceiver(provider.constructClassLikeType())
            extensionReceiverType { Types(it).scope }

            values.forEach { value ->
                valueParameter(value.name, { Types(it).value(value) })
            }

            inline.lambdas.forEach { lambda ->
                valueParameter(lambda.name, { Types(it).lambda(lambda) })
            }
        }

        // Named like the context parameter of the overrides, which the builder leaves unnamed.
        val context = function.contextParameters.map { parameter ->
            buildValueParameterCopy(parameter) {
                name = ClientServiceNames.providerContext
                symbol = FirValueParameterSymbol()
            }
        }

        function.replaceContextParameters(context)

        return function.symbol
    }

    // The types of a member, from its type parameters: Return, then those of the function.
    private inner class Types(parameters: List<FirTypeParameterRef>) {

        private val named = parameters.associate { it.symbol.name to it.symbol.toConeType() }

        /**
         * BlockScope<Return>
         */
        val scope: ConeKotlinType
            get() = Remex.Client.BlockScope.classId.constructClassLikeType(
                arrayOf(named.getValue(ReturnTypeName))
            )

        /**
         * A defaulted value is null when the program leaves it out.
         */
        fun value(value: InlineValue): ConeKotlinType =
            reference(value.type, nullable = value.defaulted)

        /**
         * BlockScope<Return>.(values) -> Output, or BlockScope<*> for a crossinline one, which
         * cannot return from the program. A vararg of lambdas is their array.
         */
        fun lambda(lambda: ServiceLambda): ConeKotlinType {
            val blockScope = Remex.Client.BlockScope.classId
            val receiver = if (lambda.crossinline) {
                blockScope.constructClassLikeType(arrayOf(ConeStarProjection))
            } else {
                scope
            }

            val values = lambda.values!!.map { reference(it) }

            val types = buildList {
                addAll(listOf(receiver))
                addAll(values)
                add(reference(lambda.output!!))
            }

            val function = StandardClassIds.FunctionN(values.size + 1).constructClassLikeType(
                typeArguments = types.toTypedArray(),
                isMarkedNullable = lambda.nullable,
                attributes = ConeAttributes.WithExtensionFunctionType
            )

            if (!lambda.vararg) {
                return function
            }

            return StandardClassIds.Array.constructClassLikeType(
                arrayOf(ConeKotlinTypeProjectionOut(function))
            )
        }

        /**
         * The reference programs hold, an optional for a nullable type.
         */
        fun reference(type: InlineType, nullable: Boolean = false): ConeKotlinType {
            val reference = when (type) {
                is InlineType.Parameter -> named.getValue(type.name)
                InlineType.Unit -> StandardClassIds.Unit.constructClassLikeType()
                is InlineType.Model -> type.reference(session)
                is InlineType.Value -> type.type.reference()

                is InlineType.Comparable -> {
                    val star = arrayOf<ConeTypeProjection>(ConeStarProjection)
                    val comparable = StandardClassIds.Comparable.constructClassLikeType(star)

                    Remex.Reference.typed.constructClassLikeType(arrayOf(comparable))
                }

                is InlineType.Container -> type.reference.constructClassLikeType(
                    type.arguments.map(::argument).toTypedArray()
                )
            }

            val optional = if (type.nullable) {
                Remex.Reference.optional.constructClassLikeType(arrayOf(reference))
            } else {
                reference
            }

            return if (nullable) optional.withNullability(true, session.typeContext) else optional
        }

        private fun argument(argument: InlineArgument): ConeTypeProjection {
            val typed = when (argument) {
                InlineArgument.Star -> return ConeStarProjection
                is InlineArgument.Typed -> argument
            }

            val type = reference(typed.type)

            return when (typed.variance) {
                Variance.IN_VARIANCE -> ConeKotlinTypeProjectionIn(type)
                Variance.OUT_VARIANCE -> ConeKotlinTypeProjectionOut(type)
                Variance.INVARIANT -> type
            }
        }
    }

    private fun clientServices(): List<FirRegularClassSymbol> = session.predicateBasedProvider
        .getSymbolsByPredicate(ClientService.predicate)
        .filterIsInstance<FirRegularClassSymbol>()

    // The client service of this generated interface.
    private val FirClassSymbol<*>.inlinesOf: FirRegularClassSymbol?
        get() {
            if (!isGeneratedBy(Key)) {
                return null
            }

            return clientServices().firstOrNull {
                ClientServiceNames.inlines(it.classId) == classId
            }
        }

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    companion object Key : GeneratedDeclarationKey() {

        private val ReturnTypeName = Name.identifier("Return")
    }
}
