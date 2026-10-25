package shuttle.client.adapter

import shuttle.adapter.ExportAdapter
import shuttle.adapter.Exporter
import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.reference.BuiltinType
import shuttle.client.compiler.reference.OptionalReferenceImpl
import shuttle.client.compiler.variable.VariableRegistry
import shuttle.client.dsl.reference.BuiltinReference
import shuttle.client.dsl.reference.OptionalReference
import shuttle.client.field.ExportField
import shuttle.client.field.FieldGetter
import shuttle.utils.closeable.UnsafeCloseableScope
import shuttle.instruction.PullExceptionInstruction
import shuttle.primitive.BooleanPrimitive
import shuttle.primitive.ByteArrayPrimitive
import shuttle.primitive.BytePrimitive
import shuttle.primitive.CharPrimitive
import shuttle.primitive.DoublePrimitive
import shuttle.primitive.FloatPrimitive
import shuttle.primitive.IntPrimitive
import shuttle.primitive.LongPrimitive
import shuttle.primitive.OptionalPrimitive
import shuttle.primitive.Primitive
import shuttle.primitive.ShortPrimitive
import shuttle.primitive.StringPrimitive
import shuttle.toShortChecking
import shuttle.value.ValueType
import kotlin.jvm.JvmName
import kotlin.reflect.KProperty1

internal class ExporterImpl<Root, Export>(
    private val getter: FieldGetter<Root, Export>,
    private val fields: ExportFields<Root>,
    private val registeredPaths: MutableSet<String> = mutableSetOf(),
    private val parentPath: String? = null
) : Exporter<Export>,
    UnsafeCloseableScope() {

    private inline fun <R> exportUnique(
        path: String,
        block: (path: String) -> R
    ): R = notClosed {
        val path = parentPath?.let { "$it.${path}" } ?: path

        check(registeredPaths.add(path)) {
            "Property at $path was already exported"
        }

        block(path)
    }

    private inline fun <R> createExport(
        path: String,
        valueType: ValueType<*>,
        getter: FieldGetter<Root, Primitive>,
        block: (Operand) -> R
    ): R = block(fields.add(path, valueType, getter))

    ///////////////////////////////////////////////////////////////////////////
    // Regular
    ///////////////////////////////////////////////////////////////////////////

    override fun <T> export(
        property: KProperty1<Export, T>,
        adapter: ExportAdapter<T, *>
    ): T = exportUnique(property.name) { path ->
        ExporterImpl(
            getter = getter.then(property),
            fields = fields,
            registeredPaths = registeredPaths,
            parentPath = path
        ).use { scope ->
            adapter.run { scope.describe() }
        }
    }

    private fun <P : BuiltinReference<P>> exportRegular(
        property: KProperty1<Export, Primitive>,
        type: BuiltinType<*, P>
    ): P = exportUnique(property.name) { path ->
        createExport(path, type.valueType, getter.then(property), type::invoke)
    }

    override fun export(property: KProperty1<Export, BooleanPrimitive>): BooleanPrimitive =
        exportRegular(property, BuiltinType.Boolean)

    override fun export(property: KProperty1<Export, BytePrimitive>): BytePrimitive =
        exportRegular(property, BuiltinType.Byte)

    override fun export(property: KProperty1<Export, ShortPrimitive>): ShortPrimitive =
        exportRegular(property, BuiltinType.Short)

    override fun export(property: KProperty1<Export, IntPrimitive>): IntPrimitive =
        exportRegular(property, BuiltinType.Int)

    override fun export(property: KProperty1<Export, LongPrimitive>): LongPrimitive =
        exportRegular(property, BuiltinType.Long)

    override fun export(property: KProperty1<Export, FloatPrimitive>): FloatPrimitive =
        exportRegular(property, BuiltinType.Float)

    override fun export(property: KProperty1<Export, DoublePrimitive>): DoublePrimitive =
        exportRegular(property, BuiltinType.Double)

    override fun export(property: KProperty1<Export, CharPrimitive>): CharPrimitive =
        exportRegular(property, BuiltinType.Char)

    override fun export(property: KProperty1<Export, StringPrimitive>): StringPrimitive =
        exportRegular(property, BuiltinType.String)

    override fun export(property: KProperty1<Export, ByteArrayPrimitive>): ByteArrayPrimitive =
        exportRegular(property, BuiltinType.ByteArray)

    ///////////////////////////////////////////////////////////////////////////
    // Optional
    ///////////////////////////////////////////////////////////////////////////

    private fun <P : BuiltinReference<P>> exportOptional(
        property: KProperty1<Export, Primitive>,
        type: BuiltinType<*, P>
    ): OptionalReference<P> = exportUnique(property.name) { path ->
        createExport(path, ValueType.nullable(type.valueType), getter.then(property)) { operand ->
            OptionalReferenceImpl(type, operand)
        }
    }

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportOptionalBoolean")
    override fun export(
        property: KProperty1<Export, OptionalPrimitive<BooleanPrimitive>>
    ): OptionalPrimitive<BooleanPrimitive> = exportOptional(property, BuiltinType.Boolean)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportOptionalByte")
    override fun export(
        property: KProperty1<Export, OptionalPrimitive<BytePrimitive>>
    ): OptionalPrimitive<BytePrimitive> = exportOptional(property, BuiltinType.Byte)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportOptionalShort")
    override fun export(
        property: KProperty1<Export, OptionalPrimitive<ShortPrimitive>>
    ): OptionalPrimitive<ShortPrimitive> = exportOptional(property, BuiltinType.Short)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportOptionalInt")
    override fun export(
        property: KProperty1<Export, OptionalPrimitive<IntPrimitive>>
    ): OptionalPrimitive<IntPrimitive> = exportOptional(property, BuiltinType.Int)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportOptionalLong")
    override fun export(
        property: KProperty1<Export, OptionalPrimitive<LongPrimitive>>
    ): OptionalPrimitive<LongPrimitive> = exportOptional(property, BuiltinType.Long)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportOptionalFloat")
    override fun export(
        property: KProperty1<Export, OptionalPrimitive<FloatPrimitive>>
    ): OptionalPrimitive<FloatPrimitive> = exportOptional(property, BuiltinType.Float)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportOptionalDouble")
    override fun export(
        property: KProperty1<Export, OptionalPrimitive<DoublePrimitive>>
    ): OptionalPrimitive<DoublePrimitive> = exportOptional(property, BuiltinType.Double)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportOptionalChar")
    override fun export(
        property: KProperty1<Export, OptionalPrimitive<CharPrimitive>>
    ): OptionalPrimitive<CharPrimitive> = exportOptional(property, BuiltinType.Char)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportOptionalString")
    override fun export(
        property: KProperty1<Export, OptionalPrimitive<StringPrimitive>>
    ): OptionalPrimitive<StringPrimitive> = exportOptional(property, BuiltinType.String)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportOptionalByteArray")
    override fun export(
        property: KProperty1<Export, OptionalPrimitive<ByteArrayPrimitive>>
    ): OptionalPrimitive<ByteArrayPrimitive> = exportOptional(property, BuiltinType.ByteArray)
}

// Receives each exported field and gives the operand that reads it.
internal fun interface ExportFields<Root> {

    fun add(path: String, valueType: ValueType<*>, getter: FieldGetter<Root, Primitive>): Operand

    companion object {

        // Into new locals, which the invocable writes before returning.
        fun <Root> locals(
            registry: VariableRegistry,
            exports: MutableList<ExportField<Root>>
        ) = ExportFields { path, valueType, getter ->
            registry.createLocal(path, valueType, temporary = true).also { variable ->
                exports += ExportField(getter, variable)
            }
        }
    }
}

// Each field reads its leaf from the throwable when used.
internal fun <T> ExportAdapter<T, *>.pulledFrom(throwable: Operand): T {
    var field = 0

    val fields = ExportFields<T> { _, _, _ ->
        val index = field++.toShortChecking { "Reached the maximum number of fault fields" }

        Operand { block ->
            throwable.emit(block)
            block.addInstruction(PullExceptionInstruction(index))
        }
    }

    return ExporterImpl(FieldGetter.self(), fields).use { scope ->
        scope.describe()
    }
}

// The getters of the exported fields, in export order, without creating locals.
internal fun <T> ExportAdapter<T, *>.fieldGetters(): List<FieldGetter<T, Primitive>> = buildList {
    val fields = ExportFields { _, _, getter ->
        add(getter)
        Operand { error("Listed fields have no value") }
    }

    ExporterImpl(FieldGetter.self(), fields).use { scope ->
        val _ = scope.describe()
    }
}