package shuttle.compiler.fir.service

import org.jetbrains.kotlin.GeneratedDeclarationKey
import org.jetbrains.kotlin.descriptors.Visibilities
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.declarations.builder.buildValueParameterCopy
import org.jetbrains.kotlin.fir.extensions.ExperimentalTopLevelDeclarationsGenerationApi
import org.jetbrains.kotlin.fir.extensions.FirDeclarationGenerationExtension
import org.jetbrains.kotlin.fir.extensions.FirDeclarationPredicateRegistrar
import org.jetbrains.kotlin.fir.extensions.MemberGenerationContext
import org.jetbrains.kotlin.fir.extensions.predicateBasedProvider
import org.jetbrains.kotlin.fir.plugin.createMemberFunction
import org.jetbrains.kotlin.fir.plugin.createTopLevelClass
import org.jetbrains.kotlin.fir.symbols.impl.FirClassLikeSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirClassSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirNamedFunctionSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirRegularClassSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirValueParameterSymbol
import org.jetbrains.kotlin.fir.types.ConeAttributes
import org.jetbrains.kotlin.fir.types.ConeKotlinType
import org.jetbrains.kotlin.fir.types.constructClassLikeType
import org.jetbrains.kotlin.fir.scopes.impl.toConeType
import org.jetbrains.kotlin.name.CallableId
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.name.StandardClassIds
import shuttle.compiler.Shuttle
import shuttle.compiler.Shuttle.Annotation.ClientService
import shuttle.compiler.fir.isGeneratedBy

// Declares the interface of the inline functions a client service writes, which it implements:
// context(_: Provider) fun <R> BlockScope<R>.name(values, lambdas): Output, abstract.
// It exists from the first compilation, so the client service overrides it without the API task.
// Top-level, since an interface nested in the client service could not be its supertype.
internal class ClientServiceInlinesExtension(session: FirSession) :
    FirDeclarationGenerationExtension(session) {

    override fun FirDeclarationPredicateRegistrar.registerPredicates() {
        register(ClientService.predicate)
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

        return service.signatureInlines().mapTo(mutableSetOf()) { it.name }
    }

    override fun generateFunctions(
        callableId: CallableId,
        context: MemberGenerationContext?
    ): List<FirNamedFunctionSymbol> {
        val owner = context?.owner ?: return emptyList()
        val clientService = owner.inlinesOf ?: return emptyList()
        val service = clientService.implementedService(session) ?: return emptyList()

        return service.inlines
            .filter { it.name == callableId.callableName }
            .mapNotNull { member(owner, clientService.classId, it) }
    }

    // Null when a value has no reference, which the service checker reports.
    private fun member(
        owner: FirClassSymbol<*>,
        clientService: ClassId,
        inline: ServiceInline
    ): FirNamedFunctionSymbol? {
        val values = inline.values ?: return null
        val lambdas = inline.lambdas.map { lambda -> (lambda.values ?: return null) to lambda }
        val provider = clientService.createNestedClassId(ClientServiceNames.provider)

        if (!inline.output.isInlineOutput || lambdas.any { !it.second.output.isInlineOutput }) {
            return null
        }

        val function = createMemberFunction(owner, Key, inline.name, { parameters ->
            Types(parameters.map { it.symbol.toConeType() }).reference(inline.output)
        }) {
            modality = ABSTRACT
            typeParameter(ReturnTypeName)

            if (inline.isGeneric) {
                typeParameter(GenericTypeName)
            }

            contextReceiver(provider.constructClassLikeType())
            extensionReceiverType { parameters ->
                Types(parameters.map { it.symbol.toConeType() }).scope
            }

            values.forEach { value ->
                valueParameter(value.name, { parameters ->
                    Types(parameters.map { it.symbol.toConeType() }).value(value)
                })
            }

            lambdas.forEach { (lambdaValues, lambda) ->
                valueParameter(lambda.name, { parameters ->
                    Types(parameters.map { it.symbol.toConeType() }).lambda(lambdaValues, lambda)
                })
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

    // The types of a member, from its type parameters: R, then T for a generic one.
    private class Types(private val parameters: List<ConeKotlinType>) {

        // BlockScope<R>
        val scope: ConeKotlinType
            get() = Shuttle.Client.BlockScope.classId.constructClassLikeType(
                arrayOf(parameters.first())
            )

        // An optional reference for a nullable value.
        fun value(value: InlineValue): ConeKotlinType {
            val reference = reference(value.type)

            return if (value.nullable) {
                Shuttle.Reference.optional.constructClassLikeType(arrayOf(reference))
            } else {
                reference
            }
        }

        // BlockScope<R>.(values) -> Output
        fun lambda(values: List<InlineValue>, lambda: ServiceLambda): ConeKotlinType {
            val types = listOf(scope) + values.map(::value) + reference(lambda.output)

            return StandardClassIds.FunctionN(values.size + 1).constructClassLikeType(
                typeArguments = types.toTypedArray(),
                isMarkedNullable = false,
                attributes = ConeAttributes.WithExtensionFunctionType
            )
        }

        // The reference programs hold, the type parameter for the generic marker.
        fun reference(type: ServiceType): ConeKotlinType = when {
            type.isGeneric -> parameters.last()
            else -> when (type) {
                ServiceType.None -> StandardClassIds.Unit.constructClassLikeType()
                is ServiceType.Builtin -> type.reference.constructClassLikeType()
                is ServiceType.Resource -> Shuttle.Reference.resource.type(type.type.type())
                is ServiceType.Handle -> Shuttle.Reference.handle.type(type.type.type())
                is ServiceType.Composite -> {
                    Shuttle.Reference.composite.type(type.type.type(), type.mapper.type())
                }

                is ServiceType.Model -> type.export.constructClassLikeType()
            }
        }
    }

    private fun clientServices(): List<FirRegularClassSymbol> = session.predicateBasedProvider
        .getSymbolsByPredicate(ClientService.predicate)
        .filterIsInstance<FirRegularClassSymbol>()

    // The client service of this generated interface.
    private val FirClassSymbol<*>.inlinesOf: FirRegularClassSymbol?
        get() {
            if (!isGeneratedBy(Key) || classId.isNestedClass) {
                return null
            }

            return clientServices().firstOrNull {
                ClientServiceNames.inlines(it.classId) == classId
            }
        }

    companion object Key : GeneratedDeclarationKey() {

        private val ReturnTypeName = Name.identifier("R")
        private val GenericTypeName = Name.identifier("T")
    }
}
