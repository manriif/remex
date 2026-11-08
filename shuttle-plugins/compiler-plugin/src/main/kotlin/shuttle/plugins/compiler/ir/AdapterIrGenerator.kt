package shuttle.plugins.compiler.ir

import org.jetbrains.kotlin.ir.expressions.impl.IrGetValueImpl
import org.jetbrains.kotlin.ir.expressions.IrGetValue
import org.jetbrains.kotlin.ir.visitors.IrElementTransformerVoid
import org.jetbrains.kotlin.ir.util.deepCopyWithSymbols
import org.jetbrains.kotlin.backend.common.extensions.DeclarationFinder
import org.jetbrains.kotlin.backend.common.extensions.IrPluginContext
import org.jetbrains.kotlin.backend.common.lower.DeclarationIrBuilder
import org.jetbrains.kotlin.ir.IrElement
import org.jetbrains.kotlin.ir.builders.IrBuilderWithScope
import org.jetbrains.kotlin.ir.builders.irBlockBody
import org.jetbrains.kotlin.ir.builders.irCall
import org.jetbrains.kotlin.ir.builders.irCallConstructor
import org.jetbrains.kotlin.ir.builders.irDelegatingConstructorCall
import org.jetbrains.kotlin.ir.builders.irExprBody
import org.jetbrains.kotlin.ir.builders.irGet
import org.jetbrains.kotlin.ir.builders.irGetObject
import org.jetbrains.kotlin.ir.builders.irGetObjectValue
import org.jetbrains.kotlin.ir.builders.irReturn
import org.jetbrains.kotlin.ir.builders.irString
import org.jetbrains.kotlin.ir.declarations.IrClass
import org.jetbrains.kotlin.ir.declarations.IrConstructor
import org.jetbrains.kotlin.ir.declarations.IrDeclaration
import org.jetbrains.kotlin.ir.declarations.IrFile
import org.jetbrains.kotlin.ir.declarations.IrProperty
import org.jetbrains.kotlin.ir.declarations.IrSimpleFunction
import org.jetbrains.kotlin.ir.declarations.IrValueParameter
import org.jetbrains.kotlin.ir.expressions.IrCall
import org.jetbrains.kotlin.ir.expressions.IrExpression
import org.jetbrains.kotlin.ir.expressions.impl.IrPropertyReferenceImpl
import org.jetbrains.kotlin.ir.symbols.IrTypeParameterSymbol
import org.jetbrains.kotlin.ir.types.IrSimpleType
import org.jetbrains.kotlin.ir.types.IrType
import org.jetbrains.kotlin.ir.types.classOrFail
import org.jetbrains.kotlin.ir.types.classOrNull
import org.jetbrains.kotlin.ir.types.makeNotNull
import org.jetbrains.kotlin.ir.types.makeNullable
import org.jetbrains.kotlin.ir.types.isMarkedNullable
import org.jetbrains.kotlin.ir.types.typeOrFail
import org.jetbrains.kotlin.ir.types.typeOrNull
import org.jetbrains.kotlin.ir.types.typeWith
import org.jetbrains.kotlin.ir.util.classId
import org.jetbrains.kotlin.ir.util.companionObject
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
import org.jetbrains.kotlin.ir.visitors.IrVisitorVoid
import org.jetbrains.kotlin.ir.visitors.acceptChildrenVoid
import org.jetbrains.kotlin.name.CallableId
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.name.StandardClassIds
import org.jetbrains.kotlin.util.OperatorNameConventions
import shuttle.plugins.compiler.Kotlinx
import shuttle.plugins.compiler.Shuttle
import shuttle.plugins.compiler.fir.adapter.AdapterDeclarationExtension
import shuttle.plugins.compiler.fir.adapter.KotlinBuiltins

internal class AdapterIrGenerator(private val pluginContext: IrPluginContext) : IrVisitorVoid() {

    private val irBuiltIns = pluginContext.irBuiltIns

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

    // Adapter functions of companion objects.
    override fun visitSimpleFunction(declaration: IrSimpleFunction) {
        if (!declaration.isGenerated || declaration.body != null) {
            return
        }

        val model = declaration.parentAsClass.parentAsClass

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

        val receiver =
            declaration.parameters.single { it.kind == ExtensionReceiver }

        val finder = pluginContext.finderForSource(declaration.file)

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

            if (parameter.type.isComposite) {
                val composite = composite(parameter.type, finder)

                return@irConstruct irResolvedCall(
                    receiver = importer,
                    name = Name.identifier("import$COMPOSITE"),
                    type = parameter.type,
                    arguments = listOf(
                        irPropertyReference(model, property),
                        composite.mapper,
                        composite.transfer
                    )
                )
            }

            // A defaulted field travels nullable, absent when a program leaves it out.
            val modelType = property.getter!!.returnType
            val defaulted = parameter.type.isOptional && !modelType.isMarkedNullable()
            val fieldType = if (defaulted) modelType.makeNullable() else modelType

            if (parameter.type.isOptionalModel) {
                return@irConstruct optional(
                    importer = importer,
                    model = model,
                    property = property,
                    type = parameter.type,
                    fieldType = fieldType,
                    field = ModelField(twin.classOrFail.owner, parameter.name),
                    finder = finder
                )
            }

            irResolvedCall(
                receiver = importer,
                name = importName(fieldType),
                type = parameter.type,
                arguments = listOf(irPropertyReference(model, property, fieldType)) + when {
                    parameter.type.isMap -> {
                        mapAdapters(parameter.type, modelType, reference, finder)
                    }

                    parameter.type.isStream -> {
                        listOf(elementAdapter(parameter.type, modelType, reference, finder))
                    }

                    else -> listOfNotNull(parameter.type.adapter(deep = true))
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

        if (inner.isCollection && export) {
            return irCollectionExportAdapter(inner, field.modelType, field.reference, finder)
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

        if (!inner.isComposite) {
            return type.adapter(deep = true)!!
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

    // StreamAdapter.flow(BuiltinAdapters.Int), from the adapter of the elements: iterable for a
    // list or a set, array for an array, collector for a collector. A program twin takes
    // ReferenceStreamAdapter, but for a collector, whose elements always have an export adapter.
    private fun IrBuilderWithScope.irStreamAdapter(
        stream: IrType,
        modelType: IrType,
        reference: Boolean,
        finder: DeclarationFinder
    ): IrExpression {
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
    // set or an array. An array is built from its list with { it.toTypedArray() }.
    private fun IrBuilderWithScope.irCollectionExportAdapter(
        collection: IrType,
        modelType: IrType,
        reference: Boolean,
        finder: DeclarationFinder
    ): IrExpression {
        val adapterId = when (collection.classOrFail.owner.classId) {
            Shuttle.Reference.set -> Shuttle.Reference.SetExportAdapter.classId
            Shuttle.Reference.array -> Shuttle.Reference.ArrayExportAdapter.classId
            else -> Shuttle.Reference.ListExportAdapter.classId
        }

        val adapter = finder.findClass(adapterId)!!.owner
        val element = modelType.makeNotNull().typeArgument
        val arguments = listOf(element, collection.typeArgument)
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
                this.arguments[1] = toArray(element, finder)
            }
        }
    }

    // { list -> list.toTypedArray() }
    private fun IrBuilderWithScope.toArray(
        element: IrType,
        finder: DeclarationFinder
    ): IrExpression {
        val list = Name.identifier("list") to irBuiltIns.listClass.typeWith(element)
        val array = irBuiltIns.arrayClass.typeWith(element)
        val parent = scope.getLocalDeclarationParent()

        return irLambda(pluginContext, parent, listOf(list), array, suspend = false) { (elements) ->
            +irReturn(irTypedArray(irGet(elements), element, finder))
        }
    }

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
        val modelElement = modelType.makeNotNull().typeArgument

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
        !element.isCollection -> {
            element.adapter(deep = true) ?: builtinAdapter(modelElement, reference, finder)
        }

        export -> irCollectionExportAdapter(element, modelElement, reference, finder)
        else -> irStreamAdapter(element, modelElement, reference, finder)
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
        if (type.isOptional) {
            return kotlinType(type.typeArgument, finder).makeNullable()
        }

        if (type.isComposite) {
            return (type as IrSimpleType).arguments.first().typeOrFail
        }

        if (type.isResource) {
            return finder.findClass(Shuttle.Resource.handle)!!.typeWith(type.typeArgument)
        }

        val builtin = Shuttle.Reference.builtins.indexOf(type.classOrFail.owner.classId)

        if (builtin >= 0) {
            return finder.findClass(KotlinBuiltins[builtin])!!.owner.defaultType
        }

        return type.classOrFail.owner.parentAsClass.defaultType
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

                parameter.type.isOptionalModel -> optionalAdapter(parameter.type, origin, finder)
                parameter.type.isOptional -> nullableBuiltinAdapter(parameter.type, finder)
                else -> null
            }

            val field = if (adapter == null) {
                Shuttle.Adapter.Twin.field
            } else {
                Shuttle.Adapter.Twin.optionalField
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

            if (program && parameter.type.isOptional) {
                optionalField(argument, parameter.type, ModelField(twin, parameter.name), finder)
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
            optionalAdapter(type, field, finder)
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

            val adapter = if (optional) {
                val field = ModelField(twin, property.name)
                optionalAdapter(property.type, field, finder, export = false)
            } else {
                property.type.adapter(deep = false)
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

            val field = ModelField(twinClass, parameter.name)

            val adapters = when {
                parameter.type.isComposite -> listOf(composite(parameter.type, finder).transfer)
                parameter.type.isOptionalModel -> {
                    listOf(optionalAdapter(parameter.type, field, finder, export = true))
                }

                parameter.type.isMap -> mapAdapters(
                    map = parameter.type,
                    modelType = field.modelType,
                    reference = field.reference,
                    finder = finder,
                    export = true
                )

                parameter.type.isCollection -> listOf(
                    elementAdapter(
                        stream = parameter.type,
                        modelType = field.modelType,
                        reference = field.reference,
                        finder = finder,
                        export = true
                    )
                )

                else -> listOfNotNull(parameter.type.adapter(deep = false))
            }

            irResolvedCall(
                receiver = exporter,
                name = Name.identifier("export${parameter.type.leaf() ?: MODEL}"),
                type = parameter.type,
                arguments = listOf(irPropertyReference(twinClass, property, parameter.type)) +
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

        return irConstruct(model) { parameter ->
            val property = twin.properties.singleOrNull { it.name == parameter.name }
                ?: error("${model.name}.${parameter.name} has no transferable type")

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

                property.type.isCollection -> {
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

                else -> listOfNotNull(property.type.adapter(deep = false))
            }

            val value = irCall(property.getter!!.symbol).apply { arguments[0] = irGet(export) }

            // An array is converted as the list of its elements, then built.
            val array = property.type.classOrNull?.owner?.classId == Shuttle.Reference.array
            val element = (parameter.type as IrSimpleType).arguments.firstOrNull()?.typeOrFail

            val converted = irResolvedCall(
                receiver = converter,
                name = convertName(property.type),
                type = if (array) irBuiltIns.listClass.typeWith(element!!) else parameter.type,
                extension = value,
                arguments = adapters
            )

            if (array) irTypedArray(converted, element!!, finder) else converted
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
            Shuttle.Resource.handle -> RESOURCE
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

        CollectionLeaves[classId]?.let { return it }

        if (classId == Shuttle.Reference.map) {
            return "Map"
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
        get() = getter!!.returnType

    private val IrType.typeArgument: IrType
        get() = (this as IrSimpleType).arguments.single().typeOrFail

    // The companion of the model whose twin this type holds, if any.
    // A deep lookup also searches the elements of flows and flow collectors.
    private fun IrType.adapter(deep: Boolean): IrExpression? {
        val element = if (deep) generateSequence(this) { it.innerType }.last() else this
        val twin = element.classOrNull?.owner ?: return null

        if (twin.name !in twinNames) {
            return null
        }

        val companion = (twin.parent as? IrClass)?.companionObject() ?: return null

        return DeclarationIrBuilder(pluginContext, companion.symbol)
            .irGetObjectValue(companion.defaultType, companion.symbol)
    }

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

            val held = setOf(COMPOSITE, RESOURCE) + CollectionLeaves.values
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

    private val IrType.isResource: Boolean
        get() = classOrNull?.owner?.classId == Shuttle.Reference.resource

    private val IrType.isComposite: Boolean
        get() = classOrNull?.owner?.classId == Shuttle.Reference.composite

    // From CompositeReference<Type, Mapper>.
    private fun IrBuilderWithScope.composite(type: IrType, finder: DeclarationFinder): IrComposite {
        val mapper = (type as IrSimpleType).arguments[1].typeOrFail.classOrFail.owner
        return irComposite(mapper, finder)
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

        // The leaf of each collection reference, which names its adapter functions.
        val CollectionLeaves = mapOf(
            Shuttle.Reference.list to "List",
            Shuttle.Reference.set to "Set",
            Shuttle.Reference.array to "Array"
        )
    }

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

        return irCallConstructor(constructor.symbol, emptyList()).apply {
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
        type = irBuiltIns.kProperty1Class.typeWith(owner.defaultType, valueType),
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
}

// A field of a twin. Its model tells what a nullable stream field holds: a flow, a list, a set,
// an array or a collector, and whether a program twin holds it, whose elements are references.
private class ModelField(private val twin: IrClass, private val name: Name) {

    val modelType: IrType
        get() = twin.parentAsClass.properties.single { it.name == name }.getter!!.returnType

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
