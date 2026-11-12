package shuttle.compiler.fir.adapter

import org.jetbrains.kotlin.name.StandardClassIds
import org.jetbrains.kotlin.fir.types.ConeTypeProjection
import shuttle.compiler.fir.getsCompanion
import shuttle.compiler.fir.isObjectModel
import shuttle.compiler.fir.isSealedModel
import shuttle.compiler.fir.isSealedCase
import org.jetbrains.kotlin.GeneratedDeclarationKey
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.declarations.primaryConstructorIfAny
import org.jetbrains.kotlin.fir.expressions.FirAnnotation
import org.jetbrains.kotlin.fir.expressions.builder.buildAnnotation
import org.jetbrains.kotlin.fir.expressions.impl.FirEmptyAnnotationArgumentMapping
import org.jetbrains.kotlin.fir.extensions.FirDeclarationGenerationExtension
import org.jetbrains.kotlin.fir.extensions.FirDeclarationPredicateRegistrar
import org.jetbrains.kotlin.fir.extensions.MemberGenerationContext
import org.jetbrains.kotlin.fir.extensions.NestedClassGenerationContext
import org.jetbrains.kotlin.fir.extensions.predicateBasedProvider
import org.jetbrains.kotlin.fir.plugin.createCompanionObject
import org.jetbrains.kotlin.fir.plugin.createConstructor
import org.jetbrains.kotlin.fir.plugin.createDefaultPrivateConstructor
import org.jetbrains.kotlin.fir.plugin.createMemberFunction
import org.jetbrains.kotlin.fir.plugin.createMemberProperty
import org.jetbrains.kotlin.fir.plugin.createNestedClass
import org.jetbrains.kotlin.fir.resolve.providers.symbolProvider
import org.jetbrains.kotlin.fir.symbols.impl.FirClassLikeSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirClassSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirConstructorSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirNamedFunctionSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirPropertySymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirRegularClassSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirValueParameterSymbol
import org.jetbrains.kotlin.fir.toFirResolvedTypeRef
import org.jetbrains.kotlin.fir.types.ConeClassLikeType
import org.jetbrains.kotlin.fir.types.constructClassLikeType
import org.jetbrains.kotlin.name.CallableId
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.name.SpecialNames.DEFAULT_NAME_FOR_COMPANION_OBJECT
import org.jetbrains.kotlin.name.SpecialNames.INIT
import org.jetbrains.kotlin.util.OperatorNameConventions
import shuttle.compiler.Shuttle
import shuttle.compiler.fir.isAbstractModel
import shuttle.compiler.fir.isGeneratedBy

internal class AdapterDeclarationExtension(session: FirSession) :
    FirDeclarationGenerationExtension(session) {

    // Twins find the composites they may hold through the services.
    override fun FirDeclarationPredicateRegistrar.registerPredicates() {
        Twin.All.forEach { register(it.predicate) }
        register(Shuttle.Annotation.Service.predicate)
    }

    override fun getNestedClassifiersNames(
        classSymbol: FirClassSymbol<*>,
        context: NestedClassGenerationContext
    ): Set<Name> {
        if (classSymbol !is FirRegularClassSymbol) {
            return emptySet()
        }

        val twins = classSymbol.twins

        if (twins.isEmpty()) {
            return emptySet()
        }

        // A sealed model has no twin, an object model adapts itself.
        val names = mutableSetOf<Name>()

        if (!classSymbol.isSealedModel(session)) {
            twins.mapTo(names) { it.name }
        }

        if (!classSymbol.isObjectModel && classSymbol.getsCompanion(Key)) {
            names += DEFAULT_NAME_FOR_COMPANION_OBJECT
        }

        return names
    }

    override fun getCallableNamesForClass(
        classSymbol: FirClassSymbol<*>,
        context: MemberGenerationContext
    ): Set<Name> {
        val model = classSymbol.adaptedModel

        return when {
            model != null -> buildSet {
                val sealed = model.isSealedModel(session)

                model.twins
                    .flatMap { it.functions(model.classId, model.isAbstractModel, sealed) }
                    .mapTo(this) { it.name }

                if (model.constructibleTwin != null && !sealed) {
                    add(OperatorNameConventions.INVOKE)
                }

                model.defaultedFields().mapTo(this) { Shuttle.Adapter.defaultName(it.name) }

                if (sealed || model.isSealedCase(session)) {
                    add(Shuttle.Adapter.Sealed.cases)
                }

                if (classSymbol.isGenerated) {
                    add(INIT)
                }
            }

            classSymbol.isGenerated -> buildSet {
                add(INIT)
                add(Shuttle.Adapter.Twin.layout)
                addAll(classSymbol.fields.keys)

                if (classSymbol.outerClass?.isSealedCase(session) == true) {
                    add(Shuttle.Adapter.Sealed.caseTypeFunction)
                }
            }

            else -> emptySet()
        }
    }

    override fun generateNestedClassLikeDeclaration(
        owner: FirClassSymbol<*>,
        name: Name,
        context: NestedClassGenerationContext,
    ): FirClassLikeSymbol<*>? {
        val classLike = when (name) {
            DEFAULT_NAME_FOR_COMPANION_OBJECT -> createCompanionObject(owner, Key) {
                val twins = owner.twins
                val sealed = owner.isSealedModel(session)
                val case = owner.isSealedCase(session)

                twins.flatMap { it.supertypes(owner.classId, owner.isAbstractModel, sealed) }
                    .forEach(::superType)

                sealedSupertypes(owner.classId, twins, sealed, case).forEach(::superType)
            }

            // The twin of a case is a value of its sealed classes.
            in owner.twins.map { it.name } -> createNestedClass(owner, name, Key) {
                val twin = owner.classId.createNestedClassId(name).constructClassLikeType()

                if (owner.isSealedCase(session)) {
                    val model = owner.classId.constructClassLikeType()
                    val arguments = arrayOf<ConeTypeProjection>(twin, model)

                    superType(Shuttle.Adapter.Sealed.twin.constructClassLikeType(arguments))
                } else {
                    superType(Shuttle.Adapter.Twin.classId.constructClassLikeType(arrayOf(twin)))
                }
            }

            else -> return null
        }

        return classLike.symbol
    }

    override fun generateConstructors(
        context: MemberGenerationContext
    ): List<FirConstructorSymbol> {
        val owner = context.owner.takeIf { it.isGenerated } ?: return emptyList()

        if (owner.companionModel != null) {
            return listOf(createDefaultPrivateConstructor(owner, Key).symbol)
        }

        val constructor = createConstructor(
            owner = owner,
            key = Key,
            isPrimary = true,
            generateDelegatedNoArgConstructorCall = true
        ) {
            owner.fields.forEach { (name, type) ->
                valueParameter(name, type)
            }
        }

        return listOf(constructor.symbol)
    }

    override fun generateFunctions(
        callableId: CallableId,
        context: MemberGenerationContext?
    ): List<FirNamedFunctionSymbol> {
        val owner = context?.owner ?: return emptyList()

        if (owner.isGenerated && callableId.callableName == Shuttle.Adapter.Twin.layout) {
            return listOf(createLayout(owner))
        }

        val caseType = callableId.callableName == Shuttle.Adapter.Sealed.caseTypeFunction

        if (owner.isGenerated && caseType) {
            return listOfNotNull(createCaseType(owner))
        }

        val model = owner.adaptedModel ?: return emptyList()
        val sealed = model.isSealedModel(session)

        if (callableId.callableName == OperatorNameConventions.INVOKE) {
            return listOfNotNull(createInvoke(owner, model).takeIf { !sealed })
        }

        val defaulted = model.defaultedFields().firstOrNull {
            Shuttle.Adapter.defaultName(it.name) == callableId.callableName
        }

        if (defaulted != null) {
            return listOf(createDefault(owner, model, defaulted))
        }

        return model.twins
            .flatMap { it.functions(model.classId, model.isAbstractModel, sealed) }
            .filter { it.name == callableId.callableName }
            .map { function ->
                createMemberFunction(owner, Key, function.name, function.returnType) {
                    status { isOverride = true }
                    extensionReceiverType(function.receiver)

                    function.parameters.forEach { (name, type) ->
                        valueParameter(name, type)
                    }
                }.symbol
            }
    }

    override fun generateProperties(
        callableId: CallableId,
        context: MemberGenerationContext?
    ): List<FirPropertySymbol> {
        val owner = context?.owner ?: return emptyList()

        // override val cases: List<SealedCase>
        if (callableId.callableName == Shuttle.Adapter.Sealed.cases && owner.adaptedModel != null) {
            val case = Shuttle.Adapter.Sealed.case.constructClassLikeType()
            val type = StandardClassIds.List.constructClassLikeType(arrayOf(case))

            val property = createMemberProperty(owner, Key, callableId.callableName, type) {
                status { isOverride = true }
            }

            property.replaceAnnotations(listOf(generatedApi()))
            return listOf(property.symbol)
        }

        val returnType = owner.takeIf { it.isGenerated }?.fields?.get(callableId.callableName)
            ?: return emptyList()

        return listOf(createMemberProperty(owner, Key, callableId.callableName, returnType).symbol)
    }

    // override fun caseType(): SealedCaseType<Model, Twin>
    private fun createCaseType(twin: FirClassSymbol<*>): FirNamedFunctionSymbol? {
        val model = twin.outerClass?.takeIf { it.isSealedCase(session) } ?: return null
        val arguments = arrayOf<ConeTypeProjection>(
            model.classId.constructClassLikeType(),
            twin.classId.constructClassLikeType()
        )

        val type = Shuttle.Adapter.Sealed.caseType.constructClassLikeType(arguments)
        val name = Shuttle.Adapter.Sealed.caseTypeFunction

        val function = createMemberFunction(twin, Key, name, type) {
            status { isOverride = true }
        }

        function.replaceAnnotations(listOf(generatedApi()))
        return function.symbol
    }

    // override fun layout(scope: TwinScope): Twin
    private fun createLayout(twin: FirClassSymbol<*>): FirNamedFunctionSymbol {
        val type = twin.classId.constructClassLikeType()

        return createMemberFunction(twin, Key, Shuttle.Adapter.Twin.layout, type) {
            status { isOverride = true }

            valueParameter(
                Shuttle.Adapter.Twin.scope,
                Shuttle.Adapter.Twin.scopeClassId.constructClassLikeType()
            )
        }.symbol
    }

    // fun fieldDefault(earlier fields): Field, the default of a function input field.
    // Kotlin defaults only read earlier fields, so they are the parameters.
    private fun createDefault(
        owner: FirClassSymbol<*>,
        model: FirRegularClassSymbol,
        field: FirValueParameterSymbol
    ): FirNamedFunctionSymbol {
        val fields = model.primaryConstructorIfAny(session)?.valueParameterSymbols.orEmpty()
        val earlier = fields.takeWhile { it != field }
        val name = Shuttle.Adapter.defaultName(field.name)

        val function = createMemberFunction(owner, Key, name, field.resolvedReturnType) {
            earlier.forEach { valueParameter(it.name, it.resolvedReturnType) }
        }

        // Only the server codec calls it.
        function.replaceAnnotations(listOf(generatedApi()))
        return function.symbol
    }

    // @ShuttleGeneratedApi, which hides a generated member from the code users write.
    private fun generatedApi(): FirAnnotation = buildAnnotation {
        val type = Shuttle.Annotation.ShuttleGeneratedApi.classId.constructClassLikeType()
        annotationTypeRef = type.toFirResolvedTypeRef()
        argumentMapping = FirEmptyAnnotationArgumentMapping
    }

    // The defaulted fields of a function input, which a program may leave out.
    // An object has no fields, and reading its constructor would ask for its own members.
    private fun FirRegularClassSymbol.defaultedFields(): List<FirValueParameterSymbol> {
        if (FunctionInputTwin !in twins || isObjectModel) {
            return emptyList()
        }

        val fields = primaryConstructorIfAny(session)?.valueParameterSymbols.orEmpty()
        return fields.filter { it.hasDefaultValue }
    }

    // Model(fields) on the companion builds the twin, so the DSL never names it.
    private fun createInvoke(
        owner: FirClassSymbol<*>,
        model: FirRegularClassSymbol
    ): FirNamedFunctionSymbol? {
        val twin = model.constructibleTwin ?: return null
        val type = model.classId.createNestedClassId(twin.name).constructClassLikeType()

        return createMemberFunction(owner, Key, OperatorNameConventions.INVOKE, type) {
            status { isOperator = true }

            twin.fields(model, session).forEach { (name, type) ->
                valueParameter(name, type)
            }
        }.symbol
    }

    ///////////////////////////////////////////////////////////////////////////
    // Utilities
    ///////////////////////////////////////////////////////////////////////////

    // A model that is also a program model builds its program twin. The invoke of its function
    // twin would take the same references.
    private val FirClassSymbol<*>.constructibleTwin: Twin?
        get() {
            val constructible = twins.filter { it.isConstructible }
            val functions = setOf(FunctionInputTwin, FunctionTransferTwin)

            return constructible.firstOrNull { it !in functions } ?: constructible.firstOrNull()
        }

    private val FirClassSymbol<*>.isGenerated: Boolean
        get() = isGeneratedBy(Key)

    private val FirClassSymbol<*>.twins: List<Twin>
        get() = Twin.All.filter { twin ->
            session.predicateBasedProvider.matches(twin.predicate, this)
        }

    private val FirClassSymbol<*>.outerClass: FirRegularClassSymbol?
        get() {
            val outer = classId.outerClassId ?: return null
            val symbol = session.symbolProvider.getClassLikeSymbolByClassId(outer)
            return symbol as? FirRegularClassSymbol
        }

    private val FirClassSymbol<*>.companionModel: FirRegularClassSymbol?
        get() = if (this is FirRegularClassSymbol && rawStatus.isCompanion) outerClass else null

    // The model whose adapter functions a class holds: the model of a companion, or an object
    // model, which adapts itself.
    private val FirClassSymbol<*>.adaptedModel: FirRegularClassSymbol?
        get() = companionModel ?: (this as? FirRegularClassSymbol)?.takeIf {
            it.isObjectModel && !it.rawStatus.isCompanion && it.twins.isNotEmpty()
        }

    private val FirClassSymbol<*>.fields: Map<Name, ConeClassLikeType>
        get() {
            val model = outerClass ?: return emptyMap()
            val twin = model.twins.firstOrNull { it.name == classId.shortClassName }

            return twin?.fields(model, session).orEmpty()
        }

    companion object Key : GeneratedDeclarationKey()
}
