package remex.compiler.ir

import org.jetbrains.kotlin.backend.common.extensions.DeclarationFinder
import org.jetbrains.kotlin.backend.common.extensions.IrPluginContext
import org.jetbrains.kotlin.descriptors.ClassKind
import org.jetbrains.kotlin.descriptors.DescriptorVisibilities
import org.jetbrains.kotlin.ir.IrElement
import org.jetbrains.kotlin.ir.builders.IrBlockBodyBuilder
import org.jetbrains.kotlin.ir.builders.IrBuilderWithScope
import org.jetbrains.kotlin.ir.builders.IrStatementsBuilder
import org.jetbrains.kotlin.ir.builders.declarations.addValueParameter
import org.jetbrains.kotlin.ir.builders.declarations.buildFun
import org.jetbrains.kotlin.ir.builders.irBlock
import org.jetbrains.kotlin.ir.builders.irBoolean
import org.jetbrains.kotlin.ir.builders.irBranch
import org.jetbrains.kotlin.ir.builders.irCall
import org.jetbrains.kotlin.ir.builders.irCallConstructor
import org.jetbrains.kotlin.ir.builders.irElseBranch
import org.jetbrains.kotlin.ir.builders.irEquals
import org.jetbrains.kotlin.ir.builders.irEqualsNull
import org.jetbrains.kotlin.ir.builders.irGet
import org.jetbrains.kotlin.ir.builders.irGetObject
import org.jetbrains.kotlin.ir.builders.irGetObjectValue
import org.jetbrains.kotlin.ir.builders.irIfNull
import org.jetbrains.kotlin.ir.builders.irIfThen
import org.jetbrains.kotlin.ir.builders.irIfThenElse
import org.jetbrains.kotlin.ir.builders.irImplicitCast
import org.jetbrains.kotlin.ir.builders.irInt
import org.jetbrains.kotlin.ir.builders.irIs
import org.jetbrains.kotlin.ir.builders.irNull
import org.jetbrains.kotlin.ir.builders.irReturn
import org.jetbrains.kotlin.ir.builders.irShort
import org.jetbrains.kotlin.ir.builders.irString
import org.jetbrains.kotlin.ir.builders.irTemporary
import org.jetbrains.kotlin.ir.builders.irTrue
import org.jetbrains.kotlin.ir.builders.irUnit
import org.jetbrains.kotlin.ir.builders.irWhen
import org.jetbrains.kotlin.ir.declarations.IrClass
import org.jetbrains.kotlin.ir.declarations.IrDeclarationParent
import org.jetbrains.kotlin.ir.declarations.IrFile
import org.jetbrains.kotlin.ir.declarations.IrParameterKind
import org.jetbrains.kotlin.ir.declarations.IrSimpleFunction
import org.jetbrains.kotlin.ir.declarations.IrValueDeclaration
import org.jetbrains.kotlin.ir.declarations.IrValueParameter
import org.jetbrains.kotlin.ir.declarations.IrVariable
import org.jetbrains.kotlin.ir.expressions.IrExpression
import org.jetbrains.kotlin.ir.symbols.IrSimpleFunctionSymbol
import org.jetbrains.kotlin.ir.symbols.IrTypeParameterSymbol
import org.jetbrains.kotlin.ir.types.IrSimpleType
import org.jetbrains.kotlin.ir.types.IrType
import org.jetbrains.kotlin.ir.types.classFqName
import org.jetbrains.kotlin.ir.types.classOrFail
import org.jetbrains.kotlin.ir.types.classOrNull
import org.jetbrains.kotlin.ir.types.classifierOrNull
import org.jetbrains.kotlin.ir.types.isMarkedNullable
import org.jetbrains.kotlin.ir.types.isUnit
import org.jetbrains.kotlin.ir.types.makeNotNull
import org.jetbrains.kotlin.ir.types.makeNullable
import org.jetbrains.kotlin.ir.types.typeOrFail
import org.jetbrains.kotlin.ir.types.typeOrNull
import org.jetbrains.kotlin.ir.types.typeWith
import org.jetbrains.kotlin.ir.util.classId
import org.jetbrains.kotlin.ir.util.companionObject
import org.jetbrains.kotlin.ir.util.defaultType
import org.jetbrains.kotlin.ir.util.functions
import org.jetbrains.kotlin.ir.util.hasAnnotation
import org.jetbrains.kotlin.ir.util.isFunction
import org.jetbrains.kotlin.ir.util.isSubtypeOfClass
import org.jetbrains.kotlin.ir.util.isSuspendFunction
import org.jetbrains.kotlin.ir.util.overrides
import org.jetbrains.kotlin.ir.util.parentAsClass
import org.jetbrains.kotlin.ir.util.primaryConstructor
import org.jetbrains.kotlin.ir.util.properties
import org.jetbrains.kotlin.ir.util.substitute
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.name.StandardClassIds
import remex.compiler.KotlinBuiltins
import remex.compiler.KotlinCollections
import remex.compiler.KotlinPrimitiveArrays
import remex.compiler.KotlinTuples
import remex.compiler.Kotlinx
import remex.compiler.Remex

/**
 * Reads and writes the leaves of a function value on the server, inline.
 * A model's leaves follow its primary constructor, the order the client adapters use.
 * A composite, given by type with its mapper object, crosses as its transfer.
 * A resource handle stands for the concrete type its marker is bound to.
 * A model and a sealed value are read and written by the codec that the companion of their
 * class generates, whose code this writes too. A generic model, a pair and a triple are read and
 * written in place.
 * The case of an enum, of a sealed hierarchy of objects or of a sealed model crosses as the
 * position the client gives it, which the reader and the writer translate by the key of its
 * hierarchy in the service. A model crosses the fields that the client knows, by the key of the
 * model: the others are skipped when written and take their defaults when read.
 * A value of a type parameter of a generic function crosses as the leaves of its type argument,
 * read and written by the shape that the client sends for it.
 */
internal class ServerCodec(
    private val pluginContext: IrPluginContext,
    private val finder: DeclarationFinder,
    private val composites: Map<IrClass, IrClass>,
    private val bindings: Map<IrClass, IrClass>,
    private val file: IrFile,
    private val prefix: String,
    private val declare: (function: IrSimpleFunction) -> Unit = { file.declarations += it }
) {

    // The models being read or written, and the functions of those met again below themselves.
    private val recursions = mutableSetOf<Recursion>()
    private val recursiveFunctions = mutableMapOf<Recursion, IrSimpleFunction>()

    private val leafReader = finder.findClass(Remex.Adapter.leafReader)!!.owner
    private val leafWriter = finder.findClass(Remex.Adapter.leafWriter)!!.owner
    private val leaves = finder.findClass(Remex.Adapter.leaves)!!.owner
    private val leafCodec = finder.findClass(Remex.Adapter.LeafCodec.classId)!!.owner
    private val lambdaCall = finder.findClass(Remex.Adapter.lambdaCall)!!.owner
    private val streams = setOf(Kotlinx.Coroutines.Flow.flow, Kotlinx.Coroutines.Flow.flowCollector)
    private val flowClass = finder.findClass(Kotlinx.Coroutines.Flow.flow)!!

    /**
     * reader.readInt(), or Model(reader.readInt(), Nested(reader.readNullableString()))
     * A handle is the resource itself when unwrapped, as a parameter of the server function or in
     * the collections, maps, pairs, triples and flows it takes, and a handle of the server in a
     * model.
     */
    fun IrBuilderWithScope.read(
        type: IrType,
        reader: IrValueDeclaration,
        unwrapped: Boolean = false
    ): IrExpression {
        argumentOf(type)?.let { argument ->
            val name = if (type.isMarkedNullable()) Codec.readNullable else Codec.read
            return argumentCall(argument, name, type, irGet(reader))
        }

        if (type.isGeneric) {
            return readGeneric(type, reader)
        }

        val owner = type.classOrFail.owner

        if (owner.classId in KotlinBuiltins) {
            return irCall(leafReader.function("read", type)).apply {
                arguments[0] = irGet(reader)
            }
        }

        val nullable = type.isMarkedNullable()
        val codec = codecOf(type, owner)

        // A model is read by the codec of its class, which knows its nullable form. An object
        // model is the object itself.
        if (codec != null) {
            if (owner.kind == ClassKind.OBJECT && !nullable) {
                return irGetObject(owner.symbol)
            }

            val name = if (nullable) Codec.readNullable else Codec.read
            return codecCall(codec, name, irGet(reader))
        }

        // A nullable value of any other kind reads its presence first, then itself, or passes
        // its leaves when it is absent.
        if (nullable) {
            return readNullable(type, reader, unwrapped)
        }

        // A function type is a callback of the client, called back like a lambda.
        if (type.isLambda) {
            return readPresentLambda(type, reader, callback = true)
        }

        if (owner.classId in streams) {
            return stream(type, reader, unwrapped)
        }

        if (owner.classId in KotlinCollections) {
            return collection(readCollection(type, reader, unwrapped), type, unwrapped)
        }

        if (owner.classId == StandardClassIds.Map) {
            return readMap(type, reader, unwrapped)
        }

        if (owner.classId in HandleTypes) {
            return if (unwrapped) resource(type, reader) else heldHandle(type, reader)
        }

        composites.mapperOf(owner, finder)?.let { mapper ->
            val transfer = if (mapper.isAutomaticMapper) {
                readCase(owner, reader)
            } else {
                read(mapper.mapperTransfer.defaultType, reader)
            }

            return unmapped(mapper, owner.defaultType, transfer)
        }

        // A generic model, a pair or a triple.
        return readModelRecursive(type, reader, unwrapped)
    }

    // The presence of a nullable value that does not take the null in its own leaf, then the
    // value, or its leaves passed when it is absent.
    private fun IrBuilderWithScope.readNullable(
        type: IrType,
        reader: IrValueDeclaration,
        unwrapped: Boolean
    ): IrExpression {
        val valueType = type.makeNotNull()
        val value = read(valueType, reader, unwrapped)
        val resultType = value.type.makeNullable()
        val presenceType = pluginContext.irBuiltIns.booleanType.makeNullable()

        return irBlock(resultType = resultType) {
            val presence = irTemporary(read(presenceType, reader))

            val absent = irBlock(resultType = resultType) {
                +absent(valueType, reader, unwrapped)
                +irNull()
            }

            +irIfNull(resultType, irGet(presence), absent, value)
        }
    }

    // reader.readCase(Type::class), the position of an entry or of an object as the server
    // numbers it.
    private fun IrBuilderWithScope.readCase(
        type: IrClass,
        reader: IrValueDeclaration
    ): IrExpression {
        val function = leafReader.functions.single { it.name.asString() == "readCase" }

        return irCall(function.symbol).apply {
            arguments[0] = irGet(reader)
            arguments[1] = irKClass(pluginContext, type.caseRoot)
        }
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
                val function = recursiveFunction(recursion, type, listOf(reader.type)) { [input] ->
                    +irReturn(readModel(type, input, unwrapped))
                }

                recursiveCall(function, type, listOf(irGet(reader)))
            }
        )
    }

    // Model(fields), its fields read in order. A field that the client does not know has no
    // leaves, so it takes its default, or fails the read when it has none.
    private fun IrBuilderWithScope.readModel(
        type: IrType,
        reader: IrValueDeclaration,
        unwrapped: Boolean
    ): IrExpression {
        val owner = type.classOrFail.owner
        val constructor = owner.primaryConstructor!!
        val kinds = owner.fieldKinds()

        // A pair or a triple holds its parts like the value it is part of.
        val tuple = unwrapped && owner.classId in KotlinTuples
        val typeArguments = typeArguments(owner, type).map { if (tuple) bound(it) else it }

        return irBlock(resultType = type) {
            val known = knownFields(owner, reader)
            val resolved = mutableListOf<IrValueDeclaration>()

            fieldTypes(owner, type).forEachIndexed { index, fieldType ->
                val parameter = constructor.parameters[index]
                val kind = kinds[index]
                val read = kind.read(fieldType) { read(it, reader, unwrapped = tuple) }
                val present = resolution(owner, parameter, typeArguments, kind, read, resolved)

                val value = known?.let {
                    ifKnown(it, index, present) {
                        unknownField(owner, typeArguments, index, reader, resolved)
                    }
                }

                resolved += irTemporary(value ?: present)
            }

            // The builder types the call with the type parameters of the class.
            +irCallConstructor(constructor.symbol, typeArguments).apply {
                this.type = owner.typeWith(typeArguments)

                resolved.forEachIndexed { index, field ->
                    arguments[index] = irGet(field)
                }
            }
        }
    }

    /**
     * The inputs of a function of the service body, read in order, a handle on top as its
     * object, then the [collector] of a flow function. A left out defaulted one takes the default
     * its generated function computes from the earlier inputs it names. So does one of the last
     * defaulted inputs that an older client does not send.
     */
    fun IrStatementsBuilder<*>.declaredArguments(
        inputs: List<Pair<Name, IrType>>,
        defaults: Map<Name, IrSimpleFunction>,
        collector: Boolean,
        reader: IrValueDeclaration
    ): List<IrExpression> {
        val resolved = mutableMapOf<Name, IrValueDeclaration>()
        val declared = if (collector) inputs.size - 1 else inputs.size
        val trailing = inputs.take(declared).asReversed().takeWhile { it.first in defaults }.size

        return inputs.mapIndexed { index, [name, type] ->
            val default = defaults[name]

            if (default == null) {
                val input = irTemporary(read(type, reader, unwrapped = true))

                resolved[name] = input
                return@mapIndexed irGet(input)
            }

            val kind: FieldKind = if (type.isMarkedNullable()) DefaultedNullable else Defaulted

            val sent = irBlock(resultType = type) {
                val [read, value] = kind.read(type) { read(it, reader, unwrapped = true) }
                val presence = read?.let { irTemporary(it) }
                val field = irTemporary(value)
                val computed = defaultOf(default, resolved)

                +if (presence != null) {
                    irIfNull(type, irGet(presence), computed, irGet(field))
                } else {
                    irIfNull(type, irGet(field), computed, notNullValue(field))
                }
            }

            val input = if (index >= declared - trailing) {
                val known = knowsInput(reader, index, declared)
                irIfThenElse(type, known, sent, defaultOf(default, resolved))
            } else {
                sent
            }

            resolved[name] = irTemporary(input)
            irGet(resolved.getValue(name))
        }
    }

    // reader.knowsInput(index, inputs), whether the client sends the input.
    private fun IrBuilderWithScope.knowsInput(
        reader: IrValueDeclaration,
        index: Int,
        inputs: Int
    ): IrExpression {
        val function = leafReader.functions.single { it.name.asString() == "knowsInput" }

        return irCall(function.symbol).apply {
            arguments[0] = irGet(reader)
            arguments[1] = irInt(index)
            arguments[2] = irInt(inputs)
        }
    }

    // Defaults.name3Parameter(earlier inputs), by the names of its parameters. A generic one takes
    // Any? for its type parameters, like the implementation.
    private fun IrBuilderWithScope.defaultOf(
        function: IrSimpleFunction,
        inputs: Map<Name, IrValueDeclaration>
    ): IrExpression {
        val defaults = function.parentAsClass
        val anything = pluginContext.irBuiltIns.anyNType
        val typeParameters = function.typeParameters
        val erased = typeParameters.associate { it.symbol to anything }
        val type = function.returnType.substitute(erased)

        return irCall(function.symbol, type, typeParameters.size).apply {
            typeParameters.indices.forEach { typeArguments[it] = anything }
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

    // The value of a field from what it read. A left out defaulted one takes its default from the
    // fields resolved before it. A defaulted nullable field is left out when its presence is
    // null, its value may be null.
    private fun IrBuilderWithScope.resolution(
        owner: IrClass,
        field: IrValueParameter,
        typeArguments: List<IrType>,
        kind: FieldKind,
        read: Pair<IrExpression?, IrExpression>,
        resolved: List<IrValueDeclaration>
    ): IrExpression {
        val [presenceRead, valueRead] = read

        if (kind == Regular) {
            return valueRead
        }

        return irBlock(resultType = field.type) {
            val presence = presenceRead?.let { irTemporary(it) }
            val value = irTemporary(valueRead)
            val default = defaultOf(owner, field, typeArguments, resolved.map(::irGet))

            +if (presence != null) {
                irIfNull(field.type, irGet(presence), default, irGet(value))
            } else {
                irIfNull(field.type, irGet(value), default, notNullValue(value))
            }
        }
    }

    // side.knownFields(Model::class, count), which fields of the model the client knows, from
    // the reader or the writer. Null for a pair, a triple or a model without fields, which the
    // handshake does not match.
    private fun IrStatementsBuilder<*>.knownFields(
        owner: IrClass,
        side: IrValueDeclaration
    ): IrVariable? {
        val fields = owner.primaryConstructor?.parameters.orEmpty()

        if (owner.classId in KotlinTuples || fields.isEmpty()) {
            return null
        }

        return irTemporary(irCall(leaves.function(KnownFields)).apply {
            arguments[0] = irGet(side)
            arguments[1] = irKClass(pluginContext, owner)
            arguments[2] = irInt(fields.size)
        })
    }

    // known[index], whether the client knows the field.
    private fun IrBuilderWithScope.isKnown(known: IrValueDeclaration, index: Int): IrExpression {
        val array = pluginContext.irBuiltIns.booleanArray.owner
        val get = array.functions.single { it.name.asString() == "get" }

        return irCall(get.symbol).apply {
            arguments[0] = irGet(known)
            arguments[1] = irInt(index)
        }
    }

    // if (known[index]) present else absent, the absent value built only when the field is.
    private fun IrBuilderWithScope.ifKnown(
        known: IrValueDeclaration,
        index: Int,
        present: IrExpression,
        absent: () -> IrExpression
    ): IrExpression = irIfThenElse(present.type, isKnown(known, index), present, absent())

    // The value of the field at a position that the client does not know: its default from the
    // fields resolved before it, or reader.missingField(key, position), which fails, when it has
    // none.
    private fun IrBuilderWithScope.unknownField(
        owner: IrClass,
        typeArguments: List<IrType>,
        position: Int,
        reader: IrValueDeclaration,
        resolved: List<IrValueDeclaration>
    ): IrExpression {
        val field = owner.primaryConstructor!!.parameters[position]

        if (owner.hasDefault(field)) {
            return defaultOf(owner, field, typeArguments, resolved.map(::irGet))
        }

        val missing = leafReader.functions.single { it.name.asString() == "missingField" }

        return irCall(missing.symbol).apply {
            arguments[0] = irGet(reader)
            arguments[1] = irKClass(pluginContext, owner)
            arguments[2] = irInt(position)
        }
    }

    // Whether the companion of the model computes a default for the field, like a function input.
    private fun IrClass.hasDefault(field: IrValueParameter): Boolean {
        val name = Remex.Adapter.defaultName(field.name)
        return companionObject()?.functions?.any { it.name == name } == true
    }

    // Model.fieldDefault(earlier fields), or Model.fieldDefault<T>(earlier fields) with the type
    // arguments of a generic model.
    private fun IrBuilderWithScope.defaultOf(
        owner: IrClass,
        field: IrValueParameter,
        typeArguments: List<IrType>,
        earlier: List<IrExpression>
    ): IrExpression {
        val companion = owner.companionObject()!!
        val name = Remex.Adapter.defaultName(field.name)
        val function = companion.functions.single { it.name == name }
        val substitution = function.typeParameters.map { it.symbol }.zip(typeArguments).toMap()
        val type = function.returnType.substitute(substitution)

        return irCall(function.symbol, type, typeArguments.size).apply {
            typeArguments.forEachIndexed { index, argument ->
                this.typeArguments[index] = argument
            }

            arguments[0] = irGetObjectValue(companion.defaultType, companion.symbol)

            earlier.forEachIndexed { index, value ->
                arguments[index + 1] = value
            }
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

    ///////////////////////////////////////////////////////////////////////////
    // Generic
    ///////////////////////////////////////////////////////////////////////////

    /**
     * The adapter given for a type parameter of a generic model, which reads and writes the
     * values of that type parameter: its type, and the code that gets it.
     */
    class ArgumentAdapter(val type: IrType, val get: IrBuilderWithScope.() -> IrExpression)

    // The adapter of each type parameter of the generic model whose adapter is being written.
    private var argumentAdapters: Map<IrTypeParameterSymbol, ArgumentAdapter> = emptyMap()

    /**
     * Writes the code of the adapter of a generic model with the adapters of its type
     * [arguments], which its reads and writes of values of its type parameters go through.
     */
    fun <T> withArguments(
        arguments: Map<IrTypeParameterSymbol, ArgumentAdapter>,
        block: () -> T
    ): T {
        val enclosing = argumentAdapters
        argumentAdapters = arguments

        try {
            return block()
        } finally {
            argumentAdapters = enclosing
        }
    }

    private fun argumentOf(type: IrType): ArgumentAdapter? =
        argumentAdapters[type.classifierOrNull]

    // adapter.read(reader), the function of a codec named [name], called on the adapter of a type
    // argument.
    private fun IrBuilderWithScope.argumentCall(
        argument: ArgumentAdapter,
        name: Name,
        type: IrType,
        receiver: IrExpression,
        value: IrExpression? = null
    ): IrExpression {
        val function = leafCodec.functions.single { it.name == name }
        val get = argument.get

        return irCall(function.symbol, type).apply {
            arguments[0] = get()
            arguments[1] = receiver
            value?.let { arguments[2] = it }
        }
    }

    // The shape the client sent for each type argument of the generic function whose code is
    // being written, which the type parameters of its declaration stand for until it is erased.
    private var shapes: Map<IrTypeParameterSymbol, IrValueDeclaration> = emptyMap()

    /**
     * Writes the code of a generic function with the [shapes] of its type arguments, which its
     * reads and writes of values of its type parameters take.
     */
    fun <T> withShapes(shapes: Map<IrTypeParameterSymbol, IrValueDeclaration>, block: () -> T): T {
        val enclosing = this.shapes
        this.shapes = shapes

        try {
            return block()
        } finally {
            this.shapes = enclosing
        }
    }

    /**
     * reader.readInt(), the shape of a type argument, which the client sends before the inputs.
     */
    fun IrBuilderWithScope.readShape(reader: IrValueDeclaration): IrExpression =
        irCall(leafReader.function("read", pluginContext.irBuiltIns.intType)).apply {
            arguments[0] = irGet(reader)
        }

    // A value of a type parameter of a generic function, which the server holds as Any?.
    private val IrType.isGeneric: Boolean
        get() = classifierOrNull in shapes

    // The shape of the type argument of a value of a type parameter.
    private val IrType.shape: IrValueDeclaration
        get() = shapes.getValue(classifierOrNull as IrTypeParameterSymbol)

    // reader.readGeneric(shape), or readNullableGeneric for a nullable one: one leaf for a builtin
    // argument, its presence then its leaves for any other.
    private fun IrBuilderWithScope.readGeneric(
        type: IrType,
        reader: IrValueDeclaration
    ): IrExpression {
        val name = if (type.isMarkedNullable()) ReadNullableGeneric else ReadGeneric
        val function = leafReader.functions.single { it.name == name }

        return irCall(function.symbol, type).apply {
            arguments[0] = irGet(reader)
            arguments[1] = irGet(type.shape)
        }
    }

    // writer.writeGeneric(value, shape), or writeNullableGeneric for a nullable one.
    private fun IrBuilderWithScope.writeGeneric(
        value: IrExpression,
        type: IrType,
        writer: IrValueDeclaration
    ): IrExpression {
        val name = if (type.isMarkedNullable()) WriteNullableGeneric else WriteGeneric
        val function = leafWriter.functions.single { it.name == name }

        return irCall(function.symbol).apply {
            arguments[0] = irGet(writer)
            arguments[1] = value
            arguments[2] = irGet(type.shape)
        }
    }

    /**
     * writer.writeInt(value), or one write per leaf of the model.
     * A nullable value that does not take the null in its own leaf writes its presence first, then
     * itself, or its leaves, all null, when it is absent.
     * A handle is written from the resource itself when unwrapped, like a read.
     */
    fun IrBuilderWithScope.write(
        value: IrExpression,
        type: IrType,
        writer: IrValueDeclaration,
        unwrapped: Boolean = false
    ): IrExpression {
        argumentOf(type)?.let { argument ->
            val name = if (type.isMarkedNullable()) Codec.writeNullable else Codec.write
            val unit = pluginContext.irBuiltIns.unitType

            return argumentCall(argument, name, unit, irGet(writer), value)
        }

        if (type.isGeneric) {
            return writeGeneric(value, type, writer)
        }

        val owner = type.classOrFail.owner

        if (owner.classId in KotlinBuiltins) {
            return irCall(leafWriter.function("write", type)).apply {
                arguments[0] = irGet(writer)
                arguments[1] = value
            }
        }

        val nullable = type.isMarkedNullable()

        codecOf(type, owner)?.let { codec ->
            val name = if (nullable) Codec.writeNullable else Codec.write
            return codecCall(codec, name, irGet(writer), value)
        }

        if (nullable) {
            return writeNullable(value, type, writer, unwrapped)
        }

        // The callbacks, the flows and the collectors of an input, which only the client writes.
        if (type.isLambda) {
            return writeCallback(value, type, writer)
        }

        if (owner.classId in streams) {
            return writeStream(value, type, writer)
        }

        if (owner.classId in HandleTypes) {
            val kind = kindOf(type)
            return write("write${if (unwrapped) kind.name else kind.held}", value, writer)
        }

        if (owner.classId == StandardClassIds.Map) {
            return writeMap(value, type, writer, unwrapped)
        }

        if (owner.classId in KotlinCollections) {
            return writeCollection(value, type, writer, unwrapped)
        }

        composites.mapperOf(owner, finder)?.let { mapper ->
            return writeTransfer(mapper, type, mapped(mapper, type, value), writer)
        }

        return writeModelRecursive(value, type, writer, unwrapped)
    }

    // writer.writeFlow(flow) { value, elements -> elements.writeInt(value) }, whose elements are
    // written as the server collects them, or writeFlowCollector(collector) { elements ->
    // elements.readInt() }, which takes those that the server emits.
    private fun IrBuilderWithScope.writeStream(
        value: IrExpression,
        type: IrType,
        writer: IrValueDeclaration
    ): IrExpression {
        val element = (type as IrSimpleType).arguments.single().typeOrNull!!
        val collector = type.classOrFail.owner.classId == Kotlinx.Coroutines.Flow.flowCollector
        val parent = scope.getLocalDeclarationParent()
        val unit = pluginContext.irBuiltIns.unitType

        val conversion = if (collector) {
            val parameters = listOf(Name.identifier("elements") to leafReader.defaultType)

            irLambda(pluginContext, parent, parameters, element, suspend = false) { [elements] ->
                +irReturn(read(element, elements))
            }
        } else {
            val parameters = listOf(
                Name.identifier("value") to element,
                Name.identifier("elements") to leafWriter.defaultType
            )

            irLambda(pluginContext, parent, parameters, unit, suspend = false) {
                val [item, elements] = it
                +write(irGet(item), element, elements)
            }
        }

        val name = if (collector) "writeFlowCollector" else "writeFlow"

        return irCall(leafWriter.function(Name.identifier(name)), unit, 1).apply {
            typeArguments[0] = element
            arguments[0] = irGet(writer)
            arguments[1] = value
            arguments[2] = conversion
        }
    }

    // writer.writeCallback(callback) { function, values, result ->
    // result.writeInt(function(values.readString())) }, which reads the values of each call that
    // the server makes, calls the callback and writes what it returns.
    private fun IrBuilderWithScope.writeCallback(
        value: IrExpression,
        type: IrType,
        writer: IrValueDeclaration
    ): IrExpression {
        val types = (type as IrSimpleType).arguments.map { it.typeOrNull!! }
        val result = types.last()
        val unit = pluginContext.irBuiltIns.unitType
        val parent = scope.getLocalDeclarationParent()
        val invoke = type.classOrFail.owner.functions.single { it.name.asString() == "invoke" }

        val parameters = listOf(
            Name.identifier("function") to type,
            Name.identifier("values") to leafReader.defaultType,
            Name.identifier("result") to leafWriter.defaultType
        )

        val call = irLambda(pluginContext, parent, parameters, unit, suspend = true) {
            val [function, values, results] = it
            val read = types.dropLast(1).map { valueType -> irTemporary(read(valueType, values)) }

            val called = irCall(invoke.symbol, result).apply {
                arguments[0] = irGet(function)

                read.forEachIndexed { index, held ->
                    arguments[index + 1] = irGet(held)
                }
            }

            +if (result.isUnit()) called else write(called, result, results)
        }

        return irCall(leafWriter.function(Name.identifier("writeCallback")), unit, 1).apply {
            typeArguments[0] = type
            arguments[0] = irGet(writer)
            arguments[1] = value
            arguments[2] = call
        }
    }

    // The presence of a nullable value, true or null, then the value, or its leaves when it is
    // absent.
    private fun IrBuilderWithScope.writeNullable(
        value: IrExpression,
        type: IrType,
        writer: IrValueDeclaration,
        unwrapped: Boolean
    ): IrExpression = irBlock {
        val held = irTemporary(value)
        val valueType = type.makeNotNull()
        val presenceType = pluginContext.irBuiltIns.booleanType.makeNullable()

        +write(present(held), presenceType, writer)

        +irIfNull(
            type = pluginContext.irBuiltIns.unitType,
            subject = irGet(held),
            thenPart = absent(valueType, writer, unwrapped),
            elsePart = write(notNullValue(held), valueType, writer, unwrapped)
        )
    }

    // A model written in place, or by a function of its own when met again below itself.
    private fun IrBuilderWithScope.writeModelRecursive(
        value: IrExpression,
        type: IrType,
        writer: IrValueDeclaration,
        unwrapped: Boolean
    ): IrExpression {
        val recursion = Recursion(Access.Write, type, writer.type, unwrapped)
        val unit = pluginContext.irBuiltIns.unitType

        return guarded(
            recursion = recursion,
            inPlace = { writeModel(value, type, writer, unwrapped) },
            call = {
                val parameters = listOf(type, writer.type)

                val function = recursiveFunction(recursion, unit, parameters) { [input, output] ->
                    +writeModel(irGet(input), type, output, unwrapped)
                }

                recursiveCall(function, type, listOf(value, irGet(writer)))
            }
        )
    }

    // The fields of a model in order, but those the client does not know. A defaulted field is
    // written as given, in the form that lets a program leave it out.
    private fun IrBuilderWithScope.writeModel(
        value: IrExpression,
        type: IrType,
        writer: IrValueDeclaration,
        unwrapped: Boolean
    ): IrExpression {
        val owner = type.classOrFail.owner
        val kinds = owner.fieldKinds()

        return irBlock {
            val model = irTemporary(value)
            val fieldTypes = fieldTypes(owner, type)
            val tuple = unwrapped && owner.classId in KotlinTuples
            val known = knownFields(owner, writer)
            val unit = pluginContext.irBuiltIns.unitType
            val presenceType = pluginContext.irBuiltIns.booleanType.makeNullable()

            owner.primaryConstructor!!.parameters.forEachIndexed { index, parameter ->
                val fieldType = fieldTypes[index]
                val propertyType = if (tuple) bound(fieldType) else fieldType
                val property = property(owner, parameter.name, propertyType, model)

                val write = when (kinds[index]) {
                    Regular -> write(property, fieldType, writer, unwrapped = tuple)
                    Defaulted -> write(property, fieldType.makeNullable(), writer)

                    DefaultedNullable -> irBlock {
                        +write(irTrue(), presenceType, writer)
                        +write(property, fieldType, writer)
                    }
                }

                +(known?.let { irIfThen(unit, isKnown(it, index), write) } ?: write)
            }
        }
    }

    // writer.writeCase(Type::class, position) for the position of an entry or of an object, which
    // the writer gives as the client numbers it, or the transfer of any other composite.
    private fun IrBuilderWithScope.writeTransfer(
        mapper: IrClass,
        type: IrType,
        transfer: IrExpression,
        writer: IrValueDeclaration
    ): IrExpression {
        if (!mapper.isAutomaticMapper) {
            return write(transfer, mapper.mapperTransfer.defaultType, writer)
        }

        val function = leafWriter.functions.single { it.name.asString() == "writeCase" }

        return irCall(function.symbol).apply {
            arguments[0] = irGet(writer)
            arguments[1] = irKClass(pluginContext, type.classOrFail.owner.caseRoot)
            arguments[2] = transfer
        }
    }

    // model.field
    private fun IrBuilderWithScope.property(
        owner: IrClass,
        name: Name,
        type: IrType,
        model: IrValueDeclaration
    ): IrExpression {
        val getter = owner.properties.firstOrNull { it.name == name }?.getter
            ?: error("${owner.classId} crosses like a model, but has no property $name")

        return irCall(getter.symbol, type).apply {
            arguments[0] = irGet(model)
        }
    }

    // true when the value is present, null otherwise
    private fun IrBuilderWithScope.present(value: IrValueDeclaration): IrExpression = irIfNull(
        type = pluginContext.irBuiltIns.booleanType.makeNullable(),
        subject = irGet(value),
        thenPart = irNull(),
        elsePart = irTrue()
    )

    // The value of a temporary checked against null just before.
    private fun IrBuilderWithScope.notNullValue(value: IrValueDeclaration): IrExpression =
        irImplicitCast(irGet(value), value.type.makeNotNull())

    ///////////////////////////////////////////////////////////////////////////
    // Absent
    ///////////////////////////////////////////////////////////////////////////

    /**
     * side.absent(1), the leaves of an absent value of the type, passed: a reader skips them and a
     * writer writes them null. A flow is passed on its own, since an element of a flow lays it out
     * apart, and a model by the fields that the client knows.
     */
    fun IrBuilderWithScope.absent(
        type: IrType,
        side: IrValueDeclaration,
        unwrapped: Boolean = false
    ): IrExpression {
        argumentOf(type)?.let { argument ->
            val name = if (type.isMarkedNullable()) Codec.absentNullable else Codec.absent
            val unit = pluginContext.irBuiltIns.unitType

            return argumentCall(argument, name, unit, irGet(side))
        }

        if (type.isGeneric) {
            return irCall(leaves.function(AbsentGeneric)).apply {
                arguments[0] = irGet(side)
                arguments[1] = irGet(type.shape)
                arguments[2] = irBoolean(type.isMarkedNullable())
            }
        }

        val owner = type.classOrFail.owner

        // A builtin or a sealed value takes the null in its one leaf.
        if (owner.classId in KotlinBuiltins || owner.isSealedModel) {
            return absentLeaf(side)
        }

        val nullable = type.isMarkedNullable()

        codecOf(type, owner)?.let { codec ->
            val name = if (nullable) Codec.absentNullable else Codec.absent
            return codecCall(codec, name, irGet(side))
        }

        // Its presence, then its leaves.
        if (nullable) {
            return irBlock {
                +absentLeaf(side)
                +absent(type.makeNotNull(), side, unwrapped)
            }
        }

        // A flow, a collector and a callback of an input are no leaf of what the client sends,
        // so each passes as what it is.
        val stream = when {
            type.isLambda -> AbsentCallback
            owner.classId == Kotlinx.Coroutines.Flow.flow -> AbsentFlow
            owner.classId == Kotlinx.Coroutines.Flow.flowCollector -> AbsentFlowCollector
            else -> null
        }

        if (stream != null) {
            return irCall(leaves.function(stream)).apply { arguments[0] = irGet(side) }
        }

        // A collection, a map or a handle is one leaf.
        val leaf = owner.classId in KotlinCollections || owner.classId == StandardClassIds.Map ||
                owner.classId in HandleTypes

        if (leaf) {
            return absentLeaf(side)
        }

        composites.mapperOf(owner, finder)?.let { mapper ->
            if (mapper.isAutomaticMapper) {
                return absentLeaf(side)
            }

            return absent(mapper.mapperTransfer.defaultType, side)
        }

        return absentModelRecursive(type, side, unwrapped)
    }

    // side.absent(1), one leaf.
    private fun IrBuilderWithScope.absentLeaf(side: IrValueDeclaration): IrExpression =
        irCall(leaves.function(Absent)).apply {
            arguments[0] = irGet(side)
            arguments[1] = irInt(1)
        }

    // A model passed in place, or by a function of its own when met again below itself.
    private fun IrBuilderWithScope.absentModelRecursive(
        type: IrType,
        side: IrValueDeclaration,
        unwrapped: Boolean
    ): IrExpression {
        val recursion = Recursion(Access.Absent, type, side.type, unwrapped)
        val unit = pluginContext.irBuiltIns.unitType

        return guarded(
            recursion = recursion,
            inPlace = { absentModel(type, side, unwrapped) },
            call = {
                val function = recursiveFunction(recursion, unit, listOf(side.type)) { [input] ->
                    +absentModel(type, input, unwrapped)
                }

                recursiveCall(function, type, listOf(irGet(side)))
            }
        )
    }

    // The leaves of the fields of an absent model that the client knows, in order. An object has
    // none.
    private fun IrBuilderWithScope.absentModel(
        type: IrType,
        side: IrValueDeclaration,
        unwrapped: Boolean
    ): IrExpression {
        val owner = type.classOrFail.owner
        val kinds = owner.fieldKinds()
        val tuple = unwrapped && owner.classId in KotlinTuples
        val unit = pluginContext.irBuiltIns.unitType
        val presenceType = pluginContext.irBuiltIns.booleanType.makeNullable()

        return irBlock {
            if (owner.kind == ClassKind.OBJECT) {
                return@irBlock
            }

            val known = knownFields(owner, side)

            fieldTypes(owner, type).forEachIndexed { index, fieldType ->
                val absent = when (kinds[index]) {
                    Regular -> absent(fieldType, side, unwrapped = tuple)
                    Defaulted -> absent(fieldType.makeNullable(), side)

                    DefaultedNullable -> irBlock {
                        +absent(presenceType, side)
                        +absent(fieldType, side)
                    }
                }

                +(known?.let { irIfThen(unit, isKnown(it, index), absent) } ?: absent)
            }
        }
    }

    /**
     * What a server function returns, by its wire type. The function returns the object of a
     * handle, which the writer owns or keeps, behind a presence when nullable.
     */
    fun IrBuilderWithScope.writeReturned(
        value: IrExpression,
        type: IrType,
        writer: IrValueDeclaration
    ): IrExpression = write(value, type, writer, unwrapped = true)

    private fun IrBuilderWithScope.write(
        name: String,
        value: IrExpression,
        writer: IrValueDeclaration
    ): IrExpression {
        val function = leafWriter.function(Name.identifier(name))

        return irCall(function).apply {
            arguments[0] = irGet(writer)
            arguments[1] = value
        }
    }

    // The names of the reader and writer functions of a resource handle or of a server handle:
    // of the object itself, which a server function takes, and of the handle that a model holds.
    private class HandleKind(val name: String, val held: String)

    private fun kindOf(type: IrType): HandleKind = when (type.classOrFail.owner.classId) {
        Remex.Handle.resourceHandle -> resourceKind
        else -> serverHandleKind
    }

    private val resourceKind = HandleKind(name = "Resource", held = "ResourceHandle")
    private val serverHandleKind = HandleKind(name = "Handle", held = "ServerHandle")

    // reader.readResourceHandle<Marker>(), the handle that a model holds. The class bound to its
    // marker is checked where a service takes its resource.
    private fun IrBuilderWithScope.heldHandle(
        type: IrType,
        reader: IrValueDeclaration
    ): IrExpression {
        val marker = (type as IrSimpleType).arguments.single().typeOrNull!!
        val function = leafReader.function(Name.identifier("read${kindOf(type).held}"))

        return irCall(function, type, 1).apply {
            typeArguments[0] = marker
            arguments[0] = irGet(reader)
        }
    }

    // reader.readResource(Concrete::class), for a handle the client passed.
    private fun IrBuilderWithScope.resource(
        type: IrType,
        reader: IrValueDeclaration
    ): IrExpression {
        val marker = (type as IrSimpleType).arguments.single().typeOrNull!!
        val resource = bindings.getValue(marker.classOrFail.owner)
        val function = leafReader.function(Name.identifier("read${kindOf(type).name}"))

        return irCall(function, resource.defaultType, 1).apply {
            typeArguments[0] = resource.defaultType
            arguments[0] = irGet(reader)
            arguments[1] = irKClass(pluginContext, resource)
        }
    }

    /**
     * reader.readNullableLambda { reader.readLambda(...) }, null when the program passes none, or
     * readCallback for a [callback] of the client.
     */
    fun IrBuilderWithScope.readLambda(
        type: IrType,
        reader: IrValueDeclaration,
        callback: Boolean = false
    ): IrExpression {
        if (!type.isMarkedNullable()) {
            return readPresentLambda(type, reader, callback)
        }

        val present = type.makeNotNull()
        val lambdaType = serverLambda(present)
        val parent = scope.getLocalDeclarationParent()
        val function = leafReader.functions.single {
            it.name.asString() == "readNullableLambda"
        }

        val read = irLambda(pluginContext, parent, emptyList(), lambdaType, suspend = false) {
            +irReturn(readPresentLambda(present, reader, callback))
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
        val readLambda = leafReader.functions.single { it.name.asString() == readName }

        val callName = if (suspend) "callSuspend" else "call"
        val call = lambdaCall.functions.single { it.name.asString() == callName }

        val callParameter = Name.identifier("call") to lambdaCall.defaultType
        val parent = scope.getLocalDeclarationParent()

        val function = irLambda(
            pluginContext = pluginContext,
            parent = parent,
            parameters = listOf(callParameter),
            returnType = lambdaType,
            suspend = false
        ) { [lambda] ->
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
        val results = Name.identifier("results") to leafWriter.defaultType

        return irLambda(pluginContext, parent, listOf(results), unit, false) {
            val [writer] = it

            given.zip(values).forEach { [value, valueType] ->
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
        val arguments = Name.identifier("arguments") to leafReader.defaultType

        return irLambda(
            pluginContext = pluginContext,
            parent = parent,
            parameters = listOf(arguments),
            returnType = resultType,
            suspend = false
        ) {
            val [reader] = it

            val value = if (result.isUnit()) {
                irUnit()
            } else {
                read(result, reader, unwrapped = true)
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
    private fun IrBuilderWithScope.stream(
        type: IrType,
        reader: IrValueDeclaration,
        unwrapped: Boolean
    ): IrExpression {
        val element = (type as IrSimpleType).arguments.single().typeOrNull!!
        val elementType = if (unwrapped) bound(element) else element
        val owner = type.classOrFail
        val collector = owner.owner.classId == Kotlinx.Coroutines.Flow.flowCollector
        val name = if (collector) "readFlowCollector" else "readFlow"
        val function = leafReader.functions.single { it.name.asString() == name }
        val streamType =
            if (collector) owner.typeWith(elementType) else flowClass.typeWith(elementType)
        val parent = scope.getLocalDeclarationParent()
        val unit = pluginContext.irBuiltIns.unitType

        // The element of a flow may hold flows, opened from it, so it reads like an input.
        val conversion = if (!collector) {
            val elementReader = Name.identifier("elements") to leafReader.defaultType
            val parameters = listOf(elementReader)

            irLambda(pluginContext, parent, parameters, elementType, false) { [elements] ->
                +irReturn(read(element, elements, unwrapped))
            }
        } else {
            val parameters = listOf(
                Name.identifier("value") to elementType,
                Name.identifier("results") to leafWriter.defaultType
            )

            irLambda(pluginContext, parent, parameters, unit, suspend = false) { [value, results] ->
                +write(irGet(value), element, results, unwrapped = unwrapped)
            }
        }

        return irCall(function.symbol, streamType, 1).apply {
            typeArguments[0] = elementType
            arguments[0] = irGet(reader)
            arguments[1] = conversion
        }
    }

    // reader.readList { elements -> Element(elements.readInt(), ...) }, or readSet. An array is
    // read as a list.
    private fun IrBuilderWithScope.readCollection(
        type: IrType,
        reader: IrValueDeclaration,
        unwrapped: Boolean
    ): IrExpression {
        val element = elementOf(type)
        val elementType = if (unwrapped) bound(element) else element
        val kind = if (type.classOrFail.owner.classId == StandardClassIds.Set) "Set" else "List"
        val function = leafReader.functions.single { it.name.asString() == "read$kind" }
        val elementReader = Name.identifier("elements") to leafReader.defaultType
        val parent = scope.getLocalDeclarationParent()

        val parameters = listOf(elementReader)

        val conversion = irLambda(pluginContext, parent, parameters, elementType, false) {
            val [elements] = it
            +irReturn(read(element, elements, unwrapped))
        }

        val readType = function.returnType.classOrFail.typeWith(elementType)

        return irCall(function.symbol, readType, 1).apply {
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
        unwrapped: Boolean
    ): IrExpression {
        val element = elementOf(type)
        val elementType = if (unwrapped) bound(element) else element
        val owner = type.classOrFail.owner
        val primitive = owner.classId in KotlinPrimitiveArrays
        val kind = if (primitive) "Array" else owner.name.asString()
        val function = leafWriter.functions.single { it.name.asString() == "write$kind" }
        val parent = scope.getLocalDeclarationParent()

        val parameters = listOf(
            Name.identifier("value") to elementType,
            Name.identifier("results") to leafWriter.defaultType
        )

        val unit = pluginContext.irBuiltIns.unitType

        val conversion = irLambda(pluginContext, parent, parameters, unit, suspend = false) {
            val [item, results] = it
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

        // A primitive array is written as the typed array of its elements.
        val elements = irCollectionsCall(
            name = "toTypedArray",
            receiver = value,
            extended = owner.symbol,
            type = pluginContext.irBuiltIns.arrayClass.typeWith(element),
            finder = finder
        )

        return irCall(function.symbol, pluginContext.irBuiltIns.unitType, 1).apply {
            typeArguments[0] = element
            arguments[0] = irGet(writer)
            arguments[1] = elements
            arguments[2] = conversion
        }
    }

    // reader.readMap({ entries -> entries.readString() }, { entries -> Value(...) })
    private fun IrBuilderWithScope.readMap(
        type: IrType,
        reader: IrValueDeclaration,
        unwrapped: Boolean
    ): IrExpression {
        val [key, value] = (type as IrSimpleType).arguments.map { it.typeOrNull!! }
        val mapType = if (unwrapped) bound(type) else type
        val function = leafReader.functions.single { it.name.asString() == "readMap" }
        val parent = scope.getLocalDeclarationParent()
        val entries = listOf(Name.identifier("entries") to leafReader.defaultType)

        // Reads one part of the entry, the key then the value, from the same reader.
        val part = { partType: IrType ->
            val readType = if (unwrapped) bound(partType) else partType

            irLambda(pluginContext, parent, entries, readType, suspend = false) {
                val [entryReader] = it
                +irReturn(read(partType, entryReader, unwrapped))
            }
        }

        return irCall(function.symbol, mapType, 2).apply {
            typeArguments[0] = if (unwrapped) bound(key) else key
            typeArguments[1] = if (unwrapped) bound(value) else value
            arguments[0] = irGet(reader)
            arguments[1] = part(key)
            arguments[2] = part(value)
        }
    }

    // writer.writeMap(map, { key, results -> ... }, { value, results -> ... })
    private fun IrBuilderWithScope.writeMap(
        map: IrExpression,
        type: IrType,
        writer: IrValueDeclaration,
        unwrapped: Boolean
    ): IrExpression {
        val [key, value] = (type as IrSimpleType).arguments.map { it.typeOrNull!! }
        val function = leafWriter.functions.single { it.name.asString() == "writeMap" }
        val parent = scope.getLocalDeclarationParent()
        val unit = pluginContext.irBuiltIns.unitType

        // Writes one part of the entry, the key then the value, to the same writer.
        val part = { partType: IrType ->
            val parameters = listOf(
                Name.identifier("value") to if (unwrapped) bound(partType) else partType,
                Name.identifier("results") to leafWriter.defaultType
            )

            irLambda(pluginContext, parent, parameters, unit, suspend = false) {
                val [item, results] = it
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

    // private fun readTree0(reader): Tree<Int>, created once, before its body may call it. One of
    // a generic function takes the shapes of the type arguments its model holds, and holds their
    // values as Any. One of the adapter of a generic model takes the adapters of those type
    // arguments, and is erased the same way, since it is out of the adapter.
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
        declare(function)

        val values = parameters.mapIndexed { index, type ->
            function.addValueParameter("value$index", type)
        }

        val generics = genericsOf(recursion.type)
        val intType = pluginContext.irBuiltIns.intType

        val shapes = generics.associateWith { parameter ->
            val name = parameter.owner.name.asString().lowercase()
            function.addValueParameter("${name}Shape", intType)
        }

        val adapters = adaptersOf(recursion.type).mapValues { [parameter, adapter] ->
            val name = parameter.owner.name.asString().lowercase()
            val held = function.addValueParameter("${name}Adapter", adapter.type)

            ArgumentAdapter(adapter.type) { irGet(held) }
        }

        val erased = generics + argumentAdapters.keys

        recursiveFunctions[recursion] = function
        function.buildBody(pluginContext) {
            withShapes(shapes) {
                withArguments(adapters) { body(values) }
            }
        }

        function.erase(erased)
        return function
    }

    // function(arguments), then the shapes or the adapters of the type arguments its model
    // holds.
    private fun IrBuilderWithScope.recursiveCall(
        function: IrSimpleFunction,
        type: IrType,
        arguments: List<IrExpression>
    ): IrExpression {
        val shapes = genericsOf(type).map { irGet(shapes.getValue(it)) }
        val adapters = adaptersOf(type).values.map { it.get(this) }

        return irCall(function.symbol, function.returnType.takeIf { it.isUnit() } ?: type).apply {
            buildList {
                addAll(arguments)
                addAll(shapes)
                addAll(adapters)
            }.forEachIndexed { index, argument ->
                this.arguments[index] = argument
            }
        }
    }

    // The adapters of the type parameters of the generic model that the type holds.
    private fun adaptersOf(type: IrType): Map<IrTypeParameterSymbol, ArgumentAdapter> =
        argumentAdapters.filterKeys { type.holds(it) }

    // The type parameters of the generic function that the type holds, in their order.
    private fun genericsOf(type: IrType): List<IrTypeParameterSymbol> =
        shapes.keys.filter { type.holds(it) }

    private fun IrType.holds(parameter: IrTypeParameterSymbol): Boolean {
        val arguments = (this as? IrSimpleType)?.arguments.orEmpty().mapNotNull { it.typeOrNull }
        return classifierOrNull == parameter || arguments.any { it.holds(parameter) }
    }

    /**
     * Erases the type [parameters] of a generic function in the code written for it, to the Any?
     * that the server holds their values as, null for a null value of a nullable type argument.
     */
    fun IrElement.erase(parameters: Collection<IrTypeParameterSymbol>) {
        substituteTypes(parameters.associateWith { pluginContext.irBuiltIns.anyNType })
    }

    // reader.readSealed(key, first, count) { index, fields -> when (index) { 0 -> Integer(fields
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
        val function = leafReader.functions.single { it.name.asString() == name }
        val parent = scope.getLocalDeclarationParent()

        val parameters = listOf(
            Name.identifier("index") to pluginContext.irBuiltIns.intType,
            Name.identifier("fields") to leafReader.defaultType
        )

        val read = irLambda(pluginContext, parent, parameters, modelType, suspend = false) {
            val [index, fields] = it

            val branches = cases.mapIndexed { position, [_, case] ->
                val value = read(case.defaultType, fields)

                if (position == cases.lastIndex) {
                    irElseBranch(value)
                } else {
                    irBranch(irEquals(irGet(index), irInt(position)), value)
                }
            }

            // A sealed model that no case extends has no value, so the reader refuses every one
            // before it gets here.
            val noCase = irCall(pluginContext.irBuiltIns.noWhenBranchMatchedExceptionSymbol)

            +irReturn(if (cases.isEmpty()) noCase else irWhen(modelType, branches))
        }

        return irCall(function.symbol, if (nullable) type.makeNullable() else type, 1).apply {
            typeArguments[0] = modelType
            arguments[0] = irGet(reader)
            arguments[1] = irKClass(pluginContext, model.caseRoot)
            arguments[2] = irShort(cases.firstOrNull()?.first ?: 0)
            arguments[3] = irInt(cases.size)
            arguments[4] = read
        }
    }

    // when (value) { is Integer -> writer.writeSealed(Type::class, 0, value) { case, results ->
    // ... } ... }, and null writes a null leaf for a nullable value.
    private fun IrBuilderWithScope.writeSealed(
        value: IrExpression,
        type: IrType,
        writer: IrValueDeclaration,
        nullable: Boolean
    ): IrExpression = irBlock {
        val sealed = irTemporary(value)
        val unit = pluginContext.irBuiltIns.unitType
        val parent = scope.getLocalDeclarationParent()
        val write = leafWriter.functions.single { it.name.asString() == "writeSealed" }

        val writeNull = leafWriter.functions.single {
            it.name.asString() == "writeNullSealed"
        }

        val absent = irBranch(
            irEqualsNull(irGet(sealed)),
            irCall(writeNull.symbol).apply { arguments[0] = irGet(writer) }
        )

        val model = type.classOrFail.owner

        val cases = model.sealedCases().map { [index, case] ->
            val caseType = case.defaultType

            val parameters = listOf(
                Name.identifier("value") to caseType,
                Name.identifier("results") to leafWriter.defaultType
            )

            val fields = irLambda(pluginContext, parent, parameters, unit, suspend = false) {
                val [item, results] = it
                +write(irGet(item), caseType, results)
            }

            irBranch(
                irIs(irGet(sealed), caseType),
                irCall(write.symbol, unit, 1).apply {
                    typeArguments[0] = caseType
                    arguments[0] = irGet(writer)
                    arguments[1] = irKClass(pluginContext, model.caseRoot)
                    arguments[2] = irShort(index)
                    arguments[3] = irImplicitCast(irGet(sealed), caseType)
                    arguments[4] = fields
                }
            )
        }

        val branches = if (nullable) listOf(absent) + cases else cases

        // A sealed model that no case extends has no value to write. A when without a branch
        // would crash the Kotlin/Native backend.
        if (branches.isNotEmpty()) {
            +irWhen(unit, branches)
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Codecs of models
    ///////////////////////////////////////////////////////////////////////////

    /**
     * The body of LeafReader.read() in the codec of a model of the [type]: the model built from
     * its fields, a sealed value by its case, an object itself. A [nullable] read is the one of a
     * sealed value, null in its own leaf.
     */
    fun IrBuilderWithScope.readBody(
        type: IrType,
        reader: IrValueDeclaration,
        nullable: Boolean
    ): IrExpression {
        val model = type.classOrFail.owner

        return when {
            model.isSealedModel -> readSealed(type, reader, nullable)
            model.kind == ClassKind.OBJECT -> irGetObject(model.symbol)
            else -> readModel(type, reader, unwrapped = false)
        }
    }

    /**
     * The body of LeafWriter.write(value) in the codec of a model of the [type].
     */
    fun IrBuilderWithScope.writeBody(
        value: IrExpression,
        type: IrType,
        writer: IrValueDeclaration,
        nullable: Boolean
    ): IrExpression = if (type.classOrFail.owner.isSealedModel) {
        writeSealed(value, type, writer, nullable)
    } else {
        writeModel(value, type, writer, unwrapped = false)
    }

    /**
     * The body of Leaves.absent() in the codec of a model of the [type].
     */
    fun IrBuilderWithScope.absentBody(type: IrType, side: IrValueDeclaration): IrExpression =
        if (type.classOrFail.owner.isSealedModel) {
            absentLeaf(side)
        } else {
            absentModel(type, side, unwrapped = false)
        }

    // The object holding the codec of a model or of a sealed value: the companion of its class,
    // or an object model itself. Null for a value that the reader and the writer take in place,
    // and for a generic model, a pair or a triple, which have none.
    private fun codecOf(type: IrType, owner: IrClass): IrClass? {
        val inPlace = type.isLambda || owner.classId in streams ||
                owner.classId in KotlinCollections || owner.classId == StandardClassIds.Map ||
                owner.classId in HandleTypes

        // A sealed model made of objects is not the composite its automatic mapper would make.
        if (inPlace || !owner.isSealedModel && composites.mapperOf(owner, finder) != null) {
            return null
        }

        return owner.adapterObject?.takeIf { it.defaultType.isSubtypeOfClass(leafCodec.symbol) }
    }

    // Model.read(reader), the function of the codec named [name] called on its [codec] object
    // with the reader, the writer or the leaves as its extension [receiver]. The call names the
    // function of the object, which is final, so no side dispatches it through the interface.
    private fun IrBuilderWithScope.codecCall(
        codec: IrClass,
        name: Name,
        receiver: IrExpression,
        value: IrExpression? = null
    ): IrExpression {
        val declared = leafCodec.functions.single { it.name == name }

        val function = codec.functions.firstOrNull { it.overrides(declared) } ?: declared

        return irCall(function.symbol).apply {
            arguments[0] = irGetObjectValue(codec.defaultType, codec.symbol)
            arguments[1] = receiver
            value?.let { arguments[2] = it }
        }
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

/**
 * How a field travels. A defaulted field is null when left out. A defaulted nullable field may be
 * null itself, so a presence before it is null when it is left out.
 */
internal enum class FieldKind { Regular, Defaulted, DefaultedNullable }

/**
 * How each field of the model travels. Only the fields of a model that says so may be left out.
 */
internal fun IrClass.fieldKinds(): List<FieldKind> {
    val parameters = primaryConstructor?.parameters.orEmpty()
    val input = hasAnnotation(Remex.Annotation.Defaulted.classId.asSingleFqName())

    return parameters.map { kind(it, input) }
}

private fun kind(parameter: IrValueParameter, input: Boolean): FieldKind = when {
    !input || parameter.defaultValue == null -> Regular
    parameter.type.isMarkedNullable() -> DefaultedNullable
    else -> Defaulted
}

///////////////////////////////////////////////////////////////////////////
// Server types
///////////////////////////////////////////////////////////////////////////

private val HandleTypes = setOf(Remex.Handle.resourceHandle, Remex.Handle.serverHandle)

/**
 * The type a server implementation takes or returns for a wire type: a handle is the type bound
 * to its marker, in the collections, maps, pairs, triples, flows and lambdas it is part of too.
 * A model keeps its handles, as declared.
 */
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

private enum class Access { Read, Write, Absent }

private val ReadGeneric = Name.identifier("readGeneric")
private val ReadNullableGeneric = Name.identifier("readNullableGeneric")
private val WriteGeneric = Name.identifier("writeGeneric")
private val WriteNullableGeneric = Name.identifier("writeNullableGeneric")
private val Codec = Remex.Adapter.LeafCodec
private val KnownFields = Name.identifier("knownFields")
private val Absent = Name.identifier("absent")
private val AbsentFlow = Name.identifier("absentFlow")
private val AbsentFlowCollector = Name.identifier("absentFlowCollector")
private val AbsentCallback = Name.identifier("absentCallback")
private val AbsentGeneric = Name.identifier("absentGeneric")
