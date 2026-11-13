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
import org.jetbrains.kotlin.fir.resolve.defaultType
import org.jetbrains.kotlin.fir.toFirResolvedTypeRef
import org.jetbrains.kotlin.fir.types.ConeClassLikeType
import org.jetbrains.kotlin.fir.types.ConeKotlinType
import org.jetbrains.kotlin.fir.declarations.FirTypeParameterRef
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

        // A generic model is adapted by an instance, built from the adapters of its type
        // arguments.
        if (classSymbol.isGeneric) {
            names += Shuttle.Adapter.adapterName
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
            // The companion of a generic model only builds its twin.
            model != null && model.isGeneric -> buildSet {
                if (model.constructibleTwin != null) {
                    add(OperatorNameConventions.INVOKE)
                }

                add(INIT)
            }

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

            classSymbol.isGenericAdapter -> buildSet {
                val generic = classSymbol.outerClass!!

                add(INIT)
                generic.genericTwin.functions(generic.classId, abstract = false, sealed = false)
                    .mapTo(this) { it.name }

                addAll(classSymbol.adapterParameters.map { it.first })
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
            // The companion of a generic model adapts nothing, its adapter class does.
            DEFAULT_NAME_FOR_COMPANION_OBJECT -> createCompanionObject(owner, Key) {
                val twins = owner.twins.takeIf { !owner.isGeneric }.orEmpty()
                val sealed = owner.isSealedModel(session)
                val case = owner.isSealedCase(session)

                twins.flatMap { it.supertypes(owner.classId, owner.isAbstractModel, sealed) }
                    .forEach(::superType)

                sealedSupertypes(owner.classId, twins, sealed, case).forEach(::superType)
            }

            // class Adapter<T, TTwin>(t: ExportAdapter<TTwin, T>) : ExportAdapter<Twin<TTwin>,
            // Model<T>>, each type parameter of the model with the one of its twin.
            Shuttle.Adapter.adapterName -> {
                val model = owner.takeIf { it.isGeneric } as? FirRegularClassSymbol
                    ?: return null

                createNestedClass(owner, name, Key) {
                    model.typeParameterSymbols.forEach { parameter ->
                        typeParameter(parameter.name)
                        typeParameter(twinParameterName(parameter.name))
                    }

                    val supertypes = model.genericTwin
                        .genericSupertypes(model.classId.constructClassLikeType(), model.twinType())

                    supertypes.indices.forEach { index ->
                        superType { parameters ->
                            val (modelType, twinType) = model.adapterTypes(parameters.types())
                            model.genericTwin.genericSupertypes(modelType, twinType)[index]
                        }
                    }
                }
            }

            // The twin of a case is a value of its sealed classes. The twin of a generic model
            // has its type parameters, which programs give the twins of the arguments.
            in owner.twins.map { it.name } -> createNestedClass(owner, name, Key) {
                (owner as? FirRegularClassSymbol)?.typeParameterSymbols?.forEach {
                    typeParameter(it.name, it.variance)
                }

                if ((owner as? FirRegularClassSymbol)?.isGeneric == true) {
                    superType { parameters ->
                        val arguments = parameters.types().toTypedArray<ConeTypeProjection>()
                        val twin = owner.classId.createNestedClassId(name)
                            .constructClassLikeType(arguments)

                        Shuttle.Adapter.Twin.classId.constructClassLikeType(arrayOf(twin))
                    }

                    return@createNestedClass
                }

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

        // The adapter of a generic model takes the adapter of each type argument.
        if (owner.isGenericAdapter) {
            val constructor = createConstructor(
                owner = owner,
                key = Key,
                isPrimary = true,
                generateDelegatedNoArgConstructorCall = true
            ) {
                owner.adapterParameters.forEach { (name, type) -> valueParameter(name, type) }
            }

            return listOf(constructor.symbol)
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

        if (owner.isGenericAdapter) {
            return createGenericFunctions(owner, callableId.callableName)
        }

        val model = owner.adaptedModel ?: return emptyList()
        val sealed = model.isSealedModel(session)

        if (callableId.callableName == OperatorNameConventions.INVOKE) {
            if (model.isGeneric) {
                return listOfNotNull(createGenericInvoke(owner, model))
            }

            return listOfNotNull(createInvoke(owner, model).takeIf { !sealed })
        }

        if (model.isGeneric) {
            return emptyList()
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

        if (owner.isGenericAdapter) {
            val type = owner.adapterParameters.firstOrNull { it.first == callableId.callableName }
                ?.second ?: return emptyList()

            return listOf(createMemberProperty(owner, Key, callableId.callableName, type).symbol)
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
        val parameters = (twin as? FirRegularClassSymbol)?.typeParameterSymbols.orEmpty()
        val arguments = parameters.map { it.defaultType }.toTypedArray<ConeTypeProjection>()
        val type = twin.classId.constructClassLikeType(arguments)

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

    // operator fun <T> invoke(fields): Twin<T>, on the companion of a generic model, whose type
    // parameters stand for the twins of its type arguments.
    private fun createGenericInvoke(
        owner: FirClassSymbol<*>,
        model: FirRegularClassSymbol
    ): FirNamedFunctionSymbol? {
        val twin = model.constructibleTwin ?: return null
        val twinId = model.classId.createNestedClassId(twin.name)
        val names = twin.fields(model, session, model.anyArguments()).keys

        val function = createMemberFunction(
            owner = owner,
            key = Key,
            name = OperatorNameConventions.INVOKE,
            returnTypeProvider = { parameters ->
                twinId.constructClassLikeType(parameters.types().toTypedArray())
            }
        ) {
            status { isOperator = true }

            model.typeParameterSymbols.forEach { typeParameter(it.name) }

            names.forEach { name ->
                valueParameter(
                    name = name,
                    typeProvider = { parameters ->
                        val arguments = model.typeParameterSymbols.zip(parameters.types()).toMap()
                        twin.fields(model, session, arguments).getValue(name)
                    }
                )
            }
        }

        return function.symbol
    }

    // The adapter functions of the adapter of a generic model, typed by its type parameters.
    private fun createGenericFunctions(
        adapter: FirClassSymbol<*>,
        name: Name
    ): List<FirNamedFunctionSymbol> {
        val model = adapter.outerClass ?: return emptyList()
        val parameters = (adapter as FirRegularClassSymbol).typeParameterSymbols
        val (modelType, twinType) = model.adapterTypes(parameters.map { it.defaultType })

        return model.genericTwin.genericFunctions(modelType, twinType)
            .filter { it.name == name }
            .map { function ->
                createMemberFunction(adapter, Key, function.name, function.returnType) {
                    status { isOverride = true }
                    extensionReceiverType(function.receiver)

                    function.parameters.forEach { (name, type) ->
                        valueParameter(name, type)
                    }
                }.symbol
            }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Generic models
    ///////////////////////////////////////////////////////////////////////////

    // A model with type parameters, adapted by an instance of its adapter class.
    private val FirClassSymbol<*>.isGeneric: Boolean
        get() = this is FirRegularClassSymbol && typeParameterSymbols.isNotEmpty() &&
                twins.isNotEmpty()

    private val FirClassSymbol<*>.isGenericAdapter: Boolean
        get() = isGenerated && classId.shortClassName == Shuttle.Adapter.adapterName &&
                outerClass?.isGeneric == true

    // The twin of a generic model. AdapterChecker reports a generic model with several.
    private val FirRegularClassSymbol.genericTwin: Twin
        get() = twins.first()

    // The type parameter of the adapter standing for the twin of a type argument.
    private fun twinParameterName(name: Name): Name = Name.identifier("${name}Twin")

    // The model type, then the twin type, from the type parameters of the adapter: those of the
    // model and those of the twin, interleaved.
    private fun FirRegularClassSymbol.adapterTypes(
        parameters: List<ConeKotlinType>
    ): Pair<ConeClassLikeType, ConeClassLikeType> {
        val models = parameters.filterIndexed { index, _ -> index % 2 == 0 }
        val twins = parameters.filterIndexed { index, _ -> index % 2 == 1 }

        val modelType = classId.constructClassLikeType(models.toTypedArray())
        val twinType = classId.createNestedClassId(genericTwin.name)
            .constructClassLikeType(twins.toTypedArray())

        return modelType to twinType
    }

    // The twin type without arguments, enough to count the supertypes of the adapter.
    private fun FirRegularClassSymbol.twinType(): ConeClassLikeType =
        classId.createNestedClassId(genericTwin.name).constructClassLikeType()

    // The adapter of each type argument: t: ExportAdapter<TTwin, T>.
    private val FirClassSymbol<*>.adapterParameters: List<Pair<Name, ConeKotlinType>>
        get() {
            val model = outerClass ?: return emptyList()
            val types = (this as FirRegularClassSymbol).typeParameterSymbols.map { it.defaultType }

            return model.typeParameterSymbols.mapIndexed { index, parameter ->
                val name = Name.identifier(
                    parameter.name.asString().replaceFirstChar(Char::lowercaseChar)
                )

                name to model.genericTwin.argumentAdapter(types[2 * index], types[2 * index + 1])
            }
        }

    // The type parameters of the model, each standing for itself, to read the names of fields.
    private fun FirRegularClassSymbol.anyArguments(): TypeParameters =
        typeParameterSymbols.associateWith { it.defaultType }

    private fun List<FirTypeParameterRef>.types(): List<ConeKotlinType> =
        map { it.symbol.defaultType }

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

    // The fields of a twin. Those of a generic model are typed by its own type parameters.
    private val FirClassSymbol<*>.fields: Map<Name, ConeKotlinType>
        get() {
            val model = outerClass ?: return emptyMap()
            val twin = model.twins.firstOrNull { it.name == classId.shortClassName }
            val own = (this as? FirRegularClassSymbol)?.typeParameterSymbols.orEmpty()
            val arguments = model.typeParameterSymbols.zip(own.map { it.defaultType }).toMap()

            return twin?.fields(model, session, arguments).orEmpty()
        }

    companion object Key : GeneratedDeclarationKey()
}
