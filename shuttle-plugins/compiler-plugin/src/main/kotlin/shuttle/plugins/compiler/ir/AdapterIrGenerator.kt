package shuttle.plugins.compiler.ir

import org.jetbrains.kotlin.backend.common.extensions.DeclarationFinder
import org.jetbrains.kotlin.backend.common.extensions.IrPluginContext
import org.jetbrains.kotlin.backend.common.lower.DeclarationIrBuilder
import org.jetbrains.kotlin.ir.IrElement
import org.jetbrains.kotlin.ir.builders.IrBuilderWithScope
import org.jetbrains.kotlin.ir.builders.irAs
import org.jetbrains.kotlin.ir.builders.irBlockBody
import org.jetbrains.kotlin.ir.builders.irCall
import org.jetbrains.kotlin.ir.builders.irCallConstructor
import org.jetbrains.kotlin.ir.builders.irDelegatingConstructorCall
import org.jetbrains.kotlin.ir.builders.irExprBody
import org.jetbrains.kotlin.ir.builders.irGet
import org.jetbrains.kotlin.ir.builders.irGetObjectValue
import org.jetbrains.kotlin.ir.builders.irReturn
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
import org.jetbrains.kotlin.ir.types.classifierOrNull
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
import shuttle.plugins.compiler.fir.adapter.KotlinCollections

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
                +irReturn(construct(declaration))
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

            if (parameter.type.isOptionalModel) {
                return@irConstruct optional(importer, model, property, parameter.type, finder)
            }

            irResolvedCall(
                receiver = importer,
                name = importName(property.getter!!.returnType),
                type = parameter.type,
                arguments = listOfNotNull(
                    irPropertyReference(model, property),
                    parameter.type.adapter(deep = true)
                        ?: streamAdapter(property.getter!!.returnType, reference, finder)
                )
            )
        }
    }

    // importOptionalModel(Model::field, adapter)
    // A program imports a nullable composite as a primitive, its reference type at runtime.
    private fun IrBuilderWithScope.optional(
        importer: IrValueParameter,
        model: IrClass,
        property: IrProperty,
        type: IrType,
        finder: DeclarationFinder
    ): IrExpression {
        val inner = type.typeArgument
        val composite = inner.isComposite

        val imported = if (composite) {
            val (value, mapper) = (inner as IrSimpleType).arguments.map { it.typeOrFail }
            val primitive = finder.findClass(Shuttle.Primitive.composite)!!.typeWith(value, mapper)
            type.classOrFail.typeWith(primitive)
        } else {
            type
        }

        val call = irResolvedCall(
            receiver = importer,
            name = Name.identifier("import$OPTIONAL_MODEL"),
            type = imported,
            arguments = listOf(irPropertyReference(model, property), optionalAdapter(type, finder))
        )

        return if (imported == type) call else irAs(call, type)
    }

    // The adapter of what a nullable model holds: a model's companion, or a composite adapter.
    private fun IrBuilderWithScope.optionalAdapter(
        type: IrType,
        finder: DeclarationFinder
    ): IrExpression {
        val inner = type.typeArgument

        if (!inner.isComposite) {
            return type.adapter(deep = true)!!
        }

        val (value, mapper) = (inner as IrSimpleType).arguments.map { it.typeOrFail }
        return irCompositeAdapter(value, mapper.classOrFail.owner, finder)
    }

    // Twin(field, nested, ...) from the parameters of the companion invoke.
    private fun IrBuilderWithScope.construct(invoke: IrSimpleFunction): IrExpression =
        irConstruct(invoke.returnType.classOrFail.owner) { parameter ->
            val argument = invoke.parameters.single {
                it.kind == Regular && it.name == parameter.name
            }

            irGet(argument)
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
                optionalAdapter(property.type, finder)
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

            val adapter = when {
                parameter.type.isComposite -> composite(parameter.type, finder).transfer
                parameter.type.isOptionalModel -> optionalAdapter(parameter.type, finder)
                else -> parameter.type.adapter(deep = false)
            }

            val call = irResolvedCall(
                receiver = exporter,
                name = Name.identifier("export${parameter.type.leaf() ?: MODEL}"),
                type = parameter.type,
                arguments = listOfNotNull(irPropertyReference(twinClass, property), adapter)
            )

            // A program transfer holds references, which the exporter returns as primitives.
            val declared = call.symbol.owner.returnType.classifierOrNull

            if (declared is IrTypeParameterSymbol || declared == parameter.type.classifierOrNull) {
                call
            } else {
                irAs(call, parameter.type)
            }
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

                property.type.isOptionalModel -> listOf(optionalAdapter(property.type, finder))
                else -> listOfNotNull(property.type.adapter(deep = false))
            }

            irResolvedCall(
                receiver = converter,
                name = convertName(property.type),
                type = parameter.type,
                extension = irCall(property.getter!!.symbol).apply { arguments[0] = irGet(export) },
                arguments = adapters
            )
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
            StandardClassIds.List, StandardClassIds.Set -> "Iterable"
            StandardClassIds.Array -> "Array"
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

    // Int for IntPrimitive or IntReference, OptionalInt for their optionals, null for a model.
    private fun IrType.leaf(): String? {
        val classId = classOrNull?.owner?.classId ?: return null
        val optionals = setOf(Shuttle.Primitive.optional, Shuttle.Client.Dsl.Reference.optional)

        if (classId in optionals) {
            return innerType?.leaf()?.let { "Optional$it" }
        }

        val resources = setOf(Shuttle.Primitive.resource, Shuttle.Client.Dsl.Reference.resource)

        if (classId in resources) {
            return RESOURCE
        }

        if (isComposite) {
            return COMPOSITE
        }

        if (isOptionalModel) {
            return OPTIONAL_MODEL
        }

        val index = Shuttle.Primitive.builtins.indexOf(classId)
            .takeIf { it >= 0 }
            ?: Shuttle.Client.Dsl.Reference.builtins.indexOf(classId).takeIf { it >= 0 }
            ?: return null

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

    private val IrType.isOptionalModel: Boolean
        get() {
            val optionals = setOf(
                Shuttle.Primitive.optionalModel,
                Shuttle.Client.Dsl.Reference.optionalModel
            )

            return classOrNull?.owner?.classId in optionals
        }

    private val IrType.isComposite: Boolean
        get() {
            val composites = setOf(
                Shuttle.Primitive.composite,
                Shuttle.Client.Dsl.Reference.composite
            )

            return classOrNull?.owner?.classId in composites
        }

    // From CompositePrimitive<Type, Mapper>.
    private fun IrBuilderWithScope.composite(type: IrType, finder: DeclarationFinder): IrComposite {
        val mapper = (type as IrSimpleType).arguments[1].typeOrFail.classOrFail.owner
        return irComposite(mapper, finder)
    }

    // The adapter of builtin stream elements.
    // BuiltinAdapters.Int or BuiltinAdapters.NullableInt for functions.
    // Int.adapter or Int.adapter.nullable for programs.
    private fun IrBuilderWithScope.streamAdapter(
        type: IrType,
        reference: Boolean,
        finder: DeclarationFinder
    ): IrExpression? {
        if (type.classOrNull?.owner?.classId !in streams) {
            return null
        }

        val element = type.innerType!!
        val builtin = element.classOrFail.owner
        val nullable = element.isMarkedNullable()

        if (!reference) {
            val adapters = finder.findClass(Shuttle.Primitive.BuiltinAdapters.classId)!!.owner
            val name = if (nullable) "Nullable${builtin.name}" else builtin.name.asString()

            return irCall(adapters.getPropertyGetter(name)!!).apply {
                arguments[0] = irGetObjectValue(adapters.defaultType, adapters.symbol)
            }
        }

        val adapter = referenceAdapter(builtin, finder)

        if (!nullable) {
            return adapter
        }

        val referenceAdapterId = Shuttle.Client.Primitive.ReferenceBuiltinAdapter.classId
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
        val property = CallableId(Shuttle.Client.Primitive.fqn, Name.identifier(name))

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

    // Imported with the adapter of their elements, collections as flows.
    private val streams = setOf(
        Kotlinx.Coroutines.Flow.flow,
        Kotlinx.Coroutines.Flow.flowCollector
    ) + KotlinCollections

    private companion object {

        const val MODEL = "Model"
        const val RESOURCE = "Resource"
        const val COMPOSITE = "Composite"
        const val OPTIONAL_MODEL = "OptionalModel"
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

    private fun IrBuilderWithScope.irPropertyReference(
        owner: IrClass,
        property: IrProperty
    ): IrExpression = IrPropertyReferenceImpl(
        startOffset = startOffset,
        endOffset = endOffset,
        type = irBuiltIns.kProperty1Class.typeWith(owner.defaultType, property.type),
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
