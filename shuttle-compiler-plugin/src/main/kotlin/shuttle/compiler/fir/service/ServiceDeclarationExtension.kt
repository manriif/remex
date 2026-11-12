package shuttle.compiler.fir.service

import org.jetbrains.kotlin.GeneratedDeclarationKey
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.extensions.FirDeclarationGenerationExtension
import org.jetbrains.kotlin.fir.extensions.FirDeclarationPredicateRegistrar
import org.jetbrains.kotlin.fir.extensions.MemberGenerationContext
import org.jetbrains.kotlin.fir.extensions.NestedClassGenerationContext
import org.jetbrains.kotlin.fir.extensions.predicateBasedProvider
import org.jetbrains.kotlin.fir.plugin.createDefaultPrivateConstructor
import org.jetbrains.kotlin.fir.plugin.createMemberFunction
import org.jetbrains.kotlin.fir.plugin.createNestedClass
import org.jetbrains.kotlin.fir.resolve.providers.symbolProvider
import org.jetbrains.kotlin.fir.symbols.impl.FirClassLikeSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirClassSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirConstructorSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirNamedFunctionSymbol
import org.jetbrains.kotlin.fir.types.constructClassLikeType
import org.jetbrains.kotlin.name.CallableId
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.name.SpecialNames.INIT
import org.jetbrains.kotlin.name.StandardClassIds
import shuttle.compiler.Shuttle.Annotation.Service
import shuttle.compiler.fir.isGeneratedBy

// Declares the Faults interface of every service, which client and server services implement.
// For each concrete fault, a matcher turns a throwable into its model and a reconstruction turns
// its model back into a throwable. The server matches the failures of its functions and rebuilds
// those of the streams its functions read. The client rebuilds the faults it receives and matches
// the failures of its streams. Both are abstract, so a shared interface may write them once.
internal class ServiceDeclarationExtension(session: FirSession) :
    FirDeclarationGenerationExtension(session) {

    override fun FirDeclarationPredicateRegistrar.registerPredicates() {
        register(Service.predicate)
    }

    // Faults is declared even without concrete faults, which cannot be read this early.
    // Defaults is declared when a function of the service body has a defaulted parameter, read
    // as written.
    override fun getNestedClassifiersNames(
        classSymbol: FirClassSymbol<*>,
        context: NestedClassGenerationContext
    ): Set<Name> {
        if (!classSymbol.isService) {
            return emptySet()
        }

        val faults = ServiceNames.faults(classSymbol.classId).shortClassName
        val defaulted = classSymbol.signatureFunctions(session, markers = emptyList())
            .any { it.defaultedValues.isNotEmpty() }

        val defaults = ServiceNames.defaults(classSymbol.classId).shortClassName
        return setOfNotNull(faults, defaults.takeIf { defaulted })
    }

    override fun generateNestedClassLikeDeclaration(
        owner: FirClassSymbol<*>,
        name: Name,
        context: NestedClassGenerationContext
    ): FirClassLikeSymbol<*>? {
        if (!owner.isService) {
            return null
        }

        return when (name) {
            ServiceNames.faults(owner.classId).shortClassName -> {
                createNestedClass(owner, name, Key, INTERFACE) { modality = ABSTRACT }.symbol
            }

            ServiceNames.defaults(owner.classId).shortClassName -> {
                createNestedClass(owner, name, Key, OBJECT).symbol
            }

            else -> null
        }
    }

    override fun generateConstructors(
        context: MemberGenerationContext
    ): List<FirConstructorSymbol> {
        val owner = context.owner

        if (!owner.isDefaults) {
            return emptyList()
        }

        return listOf(createDefaultPrivateConstructor(owner, Key).symbol)
    }

    override fun getCallableNamesForClass(
        classSymbol: FirClassSymbol<*>,
        context: MemberGenerationContext
    ): Set<Name> {
        if (classSymbol.isDefaults) {
            val defaults = classSymbol.service?.serviceDescription(session)?.defaults().orEmpty()
            return defaults.map { it.second.function.callableName }.toSet() + INIT
        }

        return classSymbol.service?.serviceNames(session)?.faults.orEmpty().toSet()
    }

    override fun generateFunctions(
        callableId: CallableId,
        context: MemberGenerationContext?
    ): List<FirNamedFunctionSymbol> {
        val owner = context?.owner ?: return emptyList()
        val service = owner.service?.serviceDescription(session) ?: return emptyList()

        if (owner.isDefaults) {
            return service.defaults()
                .filter { (_, default) -> default.function.callableName == callableId.callableName }
                .map { (function, default) -> default(owner, function, default) }
        }

        return service.faults
            .filter { !it.abstract && it.name == callableId.callableName }
            .flatMap { listOf(matcher(owner, it), reconstruction(owner, it)) }
    }

    // fun name3Parameter(earlier inputs): Parameter, the default of a parameter of the service
    // body. IR copies its default expression.
    private fun default(
        owner: FirClassSymbol<*>,
        function: SignatureFunction,
        default: ServiceDefault
    ): FirNamedFunctionSymbol {
        val fields = function.inputFields(session).toMap()
        val parameter = function.parameters.first { it.first == default.parameter }.second

        fun SignatureType.declared() = wire(resources = emptyList(), handles = emptyList())

        return createMemberFunction(
            owner = owner,
            key = Key,
            name = default.function.callableName,
            returnType = parameter.declared()
        ) {
            default.parameters.forEach { name ->
                valueParameter(name, fields.getValue(name).declared())
            }
        }.symbol
    }

    // The declared functions of the service with each default of their parameters.
    private fun ServiceDescription.defaults(): List<Pair<SignatureFunction, ServiceDefault>> =
        functions.flatMap { function ->
            val signature = function.signature
            function.models?.input?.defaults.orEmpty().values.map { signature to it }
        }

    // fun fault(throwable: Throwable): Model?, null for a throwable the fault does not fit
    private fun matcher(owner: FirClassSymbol<*>, fault: ServiceFault): FirNamedFunctionSymbol {
        val returnType = fault.model.constructClassLikeType(emptyArray(), isMarkedNullable = true)
        val throwable = StandardClassIds.Throwable.constructClassLikeType()

        return createMemberFunction(owner, Key, fault.name, returnType) {
            modality = ABSTRACT
            valueParameter(ServiceNames.throwable, throwable)
        }.symbol
    }

    // fun fault(model: Model, cause: Throwable?): Throwable
    private fun reconstruction(
        owner: FirClassSymbol<*>,
        fault: ServiceFault
    ): FirNamedFunctionSymbol {
        val throwable = StandardClassIds.Throwable.constructClassLikeType()
        val cause = StandardClassIds.Throwable.constructClassLikeType(
            typeArguments = emptyArray(),
            isMarkedNullable = true
        )

        return createMemberFunction(owner, Key, fault.name, throwable) {
            modality = ABSTRACT
            valueParameter(ServiceNames.model, fault.model.constructClassLikeType())
            valueParameter(ServiceNames.cause, cause)
        }.symbol
    }

    private val FirClassSymbol<*>.isService: Boolean
        get() = session.predicateBasedProvider.matches(Service.predicate, this)

    private val FirClassSymbol<*>.isDefaults: Boolean
        get() {
            val outer = classId.outerClassId ?: return false
            return isGeneratedBy(Key) && classId == ServiceNames.defaults(outer)
        }

    // The service of this generated Faults interface or Defaults object.
    private val FirClassSymbol<*>.service: FirClassLikeSymbol<*>?
        get() {
            if (!isGeneratedBy(Key)) {
                return null
            }

            val outer = classId.outerClassId ?: return null
            return session.symbolProvider.getClassLikeSymbolByClassId(outer)
        }

    companion object Key : GeneratedDeclarationKey()
}
