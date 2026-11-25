package remex.compiler.fir.service

import org.jetbrains.kotlin.GeneratedDeclarationKey
import org.jetbrains.kotlin.KtSourceElement
import org.jetbrains.kotlin.descriptors.Visibilities
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.expressions.FirAnnotation
import org.jetbrains.kotlin.fir.expressions.builder.buildAnnotation
import org.jetbrains.kotlin.fir.expressions.builder.buildAnnotationArgumentMapping
import org.jetbrains.kotlin.fir.expressions.builder.buildLiteralExpression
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
import org.jetbrains.kotlin.fir.toFirResolvedTypeRef
import org.jetbrains.kotlin.fir.types.constructClassLikeType
import org.jetbrains.kotlin.name.CallableId
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.name.SpecialNames.INIT
import org.jetbrains.kotlin.name.StandardClassIds
import org.jetbrains.kotlin.text
import org.jetbrains.kotlin.types.ConstantValueKind
import remex.compiler.Remex.Annotation.KDoc
import remex.compiler.Remex.Annotation.Service
import remex.compiler.fir.isGeneratedBy

// Declares the Faults interface of every service, which client and server services implement.
// For each concrete fault, a matcher turns a throwable into its model and a reconstruction turns
// its model back into a throwable. The server matches the failures of its functions and rebuilds
// those of the streams its functions read. The client rebuilds the faults it receives and matches
// the failures of its streams. Both are abstract, so a shared interface may write them once.
// The internal Documentation interface keeps the KDoc of the members in the compiled service,
// for the client API another module writes.
internal class ServiceDeclarationExtension(session: FirSession) :
    FirDeclarationGenerationExtension(session) {

    override fun FirDeclarationPredicateRegistrar.registerPredicates() {
        register(Service.predicate)
    }

    // Faults and Documentation are declared even without concrete faults or KDoc, which cannot be
    // read this early.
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
        val documentation = ServiceNames.documentation(classSymbol.classId).shortClassName
        val defaulted = classSymbol.signatureFunctions(session, markers = emptyList())
            .any { it.defaultedValues.isNotEmpty() }

        val defaults = ServiceNames.defaults(classSymbol.classId).shortClassName
        return setOfNotNull(faults, documentation, defaults.takeIf { defaulted })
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

            ServiceNames.documentation(owner.classId).shortClassName -> {
                createNestedClass(owner, name, Key, INTERFACE) {
                    modality = ABSTRACT
                    visibility = Visibilities.Internal
                }.symbol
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

        if (classSymbol.isDocumentation) {
            val documented = classSymbol.service?.serviceDescription(session)?.documented()
            return documented.orEmpty().keys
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

        if (owner.isDocumentation) {
            val kdoc = service.documented()[callableId.callableName] ?: return emptyList()
            return listOf(documented(owner, callableId.callableName, kdoc))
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

    // fun name3fa94c21(), whose annotation keeps the KDoc of its function.
    private fun documented(
        owner: FirClassSymbol<*>,
        name: Name,
        kdoc: String
    ): FirNamedFunctionSymbol {
        val unit = StandardClassIds.Unit.constructClassLikeType()
        val function = createMemberFunction(owner, Key, name, unit) { modality = ABSTRACT }

        function.replaceAnnotations(listOf(kdoc(kdoc)))
        return function.symbol
    }

    // @KDoc(text)
    private fun kdoc(text: String): FirAnnotation = buildAnnotation {
        annotationTypeRef = KDoc.classId.constructClassLikeType().toFirResolvedTypeRef()

        argumentMapping = buildAnnotationArgumentMapping {
            mapping[KDoc.text] =
                buildLiteralExpression(null, ConstantValueKind.String, text, setType = true)
        }
    }

    // The KDoc of each documented function and inline function of the service, by the name of
    // its Documentation member.
    private fun ServiceDescription.documented(): Map<Name, String> = buildMap {
        functions.forEach { function ->
            val kdoc = function.source?.kdoc ?: return@forEach
            put(ServiceNames.documented(function.name, function.key), kdoc)
        }

        inlines.forEach { inline ->
            val kdoc = inline.source?.kdoc ?: return@forEach
            put(ServiceNames.documented(inline.name, inline.key), kdoc)
        }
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

    private val FirClassSymbol<*>.isDocumentation: Boolean
        get() {
            val outer = classId.outerClassId ?: return false
            return isGeneratedBy(Key) && classId == ServiceNames.documentation(outer)
        }

    // The service of this generated Faults or Documentation interface, or Defaults object.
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

///////////////////////////////////////////////////////////////////////////
// KDoc
///////////////////////////////////////////////////////////////////////////

// The KDoc a declaration starts with, since the parser binds it to the declaration, without its
// delimiters and the stars starting its lines.
private val KtSourceElement.kdoc: String?
    get() {
        // Some compilers give a nullable text. A null one reads "null", which starts no KDoc.
        val text = text.toString().takeIf { it.startsWith(KDOC_START) } ?: return null
        val end = text.indexOf(KDOC_END).takeIf { it >= 0 } ?: return null

        return text.substring(KDOC_START.length, end).lines()
            .map { it.trim().removePrefix("*").removePrefix(" ") }
            .dropWhile { it.isBlank() }
            .dropLastWhile { it.isBlank() }
            .joinToString("\n")
            .takeIf { it.isNotEmpty() }
    }

private const val KDOC_START = "/**"
private const val KDOC_END = "*/"
