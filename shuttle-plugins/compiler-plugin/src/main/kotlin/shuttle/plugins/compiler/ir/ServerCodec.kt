package shuttle.plugins.compiler.ir

import org.jetbrains.kotlin.backend.common.extensions.DeclarationFinder
import org.jetbrains.kotlin.backend.common.extensions.IrPluginContext
import org.jetbrains.kotlin.ir.builders.IrBlockBuilder
import org.jetbrains.kotlin.ir.builders.IrBuilderWithScope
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
import org.jetbrains.kotlin.ir.util.defaultType
import org.jetbrains.kotlin.ir.util.functions
import org.jetbrains.kotlin.ir.util.getPropertyGetter
import org.jetbrains.kotlin.ir.util.isFakeOverride
import org.jetbrains.kotlin.ir.util.primaryConstructor
import org.jetbrains.kotlin.name.Name
import shuttle.plugins.compiler.Kotlinx
import shuttle.plugins.compiler.Shuttle
import shuttle.plugins.compiler.fir.adapter.KotlinBuiltins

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

    private val functionArgumentReader =
        finder.findClass(Shuttle.Server.Adapter.functionArgumentReader)!!.owner
    private val resultWriter = finder.findClass(Shuttle.Server.Adapter.resultWriter)!!.owner

    private val functionResultWriter =
        finder.findClass(Shuttle.Server.Adapter.functionResultWriter)!!.owner
    private val streams = setOf(Kotlinx.Coroutines.Flow.flow, Kotlinx.Coroutines.Flow.flowCollector)

    // reader.readInt(), or Model(reader.readInt(), Nested(reader.readNullableString()))
    fun IrBuilderWithScope.read(type: IrType, reader: IrValueDeclaration): IrExpression {
        val owner = type.classOrFail.owner

        if (owner.classId in KotlinBuiltins) {
            return irCall(argumentReader.function("read", type)).apply {
                arguments[0] = irGet(reader)
            }
        }

        if (owner.classId in streams) {
            return stream(type, reader)
        }

        if (owner.classId == Shuttle.Resource.handle) {
            return resource(type, reader)
        }

        if (type.isMarkedNullable()) {
            return irBlock(resultType = type) {
                val build = optional(type, reader)
                +build()
            }
        }

        composites[owner]?.let { mapper ->
            val transfer = read(mapper.mapperTransfer.defaultType, reader)
            return mapped(mapper, "unmap", transfer)
        }

        val constructor = owner.primaryConstructor!!

        return irCallConstructor(constructor.symbol, emptyList()).apply {
            constructor.parameters.forEachIndexed { index, parameter ->
                arguments[index] = read(parameter.type, reader)
            }
        }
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
        reader: IrValueDeclaration
    ): () -> IrExpression {
        val owner = type.classOrFail.owner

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

        val unsupported = owner.classId in streams || owner.classId == Shuttle.Resource.handle

        if (unsupported) {
            error("Unsupported type in a nullable model: ${owner.classId}")
        }

        val booleanType = pluginContext.irBuiltIns.booleanType.makeNullable()
        val presence = if (type.isMarkedNullable()) irTemporary(read(booleanType, reader)) else null
        val constructor = owner.primaryConstructor!!
        val fields = constructor.parameters.map { optional(it.type, reader) }

        return {
            val model = irCallConstructor(constructor.symbol, emptyList()).apply {
                fields.forEachIndexed { index, field -> arguments[index] = field() }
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

    // reader.readResource(Concrete::class), for a handle the client passed.
    private fun IrBuilderWithScope.resource(
        type: IrType,
        reader: IrValueDeclaration
    ): IrExpression {
        val marker = (type as IrSimpleType).arguments.single().typeOrNull!!
        val resource = bindings.getValue(marker.classOrFail.owner)
        val function = functionArgumentReader.function(Name.identifier("readResource"))

        return irCall(function, resource.defaultType, 1).apply {
            typeArguments[0] = resource.defaultType
            arguments[0] = irGet(reader)
            arguments[1] = irKClass(pluginContext, resource)
        }
    }

    // reader.readFlow { elements -> Element(elements.readInt(), ...) }
    // reader.readFlowCollector { value, results -> results.writeInt(value.field) ... }
    private fun IrBuilderWithScope.stream(type: IrType, reader: IrValueDeclaration): IrExpression {
        val element = (type as IrSimpleType).arguments.single().typeOrNull!!
        val flow = type.classOrFail.owner.classId == Kotlinx.Coroutines.Flow.flow
        val name = if (flow) "readFlow" else "readFlowCollector"
        val function = functionArgumentReader.functions.single { it.name.asString() == name }
        val parent = scope.getLocalDeclarationParent()
        val unit = pluginContext.irBuiltIns.unitType

        val conversion = if (flow) {
            val parameters = listOf(Name.identifier("elements") to argumentReader.defaultType)

            irLambda(pluginContext, parent, parameters, element, suspend = false) { (elements) ->
                +irReturn(read(element, elements))
            }
        } else {
            val parameters = listOf(
                Name.identifier("value") to element,
                Name.identifier("results") to resultWriter.defaultType
            )

            irLambda(pluginContext, parent, parameters, unit, suspend = false) { (value, results) ->
                +write(irGet(value), element, results)
            }
        }

        return irCall(function.symbol, type, 1).apply {
            typeArguments[0] = element
            arguments[0] = irGet(reader)
            arguments[1] = conversion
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
