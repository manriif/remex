package shuttle.compiler.ir

import org.jetbrains.kotlin.descriptors.DescriptorVisibilities
import org.jetbrains.kotlin.ir.builders.declarations.addValueParameter
import org.jetbrains.kotlin.ir.builders.declarations.buildFun
import org.jetbrains.kotlin.ir.builders.irUnit
import org.jetbrains.kotlin.ir.declarations.IrFile
import org.jetbrains.kotlin.ir.builders.irEqualsNull
import org.jetbrains.kotlin.ir.builders.irIs
import org.jetbrains.kotlin.ir.builders.irWhen
import org.jetbrains.kotlin.ir.builders.irBranch
import org.jetbrains.kotlin.ir.builders.irShort
import org.jetbrains.kotlin.ir.builders.irGetObject
import org.jetbrains.kotlin.descriptors.ClassKind
import org.jetbrains.kotlin.ir.types.classOrNull
import org.jetbrains.kotlin.ir.types.isUnit
import org.jetbrains.kotlin.ir.util.isFunction
import org.jetbrains.kotlin.ir.util.isSuspendFunction
import org.jetbrains.kotlin.backend.common.extensions.DeclarationFinder
import org.jetbrains.kotlin.backend.common.extensions.IrPluginContext
import org.jetbrains.kotlin.ir.builders.IrBlockBodyBuilder
import org.jetbrains.kotlin.ir.builders.IrBlockBuilder
import org.jetbrains.kotlin.ir.builders.IrBuilderWithScope
import org.jetbrains.kotlin.ir.builders.IrStatementsBuilder
import org.jetbrains.kotlin.ir.builders.irBlock
import org.jetbrains.kotlin.ir.builders.irCall
import org.jetbrains.kotlin.ir.builders.irCallConstructor
import org.jetbrains.kotlin.ir.builders.irElseBranch
import org.jetbrains.kotlin.ir.builders.irEquals
import org.jetbrains.kotlin.ir.builders.irGet
import org.jetbrains.kotlin.ir.builders.irGetObjectValue
import org.jetbrains.kotlin.ir.builders.irIfNull
import org.jetbrains.kotlin.ir.builders.irImplicitCast
import org.jetbrains.kotlin.ir.builders.irInt
import org.jetbrains.kotlin.ir.builders.irNull
import org.jetbrains.kotlin.ir.builders.irReturn
import org.jetbrains.kotlin.ir.builders.irString
import org.jetbrains.kotlin.ir.builders.irTemporary
import org.jetbrains.kotlin.ir.builders.irTrue
import org.jetbrains.kotlin.ir.declarations.IrClass
import org.jetbrains.kotlin.ir.declarations.IrDeclarationParent
import org.jetbrains.kotlin.ir.declarations.IrValueDeclaration
import org.jetbrains.kotlin.ir.declarations.IrValueParameter
import org.jetbrains.kotlin.ir.declarations.IrVariable
import org.jetbrains.kotlin.ir.expressions.IrExpression
import org.jetbrains.kotlin.ir.declarations.IrParameterKind
import org.jetbrains.kotlin.ir.declarations.IrSimpleFunction
import org.jetbrains.kotlin.ir.symbols.IrSimpleFunctionSymbol
import org.jetbrains.kotlin.ir.symbols.IrTypeParameterSymbol
import org.jetbrains.kotlin.ir.util.parentAsClass
import org.jetbrains.kotlin.ir.types.IrSimpleType
import org.jetbrains.kotlin.ir.types.typeOrFail
import org.jetbrains.kotlin.ir.types.IrType
import org.jetbrains.kotlin.ir.types.classFqName
import org.jetbrains.kotlin.ir.types.classOrFail
import org.jetbrains.kotlin.ir.types.classifierOrNull
import org.jetbrains.kotlin.ir.types.isMarkedNullable
import org.jetbrains.kotlin.ir.types.makeNotNull
import org.jetbrains.kotlin.ir.types.makeNullable
import org.jetbrains.kotlin.ir.types.typeOrNull
import org.jetbrains.kotlin.ir.types.typeWith
import org.jetbrains.kotlin.ir.util.classId
import org.jetbrains.kotlin.ir.util.companionObject
import org.jetbrains.kotlin.ir.util.defaultType
import org.jetbrains.kotlin.ir.util.functions
import org.jetbrains.kotlin.ir.util.getPropertyGetter
import org.jetbrains.kotlin.ir.util.hasAnnotation
import org.jetbrains.kotlin.ir.util.primaryConstructor
import org.jetbrains.kotlin.ir.util.substitute
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.name.CallableId
import org.jetbrains.kotlin.name.StandardClassIds
import shuttle.compiler.KotlinBuiltins
import shuttle.compiler.KotlinCollections
import shuttle.compiler.KotlinPrimitiveArrays
import shuttle.compiler.KotlinTuples
import shuttle.compiler.Kotlinx
import shuttle.compiler.Shuttle

// Reads and writes the leaves of a function value on the server, inline.
// A model's leaves follow its primary constructor, the order the client adapters use.
// A composite, given by type with its mapper object, crosses as its transfer.
// A resource handle stands for the concrete type its marker is bound to.
// A sealed value is read and written by a function of the file per sealed class, so a recursive
// hierarchy calls it again instead of expanding forever.
internal class ServerCodec(
    private val pluginContext: IrPluginContext,
    private val finder: DeclarationFinder,
    private val composites: Map<IrClass, IrClass>,
    private val bindings: Map<IrClass, IrClass>,
    private val file: IrFile,
    private val prefix: String
) {

    private val sealedReaders = mutableMapOf<Pair<IrClass, Boolean>, IrSimpleFunction>()
    private val sealedWriters = mutableMapOf<IrClass, IrSimpleFunction>()

    // The models being read or written, and the functions of those met again below themselves.
    private val recursions = mutableSetOf<Recursion>()
    private val recursiveFunctions = mutableMapOf<Recursion, IrSimpleFunction>()

    private val argumentReader = finder.findClass(Shuttle.Server.Adapter.argumentReader)!!.owner

    private val resourceArgumentReader =
        finder.findClass(Shuttle.Server.Adapter.resourceArgumentReader)!!.owner

    private val functionArgumentReader =
        finder.findClass(Shuttle.Server.Adapter.functionArgumentReader)!!.owner

    private val callArgumentReader =
        finder.findClass(Shuttle.Server.Adapter.callArgumentReader)!!.owner

    private val serviceLambdaCall =
        finder.findClass(Shuttle.Server.Adapter.serviceLambdaCall)!!.owner
    private val resultWriter = finder.findClass(Shuttle.Server.Adapter.resultWriter)!!.owner

    private val functionResultWriter =
        finder.findClass(Shuttle.Server.Adapter.functionResultWriter)!!.owner
    private val streams = setOf(Kotlinx.Coroutines.Flow.flow, Kotlinx.Coroutines.Flow.flowCollector)
    private val flowClass = finder.findClass(Kotlinx.Coroutines.Flow.flow)!!

    // reader.readInt(), or Model(reader.readInt(), Nested(reader.readNullableString()))
    // A handle is the resource itself when unwrapped, as a parameter of the server function or in
    // the collections, maps, pairs, triples and flows it takes, and a handle of the server in a
    // model.
    fun IrBuilderWithScope.read(
        type: IrType,
        reader: IrValueDeclaration,
        unwrapped: Boolean = false
    ): IrExpression {
        if (type.isGeneric) {
            return readGeneric(type, reader)
        }

        val owner = type.classOrFail.owner

        if (owner.classId in KotlinBuiltins) {
            return irCall(argumentReader.function("read", type)).apply {
                arguments[0] = irGet(reader)
            }
        }

        val nullable = type.isMarkedNullable()

        if (owner.isSealedModel) {
            return irCall(sealedReader(owner, nullable)).apply { arguments[0] = irGet(reader) }
        }

        // A function type is a callback of the client, called back like a lambda.
        if (type.isLambda) {
            return readPresentLambda(type, reader, callback = true)
        }

        // An object model is the object itself.
        if (owner.kind == ClassKind.OBJECT) {
            return irGetObject(owner.symbol)
        }

        if (owner.classId in streams && !nullable) {
            return stream(type, reader, unwrapped = unwrapped)
        }

        if (owner.classId in KotlinCollections && !nullable) {
            return collection(readCollection(type, reader, unwrapped = unwrapped), type, unwrapped)
        }

        if (owner.classId == StandardClassIds.Map && !nullable) {
            return readMap(type, reader, unwrapped = unwrapped)
        }

        if (owner.classId in HandleTypes && !type.isMarkedNullable()) {
            return if (unwrapped) resource(type, reader) else handle(type, resource(type, reader))
        }

        if (nullable) {
            val resultType = if (unwrapped) bound(type) else type

            return irBlock(resultType = resultType) {
                val build = optional(type, reader, unwrapped)
                +build()
            }
        }

        composites.mapperOf(owner, finder)?.let { mapper ->
            val transfer = read(mapper.mapperTransfer.defaultType, reader)
            return unmapped(mapper, owner.defaultType, transfer)
        }

        return readModelRecursive(type, reader, unwrapped)
    }

    // A model read in place, or by a function of its own when met again below itself.
    private fun IrBuilderWithScope.readModelRecursive(
        type: IrType,
        reader: IrValueDeclaration,
        unwrapped: Boolean
    ): IrExpression {
        val recursion = Recursion(Access.Read, type, reader.type, unwrapped)

        return guarded(
            recursion = recursion,
            inPlace = { readModel(type, reader, unwrapped) },
            call = {
                val function = recursiveFunction(recursion, type, listOf(reader.type)) { (input) ->
                    +irReturn(readModel(type, input, unwrapped))
                }

                irCall(function.symbol).apply { arguments[0] = irGet(reader) }
            }
        )
    }

    // Model(fields), its fields read in order.
    private fun IrBuilderWithScope.readModel(
        type: IrType,
        reader: IrValueDeclaration,
        unwrapped: Boolean
    ): IrExpression {
        val owner = type.classOrFail.owner
        val constructor = owner.primaryConstructor!!

        // A pair or a triple holds its parts like the value it is part of.
        val tuple = unwrapped && owner.classId in KotlinTuples

        if (owner.fieldKinds().all { it == Regular }) {
            val typeArguments = typeArguments(owner, type).map { if (tuple) bound(it) else it }

            return irCallConstructor(constructor.symbol, typeArguments).apply {
                fieldTypes(owner, type).forEachIndexed { index, fieldType ->
                    val argument = nullableArgument(owner, type, index)

                    arguments[index] = if (argument == null) {
                        read(fieldType, reader, unwrapped = tuple)
                    } else {
                        irBlock(resultType = argument.makeNullable()) {
                            +nullableArgument(argument, reader)()
                        }
                    }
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

    // The inputs of a function of the service body, read in order, a handle on top as its
    // object. A left out defaulted one takes the default its generated function computes from
    // the earlier inputs it names.
    fun IrStatementsBuilder<*>.declaredArguments(
        inputs: List<Pair<Name, IrType>>,
        defaults: Map<Name, IrSimpleFunction>,
        reader: IrValueDeclaration
    ): List<IrExpression> {
        val resolved = mutableMapOf<Name, IrValueDeclaration>()

        return inputs.map { (name, type) ->
            val default = defaults[name]

            val kind: FieldKind = when {
                default == null -> Regular
                type.isMarkedNullable() -> DefaultedNullable
                else -> Defaulted
            }

            val (read, value) = kind.read(type) { read(it, reader, unwrapped = true) }
            val presence = read?.let { irTemporary(it) }
            val field = irTemporary(value)

            val input = if (default == null) {
                field
            } else {
                val computed = defaultOf(default, resolved)

                val resolution = if (presence != null) {
                    irIfNull(type, irGet(presence), computed, irGet(field))
                } else {
                    irIfNull(type, irGet(field), computed, notNullValue(field))
                }

                irTemporary(resolution)
            }

            resolved[name] = input
            irGet(input)
        }
    }

    // Defaults.name3Parameter(earlier inputs), by the names of its parameters.
    private fun IrBuilderWithScope.defaultOf(
        function: IrSimpleFunction,
        inputs: Map<Name, IrValueDeclaration>
    ): IrExpression {
        val defaults = function.parentAsClass

        return irCall(function.symbol).apply {
            arguments[0] = irGetObjectValue(defaults.defaultType, defaults.symbol)

            function.parameters.filter { it.kind == IrParameterKind.Regular }.forEach {
                arguments[it.indexInParameters] = irGet(inputs.getValue(it.name))
            }
        }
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

    // The types of the fields of a model, those of a generic model given by its type arguments.
    // Those of a pair or a triple are its type arguments.
    private fun fieldTypes(owner: IrClass, type: IrType): List<IrType> {
        if (owner.classId in KotlinTuples) {
            return typeArguments(owner, type)
        }

        val substitution = owner.typeParameters.map { it.symbol }
            .zip(typeArguments(owner, type))
            .toMap()

        return owner.primaryConstructor!!.parameters.map { it.type.substitute(substitution) }
    }

    private fun typeArguments(owner: IrClass, type: IrType): List<IrType> =
        if (owner.classId in KotlinTuples || owner.typeParameters.isNotEmpty()) {
            (type as IrSimpleType).arguments.map { it.typeOrFail }
        } else {
            emptyList()
        }

    // The argument of a field typed by a nullable type parameter, like next: T?. Whatever the
    // argument, the field travels behind its own presence, then like the argument, every leaf
    // nullable, as the client knows only the adapter of the argument. Null for any other field.
    private fun nullableArgument(owner: IrClass, type: IrType, index: Int): IrType? {
        val declared = owner.primaryConstructor!!.parameters[index].type
        val parameter = declared.classifierOrNull as? IrTypeParameterSymbol ?: return null

        if (!declared.isMarkedNullable()) {
            return null
        }

        val position = owner.typeParameters.indexOfFirst { it.symbol == parameter }
        return typeArguments(owner, type)[position]
    }

    // Reads a field typed by a nullable type parameter into temporaries: its presence, then its
    // argument. The returned function builds its value, null when the presence is null.
    private fun IrBlockBuilder.nullableArgument(
        argument: IrType,
        reader: IrValueDeclaration
    ): () -> IrExpression {
        val booleanType = pluginContext.irBuiltIns.booleanType.makeNullable()
        val presence = irTemporary(read(booleanType, reader))
        val value = optional(argument, reader)

        return { irIfNull(argument.makeNullable(), irGet(presence), irNull(), value()) }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Generic
    ///////////////////////////////////////////////////////////////////////////

    // A value of a type parameter of a generic function, which the server holds as Any.
    private val IrType.isGeneric: Boolean
        get() = classOrNull == pluginContext.irBuiltIns.anyClass

    // reader.readGeneric(), the leaf as it came. A nullable one has its presence first, like a
    // field typed by a nullable type parameter.
    private fun IrBuilderWithScope.readGeneric(
        type: IrType,
        reader: IrValueDeclaration
    ): IrExpression {
        val function = resourceArgumentReader.functions.single { it.name == ReadGeneric }

        fun generic() = irCall(function.symbol, type).apply { arguments[0] = irGet(reader) }

        if (!type.isMarkedNullable()) {
            return generic()
        }

        return irBlock(resultType = type) {
            val booleanType = pluginContext.irBuiltIns.booleanType.makeNullable()
            val presence = irTemporary(read(booleanType, reader))
            val value = irTemporary(generic())

            +irIfNull(type, irGet(presence), irNull(), irGet(value))
        }
    }

    // writer.writeGeneric(value), after its presence for a nullable one.
    private fun IrBuilderWithScope.writeGeneric(
        value: IrExpression,
        type: IrType,
        writer: IrValueDeclaration
    ): IrExpression {
        val function = functionResultWriter.functions.single { it.name == WriteGeneric }

        fun generic(value: IrExpression) = irCall(function.symbol).apply {
            arguments[0] = irGet(writer)
            arguments[1] = value
        }

        if (!type.isMarkedNullable()) {
            return generic(value)
        }

        return irBlock {
            val held = irTemporary(value)
            val booleanType = pluginContext.irBuiltIns.booleanType.makeNullable()
            val present = irIfNull(booleanType, irGet(held), irNull(), irTrue())

            +write(present, booleanType, writer)
            +generic(irGet(held))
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
    // A handle is written from the resource itself when unwrapped, like a read.
    fun IrBuilderWithScope.write(
        value: IrExpression,
        type: IrType,
        writer: IrValueDeclaration,
        nullable: Boolean = false,
        unwrapped: Boolean = false
    ): IrExpression {
        if (type.isGeneric) {
            return writeGeneric(value, type, writer)
        }

        val owner = type.classOrFail.owner

        if (owner.classId in HandleTypes) {
            return handle(value, type, writer, nullable, unwrapped)
        }

        if (owner.isSealedModel) {
            return irCall(sealedWriter(owner)).apply {
                arguments[0] = value
                arguments[1] = irGet(writer)
            }
        }

        // A nullable map writes its presence first, like a nullable model.
        if (owner.classId == StandardClassIds.Map) {
            if (!type.isMarkedNullable()) {
                return writeMap(value, type, writer, nullable, unwrapped)
            }

            return presentFirst(value, writer) { map ->
                writeMap(map, type.makeNotNull(), writer, nullable = true, unwrapped)
            }
        }

        // A nullable collection writes its presence first, like a nullable model.
        if (owner.classId in KotlinCollections) {
            if (!type.isMarkedNullable()) {
                return writeCollection(value, type, writer, nullable, unwrapped)
            }

            return presentFirst(value, writer) { collection ->
                writeCollection(collection, type, writer, nullable = true, unwrapped)
            }
        }

        if (owner.classId in KotlinBuiltins) {
            val leafType = if (nullable) type.makeNullable() else type

            return irCall(resultWriter.function("write", leafType)).apply {
                arguments[0] = irGet(writer)
                arguments[1] = value
            }
        }

        composites.mapperOf(owner, finder)?.let { mapper ->
            if (!type.isMarkedNullable()) {
                return composite(mapper, value, writer, nullable)
            }

            // A nullable composite writes its presence first, like a nullable model.
            return presentFirst(value, writer) { held ->
                composite(mapper, held, writer, nullable = true)
            }
        }

        return writeModelRecursive(value, type, writer, nullable, unwrapped)
    }

    // The presence of a nullable value, then the value as the write gives it.
    private fun IrBuilderWithScope.presentFirst(
        value: IrExpression,
        writer: IrValueDeclaration,
        writeValue: IrBlockBuilder.(IrExpression) -> IrExpression
    ): IrExpression = irBlock {
        val held = irTemporary(value)
        val booleanType = pluginContext.irBuiltIns.booleanType

        +write(present(held), booleanType, writer, nullable = true)
        +writeValue(irGet(held))
    }

    // A model written in place, or by a function of its own when met again below itself.
    private fun IrBuilderWithScope.writeModelRecursive(
        value: IrExpression,
        type: IrType,
        writer: IrValueDeclaration,
        nullable: Boolean,
        unwrapped: Boolean
    ): IrExpression {
        val access = if (nullable) Access.WriteNullable else Access.Write
        val recursion = Recursion(access, type, writer.type, unwrapped)
        val valueType = if (nullable) type.makeNullable() else type
        val unit = pluginContext.irBuiltIns.unitType

        return guarded(
            recursion = recursion,
            inPlace = { writeModel(value, type, writer, nullable, unwrapped) },
            call = {
                val parameters = listOf(valueType, writer.type)

                val function = recursiveFunction(recursion, unit, parameters) { (input, output) ->
                    +writeModel(irGet(input), type, output, nullable, unwrapped)
                }

                irCall(function.symbol).apply {
                    arguments[0] = value
                    arguments[1] = irGet(writer)
                }
            }
        )
    }

    // The presence of a nullable model, then its fields in order.
    private fun IrBuilderWithScope.writeModel(
        value: IrExpression,
        type: IrType,
        writer: IrValueDeclaration,
        nullable: Boolean,
        unwrapped: Boolean
    ): IrExpression {
        val owner = type.classOrFail.owner

        return irBlock {
            val model = irTemporary(value)
            val optional = nullable || type.isMarkedNullable()

            if (type.isMarkedNullable()) {
                val booleanType = pluginContext.irBuiltIns.booleanType
                +write(present(model), booleanType, writer, nullable = true)
            }

            val fieldTypes = fieldTypes(owner, type)
            val tuple = unwrapped && owner.classId in KotlinTuples

            owner.primaryConstructor!!.parameters.forEachIndexed { index, parameter ->
                val fieldType = fieldTypes[index]
                val propertyType = if (tuple) bound(fieldType) else fieldType
                val property = property(owner, parameter.name, propertyType, model, optional)
                val argument = nullableArgument(owner, type, index)

                if (argument == null) {
                    +write(property, fieldType, writer, optional, unwrapped = tuple)
                } else {
                    val field = irTemporary(property)
                    val booleanType = pluginContext.irBuiltIns.booleanType

                    +write(present(field), booleanType, writer, nullable = true)
                    +write(irGet(field), argument, writer, nullable = true)
                }
            }
        }
    }

    // writer.writeResource(resource(handle)), the server now owns the resource. Unwrapped, the
    // value is the resource itself. A nullable handle writes its presence first, like a nullable
    // model.
    private fun IrBuilderWithScope.handle(
        value: IrExpression,
        type: IrType,
        writer: IrValueDeclaration,
        nullable: Boolean,
        unwrapped: Boolean
    ): IrExpression {
        if (!nullable && !type.isMarkedNullable()) {
            return writeOwned(if (unwrapped) value else resourceOf(value, type), type, writer)
        }

        return irBlock {
            val handle = irTemporary(value)
            val booleanType = pluginContext.irBuiltIns.booleanType

            if (type.isMarkedNullable()) {
                +write(present(handle), booleanType, writer, nullable = true)
            }

            val resource = if (unwrapped) {
                irGet(handle)
            } else {
                irIfNull(
                    type = unwrappedType(type).makeNullable(),
                    subject = irGet(handle),
                    thenPart = irNull(),
                    elsePart = resourceOf(notNullValue(handle), type)
                )
            }

            val name = "writeNullable${kindOf(type).name}"
            val function = functionResultWriter.function(Name.identifier(name))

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
        val type = value.type.makeNotNull()

        if (!nullable) {
            return write(mapped(mapper, type, value), transferType, writer)
        }

        return irBlock {
            val composite = irTemporary(value)

            val transfer = irIfNull(
                type = transferType.makeNullable(),
                subject = irGet(composite),
                thenPart = irNull(),
                elsePart = mapped(mapper, type, notNullValue(composite))
            )

            +write(transfer, transferType, writer, nullable = true)
        }
    }

    // model.field, or model?.field below a nullable model
    private fun IrBuilderWithScope.property(
        owner: IrClass,
        name: Name,
        type: IrType,
        model: IrValueDeclaration,
        optional: Boolean
    ): IrExpression {
        val getter = owner.getPropertyGetter(name.asString())!!

        if (!optional) {
            return irCall(getter, type).apply { arguments[0] = irGet(model) }
        }

        val property = irCall(getter, type).apply { arguments[0] = notNullValue(model) }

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
        if (owner.classId in HandleTypes) {
            return optionalHandle(type, reader, unwrapped)
        }

        // A builtin or a sealed value is one leaf, null below an absent model.
        if (owner.classId in KotlinBuiltins || owner.isSealedModel) {
            val leaf = irTemporary(read(type.makeNullable(), reader))
            return { if (type.isMarkedNullable()) irGet(leaf) else notNull(irGet(leaf), type) }
        }

        // A nullable composite reads its presence first, like a nullable model.
        composites.mapperOf(owner, finder)?.let { mapper ->
            return optionalComposite(mapper, type, reader)
        }

        // A collection or a map comes whole, a stream is read without opening it.
        // A nullable one reads its presence first, like a nullable model.
        val whole = owner.classId in KotlinCollections || owner.classId == StandardClassIds.Map

        if (owner.classId in streams || whole) {
            return optionalWhole(type, reader, unwrapped)
        }

        return optionalModelRecursive(type, reader, unwrapped)
    }

    private fun IrBlockBuilder.optionalHandle(
        type: IrType,
        reader: IrValueDeclaration,
        unwrapped: Boolean
    ): () -> IrExpression {
        val presence = readPresence(type, reader)
        val leaf = irTemporary(nullableResource(type, reader))

        return {
            val resource = notNull(irGet(leaf), unwrappedType(type))
            val value = if (unwrapped) resource else handle(type.makeNotNull(), resource)
            val resultType = if (unwrapped) unwrappedType(type).makeNullable() else type

            orNull(presence, resultType, value)
        }
    }

    private fun IrBlockBuilder.optionalComposite(
        mapper: IrClass,
        type: IrType,
        reader: IrValueDeclaration
    ): () -> IrExpression {
        val presence = readPresence(type, reader)
        val transfer = optional(mapper.mapperTransfer.defaultType, reader)

        return {
            val value = unmapped(mapper, type.classOrFail.owner.defaultType, transfer())
            orNull(presence, type, value)
        }
    }

    private fun IrBlockBuilder.optionalWhole(
        type: IrType,
        reader: IrValueDeclaration,
        unwrapped: Boolean
    ): () -> IrExpression {
        val owner = type.classOrFail.owner
        val presence = readPresence(type, reader)
        val valueType = type.makeNotNull()

        val leaf = when (owner.classId) {
            in streams -> stream(valueType, reader, nullable = true, unwrapped = unwrapped)
            StandardClassIds.Map -> readMap(valueType, reader, nullable = true, unwrapped)
            else -> readCollection(valueType, reader, nullable = true, unwrapped)
        }.let { irTemporary(it) }

        val resultType = if (unwrapped) bound(type) else type

        return {
            val value = notNull(irGet(leaf), leaf.type)

            val read = if (owner.classId in streams) {
                value
            } else {
                collection(value, valueType, unwrapped)
            }

            orNull(presence, resultType, read)
        }
    }

    // A nullable model reads its own presence, so a function reads it whole when met again.
    private fun IrBlockBuilder.optionalModelRecursive(
        type: IrType,
        reader: IrValueDeclaration,
        unwrapped: Boolean
    ): () -> IrExpression {
        if (!type.isMarkedNullable()) {
            return optionalModel(type, reader, unwrapped)
        }

        val recursion = Recursion(Access.ReadOptional, type, reader.type, unwrapped)

        return guarded(
            recursion = recursion,
            inPlace = { optionalModel(type, reader, unwrapped) },
            call = {
                val function = recursiveFunction(recursion, type, listOf(reader.type)) { (input) ->
                    +irReturn(irBlock(resultType = type) {
                        +optionalModel(type, input, unwrapped)()
                    })
                }

                val read = irTemporary(irCall(function.symbol).apply {
                    arguments[0] = irGet(reader)
                })

                return@guarded { irGet(read) }
            }
        )
    }

    // The presence a nullable value reads first. A value never null has none.
    private fun IrBlockBuilder.readPresence(type: IrType, reader: IrValueDeclaration): IrVariable? {
        val booleanType = pluginContext.irBuiltIns.booleanType.makeNullable()
        return if (type.isMarkedNullable()) irTemporary(read(booleanType, reader)) else null
    }

    // The value, or null when its presence is null.
    private fun IrBuilderWithScope.orNull(
        presence: IrVariable?,
        type: IrType,
        value: IrExpression
    ): IrExpression = presence?.let { irIfNull(type, irGet(it), irNull(), value) } ?: value

    // Reads the leaves of a model into temporaries, its presence first when nullable.
    private fun IrBlockBuilder.optionalModel(
        type: IrType,
        reader: IrValueDeclaration,
        unwrapped: Boolean
    ): () -> IrExpression {
        val owner = type.classOrFail.owner
        val booleanType = pluginContext.irBuiltIns.booleanType.makeNullable()
        val presence = if (type.isMarkedNullable()) irTemporary(read(booleanType, reader)) else null
        val constructor = owner.primaryConstructor!!
        val kinds = owner.fieldKinds()

        // A pair or a triple holds its parts like the value it is part of.
        val tuple = unwrapped && owner.classId in KotlinTuples
        val resultType = if (tuple) bound(type) else type

        val fields = fieldTypes(owner, type).mapIndexed { index, fieldType ->
            val argument = nullableArgument(owner, type, index)

            if (argument == null) {
                kinds[index].read(fieldType) { optional(it, reader, unwrapped = tuple) }
            } else {
                null to nullableArgument(argument, reader)
            }
        }

        return {
            val model = if (kinds.all { it == Regular }) {
                val typeArguments = typeArguments(owner, type).map { if (tuple) bound(it) else it }

                irCallConstructor(constructor.symbol, typeArguments).apply {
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

            presence?.let { irIfNull(resultType, irGet(it), irNull(), model) } ?: model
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

    // What a server function returns, by its wire type. The function returns the object of a
    // handle, which the writer owns or keeps, behind a presence when nullable.
    fun IrBuilderWithScope.writeReturned(
        value: IrExpression,
        type: IrType,
        writer: IrValueDeclaration
    ): IrExpression = write(value, type, writer, unwrapped = true)

    // writer.writeResource(value), the server now owns the resource.
    fun IrBuilderWithScope.writeResource(
        value: IrExpression,
        writer: IrValueDeclaration
    ): IrExpression = write("writeResource", value, writer)

    // writer.writeHandle(value), the object stays on the server.
    fun IrBuilderWithScope.writeHandle(
        value: IrExpression,
        writer: IrValueDeclaration
    ): IrExpression = write("writeHandle", value, writer)

    // The object of a resource or of a server handle, written by the kind of the handle type.
    private fun IrBuilderWithScope.writeOwned(
        value: IrExpression,
        type: IrType,
        writer: IrValueDeclaration
    ): IrExpression = write("write${kindOf(type).name}", value, writer)

    private fun IrBuilderWithScope.write(
        name: String,
        value: IrExpression,
        writer: IrValueDeclaration
    ): IrExpression {
        val function = functionResultWriter.function(Name.identifier(name))

        return irCall(function).apply {
            arguments[0] = irGet(writer)
            arguments[1] = value
        }
    }

    // The reader and writer functions and the server helpers of a resource handle or of a server
    // handle, by the handle type.
    private class HandleKind(val name: String, val wrap: CallableId, val unwrap: CallableId)

    private fun kindOf(type: IrType): HandleKind = when (type.classOrFail.owner.classId) {
        Shuttle.Resource.handle -> ResourceKind
        else -> ServerHandleKind
    }

    private val ResourceKind = HandleKind(
        name = "Resource",
        wrap = Shuttle.Server.Adapter.resourceHandle,
        unwrap = Shuttle.Server.Adapter.resource
    )

    private val ServerHandleKind = HandleKind(
        name = "Handle",
        wrap = Shuttle.Server.Adapter.serverHandle,
        unwrap = Shuttle.Server.Adapter.handleValue
    )

    // resourceHandle<Marker>(resource), the handle a model holds on the server.
    private fun IrBuilderWithScope.handle(type: IrType, resource: IrExpression): IrExpression {
        val function = finder.findFunctions(kindOf(type).wrap).single()
        val marker = (type as IrSimpleType).arguments.single().typeOrNull!!

        return irCall(function, type, 1).apply {
            typeArguments[0] = marker
            arguments[0] = resource
        }
    }

    // resource(handle, Concrete::class), the resource of a handle a model holds on the server.
    private fun IrBuilderWithScope.resourceOf(handle: IrExpression, type: IrType): IrExpression {
        val function = finder.findFunctions(kindOf(type).unwrap).single()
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
        val name = "readNullable${kindOf(type).name}"
        val function = resourceArgumentReader.function(Name.identifier(name))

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
        val function = resourceArgumentReader.function(Name.identifier("read${kindOf(type).name}"))

        return irCall(function, resource.defaultType, 1).apply {
            typeArguments[0] = resource.defaultType
            arguments[0] = irGet(reader)
            arguments[1] = irKClass(pluginContext, resource)
        }
    }

    // reader.readNullableLambda { reader.readLambda(...) }, null when the program passes none.
    fun IrBuilderWithScope.readLambda(type: IrType, reader: IrValueDeclaration): IrExpression {
        if (!type.isMarkedNullable()) {
            return readPresentLambda(type, reader)
        }

        val present = type.makeNotNull()
        val lambdaType = serverLambda(present)
        val parent = scope.getLocalDeclarationParent()
        val function = callArgumentReader.functions.single {
            it.name.asString() == "readNullableLambda"
        }

        val read = irLambda(pluginContext, parent, emptyList(), lambdaType, suspend = false) {
            +irReturn(readPresentLambda(present, reader))
        }

        return irCall(function.symbol, lambdaType.makeNullable(), 1).apply {
            typeArguments[0] = lambdaType
            arguments[0] = irGet(reader)
            arguments[1] = read
        }
    }

    // The function type the server takes, like (Row) -> Unit, its markers bound.
    private fun serverLambda(type: IrType): IrType {
        val arguments = (type as IrSimpleType).arguments.map { bound(it.typeOrNull!!) }
        val arity = arguments.size - 1
        val builtIns = pluginContext.irBuiltIns
        val suspend = type.isSuspendFunction()
        val lambda = if (suspend) builtIns.suspendFunctionN(arity) else builtIns.functionN(arity)

        return lambda.typeWith(arguments)
    }

    // reader.readLambda("kotlin.Function2<...>") { call ->
    //     { a, b -> call.call({ results -> results.writeInt(a); ... }, { it.readBoolean() }) }
    // }
    // A lambda takes its values like the function returns its output, and gives its result like
    // the function takes an input. A marker on top is its bound type, like for a parameter. Built
    // here at its arity, so the reader needs none. The reader makes the function once per lambda
    // and type, so passing the same lambda again gives the same function.
    private fun IrBuilderWithScope.readPresentLambda(
        type: IrType,
        reader: IrValueDeclaration,
        callback: Boolean = false
    ): IrExpression {
        val arguments = (type as IrSimpleType).arguments.map { it.typeOrNull!! }
        val values = arguments.dropLast(1)
        val result = arguments.last()
        val resultType = bound(result)
        val suspend = type.isSuspendFunction()
        val lambdaType = serverLambda(type)
        val readName = if (callback) "readCallback" else "readLambda"
        val readLambda = callArgumentReader.functions.single { it.name.asString() == readName }

        val callName = if (suspend) "callSuspend" else "call"
        val call = serviceLambdaCall.functions.single { it.name.asString() == callName }

        val callParameter = Name.identifier("call") to serviceLambdaCall.defaultType
        val parent = scope.getLocalDeclarationParent()

        val function = irLambda(
            pluginContext = pluginContext,
            parent = parent,
            parameters = listOf(callParameter),
            returnType = lambdaType,
            suspend = false
        ) { (lambda) ->
            val outer = scope.getLocalDeclarationParent()

            val parameters = values.mapIndexed { index, value ->
                Name.identifier("value$index") to bound(value)
            }

            +irReturn(irLambda(pluginContext, outer, parameters, resultType, suspend) { given ->
                val inner = scope.getLocalDeclarationParent()
                val written = valuesWriter(inner, given, values)
                val readResult = resultReader(inner, result, resultType)

                +irReturn(
                    irCall(call.symbol, resultType, 1).apply {
                        typeArguments[0] = resultType
                        this.arguments[0] = irGet(lambda)
                        this.arguments[1] = written
                        this.arguments[2] = readResult
                    }
                )
            })
        }

        return irCall(readLambda.symbol, lambdaType, 1).apply {
            typeArguments[0] = lambdaType
            this.arguments[0] = irGet(reader)
            this.arguments[1] = irString(typeKey(lambdaType))
            this.arguments[2] = function
        }
    }

    // { results -> results.write(value0) ... }, the values a lambda gives through its call.
    private fun IrBuilderWithScope.valuesWriter(
        parent: IrDeclarationParent,
        given: List<IrValueParameter>,
        values: List<IrType>
    ): IrExpression {
        val unit = pluginContext.irBuiltIns.unitType
        val results = Name.identifier("results") to functionResultWriter.defaultType

        return irLambda(pluginContext, parent, listOf(results), unit, false) {
            val (writer) = it

            given.zip(values).forEach { (value, valueType) ->
                +writeReturned(irGet(value), valueType, writer)
            }
        }
    }

    // { arguments -> arguments.read() }, the result of a lambda read back from its call.
    private fun IrBuilderWithScope.resultReader(
        parent: IrDeclarationParent,
        result: IrType,
        resultType: IrType
    ): IrExpression {
        val arguments = Name.identifier("arguments") to functionArgumentReader.defaultType

        return irLambda(
            pluginContext = pluginContext,
            parent = parent,
            parameters = listOf(arguments),
            returnType = resultType,
            suspend = false
        ) {
            val (argumentReader) = it

            val value = if (result.isUnit()) {
                irUnit()
            } else {
                read(result, argumentReader, unwrapped = true)
            }

            +irReturn(value)
        }
    }

    // A function type by its classes, like kotlin.Function1<kotlin.Int?, kotlin.Unit>, its type
    // parameters bound. Two services name the same type alike, whatever their compiler.
    private fun typeKey(type: IrType): String {
        val arguments = (type as IrSimpleType).arguments.map { argument ->
            argument.typeOrNull?.let(::typeKey) ?: "*"
        }

        val nullable = if (type.isMarkedNullable()) "?" else ""
        val generic = if (arguments.isEmpty()) "" else arguments.joinToString(", ", "<", ">")

        return "${type.classFqName}$generic$nullable"
    }

    private fun bound(type: IrType): IrType = type.serverType(bindings)

    // reader.readFlow { elements -> Element(elements.readInt(), elements.readFlow { ... }) }
    // reader.readFlowCollector { value, results -> results.writeInt(value.field) ... }
    // A collection is read as a flow. A nullable read is null when the client gives no stream.
    private fun IrBuilderWithScope.stream(
        type: IrType,
        reader: IrValueDeclaration,
        nullable: Boolean = false,
        unwrapped: Boolean = false
    ): IrExpression {
        val element = (type as IrSimpleType).arguments.single().typeOrNull!!
        val elementType = if (unwrapped) bound(element) else element
        val owner = type.classOrFail
        val collector = owner.owner.classId == Kotlinx.Coroutines.Flow.flowCollector
        val prefix = if (nullable) "readNullable" else "read"
        val name = if (collector) "${prefix}FlowCollector" else "${prefix}Flow"
        val function = functionArgumentReader.functions.single { it.name.asString() == name }
        val streamType =
            if (collector) owner.typeWith(elementType) else flowClass.typeWith(elementType)
        val parent = scope.getLocalDeclarationParent()
        val unit = pluginContext.irBuiltIns.unitType

        // The element of a flow may hold flows, opened from it, so it reads like an input.
        val conversion = if (!collector) {
            val elementReader = Name.identifier("elements") to functionArgumentReader.defaultType
            val parameters = listOf(elementReader)

            irLambda(pluginContext, parent, parameters, elementType, false) { (elements) ->
                +irReturn(read(element, elements, unwrapped))
            }
        } else {
            val parameters = listOf(
                Name.identifier("value") to elementType,
                Name.identifier("results") to functionResultWriter.defaultType
            )

            irLambda(pluginContext, parent, parameters, unit, suspend = false) { (value, results) ->
                +write(irGet(value), element, results, unwrapped = unwrapped)
            }
        }

        val resultType = if (nullable) streamType.makeNullable() else streamType

        return irCall(function.symbol, resultType, 1).apply {
            typeArguments[0] = elementType
            arguments[0] = irGet(reader)
            arguments[1] = conversion
        }
    }

    // reader.readList { elements -> Element(elements.readInt(), ...) }, or readSet. An array is
    // read as a list. A nullable read is null below an absent model.
    private fun IrBuilderWithScope.readCollection(
        type: IrType,
        reader: IrValueDeclaration,
        nullable: Boolean = false,
        unwrapped: Boolean = false
    ): IrExpression {
        val element = elementOf(type)
        val elementType = if (unwrapped) bound(element) else element
        val kind = if (type.classOrFail.owner.classId == StandardClassIds.Set) "Set" else "List"
        val name = if (nullable) "readNullable$kind" else "read$kind"
        val function = resourceArgumentReader.functions.single { it.name.asString() == name }
        val elementReader = Name.identifier("elements") to resourceArgumentReader.defaultType
        val parent = scope.getLocalDeclarationParent()

        val parameters = listOf(elementReader)

        val conversion = irLambda(pluginContext, parent, parameters, elementType, false) {
            val (elements) = it
            +irReturn(read(element, elements, unwrapped))
        }

        val readType = function.returnType.classOrFail.typeWith(elementType)
        val resultType = if (nullable) readType.makeNullable() else readType

        return irCall(function.symbol, resultType, 1).apply {
            typeArguments[0] = elementType
            arguments[0] = irGet(reader)
            arguments[1] = conversion
        }
    }

    // The collection the model declares, from what readCollection read: an array from its list.
    // A primitive array, like an IntArray, is built by list.toIntArray().
    private fun IrBuilderWithScope.collection(
        value: IrExpression,
        type: IrType,
        unwrapped: Boolean = false
    ): IrExpression {
        val owner = type.classOrFail.owner

        if (owner.classId in KotlinPrimitiveArrays) {
            val collection = pluginContext.irBuiltIns.collectionClass
            val array = type.makeNotNull()

            return irCollectionsCall("to${owner.name}", value, collection, array, finder)
        }

        if (owner.classId != StandardClassIds.Array) {
            return value
        }

        val element = elementOf(type)
        return irTypedArray(value, if (unwrapped) bound(element) else element, finder)
    }

    // The element type of a collection: its type argument, or the builtin of a primitive array.
    private fun elementOf(type: IrType): IrType {
        val primitive = KotlinPrimitiveArrays[type.classOrFail.owner.classId]
            ?: return (type as IrSimpleType).arguments.single().typeOrNull!!

        return finder.findClass(primitive)!!.owner.defaultType
    }

    // writer.writeList(value) { element, results -> results.writeInt(element.field) ... }, or
    // writeSet or writeArray. A list is kept, each element written when a program first reads it.
    private fun IrBuilderWithScope.writeCollection(
        value: IrExpression,
        type: IrType,
        writer: IrValueDeclaration,
        nullable: Boolean,
        unwrapped: Boolean
    ): IrExpression {
        val element = elementOf(type)
        val elementType = if (unwrapped) bound(element) else element
        val owner = type.classOrFail.owner
        val primitive = owner.classId in KotlinPrimitiveArrays
        val kind = if (primitive) "Array" else owner.name.asString()
        val name = if (nullable) "writeNullable$kind" else "write$kind"
        val function = functionResultWriter.functions.single { it.name.asString() == name }
        val parent = scope.getLocalDeclarationParent()

        val parameters = listOf(
            Name.identifier("value") to elementType,
            Name.identifier("results") to functionResultWriter.defaultType
        )

        val unit = pluginContext.irBuiltIns.unitType

        val conversion = irLambda(pluginContext, parent, parameters, unit, suspend = false) {
            val (item, results) = it
            +write(irGet(item), element, results, unwrapped = unwrapped)
        }

        if (!primitive) {
            return irCall(function.symbol, pluginContext.irBuiltIns.unitType, 1).apply {
                typeArguments[0] = elementType
                arguments[0] = irGet(writer)
                arguments[1] = value
                arguments[2] = conversion
            }
        }

        // A primitive array is written as the typed array of its elements, null staying null.
        return irBlock {
            val array = irTemporary(value)
            val typed = pluginContext.irBuiltIns.arrayClass.typeWith(element)

            val elements = irIfNull(
                type = typed.makeNullable(),
                subject = irGet(array),
                thenPart = irNull(),
                elsePart = irCollectionsCall(
                    name = "toTypedArray",
                    receiver = irImplicitCast(irGet(array), type.makeNotNull()),
                    extended = owner.symbol,
                    type = typed,
                    finder = finder
                )
            )

            +irCall(function.symbol, pluginContext.irBuiltIns.unitType, 1).apply {
                typeArguments[0] = element
                arguments[0] = irGet(writer)
                arguments[1] = elements
                arguments[2] = conversion
            }
        }
    }

    // reader.readMap({ entries -> entries.readString() }, { entries -> Value(...) })
    // A nullable read is null below an absent model.
    private fun IrBuilderWithScope.readMap(
        type: IrType,
        reader: IrValueDeclaration,
        nullable: Boolean = false,
        unwrapped: Boolean = false
    ): IrExpression {
        val (key, value) = (type as IrSimpleType).arguments.map { it.typeOrNull!! }
        val mapType = if (unwrapped) bound(type) else type
        val name = if (nullable) "readNullableMap" else "readMap"
        val function = resourceArgumentReader.functions.single { it.name.asString() == name }
        val parent = scope.getLocalDeclarationParent()
        val entries = listOf(Name.identifier("entries") to resourceArgumentReader.defaultType)

        // Reads one part of the entry, the key then the value, from the same reader.
        val part = { partType: IrType ->
            val readType = if (unwrapped) bound(partType) else partType

            irLambda(pluginContext, parent, entries, readType, suspend = false) {
                val (entryReader) = it
                +irReturn(read(partType, entryReader, unwrapped))
            }
        }

        val resultType = if (nullable) mapType.makeNullable() else mapType

        return irCall(function.symbol, resultType, 2).apply {
            typeArguments[0] = if (unwrapped) bound(key) else key
            typeArguments[1] = if (unwrapped) bound(value) else value
            arguments[0] = irGet(reader)
            arguments[1] = part(key)
            arguments[2] = part(value)
        }
    }

    // writer.writeMap(map, { key, results -> ... }, { value, results -> ... }), or writeNullableMap
    // for a nullable map or below a nullable model.
    private fun IrBuilderWithScope.writeMap(
        map: IrExpression,
        type: IrType,
        writer: IrValueDeclaration,
        nullable: Boolean,
        unwrapped: Boolean
    ): IrExpression {
        val (key, value) = (type as IrSimpleType).arguments.map { it.typeOrNull!! }
        val name = if (nullable) "writeNullableMap" else "writeMap"
        val function = functionResultWriter.functions.single { it.name.asString() == name }
        val parent = scope.getLocalDeclarationParent()
        val unit = pluginContext.irBuiltIns.unitType

        // Writes one part of the entry, the key then the value, to the same writer.
        val part = { partType: IrType ->
            val parameters = listOf(
                Name.identifier("value") to if (unwrapped) bound(partType) else partType,
                Name.identifier("results") to functionResultWriter.defaultType
            )

            irLambda(pluginContext, parent, parameters, unit, suspend = false) {
                val (item, results) = it
                +write(irGet(item), partType, results, unwrapped = unwrapped)
            }
        }

        return irCall(function.symbol, unit, 2).apply {
            typeArguments[0] = if (unwrapped) bound(key) else key
            typeArguments[1] = if (unwrapped) bound(value) else value
            arguments[0] = irGet(writer)
            arguments[1] = map
            arguments[2] = part(key)
            arguments[3] = part(value)
        }
    }

    // Reads or writes a model in place, or through a function when met again below itself, like a
    // tree in the list of its children, so the code ends.
    private inline fun <T> guarded(recursion: Recursion, inPlace: () -> T, call: () -> T): T {
        if (recursion in recursions) {
            return call()
        }

        recursions += recursion

        try {
            return inPlace()
        } finally {
            recursions -= recursion
        }
    }

    // private fun readTree0(reader): Tree<Int>, created once, before its body may call it.
    private fun recursiveFunction(
        recursion: Recursion,
        returnType: IrType,
        parameters: List<IrType>,
        body: IrBlockBodyBuilder.(parameters: List<IrValueParameter>) -> Unit
    ): IrSimpleFunction {
        recursiveFunctions[recursion]?.let { return it }

        val owner = recursion.type.classOrFail.owner
        val access = recursion.access.name.replaceFirstChar(Char::lowercaseChar)

        val function = pluginContext.irFactory.buildFun {
            name = Name.identifier("$prefix$access${owner.name}${recursiveFunctions.size}")
            this.returnType = returnType
            visibility = DescriptorVisibilities.PRIVATE
        }

        function.parent = file
        file.declarations += function

        val values = parameters.mapIndexed { index, type ->
            function.addValueParameter("value$index", type)
        }

        recursiveFunctions[recursion] = function
        function.buildBody(pluginContext) {
            body(values)
        }

        return function
    }

    // private fun readSqlValue(reader): SqlValue, created once, before its body may call it.
    private fun sealedReader(model: IrClass, nullable: Boolean): IrSimpleFunction {
        sealedReaders[model to nullable]?.let { return it }

        val type = if (nullable) model.defaultType.makeNullable() else model.defaultType
        val suffix = if (nullable) "OrNull" else ""
        val function = sealedFunction("read${model.name}$suffix", type)
        val reader = function.addValueParameter("reader", resourceArgumentReader.defaultType)

        sealedReaders[model to nullable] = function

        function.buildBody(pluginContext) {
            +irReturn(readSealed(model.defaultType, reader, nullable))
        }

        return function
    }

    // private fun writeSqlValue(value: SqlValue?, writer), created once, before its body may call
    // it.
    private fun sealedWriter(model: IrClass): IrSimpleFunction {
        sealedWriters[model]?.let { return it }

        val function = sealedFunction("write${model.name}", pluginContext.irBuiltIns.unitType)
        val value = function.addValueParameter("value", model.defaultType.makeNullable())
        val writer = function.addValueParameter("writer", functionResultWriter.defaultType)

        sealedWriters[model] = function

        function.buildBody(pluginContext) {
            +writeSealed(irGet(value), model.defaultType, writer)
        }

        return function
    }

    private fun sealedFunction(name: String, returnType: IrType): IrSimpleFunction {
        val function = pluginContext.irFactory.buildFun {
            this.name = Name.identifier("$prefix${name}Sealed")
            this.returnType = returnType
            visibility = DescriptorVisibilities.PRIVATE
        }

        function.parent = file
        file.declarations += function

        return function
    }

    // reader.readSealed(first, count) { index, fields -> when (index) { 0 -> Integer(fields
    // .readLong()) ... else -> ... } }, one branch per case in the order of their indexes, the last
    // one taking the index the reader left. A nullable read is null below an absent model too.
    private fun IrBuilderWithScope.readSealed(
        type: IrType,
        reader: IrValueDeclaration,
        nullable: Boolean
    ): IrExpression {
        val model = type.classOrFail.owner
        val modelType = model.defaultType
        val cases = model.sealedCases()
        val name = if (nullable) "readNullableSealed" else "readSealed"
        val function = resourceArgumentReader.functions.single { it.name.asString() == name }
        val parent = scope.getLocalDeclarationParent()

        val parameters = listOf(
            Name.identifier("index") to pluginContext.irBuiltIns.intType,
            Name.identifier("fields") to resourceArgumentReader.defaultType
        )

        val read = irLambda(pluginContext, parent, parameters, modelType, suspend = false) {
            val (index, fields) = it

            val branches = cases.mapIndexed { position, (_, case) ->
                val value = read(case.defaultType, fields)

                if (position == cases.lastIndex) {
                    irElseBranch(value)
                } else {
                    irBranch(irEquals(irGet(index), irInt(position)), value)
                }
            }

            +irReturn(irWhen(modelType, branches))
        }

        return irCall(function.symbol, if (nullable) type.makeNullable() else type, 1).apply {
            typeArguments[0] = modelType
            arguments[0] = irGet(reader)
            arguments[1] = irShort(cases.first().first)
            arguments[2] = irInt(cases.size)
            arguments[3] = read
        }
    }

    // when (value) { is Integer -> writer.writeSealed(0, value) { case, results -> ... } ... }
    // Null writes a null leaf, for a nullable value or below an absent model.
    private fun IrBuilderWithScope.writeSealed(
        value: IrExpression,
        type: IrType,
        writer: IrValueDeclaration
    ): IrExpression = irBlock {
        val sealed = irTemporary(value)
        val unit = pluginContext.irBuiltIns.unitType
        val parent = scope.getLocalDeclarationParent()
        val write = functionResultWriter.functions.single { it.name.asString() == "writeSealed" }
        val writeNull = functionResultWriter.functions.single {
            it.name.asString() == "writeNullSealed"
        }

        val absent = irBranch(
            irEqualsNull(irGet(sealed)),
            irCall(writeNull.symbol).apply { arguments[0] = irGet(writer) }
        )

        val cases = type.classOrFail.owner.sealedCases().map { (index, case) ->
            val caseType = case.defaultType

            val parameters = listOf(
                Name.identifier("value") to caseType,
                Name.identifier("results") to functionResultWriter.defaultType
            )

            val fields = irLambda(pluginContext, parent, parameters, unit, suspend = false) {
                val (item, results) = it
                +write(irGet(item), caseType, results)
            }

            irBranch(
                irIs(irGet(sealed), caseType),
                irCall(write.symbol, unit, 1).apply {
                    typeArguments[0] = caseType
                    arguments[0] = irGet(writer)
                    arguments[1] = irShort(index)
                    arguments[2] = irImplicitCast(irGet(sealed), caseType)
                    arguments[3] = fields
                }
            )
        }

        +irWhen(unit, listOf(absent) + cases)
    }

    private fun IrClass.function(name: Name): IrSimpleFunctionSymbol =
        functions.single { it.name == name }.symbol

    // Mapper.map(value), a composite of the type.
    private fun IrBuilderWithScope.mapped(
        mapper: IrClass,
        type: IrType,
        value: IrExpression
    ): IrExpression = mapperCall(mapper, type, "map", value, mapper.mapperTransfer.defaultType)

    // Mapper.unmap(transfer), a composite of the type.
    private fun IrBuilderWithScope.unmapped(
        mapper: IrClass,
        type: IrType,
        transfer: IrExpression
    ): IrExpression = mapperCall(mapper, type, "unmap", transfer, type)

    private fun IrBuilderWithScope.mapperCall(
        mapper: IrClass,
        type: IrType,
        name: String,
        value: IrExpression,
        resultType: IrType
    ): IrExpression {
        val owner = mapper.mapperClass(type, finder)
        val function = owner.functions.single { it.name.asString() == name && !it.isFakeOverride }

        return irCall(function.symbol, resultType).apply {
            arguments[0] = irMapper(mapper, type, finder)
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

///////////////////////////////////////////////////////////////////////////
// Server types
///////////////////////////////////////////////////////////////////////////

private val HandleTypes = setOf(Shuttle.Resource.handle, Shuttle.Handle.serverHandle)

// The type a server implementation takes or returns for a wire type: a handle is the type bound
// to its marker, in the collections, maps, pairs, triples, flows and lambdas it is part of too.
// A model keeps its handles, as declared.
internal fun IrType.serverType(bindings: Map<IrClass, IrClass>): IrType {
    val type = this as? IrSimpleType ?: return this
    val owner = type.classOrNull?.owner ?: return this
    val nullable = type.isMarkedNullable()

    if (owner.classId in HandleTypes) {
        val marker = type.arguments.single().typeOrNull!!
        val bound = bindings.getValue(marker.classOrFail.owner).defaultType

        return if (nullable) bound.makeNullable() else bound
    }

    val container = owner.classId in KotlinCollections ||
            owner.classId in KotlinTuples ||
            owner.classId == StandardClassIds.Map ||
            owner.classId == Kotlinx.Coroutines.Flow.flow ||
            owner.classId == Kotlinx.Coroutines.Flow.flowCollector ||
            type.isFunction() ||
            type.isSuspendFunction()

    val arguments = type.arguments.map { it.typeOrNull ?: return this }

    if (!container || arguments.isEmpty()) {
        return this
    }

    val server = owner.symbol.typeWith(arguments.map { it.serverType(bindings) })
    return if (nullable) server.makeNullable() else server
}

///////////////////////////////////////////////////////////////////////////
// Recursion
///////////////////////////////////////////////////////////////////////////

// How a model is read or written by a function, all that tells its code apart.
private data class Recursion(
    val access: Access,
    val type: IrType,
    val stream: IrType,
    val unwrapped: Boolean
)

private enum class Access { Read, ReadOptional, Write, WriteNullable }

private val ReadGeneric = Name.identifier("readGeneric")
private val WriteGeneric = Name.identifier("writeGeneric")
