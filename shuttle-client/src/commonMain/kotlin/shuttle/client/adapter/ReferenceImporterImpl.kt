package shuttle.client.adapter

import kotlinx.coroutines.flow.Flow
import shuttle.adapters.ImportAdapter
import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.reference.FlowReferenceImpl
import shuttle.client.compiler.reference.operand.ElementImportSource
import shuttle.client.compiler.reference.operand.ImportSource
import shuttle.client.compiler.reference.PrimitiveType
import shuttle.client.dsl.reference.BooleanReference
import shuttle.client.dsl.reference.ByteArrayReference
import shuttle.client.dsl.reference.ByteReference
import shuttle.client.dsl.reference.CharReference
import shuttle.client.dsl.reference.DoubleReference
import shuttle.client.dsl.reference.FloatReference
import shuttle.client.dsl.reference.FlowReference
import shuttle.client.dsl.reference.IntReference
import shuttle.client.dsl.reference.LongReference
import shuttle.client.compiler.reference.OptionalReferenceImpl
import shuttle.client.dsl.reference.BuiltinReference
import shuttle.client.dsl.reference.ShortReference
import shuttle.client.dsl.reference.StringReference
import shuttle.client.field.FieldGetter
import shuttle.closeable.UnsafeCloseableScope
import shuttle.value.ValueType
import kotlin.jvm.JvmName
import kotlin.reflect.KProperty1
import shuttle.client.dsl.reference.OptionalReference as Optional

internal class ReferenceImporterImpl<Root, Input>(
    private val source: ImportSource<Root>,
    private val getter: FieldGetter<Root, Input>,
    private val registeredPaths: MutableSet<String> = mutableSetOf(),
    private val parentPath: String? = null
) : ReferenceImporter<Input>,
    UnsafeCloseableScope() {

    private inline fun <R> importUnique(
        path: String,
        block: (path: String) -> R
    ): R = notClosed {
        val path = parentPath?.let { "$it.${path}" } ?: path

        check(registeredPaths.add(path)) {
            "Property at $path was already imported"
        }

        block(path)
    }

    private inline fun <T, R> createField(
        path: String,
        valueType: ValueType<T>,
        getter: FieldGetter<Root, T>,
        block: (Operand) -> R
    ): R = block(source.field(path, valueType, getter))

    ///////////////////////////////////////////////////////////////////////////
    // Regular
    ///////////////////////////////////////////////////////////////////////////

    private inline fun <T : Any, I> importNested(
        property: KProperty1<Input, T>,
        create: (ReferenceImporterImpl<Root, T>) -> I
    ): I = importUnique(property.name) { path ->
        ReferenceImporterImpl(
            source = source,
            getter = getter.then(property),
            registeredPaths = registeredPaths,
            parentPath = path
        ).use(create)
    }

    override fun <T : Any, I> import(
        property: KProperty1<Input, T>,
        adapter: ImportAdapter<T, I>
    ): I = importNested(property) { scope -> adapter.run { scope.create() } }

    override fun <T : Any, I> import(
        property: KProperty1<Input, T>,
        adapter: ReferenceImportAdapter<T, I>
    ): I = importNested(property) { scope -> adapter.run { scope.create() } }

    private fun <T : Any, P : BuiltinReference<P>> importRegular(
        property: KProperty1<Input, T>,
        type: PrimitiveType<T, P>
    ): P = importUnique(property.name) { path ->
        createField(path, type.valueType, getter.then(property), type::invoke)
    }

    override fun import(property: KProperty1<Input, Boolean>): BooleanReference =
        importRegular(property, boolean)

    override fun import(property: KProperty1<Input, Byte>): ByteReference =
        importRegular(property, byte)

    override fun import(property: KProperty1<Input, Short>): ShortReference =
        importRegular(property, short)

    override fun import(property: KProperty1<Input, Int>): IntReference =
        importRegular(property, int)

    override fun import(property: KProperty1<Input, Long>): LongReference =
        importRegular(property, long)

    override fun import(property: KProperty1<Input, Float>): FloatReference =
        importRegular(property, float)

    override fun import(property: KProperty1<Input, Double>): DoubleReference =
        importRegular(property, double)

    override fun import(property: KProperty1<Input, Char>): CharReference =
        importRegular(property, char)

    override fun import(property: KProperty1<Input, String>): StringReference =
        importRegular(property, string)

    override fun import(property: KProperty1<Input, ByteArray>): ByteArrayReference =
        importRegular(property, byteArray)

    ///////////////////////////////////////////////////////////////////////////
    // Optional
    ///////////////////////////////////////////////////////////////////////////

    private fun <T : Any, P : BuiltinReference<P>> importOptional(
        property: KProperty1<Input, T?>,
        type: PrimitiveType<T, P>
    ): Optional<P> = importUnique(property.name) { path ->
        createField(path, ValueType.nullable(type.valueType), getter.then(property)) { operand ->
            OptionalReferenceImpl(type, operand)
        }
    }

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importOptionalBoolean")
    override fun import(property: KProperty1<Input, Boolean?>): Optional<BooleanReference> =
        importOptional(property, boolean)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importOptionalByte")
    override fun import(property: KProperty1<Input, Byte?>): Optional<ByteReference> =
        importOptional(property, byte)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importOptionalShort")
    override fun import(property: KProperty1<Input, Short?>): Optional<ShortReference> =
        importOptional(property, short)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importOptionalInt")
    override fun import(property: KProperty1<Input, Int?>): Optional<IntReference> =
        importOptional(property, int)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importOptionalLong")
    override fun import(property: KProperty1<Input, Long?>): Optional<LongReference> =
        importOptional(property, long)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importOptionalFloat")
    override fun import(property: KProperty1<Input, Float?>): Optional<FloatReference> =
        importOptional(property, float)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importOptionalDouble")
    override fun import(property: KProperty1<Input, Double?>): Optional<DoubleReference> =
        importOptional(property, double)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importOptionalChar")
    override fun import(property: KProperty1<Input, Char?>): Optional<CharReference> =
        importOptional(property, char)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importOptionalString")
    override fun import(property: KProperty1<Input, String?>): Optional<StringReference> =
        importOptional(property, string)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importOptionalByteArray")
    override fun import(property: KProperty1<Input, ByteArray?>): Optional<ByteArrayReference> =
        importOptional(property, byteArray)

    ///////////////////////////////////////////////////////////////////////////
    // Flow
    ///////////////////////////////////////////////////////////////////////////

    private fun <T, E> importFlowReference(
        property: KProperty1<Input, Flow<T>>,
        convertElement: (ReferenceImporterImpl<T, T>) -> E
    ): FlowReference<E> = importUnique(property.name) { path ->
        val convert = { elementSource: ImportSource<T> ->
            ReferenceImporterImpl(
                source = elementSource,
                getter = FieldGetter.self(),
                parentPath = path
            ).use(convertElement)
        }

        val handle = source.stream(getter.then(property)) { elementSource ->
            val _ = convert(elementSource)
        }

        FlowReferenceImpl(handle) { iteration ->
            convert(ElementImportSource(iteration))
        }
    }

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlow")
    override fun <T : Any, E> import(
        property: KProperty1<Input, Flow<T>>,
        adapter: ImportAdapter<T, E>
    ): FlowReference<E> = importFlowReference(property) { scope ->
        adapter.run { scope.create() }
    }

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlow")
    override fun <T : Any, E> import(
        property: KProperty1<Input, Flow<T>>,
        adapter: ReferenceImportAdapter<T, E>
    ): FlowReference<E> = importFlowReference(property) { scope ->
        adapter.run { scope.create() }
    }

    private fun <T : Any, P : BuiltinReference<P>> importFlow(
        property: KProperty1<Input, Flow<T>>,
        type: PrimitiveType<T, P>
    ): FlowReference<P> = importFlowReference(property) { scope ->
        scope.createField("value", type.valueType, FieldGetter.self(), type::invoke)
    }

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowBoolean")
    override fun import(property: KProperty1<Input, Flow<Boolean>>): FlowReference<BooleanReference> =
        importFlow(property, boolean)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowByte")
    override fun import(property: KProperty1<Input, Flow<Byte>>): FlowReference<ByteReference> =
        importFlow(property, byte)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowShort")
    override fun import(property: KProperty1<Input, Flow<Short>>): FlowReference<ShortReference> =
        importFlow(property, short)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowInt")
    override fun import(property: KProperty1<Input, Flow<Int>>): FlowReference<IntReference> =
        importFlow(property, int)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowLong")
    override fun import(property: KProperty1<Input, Flow<Long>>): FlowReference<LongReference> =
        importFlow(property, long)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowFloat")
    override fun import(property: KProperty1<Input, Flow<Float>>): FlowReference<FloatReference> =
        importFlow(property, float)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowDouble")
    override fun import(property: KProperty1<Input, Flow<Double>>): FlowReference<DoubleReference> =
        importFlow(property, double)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowChar")
    override fun import(property: KProperty1<Input, Flow<Char>>): FlowReference<CharReference> =
        importFlow(property, char)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowString")
    override fun import(property: KProperty1<Input, Flow<String>>): FlowReference<StringReference> =
        importFlow(property, string)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowByteArray")
    override fun import(property: KProperty1<Input, Flow<ByteArray>>): FlowReference<ByteArrayReference> =
        importFlow(property, byteArray)

    private fun <T : Any, P : BuiltinReference<P>> importOptionalFlow(
        property: KProperty1<Input, Flow<T?>>,
        type: PrimitiveType<T, P>
    ): FlowReference<Optional<P>> = importFlowReference(property) { scope ->
        scope.createField("value", ValueType.nullable(type.valueType), FieldGetter.self()) { operand ->
            OptionalReferenceImpl(type, operand)
        }
    }

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowOptionalBoolean")
    override fun import(
        property: KProperty1<Input, Flow<Boolean?>>
    ): FlowReference<Optional<BooleanReference>> = importOptionalFlow(property, boolean)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowOptionalByte")
    override fun import(
        property: KProperty1<Input, Flow<Byte?>>
    ): FlowReference<Optional<ByteReference>> = importOptionalFlow(property, byte)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowOptionalShort")
    override fun import(
        property: KProperty1<Input, Flow<Short?>>
    ): FlowReference<Optional<ShortReference>> = importOptionalFlow(property, short)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowOptionalInt")
    override fun import(
        property: KProperty1<Input, Flow<Int?>>
    ): FlowReference<Optional<IntReference>> = importOptionalFlow(property, int)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowOptionalLong")
    override fun import(
        property: KProperty1<Input, Flow<Long?>>
    ): FlowReference<Optional<LongReference>> = importOptionalFlow(property, long)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowOptionalFloat")
    override fun import(
        property: KProperty1<Input, Flow<Float?>>
    ): FlowReference<Optional<FloatReference>> = importOptionalFlow(property, float)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowOptionalDouble")
    override fun import(
        property: KProperty1<Input, Flow<Double?>>
    ): FlowReference<Optional<DoubleReference>> = importOptionalFlow(property, double)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowOptionalChar")
    override fun import(
        property: KProperty1<Input, Flow<Char?>>
    ): FlowReference<Optional<CharReference>> = importOptionalFlow(property, char)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowOptionalString")
    override fun import(
        property: KProperty1<Input, Flow<String?>>
    ): FlowReference<Optional<StringReference>> = importOptionalFlow(property, string)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowOptionalByteArray")
    override fun import(
        property: KProperty1<Input, Flow<ByteArray?>>
    ): FlowReference<Optional<ByteArrayReference>> = importOptionalFlow(property, byteArray)
}