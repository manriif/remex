package remex.compiler.ir

import org.jetbrains.kotlin.backend.common.extensions.DeclarationFinder
import org.jetbrains.kotlin.backend.common.extensions.IrPluginContext
import org.jetbrains.kotlin.backend.common.lower.DeclarationIrBuilder
import org.jetbrains.kotlin.descriptors.DescriptorVisibilities
import org.jetbrains.kotlin.ir.IrElement
import org.jetbrains.kotlin.ir.builders.IrBuilderWithScope
import org.jetbrains.kotlin.ir.builders.declarations.buildField
import org.jetbrains.kotlin.ir.builders.irAs
import org.jetbrains.kotlin.ir.builders.irBlock
import org.jetbrains.kotlin.ir.builders.irCall
import org.jetbrains.kotlin.ir.builders.irCallConstructor
import org.jetbrains.kotlin.ir.builders.irDelegatingConstructorCall
import org.jetbrains.kotlin.ir.builders.irEquals
import org.jetbrains.kotlin.ir.builders.irExprBody
import org.jetbrains.kotlin.ir.builders.irFalse
import org.jetbrains.kotlin.ir.builders.irGet
import org.jetbrains.kotlin.ir.builders.irGetField
import org.jetbrains.kotlin.ir.builders.irGetObject
import org.jetbrains.kotlin.ir.builders.irGetObjectValue
import org.jetbrains.kotlin.ir.builders.irIfNull
import org.jetbrains.kotlin.ir.builders.irIfThenElse
import org.jetbrains.kotlin.ir.builders.irImplicitCast
import org.jetbrains.kotlin.ir.builders.irInt
import org.jetbrains.kotlin.ir.builders.irIs
import org.jetbrains.kotlin.ir.builders.irNull
import org.jetbrains.kotlin.ir.builders.irReturn
import org.jetbrains.kotlin.ir.builders.irSetField
import org.jetbrains.kotlin.ir.builders.irShort
import org.jetbrains.kotlin.ir.builders.irString
import org.jetbrains.kotlin.ir.builders.irTemporary
import org.jetbrains.kotlin.ir.declarations.IrClass
import org.jetbrains.kotlin.ir.declarations.IrConstructor
import org.jetbrains.kotlin.ir.declarations.IrDeclaration
import org.jetbrains.kotlin.ir.declarations.IrField
import org.jetbrains.kotlin.ir.declarations.IrFile
import org.jetbrains.kotlin.ir.declarations.IrProperty
import org.jetbrains.kotlin.ir.declarations.IrSimpleFunction
import org.jetbrains.kotlin.ir.declarations.IrTypeParameter
import org.jetbrains.kotlin.ir.declarations.IrValueParameter
import org.jetbrains.kotlin.ir.expressions.IrExpression
import org.jetbrains.kotlin.ir.expressions.IrGetValue
import org.jetbrains.kotlin.ir.expressions.impl.IrGetValueImpl
import org.jetbrains.kotlin.ir.symbols.IrTypeParameterSymbol
import org.jetbrains.kotlin.ir.types.IrSimpleType
import org.jetbrains.kotlin.ir.types.IrType
import org.jetbrains.kotlin.ir.types.classOrFail
import org.jetbrains.kotlin.ir.types.classOrNull
import org.jetbrains.kotlin.ir.types.classifierOrFail
import org.jetbrains.kotlin.ir.types.isMarkedNullable
import org.jetbrains.kotlin.ir.types.isUnit
import org.jetbrains.kotlin.ir.types.makeNotNull
import org.jetbrains.kotlin.ir.types.makeNullable
import org.jetbrains.kotlin.ir.types.starProjectedType
import org.jetbrains.kotlin.ir.types.typeOrFail
import org.jetbrains.kotlin.ir.types.typeOrNull
import org.jetbrains.kotlin.ir.types.typeWith
import org.jetbrains.kotlin.ir.util.classId
import org.jetbrains.kotlin.ir.util.companionObject
import org.jetbrains.kotlin.ir.util.deepCopyWithSymbols
import org.jetbrains.kotlin.ir.util.defaultType
import org.jetbrains.kotlin.ir.util.file
import org.jetbrains.kotlin.ir.util.functions
import org.jetbrains.kotlin.ir.util.parentAsClass
import org.jetbrains.kotlin.ir.util.primaryConstructor
import org.jetbrains.kotlin.ir.util.properties
import org.jetbrains.kotlin.ir.util.substitute
import org.jetbrains.kotlin.ir.visitors.IrElementTransformerVoid
import org.jetbrains.kotlin.ir.visitors.IrVisitorVoid
import org.jetbrains.kotlin.ir.visitors.acceptChildrenVoid
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.name.StandardClassIds
import org.jetbrains.kotlin.util.OperatorNameConventions
import remex.compiler.KotlinBuiltins
import remex.compiler.KotlinPrimitiveArrays
import remex.compiler.KotlinTuples
import remex.compiler.Kotlinx
import remex.compiler.Remex
import remex.compiler.fir.adapter.AdapterDeclarationExtension
import org.jetbrains.kotlin.ir.types.defaultType as typeParameterType

// Builds the expression of the adapter given for a type argument.
private typealias AdapterReader = IrBuilderWithScope.() -> IrExpression

internal class AdapterIrGenerator(
    private val pluginContext: IrPluginContext,
    private val adapterCaches: AdapterCaches
) : IrVisitorVoid() {

    private val irBuiltIns = pluginContext.irBuiltIns

    // While a function of a generic model is generated, on its adapter, its twin or its
    // companion: the type parameter each type parameter of the model and of its twin stands for,
    // the adapter given for each, and the adapter whose function it is.
    private var substitution: Map<IrTypeParameterSymbol, IrType> = emptyMap()
    private var argumentAdapters: Map<IrTypeParameterSymbol, AdapterReader> = emptyMap()
    private var selfAdapter: IrValueParameter? = null

    // The fields keeping the cases of sealed models, added once the traversal is done, since it
    // walks the declarations they join.
    private val caches = mutableListOf<IrField>()

    // The codec generator of each model, which its read, its write and its absent share, and the
    // functions they add to a file, which join it once the traversal is done like the caches.
    private val codecs = mutableMapOf<IrClass, ServerCodec>()
    private val codecFunctions = mutableListOf<IrSimpleFunction>()

    fun addCaches() {
        caches.forEach { it.parentAsClass.declarations += it }
        codecFunctions.forEach { it.file.declarations += it }
    }

    override fun visitElement(element: IrElement) {
        if (element is IrDeclaration || element is IrFile) {
            element.acceptChildrenVoid(this)
        }
    }

    // Twins and generated companions.
    // Fields are initialized from the primary constructor parameters.
    override fun visitConstructor(declaration: IrConstructor) {
        if (!declaration.isGenerated) {
            return
        }

        val owner = declaration.parentAsClass

        declaration.buildBody(pluginContext) {
            +irDelegatingConstructorCall(irBuiltIns.anyClass.owner.primaryConstructor!!)
            +irInstanceInitializerCall(owner)
        }

        // The adapter of a generic model names its properties like its parameters, and so does
        // its twin for the adapters it keeps.
        declaration.parameters.forEach { parameter ->
            val property = if (owner.isGenericAdapter || parameter.isTwinAdapter) {
                owner.properties.single { it.name == parameter.name }
            } else {
                owner.twinProperty(parameter.name)
            }

            val field = property.backingField!!

            field.initializer = DeclarationIrBuilder(pluginContext, field.symbol).irExprBody(
                DeclarationIrBuilder(pluginContext, field.symbol).irGet(parameter)
            )
        }
    }

    // Adapter functions of companion objects, or of object models, which adapt themselves.
    // Those of a generic model are on its adapter class.
    override fun visitSimpleFunction(declaration: IrSimpleFunction) {
        try {
            enter(declaration)
            generate(declaration)

            if (declaration.isGenerated) {
                adapterCaches.cache(declaration)
            }
        } finally {
            substitution = emptyMap()
            argumentAdapters = emptyMap()
            selfAdapter = null
        }
    }

    // The adapter of a generic model, and the invoke of its companion, stand for the type
    // parameters of its model and twin with their own: the Kotlin type of each type argument,
    // then its twin, like the twin. Each is given the adapter of every type argument, which also
    // stands for its type and for its twin. The layout of the twin reads those it keeps.
    private fun enter(function: IrSimpleFunction) {
        val owner = function.parent as? IrClass ?: return
        val self = function.dispatchReceiverParameter

        if (owner.isGenericAdapter && self != null) {
            val model = owner.parentAsClass
            val parameters = owner.typeParameters

            substitution = model.genericSubstitution(model.genericTwin, parameters)
            selfAdapter = self

            argumentAdapters = model.typeParameters.flatMapIndexed { index, parameter ->
                val name = adapterParameterName(parameter.name)
                val read = propertyReader(self, owner.properties.single { it.name == name })

                listOf(parameters[2 * index], parameters[2 * index + 1]).map { it.symbol to read }
            }.toMap()

            return
        }

        if (owner.isGenericTwin && self != null) {
            val parameters = owner.typeParameters

            substitution = owner.parentAsClass.typeParameters.mapIndexed { index, parameter ->
                parameter.symbol to parameters[2 * index].typeParameterType
            }.toMap()

            argumentAdapters = owner.twinAdapterProperties().flatMapIndexed { index, property ->
                val read = propertyReader(self, property)
                listOf(parameters[2 * index], parameters[2 * index + 1]).map { it.symbol to read }
            }.toMap()

            return
        }

        val invoke = function.name == OperatorNameConventions.INVOKE
        val generic = owner.isCompanion && invoke && function.typeParameters.isNotEmpty()

        if (generic && function.isGenerated) {
            val model = owner.parentAsClass
            val twin = function.returnType.classOrFail.owner
            val own = function.typeParameters
            val adapters = function.parameters.filter { it.kind == Regular }

            substitution = model.genericSubstitution(twin, own)

            argumentAdapters = model.typeParameters.indices.flatMap { index ->
                val read: AdapterReader = { irGet(adapters[index]) }
                listOf(own[2 * index], own[2 * index + 1]).map { it.symbol to read }
            }.toMap()
        }
    }

    // The type parameters of the model and of its [twin], standing for the interleaved [own] ones
    // of its adapter or of the invoke building the twin: the twin has them in the same order.
    private fun IrClass.genericSubstitution(
        twin: IrClass,
        own: List<IrTypeParameter>
    ): Map<IrTypeParameterSymbol, IrType> {
        val modelTypes = typeParameters.mapIndexed { index, parameter ->
            parameter.symbol to own[2 * index].typeParameterType
        }

        val twinTypes = twin.typeParameters.zip(own) { parameter, standing ->
            parameter.symbol to standing.typeParameterType
        }

        return (modelTypes + twinTypes).toMap()
    }

    // Reads the adapter of a type argument from a property of [receiver].
    private fun propertyReader(receiver: IrValueParameter, property: IrProperty): AdapterReader = {
        irCall(property.getter!!.symbol, property.type).apply { arguments[0] = irGet(receiver) }
    }

    private fun generate(declaration: IrSimpleFunction) {
        val property = declaration.correspondingPropertySymbol?.owner
        val cases = property?.name == Remex.Adapter.Sealed.cases && property.isGenerated

        // The getter of cases has the default body of a property, which reads no field here.
        if (!cases && (!declaration.isGenerated || declaration.body != null)) {
            return
        }

        val owner = declaration.parentAsClass
        val finder = pluginContext.finderForSource(declaration.file)

        if (cases) {
            generateCases(declaration, property, owner, finder)
            return
        }

        // override fun caseType(), the adapter of the case of a twin.
        if (declaration.name == Remex.Adapter.Sealed.caseTypeFunction) {
            val adapter = owner.parentAsClass.adapterObject!!

            declaration.buildBody(pluginContext) {
                +irReturn(irGetObject(adapter.symbol))
            }

            return
        }

        // override fun descriptor(), what describes the twin.
        if (declaration.name == Remex.Adapter.Twin.descriptor) {
            declaration.buildBody(pluginContext) {
                +irReturn(descriptor(owner, finder))
            }

            return
        }

        val model = if (owner.isCompanion || owner.isGenericAdapter) owner.parentAsClass else owner

        if (declaration.name == OperatorNameConventions.EQUALS) {
            declaration.buildBody(pluginContext) {
                +irReturn(sameArguments(owner, declaration))
            }

            return
        }

        if (declaration.name == OperatorNameConventions.HASH_CODE) {
            declaration.buildBody(pluginContext) {
                +irReturn(argumentsHash(owner, declaration))
            }

            return
        }

        if (declaration.name == OperatorNameConventions.INVOKE) {
            declaration.buildBody(pluginContext) {
                +irReturn(construct(declaration))
            }

            return
        }

        val field = model.primaryConstructor?.parameters?.firstOrNull {
            Remex.Adapter.defaultName(it.name) == declaration.name
        }

        if (field != null && declaration.parentAsClass.isCompanion) {
            declaration.buildBody(pluginContext) {
                +irReturn(default(model, field, declaration))
            }

            return
        }

        if (declaration.name == Remex.Adapter.TwinDescriptor.fields) {
            declaration.buildBody(pluginContext) {
                fields(model, declaration, finder).forEach { +it }
            }

            return
        }

        // LeafReader.read(), LeafWriter.write(value) or Leaves.absent(), what is left.
        val receiver = declaration.parameters.single { it.kind == ExtensionReceiver }

        check(receiver.type.classOrNull?.owner?.classId in codecSides) {
            "Unexpected generated function ${declaration.name}"
        }

        generateCodec(declaration, model, receiver, finder)
    }

    // LeafReader.read(), LeafWriter.write(value) or Leaves.absent(), the codec of a model, which
    // both sides of the wire read and write its values with.
    private fun generateCodec(
        declaration: IrSimpleFunction,
        model: IrClass,
        receiver: IrValueParameter,
        finder: DeclarationFinder
    ) {
        val codec = codecs.getOrPut(model) {
            ServerCodec(
                pluginContext = pluginContext,
                finder = finder,
                composites = finder.stdlibComposites() + model.fieldComposites(),
                bindings = emptyMap(),
                file = declaration.file,
                prefix = model.name.asString(),
                declare = codecFunctions::add
            )
        }

        val names = Remex.Adapter.LeafCodec
        val nullable = declaration.name in setOf(names.readNullable, names.writeNullable)

        // The adapter of a generic model reads the values of its type parameters through the
        // adapters it was given for them, which its properties keep.
        val type = model.defaultType.substitute(substitution)
        val owner = declaration.parentAsClass

        val arguments = argumentAdapters.mapValues { [parameter, read] ->
            val index = owner.typeParameters.indexOfFirst { it.symbol == parameter } / 2
            val name = adapterParameterName(model.typeParameters[index].name)
            val property = owner.properties.single { it.name == name }

            ServerCodec.ArgumentAdapter(property.type, read)
        }

        declaration.buildBody(pluginContext) {
            codec.withArguments(arguments) {
                with(codec) {
                    when (declaration.name) {
                        names.read, names.readNullable -> {
                            +irReturn(readBody(type, receiver, nullable))
                        }

                        names.write, names.writeNullable -> {
                            val value = declaration.parameters.single { it.kind == Regular }
                            +writeBody(irGet(value), type, receiver, nullable)
                        }

                        else -> +absentBody(type, receiver)
                    }
                }
            }
        }
    }

    // The declared composites that the fields of the model hold, each by the class its mapper
    // maps, as its twin types them at any depth: CompositeReference<Type, Mapper>. A callback
    // crosses those of the stdlib, which are not there.
    private fun IrClass.fieldComposites(): Map<IrClass, IrClass> {
        val twin = declarations.filterIsInstance<IrClass>().firstOrNull { it.name in twinNames }
            ?: return emptyMap()

        val composites = mutableMapOf<IrClass, IrClass>()

        fun collect(type: IrType) {
            val arguments = (type as? IrSimpleType)?.arguments.orEmpty()
                .mapNotNull { it.typeOrNull }

            val mapper = arguments.lastOrNull()?.classOrNull?.owner

            if (type.isComposite && mapper != null && !mapper.isAutomaticMapper) {
                mapper.mapperValue?.let { composites[it] = mapper }
            }

            arguments.forEach(::collect)
        }

        twin.primaryConstructor?.parameters?.forEach { collect(it.type) }
        return composites
    }

    // override val cases: the cases of a sealed model, or the case itself. Made at the first read,
    // once every object of the hierarchy exists, then kept in a field.
    private fun generateCases(
        declaration: IrSimpleFunction,
        property: IrProperty,
        owner: IrClass,
        finder: DeclarationFinder
    ) {
        property.backingField = null

        val model = if (owner.isCompanion) owner.parentAsClass else owner
        val type = declaration.returnType

        val cache = pluginContext.irFactory.buildField {
            name = Name.identifier("casesCache")
            this.type = type.makeNullable()
            visibility = DescriptorVisibilities.PRIVATE
            isFinal = false
        }

        cache.parent = owner
        caches += cache

        declaration.buildBody(pluginContext) {
            val receiver = declaration.dispatchReceiverParameter!!
            val cached = irTemporary(irGetField(irGet(receiver), cache))

            val created = irBlock(resultType = type) {
                val made = irTemporary(cases(model, finder))
                +irSetField(irGet(receiver), cache, irGet(made))
                +irGet(made)
            }

            val known = irImplicitCast(irGet(cached), type)
            +irReturn(irIfNull(type, irGet(cached), created, known))
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Sealed models
    ///////////////////////////////////////////////////////////////////////////

    // listOf(SealedCase(index, Case::class, Case), ...)
    private fun IrBuilderWithScope.cases(model: IrClass, finder: DeclarationFinder): IrExpression {
        val case = finder.findClass(Remex.Adapter.Sealed.case)!!.owner
        val constructor = case.primaryConstructor!!

        val cases = model.sealedCases().map { [index, caseClass] ->
            irCallConstructor(constructor.symbol, emptyList()).apply {
                arguments[0] = irShort(index)
                arguments[1] = irKClass(pluginContext, caseClass)
                arguments[2] = irGetObject(caseClass.adapterObject!!.symbol)
            }
        }

        return irList(case.defaultType, cases, finder)
    }

    // The model a sealed reference holds, and whether it may be null.
    private val IrType.sealedModel: Pair<IrClass, Boolean>?
        get() {
            if (classOrNull?.owner?.classId != Remex.Reference.sealed) {
                return null
            }

            val model = (this as IrSimpleType).arguments.single().typeOrFail
            return model.classOrFail.owner to model.isMarkedNullable()
        }

    ///////////////////////////////////////////////////////////////////////////
    // Bodies
    ///////////////////////////////////////////////////////////////////////////

    // FlowAdapter(BuiltinAdapters.Int), from the adapter of the elements: ListAdapter, SetAdapter
    // or CollectorAdapter for the others. An array is ArrayAdapter.of(element)
    // { it.toTypedArray() }, built back from its list.
    private fun IrBuilderWithScope.irStreamAdapter(
        stream: IrType,
        modelType: IrType,
        finder: DeclarationFinder
    ): IrExpression {
        if (modelType.isPrimitiveArray) {
            return irPrimitiveArrayAdapter(stream, modelType, finder)
        }

        val element = modelType.makeNotNull().typeArgument
        val elements = elementAdapter(stream, modelType, finder)
        val typeArguments = listOf(element, stream.typeArgument)

        val adapterId = when (modelType.classOrFail.owner.classId) {
            Kotlinx.Coroutines.Flow.flow -> Remex.Adapter.flowAdapter
            Kotlinx.Coroutines.Flow.flowCollector -> Remex.Adapter.collectorAdapter
            StandardClassIds.List -> Remex.Adapter.listAdapter
            StandardClassIds.Set -> Remex.Adapter.setAdapter
            else -> return irArrayAdapter(stream, modelType.makeNotNull(), elements, finder)
        }

        val adapter = finder.findClass(adapterId)!!.owner

        return irCallConstructor(adapter.primaryConstructor!!.symbol, typeArguments).apply {
            type = adapter.typeWith(typeArguments)
            arguments[0] = elements
        }
    }

    // ArrayAdapter.of(element) { list -> list.toTypedArray() }
    private fun IrBuilderWithScope.irArrayAdapter(
        stream: IrType,
        array: IrType,
        elements: IrExpression,
        finder: DeclarationFinder
    ): IrExpression {
        val element = array.typeArgument
        val adapter = finder.findClass(Remex.Adapter.arrayAdapter)!!.owner
        val companion = adapter.companionObject()!!
        val factory = companion.functions.single { it.name.asString() == "of" }
        val typeArguments = listOf(element, stream.typeArgument)
        val type = adapter.typeWith(array, element, stream.typeArgument)

        return irCall(factory.symbol, type, typeArguments.size).apply {
            typeArguments.forEachIndexed { index, argument ->
                this.typeArguments[index] = argument
            }

            arguments[0] = irGetObject(companion.symbol)
            arguments[1] = elements
            arguments[2] = toArray(element, array, finder)
        }
    }

    // { list -> list.toTypedArray() }, or { list -> list.toIntArray() } for an IntArray.
    private fun IrBuilderWithScope.toArray(
        element: IrType,
        array: IrType,
        finder: DeclarationFinder
    ): IrExpression {
        val list = Name.identifier("list") to irBuiltIns.listClass.typeWith(element)
        val parent = scope.getLocalDeclarationParent()

        return irLambda(pluginContext, parent, listOf(list), array, suspend = false) { [elements] ->
            +irReturn(arrayOf(irGet(elements), element, array, finder))
        }
    }

    // The array of the list's elements: list.toTypedArray(), or list.toIntArray() for an IntArray.
    private fun IrBuilderWithScope.arrayOf(
        list: IrExpression,
        element: IrType,
        array: IrType,
        finder: DeclarationFinder
    ): IrExpression {
        if (!array.isPrimitiveArray) {
            return irTypedArray(list, element, finder)
        }

        val name = "to${array.classOrFail.owner.name}"
        return irCollectionsCall(name, list, irBuiltIns.collectionClass, array, finder)
    }

    // { array -> array.asList() }, the elements of a primitive array.
    private fun IrBuilderWithScope.asListLambda(
        array: IrType,
        element: IrType,
        finder: DeclarationFinder
    ): IrExpression {
        val parameters = listOf(Name.identifier("array") to array.makeNotNull())
        val list = irBuiltIns.listClass.typeWith(element)
        val parent = scope.getLocalDeclarationParent()

        return irLambda(pluginContext, parent, parameters, list, suspend = false) { [value] ->
            val extended = array.classOrFail
            +irReturn(irCollectionsCall("asList", irGet(value), extended, list, finder))
        }
    }

    // ArrayAdapter(BuiltinAdapters.Int, { array -> array.asList() }, { list -> list.toIntArray() })
    // for a primitive array.
    private fun IrBuilderWithScope.irPrimitiveArrayAdapter(
        stream: IrType,
        modelType: IrType,
        finder: DeclarationFinder
    ): IrExpression {
        val array = modelType.makeNotNull()
        val element = modelElementOf(array, finder)
        val adapter = finder.findClass(Remex.Adapter.arrayAdapter)!!.owner
        val typeArguments = listOf(array, element, stream.typeArgument)

        return irCallConstructor(adapter.primaryConstructor!!.symbol, typeArguments).apply {
            type = adapter.typeWith(typeArguments)
            arguments[0] = builtinAdapter(element, finder)
            arguments[1] = asListLambda(array, element, finder)
            arguments[2] = toArray(element, array, finder)
        }
    }

    // The element type of a model collection: its type argument, or the builtin of a primitive
    // array.
    private fun modelElementOf(modelType: IrType, finder: DeclarationFinder): IrType {
        val primitive = KotlinPrimitiveArrays[modelType.classOrNull?.owner?.classId]
            ?: return modelType.makeNotNull().typeArgument

        return finder.findClass(primitive)!!.owner.defaultType
    }

    private val IrType.isPrimitiveArray: Boolean
        get() = classOrNull?.owner?.classId in KotlinPrimitiveArrays

    private val resourceAdapter = Remex.Adapter.ResourceAdapter.classId
    private val handleAdapter = Remex.Adapter.HandleAdapter.classId

    // The adapter of the elements of a stream: a model's companion, a builtin adapter, or the
    // adapter of a nested collection.
    private fun IrBuilderWithScope.elementAdapter(
        stream: IrType,
        modelType: IrType,
        finder: DeclarationFinder
    ): IrExpression {
        val element = stream.typeArgument
        val modelElement = modelElementOf(modelType, finder)

        return adapterOf(element, modelElement, finder)
    }

    // The adapters of the keys, then of the values, of a map.
    private fun IrBuilderWithScope.mapAdapters(
        map: IrType,
        modelType: IrType,
        finder: DeclarationFinder
    ): List<IrExpression> {
        val parts = (map as IrSimpleType).arguments.map { it.typeOrFail }
        val modelParts = (modelType.makeNotNull() as IrSimpleType).arguments.map { it.typeOrFail }

        return parts.zip(modelParts) { part, modelPart ->
            adapterOf(part, modelPart, finder)
        }
    }

    // The adapter of an element, or of a key or a value of a map, from its twin and model types.
    private fun IrBuilderWithScope.adapterOf(
        element: IrType,
        modelElement: IrType,
        finder: DeclarationFinder
    ): IrExpression = when {
        // A sealed element is one leaf, adapted by the companion of its sealed class, or by a
        // nullable adapter of it.
        element.sealedModel != null -> {
            val [sealed, nullable] = element.sealedModel!!
            val companion = irGetObject(sealed.adapterObject!!.symbol)

            if (nullable) nullableSealedAdapter(sealed, companion, finder) else companion
        }

        element.isOptionalModel -> {
            irOptionalElementAdapter(element, modelElement, finder)
        }

        element.isTuple -> tupleAdapter(element, modelElement, finder)
        element.isMap -> irMapAdapter(element, modelElement, finder)

        element.isComposite -> {
            val [value, mapper] = (element as IrSimpleType).arguments.map { it.typeOrFail }
            irCompositeAdapter(value, mapper.classOrFail.owner, finder)
        }

        element.isResource -> irMarkedAdapter(resourceAdapter, element.typeArgument, finder)
        element.isHandle -> irMarkedAdapter(handleAdapter, element.typeArgument, finder)
        element.isClientCallback -> clientCallbackAdapter(modelElement.makeNotNull(), finder)
        element.isStream -> irStreamAdapter(element, modelElement, finder)
        else -> adapter(element, deep = true, finder) ?: builtinAdapter(modelElement, finder)
    }

    // ClientCallbackAdapter(listOf(adapters), result adapter, { callback, values ->
    // callback(values[0] as Int, ...) }), for a callback of builtins and models: their adapters
    // read its values and write its result, none for Unit.
    private fun IrBuilderWithScope.clientCallbackAdapter(
        function: IrType,
        finder: DeclarationFinder
    ): IrExpression {
        val types = (function as IrSimpleType).arguments.map { it.typeOrFail }
        val values = types.dropLast(1)
        val result = types.last()
        val any = irBuiltIns.anyNType
        val adapter = finder.findClass(Remex.Adapter.clientCallbackAdapter)!!.owner
        val exportAdapter = finder.findClass(Remex.Adapter.adapter)!!

        val adapters = irList(
            elementType = exportAdapter.starProjectedType,
            elements = values.map { callbackAdapter(it, finder) },
            finder = finder
        )

        val resultAdapter = if (result.isUnit()) irNull() else callbackAdapter(result, finder)

        val list = irBuiltIns.listClass.typeWith(any)
        val parent = scope.getLocalDeclarationParent()

        val parameters = listOf(
            Name.identifier("callback") to function,
            Name.identifier("values") to list
        )

        val invoke = function.classOrFail.owner.functions.single { it.name.asString() == "invoke" }
        val get = irBuiltIns.listClass.owner.functions.single { it.name.asString() == "get" }

        val call = irLambda(pluginContext, parent, parameters, any, suspend = true) { lambda ->
            val [callback, given] = lambda

            val called = irCall(invoke.symbol, result).apply {
                arguments[0] = irGet(callback)

                values.forEachIndexed { index, type ->
                    val value = irCall(get.symbol, any).apply {
                        arguments[0] = irGet(given)
                        arguments[1] = irInt(index)
                    }

                    arguments[index + 1] = irAs(value, type)
                }
            }

            +irReturn(called)
        }

        return irCallConstructor(adapter.primaryConstructor!!.symbol, listOf(function)).apply {
            type = adapter.typeWith(function)
            arguments[0] = adapters
            arguments[1] = resultAdapter
            arguments[2] = call
        }
    }

    // The adapter of a value of a callback, or of its result: BuiltinAdapters.Int for a builtin,
    // the companion of a model, the CompositeAdapter of a composite that the client maps without
    // the service, like an enum, the adapter given for a type argument. A nullable sealed value is
    // one leaf, through NullableSealedAdapter. Any other nullable one sits behind its presence,
    // through OptionalAdapter(adapter). That of a type argument lays its null out like Kotlin
    // types it.
    private fun IrBuilderWithScope.callbackAdapter(
        type: IrType,
        finder: DeclarationFinder
    ): IrExpression {
        val valueType = type.makeNotNull()
        val argument = argumentAdapter(valueType)

        if (argument != null) {
            if (!type.isMarkedNullable()) {
                return argument
            }

            // The twin of a type argument follows it in the type parameters of the adapter.
            val parameter = valueType.classifierOrFail.owner as IrTypeParameter
            val twin = (parameter.parent as IrClass).typeParameters[parameter.index + 1]

            return irOptional(valueType, twin.typeParameterType, argument, finder)
        }

        val owner = type.classOrFail.owner

        if (owner.classId in KotlinBuiltins) {
            return builtinAdapter(type, finder)
        }

        val mapper = finder.stdlibComposites().mapperOf(owner, finder)

        fun adapter(): IrExpression = if (mapper != null) {
            irCompositeAdapter(valueType, mapper, finder)
        } else {
            irGetObject(owner.companionObject()!!.symbol)
        }

        if (!type.isMarkedNullable()) {
            return adapter()
        }

        if (owner.isSealedModel) {
            return nullableSealedAdapter(owner, adapter(), finder)
        }

        val reference = if (mapper != null) {
            val composite = finder.findClass(Remex.Reference.composite)!!
            composite.typeWith(valueType, mapper.mapperType(valueType))
        } else {
            val nested = owner.declarations.filterIsInstance<IrClass>()
            nested.single { it.name == Remex.Adapter.referenceName }.defaultType
        }

        return irOptional(valueType, reference, adapter(), finder)
    }

    // DefaultedAdapter<Value, Reference>(adapter), the adapter of a nullable value that a program
    // may leave out, from the one of its nullable type.
    private fun IrBuilderWithScope.irDefaulted(
        valueType: IrType,
        reference: IrType,
        adapter: IrExpression,
        finder: DeclarationFinder
    ): IrExpression {
        val defaulted = finder.findClass(Remex.Adapter.defaultedAdapter)!!.owner
        val typeArguments = listOf(valueType, reference)

        return irCallConstructor(defaulted.primaryConstructor!!.symbol, typeArguments).apply {
            this.type = defaulted.typeWith(typeArguments)
            arguments[0] = adapter
        }
    }

    // OptionalAdapter<Value, Reference>(adapter), the adapter of a nullable value from the one of
    // what it holds.
    private fun IrBuilderWithScope.irOptional(
        valueType: IrType,
        reference: IrType,
        adapter: IrExpression,
        finder: DeclarationFinder
    ): IrExpression {
        val optional = finder.findClass(Remex.Adapter.OptionalAdapter.classId)!!.owner
        val typeArguments = listOf(valueType, reference)

        return irCallConstructor(optional.primaryConstructor!!.symbol, typeArguments).apply {
            this.type = optional.typeWith(typeArguments)
            arguments[0] = adapter
        }
    }

    // NullableSealedAdapter(Companion), from the companion of the sealed class.
    private fun IrBuilderWithScope.nullableSealedAdapter(
        sealed: IrClass,
        companion: IrExpression,
        finder: DeclarationFinder
    ): IrExpression {
        val adapter = finder.findClass(Remex.Adapter.nullableSealedAdapter)!!.owner
        val type = sealed.defaultType

        return irCallConstructor(adapter.primaryConstructor!!.symbol, listOf(type)).apply {
            this.type = adapter.typeWith(type)
            arguments[0] = companion
        }
    }

    // MapAdapter(key, value) from the adapters of the keys and values.
    private fun IrBuilderWithScope.irMapAdapter(
        map: IrType,
        modelType: IrType,
        finder: DeclarationFinder
    ): IrExpression {
        val [key, value] = (map as IrSimpleType).arguments.map { it.typeOrFail }
        val modelMap = modelType.makeNotNull()
        val [modelKey, modelValue] = (modelMap as IrSimpleType).arguments.map { it.typeOrFail }
        val adapters = mapAdapters(map, modelMap, finder)

        val adapter = finder.findClass(Remex.Adapter.mapAdapter)!!.owner
        val typeArguments = listOf(modelKey, modelValue, key, value)

        return irCallConstructor(adapter.primaryConstructor!!.symbol, typeArguments).apply {
            type = adapter.typeWith(typeArguments)

            adapters.forEachIndexed { index, part ->
                arguments[index] = part
            }
        }
    }

    // The adapter of a nullable element, behind its presence, from the adapter of what it holds.
    private fun IrBuilderWithScope.irOptionalElementAdapter(
        element: IrType,
        modelElement: IrType,
        finder: DeclarationFinder
    ): IrExpression {
        val inner = element.typeArgument
        val modelInner = modelElement.makeNotNull()

        return irOptional(modelInner, inner, adapterOf(inner, modelInner, finder), finder)
    }

    // PairAdapter(first, second) from the adapters of the parts. A Triple has the same with a
    // third part. Each takes the model of a part, then its reference.
    private fun IrBuilderWithScope.tupleAdapter(
        tuple: IrType,
        modelType: IrType,
        finder: DeclarationFinder
    ): IrExpression {
        val parts = (tuple as IrSimpleType).arguments.map { it.typeOrFail }
        val modelParts = (modelType.makeNotNull() as IrSimpleType).arguments.map { it.typeOrFail }
        val pair = tuple.classOrFail.owner.classId == Remex.Reference.pair
        val adapterId = if (pair) Remex.Adapter.pairAdapter else Remex.Adapter.tripleAdapter

        val adapters = parts.zip(modelParts) { part, modelPart ->
            adapterOf(part, modelPart, finder)
        }

        val typeArguments = parts.zip(modelParts).flatMap { [part, modelPart] ->
            listOf(modelPart, part)
        }

        val adapter = finder.findClass(adapterId)!!.owner
        val constructor = adapter.primaryConstructor!!

        return irCallConstructor(constructor.symbol, typeArguments).apply {
            type = adapter.typeWith(typeArguments)

            adapters.forEachIndexed { index, part ->
                arguments[index] = part
            }
        }
    }

    // The default expression of the field, its reads of earlier fields reading the parameters.
    private fun default(
        model: IrClass,
        field: IrValueParameter,
        function: IrSimpleFunction
    ): IrExpression {
        val fields = model.primaryConstructor!!.parameters
        val parameters = function.parameters.filter { it.kind == Regular }
        val earlier = fields.zip(parameters).associate { [field, parameter] ->
            field.symbol to parameter
        }

        val expression = field.defaultValue!!.expression.deepCopyWithSymbols(function)

        val default = expression.transform(
            object : IrElementTransformerVoid() {

                override fun visitGetValue(expression: IrGetValue): IrExpression {
                    val parameter = earlier[expression.symbol]
                        ?: return super.visitGetValue(expression)

                    return IrGetValueImpl(
                        expression.startOffset,
                        expression.endOffset,
                        parameter.symbol
                    )
                }
            },
            null
        )

        // The type parameters of a generic model are those of the function.
        val types = function.typeParameters.map { it.typeParameterType }
        default.substituteTypes(model.typeParameters.map { it.symbol }.zip(types).toMap())
        return default
    }

    // scope.model("Model")
    // return Twin(scope.field("field", twin?.Field, BuiltinAdapters.Int), ...)
    // The single walk of a twin, each field with the adapter of its type. A nullable field that
    // a program may leave out has the DefaultedAdapter of the adapter of its nullable value.
    private fun IrBuilderWithScope.fields(
        model: IrClass,
        function: IrSimpleFunction,
        finder: DeclarationFinder
    ): List<IrExpression> {
        val [scope, given] = function.parameters.filter { it.kind == Regular }
        val twin = function.returnType.classOrFail.owner
        val members = scope.type.classOrFail.owner.functions
        val names = Remex.Adapter.TwinDescriptor

        val named = irCall(members.single { it.name == names.model }).apply {
            arguments[0] = irGet(scope)
            arguments[1] = irString(model.name.asString())
        }

        val built = irConstruct(twin) { parameter ->
            twinAdapterArgument(parameter)?.let { return@irConstruct it }

            val type = parameter.fieldType
            val property = twin.twinProperty(parameter.name)

            // twin?.Field
            val value = irIfNull(
                type = type.makeNullable(),
                subject = irGet(given),
                thenPart = irNull(),
                elsePart = irCall(property.getter!!.symbol, type).apply {
                    arguments[0] = irImplicitCast(irGet(given), function.returnType)
                }
            )

            // A field that a program may leave out travels nullable, whatever its model says.
            val declared = model.fieldType(parameter.name)
            val crossing = if (type.isOptional) declared.makeNullable() else declared
            val defaulted = type.isDefaultedOptional
            val held = if (defaulted) type.typeArgument else type
            val crossed = adapterOf(held, crossing, finder)
            val adapter = if (defaulted) irDefaulted(crossing, held, crossed, finder) else crossed

            irCall(members.single { it.name == names.field }.symbol, type, 1).apply {
                typeArguments[0] = type
                arguments[0] = irGet(scope)
                arguments[1] = irString(parameter.name.asString())
                arguments[2] = value
                arguments[3] = adapter
            }
        }

        return listOf(named, irReturn(built))
    }

    // The companion of the model of the twin, or Model.Adapter(adapters) for a generic one, from
    // the adapters that the twin keeps.
    private fun IrBuilderWithScope.descriptor(
        twin: IrClass,
        finder: DeclarationFinder
    ): IrExpression {
        val model = twin.parentAsClass

        if (model.typeParameters.isEmpty()) {
            return irGetObject(model.adapterObject!!.symbol)
        }

        val type = twin.typeWith(twin.typeParameters.map { it.typeParameterType })
        return genericAdapter(type, model, finder)
    }

    // Twin(field, ...) from the parameters of the companion invoke. The client shapes the
    // nullable fields of a twin, and the module of a model may be without the client. So the
    // module of the program that builds the twin shapes it, see WideningIrGenerator.
    private fun IrBuilderWithScope.construct(invoke: IrSimpleFunction): IrExpression {
        val twin = invoke.returnType.classOrFail.owner

        return irConstruct(twin) { parameter ->
            irGet(invoke.parameters.single { it.kind == Regular && it.name == parameter.name })
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Utilities
    ///////////////////////////////////////////////////////////////////////////

    private val IrDeclaration.isGenerated: Boolean
        get() = isGeneratedBy(AdapterDeclarationExtension.Key)

    // Int for IntReference, OptionalInt for its optional, null for a model. The value of a
    // defaulted nullable field is given even when null.
    private fun IrType.leaf(): String? {
        val classId = classOrNull?.owner?.classId ?: return null

        if (isDefaultedOptional) {
            return DEFAULTED
        }

        if (isOptionalModel) {
            return OPTIONAL_MODEL
        }

        if (classId == Remex.Reference.optional) {
            return innerType?.leaf()?.let { "Optional$it" }
        }

        if (classId == Remex.Reference.resource) {
            return RESOURCE
        }

        if (classId == Remex.Reference.handle) {
            return HANDLE
        }

        CollectionLeaves[classId]?.let { return it }

        if (classId == Remex.Reference.map) {
            return MAP
        }

        if (classId == Remex.Reference.flow) {
            return FLOW
        }

        if (classId == Remex.Reference.flowCollector) {
            return FLOW_COLLECTOR
        }

        if (classId == Remex.Reference.clientCallback) {
            return CLIENT_CALLBACK
        }

        if (isComposite) {
            return COMPOSITE
        }

        val index = Remex.Reference.builtins.indexOf(classId).takeIf { it >= 0 } ?: return null

        return KotlinBuiltins[index].shortClassName.asString()
    }

    // The property of a twin for a field of its model.
    private fun IrClass.twinProperty(field: Name): IrProperty =
        properties.single { it.name == Remex.Adapter.twinProperty(field) }

    private val IrProperty.type: IrType
        get() = getter!!.returnType.substitute(substitution)

    // The type of a constructor parameter, a type parameter of a generic model standing for the
    // one of its adapter.
    private val IrValueParameter.fieldType: IrType
        get() = type.substitute(substitution)

    // A model field is typed by its constructor parameter. A fault parameter passed to its parent
    // is read through the inherited property, whose type may be wider.
    private fun IrClass.fieldType(name: Name): IrType =
        primaryConstructor!!.parameters.single { it.name == name }.type.substitute(substitution)

    private val IrType.typeArgument: IrType
        get() = (this as IrSimpleType).arguments.single().typeOrFail

    // The companion of the model whose twin this type holds, if any. The twin of a generic model
    // has an adapter built from those of its type arguments, and a type parameter of the twin
    // the adapter its own adapter was given.
    // A deep lookup also searches the elements of flows and flow collectors.
    private fun IrBuilderWithScope.adapter(
        type: IrType,
        deep: Boolean,
        finder: DeclarationFinder
    ): IrExpression? {
        val element = if (deep) {
            generateSequence(type) { inner -> inner.innerType.takeIf { !inner.isTwin } }.last()
        } else {
            type
        }

        argumentAdapter(element)?.let { return it }

        val twin = element.classOrNull?.owner?.takeIf { element.isTwin } ?: return null
        val model = twin.parent as? IrClass ?: return null

        if (model.typeParameters.isNotEmpty()) {
            return genericAdapter(element, model, finder)
        }

        val companion = model.adapterObject ?: return null
        return irGetObjectValue(companion.defaultType, companion.symbol)
    }

    private val IrType.isTwin: Boolean
        get() = classOrNull?.owner?.name in twinNames

    // adapter.t, the adapter given for a type parameter of the twin of a generic model.
    private fun IrBuilderWithScope.argumentAdapter(type: IrType): IrExpression? {
        val parameter = (type as? IrSimpleType)?.classifier as? IrTypeParameterSymbol
            ?: return null

        return argumentAdapters[parameter]?.invoke(this)
    }

    // The adapter of a type argument that the twin of a generic model takes first: the one given
    // for its Kotlin type parameter. Null for a field.
    private fun IrBuilderWithScope.twinAdapterArgument(parameter: IrValueParameter): IrExpression? {
        if (!parameter.isTwinAdapter) {
            return null
        }

        val constructor = parameter.parent as IrConstructor
        val index = constructor.parameters.indexOf(parameter)
        val type = constructor.parentAsClass.typeParameters[2 * index].typeParameterType

        return checkNotNull(argumentAdapter(type.substitute(substitution))) {
            "${constructor.parentAsClass.name} is built without the adapter of its type arguments"
        }
    }

    // Whether the parameter of the constructor of a twin is the adapter of a type argument, which
    // the twin of a generic model takes first.
    private val IrValueParameter.isTwinAdapter: Boolean
        get() {
            val constructor = parent as? IrConstructor ?: return false
            val twin = constructor.parentAsClass

            return twin.isGenericTwin &&
                    constructor.parameters.indexOf(this) < twin.parentAsClass.typeParameters.size
        }

    // The properties keeping the adapters of the type arguments of the twin of a generic model,
    // named like the parameters it takes them by.
    private fun IrClass.twinAdapterProperties(): List<IrProperty> {
        val count = parentAsClass.typeParameters.size

        return primaryConstructor!!.parameters.take(count).map { parameter ->
            properties.single { it.name == parameter.name }
        }
    }

    // Model.Adapter(adapters), the adapter of a generic model from those of the type arguments
    // of its twin.
    private fun IrBuilderWithScope.genericAdapter(
        twin: IrType,
        model: IrClass,
        finder: DeclarationFinder
    ): IrExpression {
        val adapter = model.genericAdapterClass

        // The twin has the Kotlin type of each type argument, then its twin.
        val typeArguments = (twin as IrSimpleType).arguments.map { it.typeOrFail }

        val modelArguments = typeArguments.filterIndexed { index, _ ->
            index % 2 == 0
        }

        val twinArguments = typeArguments.filterIndexed { index, _ ->
            index % 2 == 1
        }

        // The adapter building a generic model is that of a field of the same model with the same
        // arguments, so a model holding itself, like Tree<T>.children, keeps one adapter.
        val self = selfAdapter

        val own = adapter.typeParameters.filterIndexed { index, _ ->
            index % 2 == 1
        }

        if (self?.type?.classOrNull?.owner == adapter &&
            twinArguments.map { (it as? IrSimpleType)?.classifier } == own.map { it.symbol }
        ) {
            return irGet(self)
        }

        val adapters = twinArguments.zip(modelArguments) { argument, modelArgument ->
            adapterOf(argument, modelArgument, finder)
        }

        return irCallConstructor(adapter.primaryConstructor!!.symbol, typeArguments).apply {
            type = adapter.typeWith(typeArguments)

            adapters.forEachIndexed { index, value ->
                arguments[index] = value
            }
        }
    }

    private val IrClass.isGenericAdapter: Boolean
        get() = name == Remex.Adapter.adapterName && isGenerated

    // The properties of the adapter of a generic model, which keep the adapter of each type
    // argument.
    private fun IrClass.argumentAdapters(): List<IrProperty> =
        primaryConstructor!!.parameters.map { parameter ->
            properties.single { it.name == parameter.name }
        }

    // other is Adapter<*, *> && t == other.t, for the adapter of each type argument. So two
    // adapters of the same types are equal, like the companion of a model is one object.
    private fun IrBuilderWithScope.sameArguments(
        adapter: IrClass,
        function: IrSimpleFunction
    ): IrExpression {
        val self = function.parameters.single { it.kind == DispatchReceiver }
        val other = function.parameters.single { it.kind == Regular }
        val type = adapter.symbol.starProjectedType
        val same: IrExpression = irIs(irGet(other), type)

        return adapter.argumentAdapters().fold(same) { equal, property ->
            val mine = irCall(property.getter!!).apply { arguments[0] = irGet(self) }

            val theirs = irCall(property.getter!!).apply {
                arguments[0] = irImplicitCast(irGet(other), type)
            }

            irIfThenElse(irBuiltIns.booleanType, equal, irEquals(mine, theirs), irFalse())
        }
    }

    // 31 * hash + t.hashCode(), for the adapter of each type argument, like a list hashes its
    // elements.
    private fun IrBuilderWithScope.argumentsHash(
        adapter: IrClass,
        function: IrSimpleFunction
    ): IrExpression {
        val self = function.parameters.single { it.kind == DispatchReceiver }
        val int = irBuiltIns.intClass.owner
        val hash: IrExpression = irInt(1)

        val hashCode = irBuiltIns.anyClass.owner.functions.single {
            it.name == OperatorNameConventions.HASH_CODE
        }

        fun operator(name: Name): IrSimpleFunction = int.functions.single {
            it.name == name && it.parameters.last().type == irBuiltIns.intType &&
                    it.parameters.size == 2
        }

        return adapter.argumentAdapters().fold(hash) { combined, property ->
            val scaled = irCall(operator(OperatorNameConventions.TIMES)).apply {
                arguments[0] = combined
                arguments[1] = irInt(31)
            }

            irCall(operator(OperatorNameConventions.PLUS)).apply {
                arguments[0] = scaled

                arguments[1] = irCall(hashCode).apply {
                    arguments[0] = irCall(property.getter!!).apply { arguments[0] = irGet(self) }
                }
            }
        }
    }

    private val IrClass.genericAdapterClass: IrClass
        get() = declarations.filterIsInstance<IrClass>().single { it.isGenericAdapter }

    // The twin of a generic model, its only one.
    private val IrClass.genericTwin: IrClass
        get() = declarations.filterIsInstance<IrClass>().first { it.name in twinNames }

    // A twin of a generic model, which takes and keeps the adapters of its type arguments.
    private val IrClass.isGenericTwin: Boolean
        get() = isGenerated && name in twinNames &&
                (parent as? IrClass)?.typeParameters?.isNotEmpty() == true

    private fun adapterParameterName(name: Name): Name =
        Name.identifier(name.asString().replaceFirstChar(Char::lowercaseChar))

    ///////////////////////////////////////////////////////////////////////////
    // Composites
    ///////////////////////////////////////////////////////////////////////////

    private val IrType.isOptional: Boolean
        get() = classOrNull?.owner?.classId == Remex.Reference.optional

    // A nullable model, composite or handle, which travels behind a presence leaf.
    // The optional value of a defaulted nullable field does too.
    private val IrType.isOptionalModel: Boolean
        get() {
            if (!isOptional) {
                return false
            }

            val inner = innerType ?: return true
            val leaf = inner.leaf()

            val streams = setOf(FLOW, FLOW_COLLECTOR, CLIENT_CALLBACK)

            val held = buildSet {
                addAll(setOf(COMPOSITE, RESOURCE, HANDLE, MAP))
                addAll(streams)
                addAll(CollectionLeaves.values)
            }

            return leaf == null || leaf in held || inner.isOptional
        }

    // The optional value of a defaulted nullable field, given even when null.
    private val IrType.isDefaultedOptional: Boolean
        get() = isOptional && innerType?.isOptional == true

    // A flow, a flow collector or a collection, which a nullable field holds behind a stream
    // adapter.
    private val IrType.isStream: Boolean
        get() = isCollection || classOrNull?.owner?.classId in setOf(
            Remex.Reference.flow,
            Remex.Reference.flowCollector
        )

    private val IrType.isCollection: Boolean
        get() = classOrNull?.owner?.classId in CollectionLeaves

    private val IrType.isMap: Boolean
        get() = classOrNull?.owner?.classId == Remex.Reference.map

    private val IrType.isClientCallback: Boolean
        get() = classOrNull?.owner?.classId == Remex.Reference.clientCallback

    private val IrType.isResource: Boolean
        get() = classOrNull?.owner?.classId == Remex.Reference.resource

    private val IrType.isHandle: Boolean
        get() = classOrNull?.owner?.classId == Remex.Reference.handle

    private val IrType.isComposite: Boolean
        get() = classOrNull?.owner?.classId == Remex.Reference.composite

    private val IrType.isTuple: Boolean
        get() = classOrNull?.owner?.classId in KotlinTuples.values

    // From CompositeReference<Type, Mapper>.
    // BuiltinAdapters.Int or BuiltinAdapters.NullableInt, the adapter of a builtin element.
    private fun IrBuilderWithScope.builtinAdapter(
        element: IrType,
        finder: DeclarationFinder
    ): IrExpression {
        val nullable = if (element.isMarkedNullable()) "Nullable" else ""
        return irBuiltinAdapter("$nullable${element.classOrFail.owner.name}", finder)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    private companion object {

        const val MODEL = "Model"
        const val RESOURCE = "Resource"
        const val COMPOSITE = "Composite"
        const val OPTIONAL_MODEL = "OptionalModel"
        const val DEFAULTED = "Defaulted"
        const val MAP = "Map"
        const val HANDLE = "Handle"
        const val FLOW = "Flow"
        const val FLOW_COLLECTOR = "FlowCollector"
        const val CLIENT_CALLBACK = "ClientCallback"

        /**
         * The leaf of each collection reference, which names its adapter functions.
         */
        val CollectionLeaves = mapOf(
            Remex.Reference.list to "List",
            Remex.Reference.set to "Set",
            Remex.Reference.array to "Array"
        )

        /**
         * The Kotlin type of each collection reference.
         */
        val KotlinCollectionReferences = mapOf(
            Remex.Reference.list to StandardClassIds.List,
            Remex.Reference.set to StandardClassIds.Set,
            Remex.Reference.array to StandardClassIds.Array,
            Remex.Reference.map to StandardClassIds.Map
        )
    }

    // The receivers of the functions of the codec of a model.
    private val codecSides = setOf(
        Remex.Adapter.leafReader,
        Remex.Adapter.leafWriter,
        Remex.Adapter.leaves
    )

    private val twinNames = setOf(
        Remex.Adapter.referenceName,
        Remex.Adapter.referenceName,
        Remex.Adapter.referenceName
    )

    private val IrType.innerType: IrType?
        get() = (this as? IrSimpleType)?.arguments?.singleOrNull()?.typeOrNull

    private fun IrBuilderWithScope.irConstruct(
        irClass: IrClass,
        argument: (IrValueParameter) -> IrExpression
    ): IrExpression {
        val constructor = irClass.primaryConstructor!!
        val typeArguments = irClass.typeParameters.map {
            it.typeParameterType.substitute(substitution)
        }

        return irCallConstructor(constructor.symbol, typeArguments).apply {
            type = irClass.typeWith(typeArguments)

            constructor.parameters.forEachIndexed { index, parameter ->
                arguments[index] = argument(parameter)
            }
        }
    }
}
