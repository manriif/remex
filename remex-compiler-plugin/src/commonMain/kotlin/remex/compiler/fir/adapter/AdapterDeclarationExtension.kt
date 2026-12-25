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
package remex.compiler.fir.adapter

import org.jetbrains.kotlin.GeneratedDeclarationKey
import org.jetbrains.kotlin.descriptors.Visibilities
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.declarations.FirTypeParameterRef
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
import org.jetbrains.kotlin.fir.resolve.defaultType
import org.jetbrains.kotlin.fir.resolve.substitution.substitutorByMap
import org.jetbrains.kotlin.fir.symbols.impl.FirClassLikeSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirClassSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirConstructorSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirNamedFunctionSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirPropertySymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirRegularClassSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirValueParameterSymbol
import org.jetbrains.kotlin.fir.toFirResolvedTypeRef
import org.jetbrains.kotlin.fir.types.ConeClassLikeType
import org.jetbrains.kotlin.fir.types.ConeKotlinType
import org.jetbrains.kotlin.fir.types.ConeTypeProjection
import org.jetbrains.kotlin.fir.types.constructClassLikeType
import org.jetbrains.kotlin.name.CallableId
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.name.SpecialNames.DEFAULT_NAME_FOR_COMPANION_OBJECT
import org.jetbrains.kotlin.name.SpecialNames.INIT
import org.jetbrains.kotlin.name.StandardClassIds
import org.jetbrains.kotlin.util.OperatorNameConventions
import remex.compiler.Remex
import remex.compiler.fir.getsCompanion
import remex.compiler.fir.isAbstractModel
import remex.compiler.fir.isGeneratedBy
import remex.compiler.fir.isObjectModel
import remex.compiler.fir.isSealedCase
import remex.compiler.fir.isSealedModel
import remex.compiler.fir.outerClass

internal class AdapterDeclarationExtension(session: FirSession) :
    FirDeclarationGenerationExtension(session) {

    // Twins find the composites they may hold through the services, and read whether the
    // defaults of their model may be left out.
    override fun FirDeclarationPredicateRegistrar.registerPredicates() {
        Twin.All.forEach { register(it.predicate) }
        register(Remex.Annotation.Service.predicate)
        register(Remex.Annotation.Defaulted.predicate)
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
            names += Remex.Adapter.referenceName
        }

        // A generic model is adapted by an instance, built from the adapters of its type
        // arguments.
        if (classSymbol.isGeneric) {
            names += Remex.Adapter.adapterName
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
            // The companion of a generic model only builds its twin and computes its defaults.
            model != null && model.isGeneric -> buildSet {
                if (model.constructibleTwin != null) {
                    add(OperatorNameConventions.INVOKE)
                }

                model.defaultedFields().mapTo(this) { Remex.Adapter.defaultName(it.name) }
                add(INIT)
            }

            model != null -> buildSet {
                val sealed = model.isSealedModel(session)

                model.adapterFunctions(sealed).mapTo(this) { it.name }

                if (model.constructibleTwin != null && !sealed) {
                    add(OperatorNameConventions.INVOKE)
                }

                model.defaultedFields().mapTo(this) { Remex.Adapter.defaultName(it.name) }

                if (sealed || model.isSealedCase(session)) {
                    add(Remex.Adapter.Sealed.cases)
                }

                if (classSymbol.isGenerated) {
                    add(INIT)
                }
            }

            classSymbol.isGenericAdapter -> buildSet {
                val generic = classSymbol.outerClass!!

                add(INIT)
                addAll(generic.genericTwin.genericFunctionNames(generic.classId))
                addAll(classSymbol.adapterParameters.map { it.first })
            }

            classSymbol.isGenerated -> buildSet {
                add(INIT)
                add(Remex.Adapter.Twin.descriptor)
                addAll(classSymbol.properties.keys)
                addAll(classSymbol.twinAdapters.map { it.first })

                if (classSymbol.outerClass?.isSealedCase(session) == true) {
                    add(Remex.Adapter.Sealed.caseTypeFunction)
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

                twins.forEach { twin ->
                    superType(twin.supertype(owner.classId, owner.isAbstractModel, sealed))
                }

                if (owner.isSealedCase(session)) {
                    caseSupertype(owner.classId, twins)?.let(::superType)
                }
            }

            // class Adapter<T, TTwin>(t: Adapter<T, TTwin>) : ModelAdapter<Model<T>,
            // Reference<T, TTwin>>, each type parameter of the model with the one of its twin.
            Remex.Adapter.adapterName -> {
                val model = owner.takeIf { it.isGeneric } as? FirRegularClassSymbol
                    ?: return null

                createNestedClass(owner, name, Key) {
                    model.typeParameterSymbols.forEach { parameter ->
                        typeParameter(parameter.name)
                        typeParameter(twinParameterName(parameter.name))
                    }

                    superType { parameters ->
                        val [modelType, twinType] = model.adapterTypes(parameters.types())
                        model.genericTwin.genericSupertype(modelType, twinType)
                    }
                }
            }

            // The twin of a case is a value of its sealed classes. The twin of a generic model
            // has, like its adapter, the Kotlin type and the twin of each type argument. They are
            // invariant whatever the model declares: a twin of an X? is laid out unlike one of X.
            // The twin of any other model is a typed reference to it, so that the one of a
            // comparable model is a key of an order. A fault has none, programs only catch it.
            Remex.Adapter.referenceName -> createNestedClass(owner, name, Key) {
                (owner as? FirRegularClassSymbol)?.typeParameterSymbols?.forEach {
                    typeParameter(it.name)
                    typeParameter(twinParameterName(it.name))
                }

                if ((owner as? FirRegularClassSymbol)?.isGeneric == true) {
                    superType { parameters ->
                        val arguments = parameters.types().toTypedArray<ConeTypeProjection>()
                        val twin = owner.classId.createNestedClassId(name)
                            .constructClassLikeType(arguments)

                        Remex.Adapter.Twin.classId.constructClassLikeType(arrayOf(twin))
                    }

                    return@createNestedClass
                }

                val twin = owner.classId.createNestedClassId(name).constructClassLikeType()

                if (owner.isSealedCase(session)) {
                    val model = owner.classId.constructClassLikeType()
                    val arguments = arrayOf<ConeTypeProjection>(twin, model)

                    superType(Remex.Adapter.Sealed.twin.constructClassLikeType(arguments))
                } else {
                    superType(Remex.Adapter.Twin.classId.constructClassLikeType(arrayOf(twin)))

                    if (owner.constructibleTwin != null) {
                        val model = owner.classId.constructClassLikeType()
                        superType(Remex.Reference.typed.constructClassLikeType(arrayOf(model)))
                    }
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
                owner.adapterParameters.forEach { [name, type] -> valueParameter(name, type) }
            }

            return listOf(constructor.symbol)
        }

        // The twin of a generic model takes the adapter of each type argument first.
        val constructor = createConstructor(
            owner = owner,
            key = Key,
            isPrimary = true,
            generateDelegatedNoArgConstructorCall = true
        ) {
            owner.twinAdapters.forEach { [name, type] -> valueParameter(name, type) }
            owner.fields.forEach { [name, type] -> valueParameter(name, type) }
        }

        return listOf(constructor.symbol)
    }

    override fun generateFunctions(
        callableId: CallableId,
        context: MemberGenerationContext?
    ): List<FirNamedFunctionSymbol> {
        val owner = context?.owner ?: return emptyList()

        if (owner.isGenerated && callableId.callableName == Remex.Adapter.Twin.descriptor) {
            return listOf(createDescriptor(owner))
        }

        val caseType = callableId.callableName == Remex.Adapter.Sealed.caseTypeFunction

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

        val defaulted = model.defaultedFields().firstOrNull {
            Remex.Adapter.defaultName(it.name) == callableId.callableName
        }

        if (defaulted != null) {
            return listOf(createDefault(owner, model, defaulted))
        }

        if (model.isGeneric) {
            return emptyList()
        }

        return model.adapterFunctions(sealed)
            .filter { it.name == callableId.callableName }
            .map { createOverride(owner, it) }
    }

    override fun generateProperties(
        callableId: CallableId,
        context: MemberGenerationContext?
    ): List<FirPropertySymbol> {
        val owner = context?.owner ?: return emptyList()

        // override val cases: List<SealedCase>
        if (callableId.callableName == Remex.Adapter.Sealed.cases && owner.adaptedModel != null) {
            val case = Remex.Adapter.Sealed.case.constructClassLikeType()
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

        // The twin of a generic model keeps the adapters of its type arguments for its layout.
        val adapter = owner.takeIf { it.isGenerated }?.twinAdapters
            ?.firstOrNull { it.first == callableId.callableName }

        if (adapter != null) {
            val property = createMemberProperty(owner, Key, adapter.first, adapter.second) {
                visibility = Visibilities.Private
            }

            return listOf(property.symbol)
        }

        val returnType = owner.takeIf { it.isGenerated }?.properties?.get(callableId.callableName)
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

        val type = Remex.Adapter.Sealed.caseType.constructClassLikeType(arguments)
        val name = Remex.Adapter.Sealed.caseTypeFunction

        val function = createMemberFunction(twin, Key, name, type) {
            status { isOverride = true }
        }

        function.replaceAnnotations(listOf(generatedApi()))
        return function.symbol
    }

    // override fun descriptor(): TwinDescriptor<Twin>
    private fun createDescriptor(twin: FirClassSymbol<*>): FirNamedFunctionSymbol {
        val parameters = (twin as? FirRegularClassSymbol)?.typeParameterSymbols.orEmpty()
        val arguments = parameters.map { it.defaultType }.toTypedArray<ConeTypeProjection>()
        val type = descriptorSupertype(twin.classId.constructClassLikeType(arguments))

        val function = createMemberFunction(twin, Key, Remex.Adapter.Twin.descriptor, type) {
            status { isOverride = true }
        }

        function.replaceAnnotations(listOf(generatedApi()))
        return function.symbol
    }

    // fun fieldDefault(earlier fields): Field, the default of a function input field.
    // Kotlin defaults only read earlier fields, so they are the parameters. That of a generic
    // model has its type parameters, like fun <T> otherDefault(value: T): T.
    private fun createDefault(
        owner: FirClassSymbol<*>,
        model: FirRegularClassSymbol,
        field: FirValueParameterSymbol
    ): FirNamedFunctionSymbol {
        val fields = model.primaryConstructorIfAny(session)?.valueParameterSymbols.orEmpty()
        val earlier = fields.takeWhile { it != field }
        val name = Remex.Adapter.defaultName(field.name)

        fun FirValueParameterSymbol.type(parameters: List<FirTypeParameterRef>): ConeKotlinType {
            val arguments = model.typeParameterSymbols.zip(parameters.types()).toMap()
            return substitutorByMap(arguments, session).substituteOrSelf(resolvedReturnType)
        }

        val function = createMemberFunction(owner, Key, name, { field.type(it) }) {
            model.typeParameterSymbols.forEach { typeParameter(it.name) }
            earlier.forEach { parameter -> valueParameter(parameter.name, { parameter.type(it) }) }
        }

        // Only the server codec calls it.
        function.replaceAnnotations(listOf(generatedApi()))
        return function.symbol
    }

    // @RemexGeneratedApi, which hides a generated member from the code users write.
    private fun generatedApi(): FirAnnotation = buildAnnotation {
        val type = Remex.Annotation.RemexGeneratedApi.classId.constructClassLikeType()
        annotationTypeRef = type.toFirResolvedTypeRef()
        argumentMapping = FirEmptyAnnotationArgumentMapping
    }

    // The defaulted fields of a model or of a fault, which a program may leave out and an older
    // client may lack. Any other class has none: its companion is asked too. An abstract one is
    // never read. An object has no fields, and reading its constructor would ask for its own
    // members.
    private fun FirRegularClassSymbol.defaultedFields(): List<FirValueParameterSymbol> {
        if (twins.isEmpty() || isAbstractModel || isObjectModel) {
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
        val type = twin.twinType(model.classId)

        return createMemberFunction(owner, Key, OperatorNameConventions.INVOKE, type) {
            status { isOperator = true }

            twin.fields(model, session).forEach { [name, type] ->
                valueParameter(name, type)
            }
        }.symbol
    }

    // operator fun <T, TTwin> invoke(t, fields): Twin<T, TTwin>, on the companion of a generic
    // model, which takes the adapter of each type argument first, like the twin.
    private fun createGenericInvoke(
        owner: FirClassSymbol<*>,
        model: FirRegularClassSymbol
    ): FirNamedFunctionSymbol? {
        val twin = model.constructibleTwin ?: return null
        val twinId = model.classId.createNestedClassId(Remex.Adapter.referenceName)
        val own = model.typeParameterSymbols.flatMap { listOf(it.defaultType, it.defaultType) }
        val names = twin.fields(model, session, model.interleaved(own)).keys

        val function = createMemberFunction(
            owner = owner,
            key = Key,
            name = OperatorNameConventions.INVOKE,
            returnTypeProvider = { parameters ->
                twinId.constructClassLikeType(parameters.types().toTypedArray())
            }
        ) {
            status { isOperator = true }

            model.typeParameterSymbols.forEach { parameter ->
                typeParameter(parameter.name)
                typeParameter(twinParameterName(parameter.name))
            }

            model.twinAdapterNames().forEachIndexed { index, name ->
                valueParameter(
                    name = name,
                    typeProvider = { parameters ->
                        val types = parameters.types()
                        twin.argumentAdapter(types[2 * index], types[2 * index + 1])
                    }
                )
            }

            names.forEach { name ->
                valueParameter(
                    name = name,
                    typeProvider = { parameters ->
                        val arguments = model.interleaved(parameters.types())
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
        val [modelType, twinType] = model.adapterTypes(parameters.map { it.defaultType })

        return model.genericTwin.genericFunctions(modelType, twinType)
            .filter { it.name == name }
            .map { createOverride(adapter, it) }
    }

    // An adapter function that a generated class overrides, with its receiver and its parameters.
    // Only equals is an operator.
    private fun createOverride(
        owner: FirClassSymbol<*>,
        function: TwinFunction
    ): FirNamedFunctionSymbol {
        val created = createMemberFunction(owner, Key, function.name, function.returnType) {
            status {
                isOverride = true
                isOperator = function.name == OperatorNameConventions.EQUALS
            }

            function.receiver?.let(::extensionReceiverType)

            function.parameters.forEach { [name, type] ->
                valueParameter(name, type)
            }
        }

        return created.symbol
    }

    ///////////////////////////////////////////////////////////////////////////
    // Generic models
    ///////////////////////////////////////////////////////////////////////////

    // The functions of the companion of a model that is not generic: those of its twins, then its
    // codec, which an abstract model that is not sealed, never read nor written, lacks.
    private fun FirClassSymbol<*>.adapterFunctions(sealed: Boolean): List<TwinFunction> {
        val functions = twins.flatMap { it.functions(classId, sealed) }

        if (twins.isEmpty() || isAbstractModel && !sealed) {
            return functions
        }

        return functions + codecFunctions(classId, sealed)
    }

    // A model with type parameters, adapted by an instance of its adapter class.
    private val FirClassSymbol<*>.isGeneric: Boolean
        get() = this is FirRegularClassSymbol && typeParameterSymbols.isNotEmpty() &&
                twins.isNotEmpty()

    private val FirClassSymbol<*>.isGenericAdapter: Boolean
        get() = isGenerated && classId.shortClassName == Remex.Adapter.adapterName &&
                outerClass?.isGeneric == true

    // The twin of a generic model. AdapterChecker reports a generic model with several.
    private val FirRegularClassSymbol.genericTwin: Twin
        get() = twins.first()

    // The type parameter of the adapter standing for the twin of a type argument.
    private fun twinParameterName(name: Name): Name = Name.identifier("${name}Twin")

    // The model type, then the twin type, from the type parameters of the adapter: those of the
    // model and those of the twin, interleaved like those of the twin.
    private fun FirRegularClassSymbol.adapterTypes(
        parameters: List<ConeKotlinType>
    ): Pair<ConeClassLikeType, ConeClassLikeType> {
        val models = parameters.filterIndexed { index, _ ->
            index % 2 == 0
        }

        val modelType = classId.constructClassLikeType(models.toTypedArray())

        val twinType = classId.createNestedClassId(Remex.Adapter.referenceName)
            .constructClassLikeType(parameters.toTypedArray())

        return modelType to twinType
    }

    // The type parameters of the model, standing for the Kotlin types and the twins that the
    // interleaved [own] type parameters of a twin, or of a function building one, give them.
    private fun FirRegularClassSymbol.interleaved(own: List<ConeKotlinType>): TypeParameters {
        val parameters = typeParameterSymbols

        return TypeParameters(
            twins = parameters.mapIndexed { index, parameter ->
                parameter to own[2 * index + 1]
            }.toMap(),
            types = parameters.mapIndexed { index, parameter ->
                parameter to own[2 * index]
            }.toMap()
        )
    }

    // The names of the adapters of the type arguments, which the twin of a generic model takes
    // first: named like their type parameter, unless a field already is.
    private fun FirRegularClassSymbol.twinAdapterNames(): List<Name> {
        val fields = primaryConstructorIfAny(session)?.valueParameterSymbols.orEmpty()
            .map { it.name.asString() }

        return typeParameterSymbols.map { parameter ->
            var name = parameter.name.asString().replaceFirstChar(Char::lowercaseChar)

            while (name in fields) {
                name += "Adapter"
            }

            Name.identifier(name)
        }
    }

    // The adapter of each type argument that the twin of a generic model takes and keeps, like
    // t: Adapter<T, TTwin>. None for any other twin.
    private val FirClassSymbol<*>.twinAdapters: List<Pair<Name, ConeKotlinType>>
        get() {
            val model = outerClass?.takeIf { it.isGeneric } ?: return emptyList()

            val twin = model.twins.firstOrNull()
                ?.takeIf { classId.shortClassName == Remex.Adapter.referenceName }
                ?: return emptyList()

            val own = (this as FirRegularClassSymbol).typeParameterSymbols.map { it.defaultType }

            return model.twinAdapterNames().mapIndexed { index, name ->
                name to twin.argumentAdapter(own[2 * index], own[2 * index + 1])
            }
        }

    // The adapter of each type argument: t: Adapter<T, TTwin>.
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

    private fun List<FirTypeParameterRef>.types(): List<ConeKotlinType> =
        map { it.symbol.defaultType }

    ///////////////////////////////////////////////////////////////////////////
    // Utilities
    ///////////////////////////////////////////////////////////////////////////

    // The twin that a program builds, the one of a model.
    private val FirClassSymbol<*>.constructibleTwin: Twin?
        get() = twins.firstOrNull { it.isConstructible }

    private val FirClassSymbol<*>.isGenerated: Boolean
        get() = isGeneratedBy(Key)

    private val FirClassSymbol<*>.twins: List<Twin>
        get() = Twin.All.filter { twin ->
            session.predicateBasedProvider.matches(twin.predicate, this)
        }

    private val FirClassSymbol<*>.outerClass: FirRegularClassSymbol?
        get() = outerClass(session)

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

            val twin = model.twins.firstOrNull()
                ?.takeIf { classId.shortClassName == Remex.Adapter.referenceName }
                ?: return emptyMap()

            val own = (this as? FirRegularClassSymbol)?.typeParameterSymbols.orEmpty()
            return twin.fields(model, session, model.interleaved(own.map { it.defaultType }))
        }

    // The properties of a twin, one per field, named as programs read them.
    private val FirClassSymbol<*>.properties: Map<Name, ConeKotlinType>
        get() = fields.mapKeys { [name, _] -> Remex.Adapter.twinProperty(name) }

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    companion object Key : GeneratedDeclarationKey()
}
