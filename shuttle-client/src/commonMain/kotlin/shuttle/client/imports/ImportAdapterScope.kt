package shuttle.client.imports

import shuttle.client.compiler.evaluation.BooleanReference
import shuttle.client.compiler.primitive.PrimitiveMetadata
import shuttle.client.compiler.primitive.array.ByteArrayReference
import shuttle.client.compiler.primitive.char.CharReference
import shuttle.client.compiler.primitive.number.ByteReference
import shuttle.client.compiler.primitive.number.DoubleReference
import shuttle.client.compiler.primitive.number.FloatReference
import shuttle.client.compiler.primitive.number.IntReference
import shuttle.client.compiler.primitive.number.LongReference
import shuttle.client.compiler.primitive.number.ShortReference
import shuttle.client.compiler.primitive.string.NullableStringReference
import shuttle.client.compiler.primitive.string.StringReference
import shuttle.client.compiler.reference.Reference
import shuttle.client.compiler.variable.PullSource
import shuttle.client.compiler.variable.VariableRegistry
import shuttle.closeable.UnsafeCloseableScope
import kotlin.reflect.KProperty1

internal class ImportAdapterScope<Input>(
    private val registry: VariableRegistry,
    private val pullers: MutableMap<Short, Puller<Input, *>>
) : ImportAdapter.Scope<Input>,
    UnsafeCloseableScope() {

    private fun <T, P : Reference.Primitive<T, P>> import(
        metadata: PrimitiveMetadata<T, P>,
        property: KProperty1<Input, T>
    ): P = notClosed {
        val variable = registry.createImported(property.name, metadata.type)
        val puller = Puller(property, variable.type)

        check(pullers.put(variable.index, puller) == null) {
            "A puller is already associated with the given variable"
        }

        return metadata.factory(PullSource(variable))
    }

    override fun import(property: KProperty1<Input, Boolean>): BooleanReference =
        import(boolean, property)

    override fun import(property: KProperty1<Input, Byte>): ByteReference =
        import(byte, property)

    override fun import(property: KProperty1<Input, Short>): ShortReference =
        import(short, property)

    override fun import(property: KProperty1<Input, Int>): IntReference =
        import(int, property)

    override fun import(property: KProperty1<Input, Long>): LongReference =
        import(long, property)

    override fun import(property: KProperty1<Input, Float>): FloatReference =
        import(float, property)

    override fun import(property: KProperty1<Input, Double>): DoubleReference =
        import(double, property)

    override fun import(property: KProperty1<Input, Char>): CharReference =
        import(char, property)

    override fun import(property: KProperty1<Input, String>): StringReference =
        import(string, property)

    override fun import(property: KProperty1<Input, String?>): NullableStringReference =
        import(nullableString, property)

    override fun import(property: KProperty1<Input, ByteArray>): ByteArrayReference =
        import(byteArray, property)
}