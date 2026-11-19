package shuttle.compiler.ir

import org.jetbrains.kotlin.ir.types.isUnit
import org.jetbrains.kotlin.ir.builders.irShort
import org.jetbrains.kotlin.descriptors.ClassKind
import shuttle.compiler.fir.adapter.KotlinPrimitiveArrays
import org.jetbrains.kotlin.backend.common.extensions.DeclarationFinder
import org.jetbrains.kotlin.backend.common.extensions.IrPluginContext
import org.jetbrains.kotlin.backend.common.lower.DeclarationIrBuilder
import org.jetbrains.kotlin.ir.IrElement
import org.jetbrains.kotlin.ir.builders.IrBuilderWithScope
import org.jetbrains.kotlin.ir.builders.irBlockBody
import org.jetbrains.kotlin.ir.builders.irCall
import org.jetbrains.kotlin.ir.builders.irAs
import org.jetbrains.kotlin.ir.builders.irCallConstructor
import org.jetbrains.kotlin.ir.builders.irDelegatingConstructorCall
import org.jetbrains.kotlin.ir.builders.irExprBody
import org.jetbrains.kotlin.ir.builders.irGet
import org.jetbrains.kotlin.ir.builders.irGetObject
import org.jetbrains.kotlin.ir.builders.irGetObjectValue
import org.jetbrains.kotlin.ir.builders.irNull
import org.jetbrains.kotlin.ir.builders.irInt
import org.jetbrains.kotlin.ir.builders.irReturn
import org.jetbrains.kotlin.ir.builders.irString
import org.jetbrains.kotlin.ir.builders.irTemporary
import org.jetbrains.kotlin.ir.builders.irGetField
import org.jetbrains.kotlin.ir.builders.irSetField
import org.jetbrains.kotlin.ir.builders.irBlock
import org.jetbrains.kotlin.ir.builders.irIfNull
import org.jetbrains.kotlin.ir.builders.irImplicitCast
import org.jetbrains.kotlin.ir.builders.declarations.buildField
import org.jetbrains.kotlin.ir.declarations.IrField
import org.jetbrains.kotlin.descriptors.DescriptorVisibilities
import org.jetbrains.kotlin.ir.declarations.IrClass
import org.jetbrains.kotlin.ir.declarations.IrConstructor
import org.jetbrains.kotlin.ir.declarations.IrDeclaration
import org.jetbrains.kotlin.ir.declarations.IrFile
import org.jetbrains.kotlin.ir.declarations.IrProperty
import org.jetbrains.kotlin.ir.declarations.IrSimpleFunction
import org.jetbrains.kotlin.ir.declarations.IrValueParameter
import org.jetbrains.kotlin.ir.expressions.IrCall
import org.jetbrains.kotlin.ir.expressions.IrExpression
import org.jetbrains.kotlin.ir.expressions.IrGetValue
import org.jetbrains.kotlin.ir.expressions.impl.IrGetValueImpl
import org.jetbrains.kotlin.ir.expressions.impl.IrPropertyReferenceImpl
import org.jetbrains.kotlin.ir.symbols.IrTypeParameterSymbol
import org.jetbrains.kotlin.ir.types.IrSimpleType
import org.jetbrains.kotlin.ir.types.IrType
import org.jetbrains.kotlin.ir.types.classOrFail
import org.jetbrains.kotlin.ir.types.classOrNull
import org.jetbrains.kotlin.ir.types.classifierOrNull
import org.jetbrains.kotlin.ir.types.isMarkedNullable
import org.jetbrains.kotlin.ir.types.makeNotNull
import org.jetbrains.kotlin.ir.types.makeNullable
import org.jetbrains.kotlin.ir.types.starProjectedType
import org.jetbrains.kotlin.ir.types.typeOrFail
import org.jetbrains.kotlin.ir.types.typeOrNull
import org.jetbrains.kotlin.ir.types.typeWith
import org.jetbrains.kotlin.ir.types.defaultType as typeParameterType
import org.jetbrains.kotlin.ir.util.classId
import org.jetbrains.kotlin.ir.util.companionObject
import org.jetbrains.kotlin.ir.util.deepCopyWithSymbols
import org.jetbrains.kotlin.ir.util.defaultType
import org.jetbrains.kotlin.ir.util.file
import org.jetbrains.kotlin.ir.util.functions
import org.jetbrains.kotlin.ir.util.getPropertyGetter
import org.jetbrains.kotlin.ir.util.hasAnnotation
import org.jetbrains.kotlin.ir.util.parentAsClass
import org.jetbrains.kotlin.ir.util.primaryConstructor
import org.jetbrains.kotlin.ir.util.properties
import org.jetbrains.kotlin.ir.util.render
import org.jetbrains.kotlin.ir.util.substitute
import org.jetbrains.kotlin.ir.visitors.IrElementTransformerVoid
import org.jetbrains.kotlin.ir.visitors.IrVisitorVoid
import org.jetbrains.kotlin.ir.visitors.acceptChildrenVoid
import org.jetbrains.kotlin.name.CallableId
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.name.StandardClassIds
import org.jetbrains.kotlin.util.OperatorNameConventions
import shuttle.compiler.Kotlinx
import shuttle.compiler.Shuttle
import shuttle.compiler.fir.adapter.AdapterDeclarationExtension
import shuttle.compiler.fir.adapter.KotlinBuiltins
import shuttle.compiler.fir.adapter.KotlinTuples

internal class AdapterIrGenerator(private val pluginContext: IrPluginContext) : IrVisitorVoid() {

    private val irBuiltIns = pluginContext.irBuiltIns

    // While the body of an adapter function of a generic model is generated: the type parameter
    // of the adapter each type parameter of the model and of its twin stands for, and the
    // property holding the adapter of each twin type parameter.
    private var substitution: Map<IrTypeParameterSymbol, IrType> = emptyMap()
    private var argumentAdapters: Map<IrTypeParameterSymbol, Pair<IrValueParameter, IrProperty>> =
        emptyMap()

    // The fields keeping the cases of sealed models, added once the traversal is done, since it
    // walks the declarations they join.
    private val caches = mutableListOf<IrField>()

    fun addCaches() = caches.forEach { field -> field.parentAsClass.declarations += field }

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

        declaration.body = DeclarationIrBuilder(pluginContext, declaration.symbol).irBlockBody {
            +irDelegatingConstructorCall(irBuiltIns.anyClass.owner.primaryConstructor!!)
            +irInstanceInitializerCall(owner)
        }

        declaration.parameters.forEach { parameter ->
            val field = owner.properties.single { it.name == parameter.name }.backingField!!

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
        } finally {
            substitution = emptyMap()
            argumentAdapters = emptyMap()
        }
    }

    // The adapter of a generic model stands for the type parameters of its model and twin with
    // its own. The invoke of its companion stands for those of the twin with its own.
    private fun enter(function: IrSimpleFunction) {
        val owner = function.parent as? IrClass ?: return

        if (owner.isGenericAdapter) {
            val model = owner.parentAsClass
            val twin = model.genericTwin
            val parameters = owner.typeParameters
            val self = function.dispatchReceiverParameter ?: return

            substitution = model.typeParameters.mapIndexed { index, parameter ->
                parameter.symbol to parameters[2 * index].typeParameterType
            }.toMap() + twin.typeParameters.mapIndexed { index, parameter ->
                parameter.symbol to parameters[2 * index + 1].typeParameterType
            }.toMap()

            argumentAdapters = model.typeParameters.mapIndexed { index, parameter ->
                val name = adapterParameterName(parameter.name)
                val property = owner.properties.single { it.name == name }

                parameters[2 * index + 1].symbol to (self to property)
            }.toMap()

            return
        }

        val invoke = function.name == OperatorNameConventions.INVOKE
        val generic = owner.isCompanion && invoke && function.typeParameters.isNotEmpty()

        if (generic) {
            val model = owner.parentAsClass
            val twin = function.returnType.classOrFail.owner
            val own = function.typeParameters.map { it.typeParameterType }

            substitution = (model.typeParameters + twin.typeParameters)
                .mapIndexed { index, parameter -> parameter.symbol to own[index % own.size] }
                .toMap()
        }
    }

    private fun generate(declaration: IrSimpleFunction) {
        val property = declaration.correspondingPropertySymbol?.owner
        val cases = property?.name == Shuttle.Adapter.Sealed.cases && property.isGenerated

        // The getter of cases has the default body of a property, which reads no field here.
        if (!cases && (!declaration.isGenerated || declaration.body != null)) {
            return
        }

        val owner = declaration.parentAsClass
        val finder = pluginContext.finderForSource(declaration.file)

        // override val cases: the cases of a sealed model, or the case itself. Made at the first
        // read, once every object of the hierarchy exists, then kept in a field.
        if (cases) {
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

            declaration.body = DeclarationIrBuilder(pluginContext, declaration.symbol).irBlockBody {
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

            return
        }

        // override fun caseType(), the adapter of the case of a twin.
        if (declaration.name == Shuttle.Adapter.Sealed.caseTypeFunction) {
            val adapter = owner.parentAsClass.adapterObject!!

            declaration.body = DeclarationIrBuilder(pluginContext, declaration.symbol).irBlockBody {
                +irReturn(irGetObject(adapter.symbol))
            }

            return
        }

        val model = when {
            owner.isCompanion || owner.isGenericAdapter -> owner.parentAsClass
            declaration.name == Shuttle.Adapter.Twin.layout -> owner.parentAsClass
            else -> owner
        }

        if (declaration.name == OperatorNameConventions.INVOKE) {
            declaration.body = DeclarationIrBuilder(pluginContext, declaration.symbol).irBlockBody {
                +irReturn(
                    construct(declaration, model, pluginContext.finderForSource(declaration.file))
                )
            }

            return
        }

        val field = model.primaryConstructor?.parameters?.firstOrNull {
            Shuttle.Adapter.defaultName(it.name) == declaration.name
        }

        if (field != null && declaration.parentAsClass.isCompanion) {
            declaration.body = DeclarationIrBuilder(pluginContext, declaration.symbol).irBlockBody {
                +irReturn(default(model, field, declaration))
            }

            return
        }

        if (declaration.name == Shuttle.Adapter.Twin.layout) {
            val finder = pluginContext.finderForSource(declaration.file)

            declaration.body = DeclarationIrBuilder(pluginContext, declaration.symbol).irBlockBody {
                layout(model, declaration, finder).forEach { +it }
            }

            return
        }

        val receiver = declaration.parameters.single { it.kind == ExtensionReceiver }

        if (model.isSealedModel) {
            declaration.body = DeclarationIrBuilder(pluginContext, declaration.symbol).irBlockBody {
                +sealedAdapter(model, declaration, receiver, finder)
            }

            return
        }

        declaration.body = DeclarationIrBuilder(pluginContext, declaration.symbol).irBlockBody {
            when (receiver.type.classOrFail.owner.classId) {
                Shuttle.Adapter.Importer.classId,
                Shuttle.Client.Adapter.ReferenceImporter.classId -> +irReturn(
                    create(model, receiver, declaration.returnType, finder)
                )

                Shuttle.Adapter.DescriptorScope.classId -> {
                    describe(receiver, finder).forEach { +it }
                }

                Shuttle.Adapter.Exporter.classId -> +irReturn(
                    export(receiver, declaration.returnType, finder)
                )

                Shuttle.Adapter.Converter.classId -> +irReturn(
                    convert(model, receiver, declaration.parameters.last(), finder)
                )

                else -> error("Unexpected adapter function ${declaration.name}")
            }
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Sealed models
    ///////////////////////////////////////////////////////////////////////////

    // The adapter function of a sealed model, which calls the generated helper of its kind with
    // the companion as the type: describeSealed(this), createSealed(this)...
    private fun IrBuilderWithScope.sealedAdapter(
        model: IrClass,
        function: IrSimpleFunction,
        receiver: IrValueParameter,
        finder: DeclarationFinder
    ): IrExpression {
        val self = irGet(function.dispatchReceiverParameter!!)

        val (helper, values) = when (receiver.type.classOrFail.owner.classId) {
            Shuttle.Adapter.Importer.classId,
            Shuttle.Client.Adapter.ReferenceImporter.classId -> {
                Shuttle.Adapter.Sealed.create to listOf(irGet(receiver), self)
            }

            Shuttle.Adapter.DescriptorScope.classId -> {
                Shuttle.Adapter.Sealed.describeProperty to listOf(irGet(receiver))
            }

            Shuttle.Adapter.Exporter.classId -> {
                Shuttle.Adapter.Sealed.describe to listOf(irGet(receiver), self)
            }

            Shuttle.Adapter.Converter.classId -> {
                val export = irGet(function.parameters.last())
                Shuttle.Adapter.Sealed.convert to listOf(irGet(receiver), export, self)
            }

            else -> error("Unexpected adapter function ${function.name}")
        }

        val symbol = finder.findFunctions(helper).single()

        val call = irCall(symbol, function.returnType, 1).apply {
            typeArguments[0] = model.defaultType
            values.forEachIndexed { index, value -> arguments[index] = value }
        }

        return if (function.returnType.isUnit()) call else irReturn(call)
    }

    // listOf(SealedCase(index, Case::class, Case), ...)
    private fun IrBuilderWithScope.cases(model: IrClass, finder: DeclarationFinder): IrExpression {
        val case = finder.findClass(Shuttle.Adapter.Sealed.case)!!.owner
        val constructor = case.primaryConstructor!!

        val cases = model.sealedCases().map { (index, caseClass) ->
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
            if (classOrNull?.owner?.classId != Shuttle.Reference.sealed) {
                return null
            }

            val model = (this as IrSimpleType).arguments.single().typeOrFail
            return model.classOrFail.owner to model.isMarkedNullable()
        }

    ///////////////////////////////////////////////////////////////////////////
    // Bodies
    ///////////////////////////////////////////////////////////////////////////

    // Twin(import(Model::field), import(Model::nested, Nested), import(Model::flow, Int.adapter))
    private fun IrBuilderWithScope.create(
        model: IrClass,
        importer: IrValueParameter,
        twin: IrType,
        finder: DeclarationFinder
    ): IrExpression {
        val importerClass = importer.type.classOrFail.owner.classId
        val reference = importerClass == Shuttle.Client.Adapter.ReferenceImporter.classId

        return irConstruct(twin.classOrFail.owner) { parameter ->
            val property = model.properties.single { it.name == parameter.name }

            parameter.fieldType.sealedModel?.let { (sealed, nullable) ->
                val name = if (nullable) "importOptionalSealed" else "importSealed"
                val modelType = model.fieldType(parameter.name)

                return@irConstruct irResolvedCall(
                    receiver = importer,
                    name = Name.identifier(name),
                    type = parameter.fieldType,
                    arguments = listOf(
                        irPropertyReference(model, property, modelType),
                        irGetObject(sealed.adapterObject!!.symbol)
                    )
                )
            }

            if (parameter.fieldType.isComposite) {
                val composite = composite(parameter.fieldType, finder)

                return@irConstruct irResolvedCall(
                    receiver = importer,
                    name = Name.identifier("import$COMPOSITE"),
                    type = parameter.fieldType,
                    arguments = listOf(
                        irPropertyReference(model, property, model.fieldType(parameter.name)),
                        composite.mapper,
                        composite.transfer
                    )
                )
            }

            // A defaulted field travels nullable, absent when a program leaves it out.
            val modelType = model.fieldType(parameter.name)
            val defaulted = parameter.fieldType.isOptional && !modelType.isMarkedNullable()
            val fieldType = if (defaulted) modelType.makeNullable() else modelType

            if (parameter.fieldType.isClientCallback) {
                return@irConstruct irResolvedCall(
                    receiver = importer,
                    name = Name.identifier("importClientCallback"),
                    type = parameter.fieldType,
                    arguments = listOf(
                        irPropertyReference(model, property, modelType),
                        clientCallbackAdapter(modelType, finder)
                    )
                )
            }

            if (parameter.fieldType.isOptionalModel) {
                return@irConstruct optional(
                    importer = importer,
                    model = model,
                    property = property,
                    type = parameter.fieldType,
                    fieldType = fieldType,
                    field = ModelField(twin.classOrFail.owner, parameter.name),
                    finder = finder
                )
            }

            irResolvedCall(
                receiver = importer,
                name = importName(fieldType),
                type = parameter.fieldType,
                arguments = listOf(irPropertyReference(model, property, fieldType)) + when {
                    modelType.isPrimitiveArray -> {
                        val element = modelElementOf(modelType, finder)

                        listOf(
                            asListLambda(modelType, element, finder),
                            builtinAdapter(element, reference = false, finder = finder)
                        )
                    }

                    parameter.fieldType.isMap -> {
                        mapAdapters(parameter.fieldType, modelType, reference, finder)
                    }

                    // The elements of a collector go out, so they have export adapters.
                    parameter.fieldType.isStream -> listOf(
                        elementAdapter(
                            stream = parameter.fieldType,
                            modelType = modelType,
                            reference = reference,
                            finder = finder,
                            export = parameter.fieldType.isCollector
                        )
                    )

                    parameter.fieldType.isTuple -> {
                        listOf(adapterOf(parameter.fieldType, modelType, reference, finder, false))
                    }

                    else -> listOfNotNull(adapter(parameter.fieldType, deep = true, finder))
                }
            )
        }
    }

    // importOptionalModel(Model::field, adapter), or importDefaulted(Model::field, adapter) for a
    // defaulted nullable field, whose optional value sits behind a presence.
    private fun IrBuilderWithScope.optional(
        importer: IrValueParameter,
        model: IrClass,
        property: IrProperty,
        type: IrType,
        fieldType: IrType,
        field: ModelField,
        finder: DeclarationFinder
    ): IrExpression {
        val inner = type.typeArgument

        val name = if (inner.isOptional) "importDefaulted" else "import$OPTIONAL_MODEL"

        return irResolvedCall(
            receiver = importer,
            name = Name.identifier(name),
            type = type,
            arguments = listOf(
                irPropertyReference(model, property, fieldType),
                optionalAdapter(type, field, finder, export = false)
            )
        )
    }

    // The adapter of what a nullable model holds: a model's companion, a composite adapter or a
    // stream adapter. The optional value of a defaulted nullable field has a nullable builtin
    // adapter, or an optional adapter.
    // A list exported, as an output field, has the export adapter of a list, any other an import
    // stream adapter.
    private fun IrBuilderWithScope.optionalAdapter(
        type: IrType,
        field: ModelField,
        finder: DeclarationFinder,
        export: Boolean = field.exported
    ): IrExpression {
        val inner = type.typeArgument

        if (inner.isOptionalModel) {
            return irOptionalAdapter(inner, field, finder)
        }

        if ((inner.isCollection || inner.isFlow) && export) {
            return irCollectionExportAdapter(inner, field.modelType, field.reference, finder)
        }

        if (inner.isMap) {
            return irMapAdapter(inner, field.modelType, field.reference, finder, export)
        }

        if (inner.isStream) {
            return irStreamAdapter(inner, field.modelType, field.reference, finder)
        }

        if (inner.isOptional) {
            return nullableBuiltinAdapter(inner, finder)
        }

        if (inner.isResource) {
            return resourceAdapter(inner.typeArgument, finder)
        }

        if (inner.isHandle) {
            return handleAdapter(inner.typeArgument, finder)
        }

        if (inner.isTuple) {
            return tupleAdapter(inner, field.modelType, field.reference, finder, export)
        }

        if (!inner.isComposite) {
            return adapter(type, deep = true, finder)!!
        }

        val (value, mapper) = (inner as IrSimpleType).arguments.map { it.typeOrFail }
        return irCompositeAdapter(value, mapper.classOrFail.owner, finder)
    }

    // ResourceAdapter.of<Marker>()
    private fun IrBuilderWithScope.resourceAdapter(
        marker: IrType,
        finder: DeclarationFinder
    ): IrExpression {
        val adapter = finder.findClass(Shuttle.Reference.ResourceAdapter.classId)!!.owner
        val companion = adapter.companionObject()!!
        val of = companion.functions.single { it.name.asString() == "of" }

        return irCall(of.symbol, adapter.typeWith(marker), 1).apply {
            typeArguments[0] = marker
            arguments[0] = irGetObject(companion.symbol)
        }
    }

    // HandleAdapter.of<Marker>()
    private fun IrBuilderWithScope.handleAdapter(
        marker: IrType,
        finder: DeclarationFinder
    ): IrExpression {
        val adapter = finder.findClass(Shuttle.Reference.HandleAdapter.classId)!!.owner
        val companion = adapter.companionObject()!!
        val of = companion.functions.single { it.name.asString() == "of" }

        return irCall(of.symbol, adapter.typeWith(marker), 1).apply {
            typeArguments[0] = marker
            arguments[0] = irGetObject(companion.symbol)
        }
    }

    // StreamAdapter.flow(BuiltinAdapters.Int), from the adapter of the elements: iterable for a
    // list or a set, array for an array, collector for a collector. A program twin takes
    // ReferenceStreamAdapter, but for a collector, whose elements always have an export adapter.
    private fun IrBuilderWithScope.irStreamAdapter(
        stream: IrType,
        modelType: IrType,
        reference: Boolean,
        finder: DeclarationFinder
    ): IrExpression {
        if (modelType.isPrimitiveArray) {
            return irPrimitiveArrayAdapter(stream, modelType, finder)
        }

        val element = modelType.makeNotNull().typeArgument
        val classId = modelType.classOrFail.owner.classId
        val collector = classId == Kotlinx.Coroutines.Flow.flowCollector

        val adapterId = if (reference && !collector) {
            Shuttle.Client.Adapter.ReferenceStreamAdapter.classId
        } else {
            Shuttle.Reference.StreamAdapter.classId
        }

        val name = when (classId) {
            Kotlinx.Coroutines.Flow.flow -> "flow"
            Kotlinx.Coroutines.Flow.flowCollector -> "collector"
            StandardClassIds.List -> "list"
            StandardClassIds.Set -> "set"
            else -> "array"
        }

        val adapter = finder.findClass(adapterId)!!.owner
        val companion = adapter.companionObject()!!
        val factory = companion.functions.single { it.name.asString() == name }
        val elements = elementAdapter(stream, modelType, reference, finder, export = collector)
        val typeArguments = listOf(element, stream.typeArgument)
        val type = adapter.typeWith(modelType.makeNotNull(), stream)

        return irCall(factory.symbol, type, typeArguments.size).apply {
            typeArguments.forEachIndexed { index, argument -> this.typeArguments[index] = argument }
            arguments[0] = irGetObject(companion.symbol)
            arguments[1] = elements
        }
    }

    // ListExportAdapter(elements), the export adapter of a nullable collection, or the one of a
    // set, an array or a flow. An array is built from its list with { it.toTypedArray() }.
    private fun IrBuilderWithScope.irCollectionExportAdapter(
        collection: IrType,
        modelType: IrType,
        reference: Boolean,
        finder: DeclarationFinder
    ): IrExpression {
        val adapterId = when (collection.classOrFail.owner.classId) {
            Shuttle.Reference.set -> Shuttle.Reference.SetExportAdapter.classId
            Shuttle.Reference.array -> Shuttle.Reference.ArrayExportAdapter.classId
            Shuttle.Reference.flow -> Shuttle.Reference.FlowExportAdapter.classId
            else -> Shuttle.Reference.ListExportAdapter.classId
        }

        val adapter = finder.findClass(adapterId)!!.owner
        val element = modelElementOf(modelType, finder)
        val array = listOf(modelType.makeNotNull()).takeIf { adapterId == arrayExportAdapter }
        val arguments = listOf(element, collection.typeArgument) + array.orEmpty()
        val constructor = adapter.primaryConstructor!!

        return irCallConstructor(constructor.symbol, arguments).apply {
            type = adapter.typeWith(arguments)
            this.arguments[0] = elementAdapter(
                stream = collection,
                modelType = modelType,
                reference = reference,
                finder = finder,
                export = true
            )

            if (constructor.parameters.size > 1) {
                this.arguments[1] = toArray(element, modelType.makeNotNull(), finder)
            }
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

        return irLambda(pluginContext, parent, listOf(list), array, suspend = false) { (elements) ->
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

        return irLambda(pluginContext, parent, parameters, list, suspend = false) { (value) ->
            val extended = array.classOrFail
            +irReturn(irCollectionsCall("asList", irGet(value), extended, list, finder))
        }
    }

    // StreamAdapter.primitiveArray({ array -> array.asList() }, BuiltinAdapters.Int), for a
    // nullable primitive array of an input. Its elements always have the adapter functions use.
    private fun IrBuilderWithScope.irPrimitiveArrayAdapter(
        stream: IrType,
        modelType: IrType,
        finder: DeclarationFinder
    ): IrExpression {
        val array = modelType.makeNotNull()
        val element = modelElementOf(array, finder)
        val adapter = finder.findClass(Shuttle.Reference.StreamAdapter.classId)!!.owner
        val companion = adapter.companionObject()!!
        val factory = companion.functions.single { it.name.asString() == "primitiveArray" }
        val typeArguments = listOf(array, element, stream.typeArgument)

        return irCall(factory.symbol, adapter.typeWith(array, stream), typeArguments.size).apply {
            typeArguments.forEachIndexed { index, argument -> this.typeArguments[index] = argument }
            arguments[0] = irGetObject(companion.symbol)
            arguments[1] = asListLambda(array, element, finder)
            arguments[2] = builtinAdapter(element, reference = false, finder = finder)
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

    private val arrayExportAdapter = Shuttle.Reference.ArrayExportAdapter.classId

    // The adapter of the elements of a stream: a model's companion, a builtin adapter, or the
    // adapter of a nested collection. Exported elements have export adapters.
    private fun IrBuilderWithScope.elementAdapter(
        stream: IrType,
        modelType: IrType,
        reference: Boolean,
        finder: DeclarationFinder,
        export: Boolean = false
    ): IrExpression {
        val element = stream.typeArgument
        val modelElement = modelElementOf(modelType, finder)

        return adapterOf(element, modelElement, reference, finder, export)
    }

    // The adapters of the keys, then of the values, of a map.
    private fun IrBuilderWithScope.mapAdapters(
        map: IrType,
        modelType: IrType,
        reference: Boolean,
        finder: DeclarationFinder,
        export: Boolean = false
    ): List<IrExpression> {
        val parts = (map as IrSimpleType).arguments.map { it.typeOrFail }
        val modelParts = (modelType.makeNotNull() as IrSimpleType).arguments.map { it.typeOrFail }

        return parts.zip(modelParts) { part, modelPart ->
            adapterOf(part, modelPart, reference, finder, export)
        }
    }

    // The adapter of an element, or of a key or a value of a map, from its twin and model types.
    private fun IrBuilderWithScope.adapterOf(
        element: IrType,
        modelElement: IrType,
        reference: Boolean,
        finder: DeclarationFinder,
        export: Boolean
    ): IrExpression = when {
        // A sealed element is one leaf, adapted by the companion of its sealed class, or by a
        // nullable adapter of it.
        element.sealedModel != null -> {
            val (sealed, nullable) = element.sealedModel!!
            val companion = irGetObject(sealed.adapterObject!!.symbol)

            if (nullable) nullableSealedAdapter(sealed, companion, reference, finder) else companion
        }

        element.isOptionalModel -> {
            irOptionalElementAdapter(element, modelElement, reference, finder, export)
        }

        element.isTuple -> tupleAdapter(element, modelElement, reference, finder, export)
        element.isMap -> irMapAdapter(element, modelElement, reference, finder, export)

        element.isComposite -> {
            val (value, mapper) = (element as IrSimpleType).arguments.map { it.typeOrFail }
            val adapter = irCompositeAdapter(value, mapper.classOrFail.owner, finder)

            if (reference && !export) irReferenceFunctionAdapter(adapter, finder) else adapter
        }

        element.isResource -> {
            val adapter = resourceAdapter(element.typeArgument, finder)
            if (reference && !export) irReferenceFunctionAdapter(adapter, finder) else adapter
        }

        element.isHandle -> {
            val adapter = handleAdapter(element.typeArgument, finder)
            if (reference && !export) irReferenceFunctionAdapter(adapter, finder) else adapter
        }

        !element.isCollection -> {
            adapter(element, deep = true, finder) ?: builtinAdapter(modelElement, reference, finder)
        }

        export -> irCollectionExportAdapter(element, modelElement, reference, finder)
        else -> irStreamAdapter(element, modelElement, reference, finder)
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
        val adapter = finder.findClass(Shuttle.Adapter.clientCallbackAdapter)!!.owner
        val exportAdapter = finder.findClass(Shuttle.Adapter.ExportAdapter.classId)!!

        val adapters = irList(
            elementType = exportAdapter.starProjectedType,
            elements = values.map { callbackAdapter(it, export = true, finder) },
            finder = finder
        )

        val resultAdapter = if (result.isUnit()) {
            irNull()
        } else {
            callbackAdapter(result, export = false, finder)
        }

        val list = irBuiltIns.listClass.typeWith(any)
        val parent = scope.getLocalDeclarationParent()

        val parameters = listOf(
            Name.identifier("callback") to function,
            Name.identifier("values") to list
        )

        val invoke = function.classOrFail.owner.functions.single { it.name.asString() == "invoke" }
        val get = irBuiltIns.listClass.owner.functions.single { it.name.asString() == "get" }

        val call = irLambda(pluginContext, parent, parameters, any, suspend = true) { lambda ->
            val (callback, given) = lambda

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
    // the companion of a model, OptionalExportAdapter(Companion) for a nullable model value and
    // OptionalAdapter(Companion, Companion) for a nullable model result.
    private fun IrBuilderWithScope.callbackAdapter(
        type: IrType,
        export: Boolean,
        finder: DeclarationFinder
    ): IrExpression {
        val owner = type.classOrFail.owner

        if (owner.classId in KotlinBuiltins) {
            return builtinAdapter(type, reference = false, finder)
        }

        val companion = irGetObject(owner.companionObject()!!.symbol)

        if (!type.isMarkedNullable()) {
            return companion
        }

        val twinName = if (export) Shuttle.Adapter.exportName else Shuttle.Adapter.importName
        val nested = owner.declarations.filterIsInstance<IrClass>()

        val twin = nested.firstOrNull { it.name == twinName }
            ?: nested.single { it.name == Shuttle.Adapter.transferName }

        val optionalId = if (export) {
            Shuttle.Reference.OptionalExportAdapter.classId
        } else {
            Shuttle.Reference.OptionalAdapter.classId
        }

        val optional = finder.findClass(optionalId)!!.owner
        val typeArguments = listOf(owner.defaultType, twin.defaultType)

        return irCallConstructor(optional.primaryConstructor!!.symbol, typeArguments).apply {
            this.type = optional.typeWith(typeArguments)
            arguments[0] = companion

            if (!export) {
                arguments[1] = irGetObject(owner.companionObject()!!.symbol)
            }
        }
    }

    // NullableSealedAdapter(Companion), or ReferenceNullableSealedAdapter for a program value.
    private fun IrBuilderWithScope.nullableSealedAdapter(
        sealed: IrClass,
        companion: IrExpression,
        reference: Boolean,
        finder: DeclarationFinder
    ): IrExpression {
        val classId = if (reference) {
            Shuttle.Client.Adapter.referenceNullableSealedAdapter
        } else {
            Shuttle.Adapter.nullableSealedAdapter
        }

        val adapter = finder.findClass(classId)!!.owner
        val type = sealed.defaultType

        return irCallConstructor(adapter.primaryConstructor!!.symbol, listOf(type)).apply {
            this.type = adapter.typeWith(type)
            arguments[0] = companion
        }
    }

    // StreamAdapter.map(key, value) from the adapters of the keys and values,
    // ReferenceStreamAdapter for a program input, MapExportAdapter for an export.
    private fun IrBuilderWithScope.irMapAdapter(
        map: IrType,
        modelType: IrType,
        reference: Boolean,
        finder: DeclarationFinder,
        export: Boolean
    ): IrExpression {
        val (key, value) = (map as IrSimpleType).arguments.map { it.typeOrFail }
        val modelMap = modelType.makeNotNull()
        val (modelKey, modelValue) = (modelMap as IrSimpleType).arguments.map { it.typeOrFail }
        val adapters = mapAdapters(map, modelMap, reference, finder, export)

        if (export) {
            val adapter = finder.findClass(Shuttle.Reference.MapExportAdapter.classId)!!.owner
            val typeArguments = listOf(modelKey, key, modelValue, value)

            return irCallConstructor(adapter.primaryConstructor!!.symbol, typeArguments).apply {
                type = adapter.typeWith(typeArguments)
                adapters.forEachIndexed { index, part -> arguments[index] = part }
            }
        }

        val adapterId = if (reference) {
            Shuttle.Client.Adapter.ReferenceStreamAdapter.classId
        } else {
            Shuttle.Reference.StreamAdapter.classId
        }

        val adapter = finder.findClass(adapterId)!!.owner
        val companion = adapter.companionObject()!!
        val factory = companion.functions.single { it.name.asString() == "map" }
        val typeArguments = listOf(modelKey, modelValue, key, value)

        return irCall(factory.symbol, adapter.typeWith(modelMap, map), typeArguments.size).apply {
            typeArguments.forEachIndexed { index, argument -> this.typeArguments[index] = argument }
            arguments[0] = irGetObject(companion.symbol)
            adapters.forEachIndexed { index, part -> arguments[index + 1] = part }
        }
    }

    // ReferenceFunctionAdapter(adapter), the adapter functions use for a composite or a resource
    // handle, held by an element of a program input.
    private fun IrBuilderWithScope.irReferenceFunctionAdapter(
        adapter: IrExpression,
        finder: DeclarationFinder
    ): IrExpression {
        val referenceId = Shuttle.Client.Adapter.ReferenceFunctionAdapter.classId
        val reference = finder.findClass(referenceId)!!.owner
        val importAdapter = finder.findClass(Shuttle.Adapter.ImportAdapter.classId)!!.owner
        val supertype = (adapter.type as IrSimpleType).supertype(importAdapter.symbol)!!
        val typeArguments = supertype.arguments.map { it.typeOrFail }

        return irCallConstructor(reference.primaryConstructor!!.symbol, typeArguments).apply {
            type = reference.typeWith(typeArguments)
            arguments[0] = adapter
        }
    }

    // The adapter of a nullable element, behind its presence, from the adapter of what it holds:
    // OptionalAdapter(adapter, adapter), ReferenceOptionalAdapter for a program input,
    // OptionalExportAdapter for an export.
    private fun IrBuilderWithScope.irOptionalElementAdapter(
        element: IrType,
        modelElement: IrType,
        reference: Boolean,
        finder: DeclarationFinder,
        export: Boolean
    ): IrExpression {
        val inner = element.typeArgument
        val modelInner = modelElement.makeNotNull()
        val adapter = { adapterOf(inner, modelInner, reference, finder, export) }

        val adapterId = when {
            export -> Shuttle.Reference.OptionalExportAdapter.classId
            reference -> Shuttle.Client.Adapter.ReferenceOptionalAdapter.classId
            else -> Shuttle.Reference.OptionalAdapter.classId
        }

        val adapterClass = finder.findClass(adapterId)!!.owner
        val constructor = adapterClass.primaryConstructor!!
        val typeArguments = listOf(modelInner, inner)

        return irCallConstructor(constructor.symbol, typeArguments).apply {
            type = adapterClass.typeWith(typeArguments)
            constructor.parameters.indices.forEach { index -> arguments[index] = adapter() }
        }
    }

    // PairInputAdapter(first, second) from the adapters of the parts, ReferencePairAdapter for a
    // program input, PairOutputAdapter for an export. A Triple has the same with a third part.
    private fun IrBuilderWithScope.tupleAdapter(
        tuple: IrType,
        modelType: IrType,
        reference: Boolean,
        finder: DeclarationFinder,
        export: Boolean
    ): IrExpression {
        val parts = (tuple as IrSimpleType).arguments.map { it.typeOrFail }
        val modelParts = (modelType.makeNotNull() as IrSimpleType).arguments.map { it.typeOrFail }
        val pair = tuple.classOrFail.owner.classId == Shuttle.Reference.pair

        val adapters = parts.zip(modelParts) { part, modelPart ->
            adapterOf(part, modelPart, reference, finder, export)
        }

        val adapterId = when {
            export && pair -> Shuttle.Reference.PairOutputAdapter.classId
            export -> Shuttle.Reference.TripleOutputAdapter.classId
            reference && pair -> Shuttle.Client.Adapter.ReferencePairAdapter.classId
            reference -> Shuttle.Client.Adapter.ReferenceTripleAdapter.classId
            pair -> Shuttle.Reference.PairInputAdapter.classId
            else -> Shuttle.Reference.TripleInputAdapter.classId
        }

        // An export adapter takes each part, then its model. An import adapter takes each model,
        // then its part, then the types of the adapters when they also describe.
        val typeArguments = parts.zip(modelParts).flatMap { (part, modelPart) ->
            if (export) listOf(part, modelPart) else listOf(modelPart, part)
        } + if (export || reference) emptyList() else adapters.map { it.type }

        val adapter = finder.findClass(adapterId)!!.owner
        val constructor = adapter.primaryConstructor!!

        return irCallConstructor(constructor.symbol, typeArguments).apply {
            type = adapter.typeWith(typeArguments)
            adapters.forEachIndexed { index, part -> arguments[index] = part }
        }
    }

    // OptionalAdapter<Value, Reference>(adapter, adapter), from the adapter of what it holds.
    private fun IrBuilderWithScope.irOptionalAdapter(
        type: IrType,
        field: ModelField,
        finder: DeclarationFinder
    ): IrExpression {
        val adapter = finder.findClass(Shuttle.Reference.OptionalAdapter.classId)!!.owner
        val inner = type.typeArgument
        val arguments = listOf(kotlinType(inner, finder), inner)
        val constructor = adapter.primaryConstructor!!

        return irCallConstructor(constructor.symbol, arguments).apply {
            this.type = adapter.typeWith(arguments)
            this.arguments[0] = optionalAdapter(type, field, finder)
            this.arguments[1] = optionalAdapter(type, field, finder)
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
        val earlier = fields.zip(parameters).associate { (field, parameter) ->
            field.symbol to parameter
        }

        val expression = field.defaultValue!!.expression.deepCopyWithSymbols(function)

        return expression.transform(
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
    }

    // The Kotlin type a reference type stands for: Int, Model, Instant or Int? for its optional.
    private fun kotlinType(type: IrType, finder: DeclarationFinder): IrType {
        // A type parameter of the twin of a generic model stands for the one of its model.
        val parameter = (type as? IrSimpleType)?.classifier as? IrTypeParameterSymbol

        if (parameter != null) {
            val adapter = parameter.owner.parent as? IrClass

            if (adapter != null && adapter.isGenericAdapter) {
                return adapter.typeParameters[parameter.owner.index - 1].typeParameterType
            }

            return type
        }

        if (type.isOptional) {
            return kotlinType(type.typeArgument, finder).makeNullable()
        }

        if (type.isComposite) {
            return (type as IrSimpleType).arguments.first().typeOrFail
        }

        if (type.isResource) {
            return finder.findClass(Shuttle.Resource.handle)!!.typeWith(type.typeArgument)
        }

        if (type.isHandle) {
            return finder.findClass(Shuttle.Handle.serverHandle)!!.typeWith(type.typeArgument)
        }

        val collection = KotlinCollectionReferences[type.classOrFail.owner.classId]

        if (collection != null) {
            val parts = (type as IrSimpleType).arguments.map { kotlinType(it.typeOrFail, finder) }
            return finder.findClass(collection)!!.typeWith(parts)
        }

        if (type.isTuple) {
            val tuple = KotlinTuples.entries.single { it.value == type.classOrFail.owner.classId }
            val parts = (type as IrSimpleType).arguments.map { kotlinType(it.typeOrFail, finder) }

            return finder.findClass(tuple.key)!!.typeWith(parts)
        }

        val builtin = Shuttle.Reference.builtins.indexOf(type.classOrFail.owner.classId)

        if (builtin >= 0) {
            return finder.findClass(KotlinBuiltins[builtin])!!.owner.defaultType
        }

        val model = type.classOrFail.owner.parentAsClass
        val arguments = (type as IrSimpleType).arguments.map { kotlinType(it.typeOrFail, finder) }

        return if (arguments.isEmpty()) model.defaultType else model.typeWith(arguments)
    }

    // scope.model("Model")
    // return Twin(scope.field("field", field), scope.optionalField("nested", nested, Nested), ...)
    // A nullable field passes the adapter of what it holds, which shapes a Null.
    private fun IrBuilderWithScope.layout(
        model: IrClass,
        layout: IrSimpleFunction,
        finder: DeclarationFinder
    ): List<IrExpression> {
        val twin = layout.parentAsClass
        val self = layout.dispatchReceiverParameter!!
        val scope = layout.parameters.single { it.kind == Regular }

        val name = irResolvedCall(
            receiver = scope,
            name = Shuttle.Adapter.Twin.model,
            type = irBuiltIns.unitType,
            arguments = listOf(irString(model.name.asString()))
        )

        val rebuilt = irConstruct(twin) { parameter ->
            val property = twin.properties.single { it.name == parameter.name }
            val value = irCall(property.getter!!.symbol).apply { arguments[0] = irGet(self) }
            val name = irString(parameter.name.asString())

            // A defaulted nullable field passes its own adapter, which also shapes its value.
            val origin = ModelField(twin, parameter.name)

            val adapter = when {
                parameter.type.isDefaultedOptional -> {
                    irOptionalAdapter(parameter.type, origin, finder)
                }

                parameter.type.isOptionalModel -> twinAdapter(parameter.type, origin, finder)
                parameter.type.isOptional -> nullableBuiltinAdapter(parameter.type, finder)
                else -> null
            }

            val field = when {
                parameter.type.sealedModel != null -> Shuttle.Adapter.Twin.sealedField
                adapter == null -> Shuttle.Adapter.Twin.field
                else -> Shuttle.Adapter.Twin.optionalField
            }

            irResolvedCall(
                receiver = scope,
                name = field,
                type = parameter.type,
                arguments = listOfNotNull(name, value, adapter)
            )
        }

        return listOf(name, irReturn(rebuilt))
    }

    // The adapter a twin gives a nullable field. The twin of a generic model knows no adapter of
    // its type arguments, so a field typed by a nullable type parameter gives a marker instead.
    private fun IrBuilderWithScope.twinAdapter(
        type: IrType,
        field: ModelField,
        finder: DeclarationFinder
    ): IrExpression {
        if (type.typeArgument.classifierOrNull !is IrTypeParameterSymbol) {
            return optionalAdapter(type, field, finder)
        }

        val marker = finder.findClass(Shuttle.Adapter.nullableTypeArgument)!!
        return irGetObject(marker)
    }

    // BuiltinAdapters.NullableInt for an optional Int.
    private fun IrBuilderWithScope.nullableBuiltinAdapter(
        type: IrType,
        finder: DeclarationFinder
    ): IrExpression {
        val adapters = finder.findClass(Shuttle.Reference.BuiltinAdapters.classId)!!.owner
        val name = Name.identifier("Nullable${type.innerType!!.leaf()}")
        val getter = adapters.properties.single { it.name == name }.getter!!

        return irCall(getter.symbol).apply { arguments[0] = irGetObject(adapters.symbol) }
    }

    // Twin(field, optionalField(nullable, adapter), ...) from the parameters of the companion
    // invoke. Programs read the twins they build back, so a nullable field of a program twin takes
    // the shape of its field: Null gets the leaves its adapter gives, a bare value its presence.
    // A function input is only imported, which reads Null and bare values as they are.
    private fun IrBuilderWithScope.construct(
        invoke: IrSimpleFunction,
        model: IrClass,
        finder: DeclarationFinder
    ): IrExpression {
        val twin = invoke.returnType.classOrFail.owner

        val annotation = when (twin.name) {
            Shuttle.Adapter.importName -> Shuttle.Annotation.ProgramInput.classId
            Shuttle.Adapter.exportName -> Shuttle.Annotation.ProgramOutput.classId
            Shuttle.Adapter.transferName -> Shuttle.Annotation.ProgramTransfer.classId
            else -> null
        }

        val program = annotation != null && model.hasAnnotation(annotation.asSingleFqName())

        return irConstruct(twin) { parameter ->
            val argument = invoke.parameters.single {
                it.kind == Regular && it.name == parameter.name
            }

            val type = parameter.fieldType

            if (program && type.isOptional) {
                optionalField(argument, type, ModelField(twin, parameter.name), finder)
            } else {
                irGet(argument)
            }
        }
    }

    // optionalField(value, adapter), the value of a nullable field shaped by its adapter.
    private fun IrBuilderWithScope.optionalField(
        argument: IrValueParameter,
        type: IrType,
        field: ModelField,
        finder: DeclarationFinder
    ): IrExpression {
        val adapter = if (type.isOptionalModel) {
            twinAdapter(type, field, finder)
        } else {
            nullableBuiltinAdapter(type, finder)
        }

        val function = finder.findFunctions(Shuttle.Client.Adapter.optionalField).single()

        return irCall(function, type, 1).apply {
            typeArguments[0] = argument.type.typeArgument
            arguments[0] = irGet(argument)
            arguments[1] = adapter
        }
    }

    // property(Twin::field), property(Twin::nested, Nested), composite(Twin::code, Int), ...
    private fun IrBuilderWithScope.describe(
        scope: IrValueParameter,
        finder: DeclarationFinder
    ): List<IrExpression> {
        val twin = scope.type.typeArgument.classOrFail.owner

        return twin.fields.map { property ->
            if (property.type.isComposite) {
                return@map irResolvedCall(
                    receiver = scope,
                    name = Name.identifier(COMPOSITE.replaceFirstChar(Char::lowercaseChar)),
                    type = irBuiltIns.unitType,
                    arguments = listOf(
                        irPropertyReference(twin, property),
                        composite(property.type, finder).transfer
                    )
                )
            }

            val optional = property.type.isOptionalModel

            val name = if (optional) {
                Name.identifier("optionalProperty")
            } else {
                Shuttle.Adapter.DescriptorScope.property.callableName
            }

            val field = ModelField(twin, property.name)

            val adapter = when {
                optional -> optionalAdapter(property.type, field, finder, export = false)

                property.type.isTuple -> {
                    adapterOf(property.type, field.modelType, field.reference, finder, false)
                }

                else -> adapter(property.type, deep = false, finder)
            }

            irResolvedCall(
                receiver = scope,
                name = name,
                type = irBuiltIns.unitType,
                arguments = listOfNotNull(irPropertyReference(twin, property), adapter)
            )
        }
    }

    // Twin(export(Twin::field), export(Twin::nested, Nested), ...)
    private fun IrBuilderWithScope.export(
        exporter: IrValueParameter,
        twin: IrType,
        finder: DeclarationFinder
    ): IrExpression {
        val twinClass = twin.classOrFail.owner

        return irConstruct(twinClass) { parameter ->
            val property = twinClass.properties.single { it.name == parameter.name }

            parameter.fieldType.sealedModel?.let { (sealed, nullable) ->
                return@irConstruct irResolvedCall(
                    receiver = exporter,
                    name = Name.identifier(
                        if (nullable) "exportOptionalSealed" else "exportSealed"
                    ),
                    type = parameter.fieldType,
                    arguments = listOf(
                        irPropertyReference(twinClass, property, parameter.fieldType),
                        irGetObject(sealed.adapterObject!!.symbol)
                    )
                )
            }

            val field = ModelField(twinClass, parameter.name)

            val adapters = when {
                parameter.fieldType.isComposite -> {
                    val composite = composite(parameter.fieldType, finder)
                    listOf(composite.mapper, composite.transfer)
                }

                parameter.fieldType.isOptionalModel -> {
                    listOf(optionalAdapter(parameter.fieldType, field, finder, export = true))
                }

                parameter.fieldType.isMap -> mapAdapters(
                    map = parameter.fieldType,
                    modelType = field.modelType,
                    reference = field.reference,
                    finder = finder,
                    export = true
                )

                parameter.fieldType.isCollection || parameter.fieldType.isFlow -> listOf(
                    elementAdapter(
                        stream = parameter.fieldType,
                        modelType = field.modelType,
                        reference = field.reference,
                        finder = finder,
                        export = true
                    )
                )

                parameter.fieldType.isTuple -> listOf(
                    tupleAdapter(
                        tuple = parameter.fieldType,
                        modelType = field.modelType,
                        reference = field.reference,
                        finder = finder,
                        export = true
                    )
                )

                else -> listOfNotNull(adapter(parameter.fieldType, deep = false, finder))
            }

            irResolvedCall(
                receiver = exporter,
                name = Name.identifier("export${parameter.fieldType.leaf() ?: MODEL}"),
                type = parameter.fieldType,
                arguments = listOf(irPropertyReference(twinClass, property, parameter.fieldType)) +
                        adapters
            )
        }
    }

    // Model(export.field.value, export.nested.value(Nested), ...)
    private fun IrBuilderWithScope.convert(
        model: IrClass,
        converter: IrValueParameter,
        export: IrValueParameter,
        finder: DeclarationFinder
    ): IrExpression {
        val twin = export.type.classOrFail.owner

        // An object model is the object itself.
        if (model.kind == ClassKind.OBJECT) {
            return irGetObject(model.symbol)
        }

        return irConstruct(model) { parameter ->
            val property = twin.properties.singleOrNull { it.name == parameter.name }
                ?: error("${model.name}.${parameter.name} has no transferable type")

            property.type.sealedModel?.let { (sealed, nullable) ->
                val getter = property.getter!!.symbol
                val value = irCall(getter, property.type).apply { arguments[0] = irGet(export) }
                val name = if (nullable) "optionalSealedValue" else "sealedValue"

                return@irConstruct irResolvedCall(
                    receiver = converter,
                    name = Name.identifier(name),
                    type = parameter.fieldType,
                    extension = value,
                    arguments = listOf(irGetObject(sealed.adapterObject!!.symbol))
                )
            }

            val adapters = when {
                property.type.isComposite -> {
                    val composite = composite(property.type, finder)
                    listOf(composite.mapper, composite.transfer)
                }

                property.type.isOptionalModel -> {
                    val field = ModelField(twin, property.name)
                    listOf(optionalAdapter(property.type, field, finder, export = true))
                }

                property.type.isMap -> {
                    val field = ModelField(twin, property.name)

                    mapAdapters(
                        map = property.type,
                        modelType = field.modelType,
                        reference = field.reference,
                        finder = finder,
                        export = true
                    )
                }

                property.type.isCollection || property.type.isFlow -> {
                    val field = ModelField(twin, property.name)

                    listOf(
                        elementAdapter(
                            stream = property.type,
                            modelType = field.modelType,
                            reference = field.reference,
                            finder = finder,
                            export = true
                        )
                    )
                }

                property.type.isTuple -> {
                    val field = ModelField(twin, property.name)
                    val type = property.type

                    listOf(tupleAdapter(type, field.modelType, field.reference, finder, true))
                }

                else -> listOfNotNull(adapter(property.type, deep = false, finder))
            }

            val getter = property.getter!!.symbol
            val value = irCall(getter, property.type).apply { arguments[0] = irGet(export) }

            // An array is converted as the list of its elements, then built.
            val array = property.type.classOrNull?.owner?.classId == Shuttle.Reference.array
            val element = if (array) modelElementOf(parameter.fieldType, finder) else null
            val list = element?.let { irBuiltIns.listClass.typeWith(it) }

            val converted = irResolvedCall(
                receiver = converter,
                name = convertName(property.type),
                type = list ?: parameter.fieldType,
                extension = value,
                arguments = adapters
            )

            val type = parameter.fieldType

            if (element != null) arrayOf(converted, element, type, finder) else converted
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Utilities
    ///////////////////////////////////////////////////////////////////////////

    private val IrDeclaration.isGenerated: Boolean
        get() = isGeneratedBy(AdapterDeclarationExtension.Key)

    // Each leaf kind has its own adapter function, since Wasm confuses overloads whose
    // signatures differ only by type arguments.

    // importInt, importOptionalInt, importFlow, importFlowCollector or importModel.
    private fun importName(type: IrType): Name {
        val classId = type.classOrNull?.owner?.classId
        val optional = if (type.isMarkedNullable()) "Optional" else ""

        val leaf = when (classId) {
            in KotlinBuiltins -> optional + classId!!.shortClassName
            Kotlinx.Coroutines.Flow.flow -> "Flow"
            Kotlinx.Coroutines.Flow.flowCollector -> "FlowCollector"
            StandardClassIds.List -> "List"
            StandardClassIds.Set -> "Set"
            StandardClassIds.Array -> "Array"
            StandardClassIds.Map -> "Map"
            in KotlinPrimitiveArrays -> "PrimitiveArray"
            Shuttle.Resource.handle -> RESOURCE
            Shuttle.Handle.serverHandle -> HANDLE
            else -> MODEL
        }

        return Name.identifier("import$leaf")
    }

    // intValue, optionalIntValue or modelValue.
    private fun convertName(type: IrType): Name {
        val leaf = type.leaf() ?: MODEL
        return Name.identifier("${leaf.replaceFirstChar(Char::lowercaseChar)}Value")
    }

    // Int for IntReference, OptionalInt for its optional, null for a model.
    private fun IrType.leaf(): String? {
        val classId = classOrNull?.owner?.classId ?: return null
        if (isOptionalModel) {
            return OPTIONAL_MODEL
        }

        if (classId == Shuttle.Reference.optional) {
            return innerType?.leaf()?.let { "Optional$it" }
        }

        if (classId == Shuttle.Reference.resource) {
            return RESOURCE
        }

        if (classId == Shuttle.Reference.handle) {
            return HANDLE
        }

        CollectionLeaves[classId]?.let { return it }

        if (classId == Shuttle.Reference.map) {
            return MAP
        }

        if (classId == Shuttle.Reference.flow) {
            return FLOW
        }

        if (isComposite) {
            return COMPOSITE
        }

        val index = Shuttle.Reference.builtins.indexOf(classId).takeIf { it >= 0 } ?: return null

        return KotlinBuiltins[index].shortClassName.asString()
    }

    private val IrClass.fields: List<IrProperty>
        get() = primaryConstructor!!.parameters.map { parameter ->
            properties.single { it.name == parameter.name }
        }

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

        val (self, property) = argumentAdapters[parameter] ?: return null
        return irCall(property.getter!!.symbol, property.type).apply { arguments[0] = irGet(self) }
    }

    // Model.Adapter(adapters), the adapter of a generic model from those of the type arguments
    // of its twin: reference adapters for a program input, export adapters for an export.
    private fun IrBuilderWithScope.genericAdapter(
        twin: IrType,
        model: IrClass,
        finder: DeclarationFinder
    ): IrExpression {
        val adapter = model.genericAdapterClass
        val twinClass = twin.classOrFail.owner
        val program = Shuttle.Annotation.ProgramInput.classId.asSingleFqName()
        val reference = twinClass.name == Shuttle.Adapter.importName && model.hasAnnotation(program)
        val export = twinClass.name == Shuttle.Adapter.exportName

        val twinArguments = (twin as IrSimpleType).arguments.map { it.typeOrFail }
        val modelArguments = twinArguments.map { kotlinType(it, finder) }

        val adapters = twinArguments.zip(modelArguments) { argument, modelArgument ->
            adapterOf(argument, modelArgument, reference, finder, export)
        }

        val typeArguments = modelArguments.zip(twinArguments).flatMap { (model, twin) ->
            listOf(model, twin)
        }

        return irCallConstructor(adapter.primaryConstructor!!.symbol, typeArguments).apply {
            type = adapter.typeWith(typeArguments)
            adapters.forEachIndexed { index, value -> arguments[index] = value }
        }
    }

    private val IrClass.isGenericAdapter: Boolean
        get() = name == Shuttle.Adapter.adapterName && isGenerated

    private val IrClass.genericAdapterClass: IrClass
        get() = declarations.filterIsInstance<IrClass>().single { it.isGenericAdapter }

    // The twin of a generic model, its only one.
    private val IrClass.genericTwin: IrClass
        get() = declarations.filterIsInstance<IrClass>().first { it.name in twinNames }

    private fun adapterParameterName(name: Name): Name =
        Name.identifier(name.asString().replaceFirstChar(Char::lowercaseChar))

    ///////////////////////////////////////////////////////////////////////////
    // Composites
    ///////////////////////////////////////////////////////////////////////////

    private val IrType.isOptional: Boolean
        get() = classOrNull?.owner?.classId == Shuttle.Reference.optional

    // A nullable model, composite or handle, which travels behind a presence leaf.
    // The optional value of a defaulted nullable field does too.
    private val IrType.isOptionalModel: Boolean
        get() {
            if (!isOptional) {
                return false
            }

            val inner = innerType ?: return true
            val leaf = inner.leaf()

            val held = setOf(COMPOSITE, RESOURCE, HANDLE, MAP, FLOW) + CollectionLeaves.values
            return leaf == null || leaf in held || inner.isOptional
        }

    // The optional value of a defaulted nullable field, given even when null.
    private val IrType.isDefaultedOptional: Boolean
        get() = isOptional && innerType?.isOptional == true

    // A flow, a flow collector or a collection, which a nullable field holds behind a stream
    // adapter.
    private val IrType.isStream: Boolean
        get() = isCollection || classOrNull?.owner?.classId in setOf(
            Shuttle.Reference.flow,
            Shuttle.Reference.flowCollector
        )

    private val IrType.isCollection: Boolean
        get() = classOrNull?.owner?.classId in CollectionLeaves

    private val IrType.isMap: Boolean
        get() = classOrNull?.owner?.classId == Shuttle.Reference.map

    private val IrType.isFlow: Boolean
        get() = classOrNull?.owner?.classId == Shuttle.Reference.flow

    private val IrType.isCollector: Boolean
        get() = classOrNull?.owner?.classId == Shuttle.Reference.flowCollector

    private val IrType.isClientCallback: Boolean
        get() = classOrNull?.owner?.classId == Shuttle.Reference.clientCallback

    private val IrType.isResource: Boolean
        get() = classOrNull?.owner?.classId == Shuttle.Reference.resource

    private val IrType.isHandle: Boolean
        get() = classOrNull?.owner?.classId == Shuttle.Reference.handle

    private val IrType.isComposite: Boolean
        get() = classOrNull?.owner?.classId == Shuttle.Reference.composite

    private val IrType.isTuple: Boolean
        get() = classOrNull?.owner?.classId in KotlinTuples.values

    // From CompositeReference<Type, Mapper>.
    private fun IrBuilderWithScope.composite(type: IrType, finder: DeclarationFinder): IrComposite {
        val (value, mapper) = (type as IrSimpleType).arguments.map { it.typeOrFail }
        return irComposite(value, mapper.classOrFail.owner, finder)
    }

    // The adapter of builtin stream elements.
    // BuiltinAdapters.Int or BuiltinAdapters.NullableInt for functions.
    // Int.adapter or Int.adapter.nullable for programs.
    private fun IrBuilderWithScope.builtinAdapter(
        element: IrType,
        reference: Boolean,
        finder: DeclarationFinder
    ): IrExpression {
        val builtin = element.classOrFail.owner
        val nullable = element.isMarkedNullable()

        if (!reference) {
            val adapters = finder.findClass(Shuttle.Reference.BuiltinAdapters.classId)!!.owner
            val name = if (nullable) "Nullable${builtin.name}" else builtin.name.asString()

            return irCall(adapters.getPropertyGetter(name)!!).apply {
                arguments[0] = irGetObjectValue(adapters.defaultType, adapters.symbol)
            }
        }

        val adapter = referenceAdapter(builtin, finder)

        if (!nullable) {
            return adapter
        }

        val referenceAdapterId = Shuttle.Client.Adapter.ReferenceBuiltinAdapter.classId
        val referenceAdapter = finder.findClass(referenceAdapterId)!!.owner
        val getter = referenceAdapter.getPropertyGetter("nullable")!!

        // The getter returns the nullable adapter of the class type parameters.
        // They are substituted with the builtin ones.
        val substitution = referenceAdapter.typeParameters.map { it.symbol }
            .zip((adapter.type as IrSimpleType).arguments.map { it.typeOrFail })
            .toMap()

        val type = getter.owner.returnType.substitute(substitution)
        return irCall(getter, type).apply { arguments[0] = adapter }
    }

    // Int.adapter, or ByteArrayAdapter since ByteArray has no companion object.
    private fun IrBuilderWithScope.referenceAdapter(
        builtin: IrClass,
        finder: DeclarationFinder
    ): IrExpression {
        val companion = builtin.companionObject()
        val name = if (companion == null) "${builtin.name}Adapter" else "adapter"
        val property = CallableId(Shuttle.Client.Adapter.fqn, Name.identifier(name))

        val getter = finder.findProperties(property)
            .map { it.owner.getter!! }
            .single { getter ->
                companion == null || getter.parameters.single {
                    it.kind == ExtensionReceiver
                }.type.classOrNull == companion.symbol
            }

        return irCall(getter.symbol).apply {
            if (companion != null) {
                arguments[0] = irGetObjectValue(companion.defaultType, companion.symbol)
            }
        }
    }

    private companion object {

        const val MODEL = "Model"
        const val RESOURCE = "Resource"
        const val COMPOSITE = "Composite"
        const val OPTIONAL_MODEL = "OptionalModel"
        const val MAP = "Map"
        const val HANDLE = "Handle"
        const val FLOW = "Flow"

        // The leaf of each collection reference, which names its adapter functions.
        val CollectionLeaves = mapOf(
            Shuttle.Reference.list to "List",
            Shuttle.Reference.set to "Set",
            Shuttle.Reference.array to "Array"
        )
    }

    // The Kotlin type of each collection reference.
    private val KotlinCollectionReferences = mapOf(
        Shuttle.Reference.list to StandardClassIds.List,
        Shuttle.Reference.set to StandardClassIds.Set,
        Shuttle.Reference.array to StandardClassIds.Array,
        Shuttle.Reference.map to StandardClassIds.Map
    )

    private val twinNames = setOf(
        Shuttle.Adapter.importName,
        Shuttle.Adapter.exportName,
        Shuttle.Adapter.transferName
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

    // The value type may be widened to nullable, a KProperty1 reads its value out.
    private fun IrBuilderWithScope.irPropertyReference(
        owner: IrClass,
        property: IrProperty,
        valueType: IrType = property.type
    ): IrExpression = IrPropertyReferenceImpl(
        startOffset = startOffset,
        endOffset = endOffset,
        type = irBuiltIns.kProperty1Class.typeWith(
            owner.defaultType.substitute(substitution),
            valueType
        ),
        symbol = property.symbol,
        typeArgumentsCount = 0,
        field = null,
        getter = property.getter!!.symbol,
        setter = null
    )

    // Calls the member of the receiver named name.
    // Its signature must accept the arguments and return the type.
    private fun IrBuilderWithScope.irResolvedCall(
        receiver: IrValueParameter,
        name: Name,
        type: IrType,
        extension: IrExpression? = null,
        arguments: List<IrExpression>,
    ): IrCall {
        val owner = receiver.type.classOrFail.owner
        val expressions = listOfNotNull(irGet(receiver), extension) + arguments

        val candidates = owner.functions.filter { it.name == name } +
                owner.properties.filter { it.name == name }.mapNotNull { it.getter }

        for (candidate in candidates) {
            val parameters = candidate.parameters
            val substitution = mutableMapOf<IrTypeParameterSymbol, IrType>()

            val matches = parameters.size == expressions.size
                    && (extension != null) == parameters.any {
                it.kind == ExtensionReceiver
            } && parameters.zip(expressions).all { (parameter, expression) ->
                unify(parameter.type, expression.type, substitution)
            } && unify(candidate.returnType, type, substitution)

            if (!matches) {
                continue
            }

            return irCall(candidate.symbol, type, candidate.typeParameters.size).apply {
                candidate.typeParameters.forEachIndexed { index, parameter ->
                    typeArguments[index] = substitution.getValue(parameter.symbol)
                }

                expressions.forEachIndexed { index, expression ->
                    this.arguments[index] = expression
                }
            }
        }

        error(
            "${owner.name} has no $name accepting ${expressions.map { it.type.render() }} and " +
                    "returning ${type.render()}"
        )
    }

    // A field of a twin. Its model tells what a nullable stream field holds: a flow, a list, a
    // set, an array or a collector, and whether a program twin holds it, whose elements are
    // references.
    private inner class ModelField(private val twin: IrClass, private val name: Name) {

        val modelType: IrType
            get() = twin.parentAsClass.properties.single { it.name == name }.getter!!.returnType
                .substitute(substitution)

        // An export or transfer twin leaves an invocation, an import twin enters one.
        val exported: Boolean
            get() = twin.name != Shuttle.Adapter.importName

        val reference: Boolean
            get() {
                val program = Shuttle.Annotation.ProgramInput.classId.asSingleFqName()
                val model = twin.parentAsClass

                return twin.name == Shuttle.Adapter.importName && model.hasAnnotation(program)
            }
    }
}
