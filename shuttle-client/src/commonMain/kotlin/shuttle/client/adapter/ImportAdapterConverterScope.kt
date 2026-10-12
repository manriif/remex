package shuttle.client.adapter

import shuttle.client.compiler.reference.PrimitiveType
import shuttle.client.dsl.reference.ByteArrayReference
import shuttle.client.dsl.reference.CharReference
import shuttle.client.dsl.reference.BooleanReference
import shuttle.client.dsl.reference.ByteReference
import shuttle.client.dsl.reference.DoubleReference
import shuttle.client.dsl.reference.FloatReference
import shuttle.client.dsl.reference.IntReference
import shuttle.client.dsl.reference.LongReference
import shuttle.client.dsl.reference.ShortReference
import shuttle.client.dsl.reference.StringReference
import shuttle.client.dsl.reference.PrimitiveReference
import shuttle.client.compiler.variable.PullOperand
import shuttle.client.compiler.variable.VariableRegistry
import shuttle.closeable.UnsafeCloseableScope
import kotlin.reflect.KProperty1

internal class ImportAdapterConverterScope<Input>(
    private val registry: VariableRegistry,
    private val imports: MutableMap<KProperty1<Input, *>, ImportEntry<Input, *>>
) : ImportAdapter.ConverterScope<Input>,
    UnsafeCloseableScope() {

    private fun <T, P : PrimitiveReference<T, P>> import(
        type: PrimitiveType<T, P>,
        property: KProperty1<Input, T>
    ): P = notClosed {
        val variable = registry.createUninitialized(property.name, type.valueType)
        val reference = type(PullOperand(variable))
        val import = ImportEntry(property, variable)

        check(imports.put(property, import) == null) {
            "Property $property was already imported"
        }

        return reference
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

    override fun import(property: KProperty1<Input, ByteArray>): ByteArrayReference =
        import(byteArray, property)
}