package shuttle.plugins.compiler.fir.service

import org.jetbrains.kotlin.GeneratedDeclarationKey
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.extensions.FirDeclarationGenerationExtension
import org.jetbrains.kotlin.fir.extensions.FirDeclarationPredicateRegistrar
import org.jetbrains.kotlin.fir.extensions.MemberGenerationContext
import org.jetbrains.kotlin.fir.extensions.NestedClassGenerationContext
import org.jetbrains.kotlin.fir.extensions.predicateBasedProvider
import org.jetbrains.kotlin.fir.plugin.createMemberFunction
import org.jetbrains.kotlin.fir.plugin.createNestedClass
import org.jetbrains.kotlin.fir.resolve.providers.symbolProvider
import org.jetbrains.kotlin.fir.symbols.impl.FirClassLikeSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirClassSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirNamedFunctionSymbol
import org.jetbrains.kotlin.fir.types.constructClassLikeType
import org.jetbrains.kotlin.name.CallableId
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.name.StandardClassIds
import shuttle.plugins.compiler.Shuttle.Annotation.Service
import shuttle.plugins.compiler.fir.isGeneratedBy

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

    // Declared even without concrete faults, which cannot be read this early.
    override fun getNestedClassifiersNames(
        classSymbol: FirClassSymbol<*>,
        context: NestedClassGenerationContext
    ): Set<Name> = if (classSymbol.isService) {
        setOf(ServiceNames.faults(classSymbol.classId).shortClassName)
    } else {
        emptySet()
    }

    override fun generateNestedClassLikeDeclaration(
        owner: FirClassSymbol<*>,
        name: Name,
        context: NestedClassGenerationContext
    ): FirClassLikeSymbol<*>? {
        if (!owner.isService || name != ServiceNames.faults(owner.classId).shortClassName) {
            return null
        }

        return createNestedClass(owner, name, Key, INTERFACE) {
            modality = ABSTRACT
        }.symbol
    }

    override fun getCallableNamesForClass(
        classSymbol: FirClassSymbol<*>,
        context: MemberGenerationContext
    ): Set<Name> = classSymbol.service?.serviceNames(session)?.faults.orEmpty().toSet()

    override fun generateFunctions(
        callableId: CallableId,
        context: MemberGenerationContext?
    ): List<FirNamedFunctionSymbol> {
        val owner = context?.owner ?: return emptyList()
        val service = owner.service?.serviceDescription(session) ?: return emptyList()

        return service.faults
            .filter { !it.abstract && it.name == callableId.callableName }
            .flatMap { listOf(matcher(owner, it), reconstruction(owner, it)) }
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

    // The service of this generated Faults interface.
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
