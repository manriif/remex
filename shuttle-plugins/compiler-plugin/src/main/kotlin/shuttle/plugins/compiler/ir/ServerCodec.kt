package shuttle.plugins.compiler.ir

import org.jetbrains.kotlin.backend.common.extensions.DeclarationFinder
import org.jetbrains.kotlin.backend.common.extensions.IrPluginContext
import org.jetbrains.kotlin.ir.builders.IrBlockBuilder
import org.jetbrains.kotlin.ir.builders.IrBuilderWithScope
import org.jetbrains.kotlin.ir.builders.IrStatementsBuilder
import org.jetbrains.kotlin.ir.builders.irBlock
import org.jetbrains.kotlin.ir.builders.irCall
import org.jetbrains.kotlin.ir.builders.irCallConstructor
import org.jetbrains.kotlin.ir.builders.irGet
import org.jetbrains.kotlin.ir.builders.irGetObjectValue
import org.jetbrains.kotlin.ir.builders.irIfNull
import org.jetbrains.kotlin.ir.builders.irImplicitCast
import org.jetbrains.kotlin.ir.builders.irNull
import org.jetbrains.kotlin.ir.builders.irReturn
import org.jetbrains.kotlin.ir.builders.irTemporary
import org.jetbrains.kotlin.ir.builders.irTrue
import org.jetbrains.kotlin.ir.declarations.IrClass
import org.jetbrains.kotlin.ir.declarations.IrValueParameter
import org.jetbrains.kotlin.ir.declarations.IrValueDeclaration
import org.jetbrains.kotlin.ir.expressions.IrExpression
import org.jetbrains.kotlin.ir.symbols.IrSimpleFunctionSymbol
import org.jetbrains.kotlin.ir.types.IrSimpleType
import org.jetbrains.kotlin.ir.types.IrType
import org.jetbrains.kotlin.ir.types.classOrFail
import org.jetbrains.kotlin.ir.types.isMarkedNullable
import org.jetbrains.kotlin.ir.types.makeNotNull
import org.jetbrains.kotlin.ir.types.makeNullable
import org.jetbrains.kotlin.ir.types.typeOrNull
import org.jetbrains.kotlin.ir.util.classId
import org.jetbrains.kotlin.ir.util.companionObject
import org.jetbrains.kotlin.ir.util.defaultType
import org.jetbrains.kotlin.ir.util.functions
import org.jetbrains.kotlin.ir.util.getPropertyGetter
import org.jetbrains.kotlin.ir.util.hasAnnotation
import org.jetbrains.kotlin.ir.util.isFakeOverride
import org.jetbrains.kotlin.ir.util.primaryConstructor
import org.jetbrains.kotlin.name.Name
import shuttle.plugins.compiler.Kotlinx
import shuttle.plugins.compiler.Shuttle
import shuttle.plugins.compiler.fir.adapter.KotlinBuiltins
import org.jetbrains.kotlin.ir.declarations.IrParameterKind.ExtensionReceiver
import org.jetbrains.kotlin.ir.symbols.IrClassSymbol
import org.jetbrains.kotlin.ir.types.classOrNull
import org.jetbrains.kotlin.ir.types.typeWith
import org.jetbrains.kotlin.name.CallableId
import org.jetbrains.kotlin.name.StandardClassIds
import shuttle.plugins.compiler.fir.adapter.KotlinCollections

// Reads and writes the leaves of a function value on the server, inline.
// A model's leaves follow its primary constructor, the order the client adapters use.
// A composite, given by type with its mapper object, crosses as its transfer.
// A resource handle stands for the concrete type its marker is bound to.
internal class ServerCodec(
    private val pluginContext: IrPluginContext,
    private val finder: DeclarationFinder,
    private val composites: Map<IrClass, IrClass>,
    private val bindings: Map<IrClass, IrClass>
) {

    private val argumentReader = finder.findClass(Shuttle.Server.Adapter.argumentReader)!!.owner

    private val resourceArgumentReader =
        finder.findClass(Shuttle.Server.Adapter.resourceArgumentReader)!!.owner

    private val functionArgumentReader =
        finder.findClass(Shuttle.Server.Adapter.functionArgumentReader)!!.owner
    private val resultWriter = finder.findClass(Shuttle.Server.Adapter.resultWriter)!!.owner

    private val functionResultWriter =
        finder.findClass(Shuttle.Server.Adapter.functionResultWriter)!!.owner
    private val streams = setOf(Kotlinx.Coroutines.Flow.flow, Kotlinx.Coroutines.Flow.flowCollector)
    private val flowClass = finder.findClass(Kotlinx.Coroutines.Flow.flow)!!

    // reader.readInt(), or Model(reader.readInt(), Nested(reader.readNullableString()))
    // A handle is the resource itself when unwrapped, as a parameter of the server function,
    // and a handle of the server anywhere else, like in a nested model.
    fun IrBuilderWithScope.read(
        type: IrType,
        reader: IrValueDeclaration,
        unwrapped: Boolean = false
    ): IrExpression {
        val owner = type.classOrFail.owner

        if (owner.classId in KotlinBuiltins) {
            return irCall(argumentReader.function("read", type)).apply {
                arguments[0] = irGet(reader)
            }
        }

        val nullable = type.isMarkedNullable()

        if (owner.classId in streams && !nullable) {
            return stream(type, reader)
        }

        if (owner.classId in KotlinCollections && !nullable) {
            return collection(readCollection(type, reader), type)
        }

        if (owner.classId == StandardClassIds.Map && !nullable) {
            return readMap(type, reader)
        }

        if (owner.classId == Shuttle.Resource.handle && !type.isMarkedNullable()) {
            return if (unwrapped) resource(type, reader) else handle(type, resource(type, reader))
        }

        if (nullable) {
            val handle = owner.classId == Shuttle.Resource.handle
            val resultType = if (unwrapped && handle) unwrappedType(type).makeNullable() else type

            return irBlock(resultType = resultType) {
                val build = optional(type, reader, unwrapped)
                +build()
            }
        }

        composites[owner]?.let { mapper ->
            val transfer = read(mapper.mapperTransfer.defaultType, reader)
            return mapped(mapper, "unmap", transfer)
        }

        val constructor = owner.primaryConstructor!!

        if (owner.fieldKinds().all { it == Regular }) {
            return irCallConstructor(constructor.symbol, emptyList()).apply {
                constructor.parameters.forEachIndexed { index, parameter ->
                    arguments[index] = read(parameter.type, reader)
                }
            }
        }

        return irBlock(resultType = type) {
            val fields = arguments(owner, reader)

            +irCallConstructor(constructor.symbol, emptyList()).apply {
                fields.forEachIndexed { index, field -> arguments[index] = field }
            }
        }
    }

    // The constructor arguments of a model, read in order.
    // A left out defaulted field of a function input takes the default its model's companion
    // computes from the fields before it, like a Kotlin call leaving that argument out.
    fun IrStatementsBuilder<*>.arguments(
        owner: IrClass,
        reader: IrValueDeclaration,
        unwrapped: Boolean = false
    ): List<IrExpression> {
        val parameters = owner.primaryConstructor!!.parameters
        val kinds = owner.fieldKinds()

        if (kinds.all { it == Regular }) {
            return parameters.map { read(it.type, reader, unwrapped) }
        }

        val fields = parameters.mapIndexed { index, parameter ->
            kinds[index].read(parameter.type) { read(it, reader, unwrapped) }
        }

        return resolve(owner, fields).map(::irGet)
    }

    // Reads the leaves of a field: the presence of a defaulted nullable one, then its value.
    private fun <T> FieldKind.read(type: IrType, read: (IrType) -> T): Pair<T?, T> {
        val booleanType = pluginContext.irBuiltIns.booleanType.makeNullable()

        return when (this) {
            Regular -> null to read(type)
            Defaulted -> null to read(type.makeNullable())
            DefaultedNullable -> read(booleanType) to read(type)
        }
    }

    // The fields in order, each left out defaulted one resolved from those before it.
    // A defaulted nullable field is left out when its presence is null, its value may be null.
    private fun IrStatementsBuilder<*>.resolve(
        owner: IrClass,
        fields: List<Pair<IrExpression?, IrExpression>>
    ): List<IrValueDeclaration> {
        val parameters = owner.primaryConstructor!!.parameters
        val kinds = owner.fieldKinds()
        val resolved = mutableListOf<IrValueDeclaration>()

        parameters.forEachIndexed { index, parameter ->
            val (read, value) = fields[index]
            val presence = read?.let { irTemporary(it) }
            val field = irTemporary(value)

            if (kinds[index] == Regular) {
                resolved += field
                return@forEachIndexed
            }

            val default = defaultOf(owner, parameter, resolved.map(::irGet))

            val resolution = if (presence != null) {
                irIfNull(parameter.type, irGet(presence), default, irGet(field))
            } else {
                irIfNull(parameter.type, irGet(field), default, notNullValue(field))
            }

            resolved += irTemporary(resolution)
        }

        return resolved
    }

    // Model.fieldDefault(earlier fields)
    private fun IrBuilderWithScope.defaultOf(
        owner: IrClass,
        field: IrValueParameter,
        earlier: List<IrExpression>
    ): IrExpression {
        val companion = owner.companionObject()!!
        val name = Shuttle.Adapter.defaultName(field.name)
        val function = companion.functions.single { it.name == name }

        return irCall(function.symbol).apply {
            arguments[0] = irGetObjectValue(companion.defaultType, companion.symbol)
            earlier.forEachIndexed { index, value -> arguments[index + 1] = value }
        }
    }

    // How each field travels. Only the fields of a function input may be left out.
    private fun IrClass.fieldKinds(): List<FieldKind> {
        val parameters = primaryConstructor!!.parameters
        val input = hasAnnotation(Shuttle.Annotation.FunctionInput.classId.asSingleFqName())

        return parameters.map { kind(it, input) }
    }

    private fun kind(parameter: IrValueParameter, input: Boolean): FieldKind = when {
        !input || parameter.defaultValue == null -> Regular
        parameter.type.isMarkedNullable() -> DefaultedNullable
        else -> Defaulted
    }

    // writer.writeInt(value), or one write per leaf of the model
    // A nullable model writes its presence, then every leaf nullable, below it included.
    fun IrBuilderWithScope.write(
        value: IrExpression,
        type: IrType,
        writer: IrValueDeclaration,
        nullable: Boolean = false
    ): IrExpression {
        val owner = type.classOrFail.owner

        if (owner.classId == Shuttle.Resource.handle) {
            return handle(value, type, writer, nullable)
        }

        if (owner.classId == StandardClassIds.Map) {
            return writeMap(value, type, writer)
        }

        // A nullable collection writes its presence first, like a nullable model.
        if (owner.classId in KotlinCollections) {
            if (!type.isMarkedNullable()) {
                return writeCollection(value, type, writer, nullable)
            }

            return irBlock {
                val collection = irTemporary(value)
                val booleanType = pluginContext.irBuiltIns.booleanType

                +write(present(collection), booleanType, writer, nullable = true)
                +writeCollection(irGet(collection), type, writer, nullable = true)
            }
        }

        if (owner.classId in KotlinBuiltins) {
            val leafType = if (nullable) type.makeNullable() else type

            return irCall(resultWriter.function("write", leafType)).apply {
                arguments[0] = irGet(writer)
                arguments[1] = value
            }
        }

        composites[owner]?.let { mapper ->
            if (!type.isMarkedNullable()) {
                return composite(mapper, value, writer, nullable)
            }

            // A nullable composite writes its presence first, like a nullable model.
            return irBlock {
                val composite = irTemporary(value)
                val booleanType = pluginContext.irBuiltIns.booleanType

                +write(present(composite), booleanType, writer, nullable = true)
                +composite(mapper, irGet(composite), writer, nullable = true)
            }
        }

        return irBlock {
            val model = irTemporary(value)
            val optional = nullable || type.isMarkedNullable()

            if (type.isMarkedNullable()) {
                val booleanType = pluginContext.irBuiltIns.booleanType
                +write(present(model), booleanType, writer, nullable = true)
            }

            owner.primaryConstructor!!.parameters.forEach { parameter ->
                val property = property(owner, parameter.name, model, optional)
                +write(property, parameter.type, writer, optional)
            }
        }
    }

    // writer.writeResource(resource(handle)), the server now owns the resource.
    // A nullable handle writes its presence first, like a nullable model.
    private fun IrBuilderWithScope.handle(
        value: IrExpression,
        type: IrType,
        writer: IrValueDeclaration,
        nullable: Boolean
    ): IrExpression {
        if (!nullable && !type.isMarkedNullable()) {
            return writeResource(resourceOf(value, type), writer)
        }

        return irBlock {
            val handle = irTemporary(value)
            val booleanType = pluginContext.irBuiltIns.booleanType

            if (type.isMarkedNullable()) {
                +write(present(handle), booleanType, writer, nullable = true)
            }

            val resource = irIfNull(
                type = unwrappedType(type).makeNullable(),
                subject = irGet(handle),
                thenPart = irNull(),
                elsePart = resourceOf(notNullValue(handle), type)
            )

            val function = functionResultWriter.function(Name.identifier("writeNullableResource"))

            +irCall(function).apply {
                arguments[0] = irGet(writer)
                arguments[1] = resource
            }
        }
    }

    // Mapper.map(value) written as its transfer, or null below an absent model.
    private fun IrBuilderWithScope.composite(
        mapper: IrClass,
        value: IrExpression,
        writer: IrValueDeclaration,
        nullable: Boolean
    ): IrExpression {
        val transferType = mapper.mapperTransfer.defaultType

        if (!nullable) {
            return write(mapped(mapper, "map", value), transferType, writer)
        }

        return irBlock {
            val composite = irTemporary(value)

            val transfer = irIfNull(
                type = transferType.makeNullable(),
                subject = irGet(composite),
                thenPart = irNull(),
                elsePart = mapped(mapper, "map", notNullValue(composite))
            )

            +write(transfer, transferType, writer, nullable = true)
        }
    }

    // model.field, or model?.field below a nullable model
    private fun IrBuilderWithScope.property(
        owner: IrClass,
        name: Name,
        model: IrValueDeclaration,
        optional: Boolean
    ): IrExpression {
        val getter = owner.getPropertyGetter(name.asString())!!

        if (!optional) {
            return irCall(getter).apply { arguments[0] = irGet(model) }
        }

        val property = irCall(getter).apply { arguments[0] = notNullValue(model) }

        return irIfNull(
            type = property.type.makeNullable(),
            subject = irGet(model),
            thenPart = irNull(),
            elsePart = property
        )
    }

    // true when the model is present, null otherwise
    private fun IrBuilderWithScope.present(model: IrValueDeclaration): IrExpression = irIfNull(
        type = pluginContext.irBuiltIns.booleanType.makeNullable(),
        subject = irGet(model),
        thenPart = irNull(),
        elsePart = irTrue()
    )

    // The value of a temporary checked against null just before.
    private fun IrBuilderWithScope.notNullValue(value: IrValueDeclaration): IrExpression =
        irImplicitCast(irGet(value), value.type.makeNotNull())

    // Reads the leaves of a nullable model or composite into temporaries, every leaf nullable.
    // The returned function builds the value from them, null when the presence is null.
    private fun IrBlockBuilder.optional(
        type: IrType,
        reader: IrValueDeclaration,
        unwrapped: Boolean = false
    ): () -> IrExpression {
        val owner = type.classOrFail.owner

        // A nullable handle reads its presence first, like a nullable model.
        if (owner.classId == Shuttle.Resource.handle) {
            val booleanType = pluginContext.irBuiltIns.booleanType.makeNullable()
            val nullable = type.isMarkedNullable()
            val presence = if (nullable) irTemporary(read(booleanType, reader)) else null
            val leaf = irTemporary(nullableResource(type, reader))

            return {
                val resource = notNull(irGet(leaf), unwrappedType(type))
                val value = if (unwrapped) resource else handle(type.makeNotNull(), resource)
                val resultType = if (unwrapped) unwrappedType(type).makeNullable() else type

                presence?.let { irIfNull(resultType, irGet(it), irNull(), value) } ?: value
            }
        }

        if (owner.classId in KotlinBuiltins) {
            val leaf = irTemporary(read(type.makeNullable(), reader))
            return { if (type.isMarkedNullable()) irGet(leaf) else notNull(irGet(leaf), type) }
        }

        // A nullable composite reads its presence first, like a nullable model.
        composites[owner]?.let { mapper ->
            val booleanType = pluginContext.irBuiltIns.booleanType.makeNullable()
            val nullable = type.isMarkedNullable()
            val presence = if (nullable) irTemporary(read(booleanType, reader)) else null
            val transfer = optional(mapper.mapperTransfer.defaultType, reader)

            return {
                val value = mapped(mapper, "unmap", transfer())
                presence?.let { irIfNull(type, irGet(it), irNull(), value) } ?: value
            }
        }

        // A collection comes whole, a stream is read without opening it.
        // A nullable one reads its presence first, like a nullable model.
        if (owner.classId in streams || owner.classId in KotlinCollections) {
            val booleanType = pluginContext.irBuiltIns.booleanType.makeNullable()
            val nullable = type.isMarkedNullable()
            val presence = if (nullable) irTemporary(read(booleanType, reader)) else null
            val valueType = type.makeNotNull()

            val leaf = if (owner.classId in streams) {
                irTemporary(stream(valueType, reader, nullable = true))
            } else {
                irTemporary(readCollection(valueType, reader, nullable = true))
            }

            return {
                val value = notNull(irGet(leaf), leaf.type)
                val read = if (owner.classId in streams) value else collection(value, valueType)

                presence?.let { irIfNull(type, irGet(it), irNull(), read) } ?: read
            }
        }

        val booleanType = pluginContext.irBuiltIns.booleanType.makeNullable()
        val presence = if (type.isMarkedNullable()) irTemporary(read(booleanType, reader)) else null
        val constructor = owner.primaryConstructor!!
        val kinds = owner.fieldKinds()

        val fields = constructor.parameters.mapIndexed { index, parameter ->
            kinds[index].read(parameter.type) { optional(it, reader) }
        }

        return {
            val model = if (kinds.all { it == Regular }) {
                irCallConstructor(constructor.symbol, emptyList()).apply {
                    fields.forEachIndexed { index, (_, field) -> arguments[index] = field() }
                }
            } else {
                irBlock(resultType = type.makeNotNull()) {
                    val values = fields.map { (presence, value) -> presence?.invoke() to value() }
                    val resolved = resolve(owner, values)

                    +irCallConstructor(constructor.symbol, emptyList()).apply {
                        resolved.forEachIndexed { index, field -> arguments[index] = irGet(field) }
                    }
                }
            }

            presence?.let { irIfNull(type, irGet(it), irNull(), model) } ?: model
        }
    }

    // value!!
    private fun IrBuilderWithScope.notNull(value: IrExpression, type: IrType): IrExpression {
        val notNullType = type.makeNotNull()

        return irCall(pluginContext.irBuiltIns.checkNotNullSymbol, notNullType, 1).apply {
            typeArguments[0] = notNullType
            arguments[0] = value
        }
    }

    // writer.writeResource(value), the server now owns the resource.
    fun IrBuilderWithScope.writeResource(
        value: IrExpression,
        writer: IrValueDeclaration
    ): IrExpression {
        val function = functionResultWriter.function(Name.identifier("writeResource"))

        return irCall(function).apply {
            arguments[0] = irGet(writer)
            arguments[1] = value
        }
    }

    // resourceHandle<Marker>(resource), the handle a model holds on the server.
    private fun IrBuilderWithScope.handle(type: IrType, resource: IrExpression): IrExpression {
        val function = finder.findFunctions(Shuttle.Server.Adapter.resourceHandle).single()
        val marker = (type as IrSimpleType).arguments.single().typeOrNull!!

        return irCall(function, type, 1).apply {
            typeArguments[0] = marker
            arguments[0] = resource
        }
    }

    // resource(handle, Concrete::class), the resource of a handle a model holds on the server.
    private fun IrBuilderWithScope.resourceOf(handle: IrExpression, type: IrType): IrExpression {
        val function = finder.findFunctions(Shuttle.Server.Adapter.resource).single()
        val marker = (type as IrSimpleType).arguments.single().typeOrNull!!
        val resource = bindings.getValue(marker.classOrFail.owner)

        return irCall(function, resource.defaultType, 1).apply {
            typeArguments[0] = resource.defaultType
            arguments[0] = handle
            arguments[1] = irKClass(pluginContext, resource)
        }
    }

    // reader.readNullableResource(Concrete::class), for a handle that may be absent.
    private fun IrBuilderWithScope.nullableResource(
        type: IrType,
        reader: IrValueDeclaration
    ): IrExpression {
        val resource = unwrappedType(type).classOrFail.owner
        val function = resourceArgumentReader.function(Name.identifier("readNullableResource"))

        return irCall(function, resource.defaultType.makeNullable(), 1).apply {
            typeArguments[0] = resource.defaultType
            arguments[0] = irGet(reader)
            arguments[1] = irKClass(pluginContext, resource)
        }
    }

    // The concrete resource a handle stands for, non-null.
    private fun unwrappedType(type: IrType): IrType {
        val marker = (type as IrSimpleType).arguments.single().typeOrNull!!
        return bindings.getValue(marker.classOrFail.owner).defaultType
    }

    // reader.readResource(Concrete::class), for a handle the client passed.
    private fun IrBuilderWithScope.resource(
        type: IrType,
        reader: IrValueDeclaration
    ): IrExpression {
        val marker = (type as IrSimpleType).arguments.single().typeOrNull!!
        val resource = bindings.getValue(marker.classOrFail.owner)
        val function = resourceArgumentReader.function(Name.identifier("readResource"))

        return irCall(function, resource.defaultType, 1).apply {
            typeArguments[0] = resource.defaultType
            arguments[0] = irGet(reader)
            arguments[1] = irKClass(pluginContext, resource)
        }
    }

    // reader.readFlow { elements -> Element(elements.readInt(), ...) }
    // reader.readFlowCollector { value, results -> results.writeInt(value.field) ... }
    // A collection is read as a flow. A nullable read is null when the client gives no stream.
    private fun IrBuilderWithScope.stream(
        type: IrType,
        reader: IrValueDeclaration,
        nullable: Boolean = false
    ): IrExpression {
        val element = (type as IrSimpleType).arguments.single().typeOrNull!!
        val collector = type.classOrFail.owner.classId == Kotlinx.Coroutines.Flow.flowCollector
        val prefix = if (nullable) "readNullable" else "read"
        val name = if (collector) "${prefix}FlowCollector" else "${prefix}Flow"
        val function = functionArgumentReader.functions.single { it.name.asString() == name }
        val streamType = if (collector) type else flowClass.typeWith(element)
        val parent = scope.getLocalDeclarationParent()
        val unit = pluginContext.irBuiltIns.unitType

        val conversion = if (!collector) {
            val elementReader = Name.identifier("elements") to resourceArgumentReader.defaultType
            val parameters = listOf(elementReader)

            irLambda(pluginContext, parent, parameters, element, suspend = false) { (elements) ->
                +irReturn(read(element, elements))
            }
        } else {
            val parameters = listOf(
                Name.identifier("value") to element,
                Name.identifier("results") to functionResultWriter.defaultType
            )

            irLambda(pluginContext, parent, parameters, unit, suspend = false) { (value, results) ->
                +write(irGet(value), element, results)
            }
        }

        val resultType = if (nullable) streamType.makeNullable() else streamType

        return irCall(function.symbol, resultType, 1).apply {
            typeArguments[0] = element
            arguments[0] = irGet(reader)
            arguments[1] = conversion
        }
    }

    // reader.readList { elements -> Element(elements.readInt(), ...) }, or readSet. An array is
    // read as a list. A nullable read is null below an absent model.
    private fun IrBuilderWithScope.readCollection(
        type: IrType,
        reader: IrValueDeclaration,
        nullable: Boolean = false
    ): IrExpression {
        val element = (type as IrSimpleType).arguments.single().typeOrNull!!
        val kind = if (type.classOrFail.owner.classId == StandardClassIds.Set) "Set" else "List"
        val name = if (nullable) "readNullable$kind" else "read$kind"
        val function = resourceArgumentReader.functions.single { it.name.asString() == name }
        val elementReader = Name.identifier("elements") to resourceArgumentReader.defaultType
        val parent = scope.getLocalDeclarationParent()

        val parameters = listOf(elementReader)

        val conversion = irLambda(pluginContext, parent, parameters, element, suspend = false) {
            val (elements) = it
            +irReturn(read(element, elements))
        }

        val readType = function.returnType.classOrFail.typeWith(element)
        val resultType = if (nullable) readType.makeNullable() else readType

        return irCall(function.symbol, resultType, 1).apply {
            typeArguments[0] = element
            arguments[0] = irGet(reader)
            arguments[1] = conversion
        }
    }

    // The collection the model declares, from what readCollection read: an array from its list.
    private fun IrBuilderWithScope.collection(value: IrExpression, type: IrType): IrExpression {
        if (type.classOrFail.owner.classId != StandardClassIds.Array) {
            return value
        }

        val element = (type as IrSimpleType).arguments.single().typeOrNull!!
        return irTypedArray(value, element, finder)
    }

    // writer.writeList(value) { element, results -> results.writeInt(element.field) ... }, or
    // writeSet or writeArray. A list is kept, each element written when a program first reads it.
    private fun IrBuilderWithScope.writeCollection(
        value: IrExpression,
        type: IrType,
        writer: IrValueDeclaration,
        nullable: Boolean
    ): IrExpression {
        val element = (type as IrSimpleType).arguments.single().typeOrNull!!
        val kind = type.classOrFail.owner.name.asString()
        val name = if (nullable) "writeNullable$kind" else "write$kind"
        val function = functionResultWriter.functions.single { it.name.asString() == name }
        val parent = scope.getLocalDeclarationParent()

        val parameters = listOf(
            Name.identifier("value") to element,
            Name.identifier("results") to functionResultWriter.defaultType
        )

        val unit = pluginContext.irBuiltIns.unitType

        val conversion = irLambda(pluginContext, parent, parameters, unit, suspend = false) {
            val (item, results) = it
            +write(irGet(item), element, results)
        }

        return irCall(function.symbol, pluginContext.irBuiltIns.unitType, 1).apply {
            typeArguments[0] = element
            arguments[0] = irGet(writer)
            arguments[1] = value
            arguments[2] = conversion
        }
    }

    // reader.readMap({ entries -> entries.readString() }, { entries -> Value(...) })
    private fun IrBuilderWithScope.readMap(
        type: IrType,
        reader: IrValueDeclaration
    ): IrExpression {
        val (key, value) = (type as IrSimpleType).arguments.map { it.typeOrNull!! }
        val function = resourceArgumentReader.functions.single { it.name.asString() == "readMap" }
        val parent = scope.getLocalDeclarationParent()
        val entries = listOf(Name.identifier("entries") to resourceArgumentReader.defaultType)

        // Reads one part of the entry, the key then the value, from the same reader.
        val part = { partType: IrType ->
            irLambda(pluginContext, parent, entries, partType, suspend = false) {
                val (entryReader) = it
                +irReturn(read(partType, entryReader))
            }
        }

        return irCall(function.symbol, type, 2).apply {
            typeArguments[0] = key
            typeArguments[1] = value
            arguments[0] = irGet(reader)
            arguments[1] = part(key)
            arguments[2] = part(value)
        }
    }

    // writer.writeMap(map, { key, results -> ... }, { value, results -> ... })
    private fun IrBuilderWithScope.writeMap(
        map: IrExpression,
        type: IrType,
        writer: IrValueDeclaration
    ): IrExpression {
        val (key, value) = (type as IrSimpleType).arguments.map { it.typeOrNull!! }
        val function = functionResultWriter.functions.single { it.name.asString() == "writeMap" }
        val parent = scope.getLocalDeclarationParent()
        val unit = pluginContext.irBuiltIns.unitType

        // Writes one part of the entry, the key then the value, to the same writer.
        val part = { partType: IrType ->
            val parameters = listOf(
                Name.identifier("value") to partType,
                Name.identifier("results") to functionResultWriter.defaultType
            )

            irLambda(pluginContext, parent, parameters, unit, suspend = false) {
                val (item, results) = it
                +write(irGet(item), partType, results)
            }
        }

        return irCall(function.symbol, unit, 2).apply {
            typeArguments[0] = key
            typeArguments[1] = value
            arguments[0] = irGet(writer)
            arguments[1] = map
            arguments[2] = part(key)
            arguments[3] = part(value)
        }
    }

    private fun IrClass.function(name: Name): IrSimpleFunctionSymbol =
        functions.single { it.name == name }.symbol

    // Mapper.map(value) or Mapper.unmap(transfer)
    private fun IrBuilderWithScope.mapped(
        mapper: IrClass,
        name: String,
        value: IrExpression
    ): IrExpression {
        val function = mapper.functions.single { it.name.asString() == name && !it.isFakeOverride }

        return irCall(function.symbol).apply {
            arguments[0] = irGetObjectValue(mapper.defaultType, mapper.symbol)
            arguments[1] = value
        }
    }

    // readInt, readNullableInt, writeByteArray...
    private fun IrClass.function(prefix: String, type: IrType): IrSimpleFunctionSymbol {
        val nullable = if (type.isMarkedNullable()) "Nullable" else ""
        val name = Name.identifier("$prefix$nullable${type.classOrFail.owner.name}")

        return functions.single { it.name == name }.symbol
    }
}

// How a field travels. A defaulted field is null when left out. A defaulted nullable field may
// be null itself, so a presence before it is null when it is left out.
private enum class FieldKind { Regular, Defaulted, DefaultedNullable }
