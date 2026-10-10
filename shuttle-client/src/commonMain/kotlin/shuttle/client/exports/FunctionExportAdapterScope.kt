package shuttle.client.exports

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
import shuttle.client.compiler.reference.Reference.Primitive
import shuttle.client.compiler.variable.VariableRegistry
import shuttle.client.compiler.variable.WritableVariable
import shuttle.closeable.UnsafeCloseableScope
import kotlin.reflect.KProperty1

internal class FunctionExportAdapterScope<Export>(
    private val registry: VariableRegistry,
    private val variables: MutableList<WritableVariable<*>>
) : FunctionExportAdapter.Scope<Export>,
    UnsafeCloseableScope() {

    private fun <P : Primitive<*, P>> export(
        metadata: PrimitiveMetadata<*, P>,
        property: KProperty1<Export, P>
    ): P = notClosed {
        val variable = registry.createUninitialized(property.name, metadata.type)
        variables.add(variable)
        return metadata.factory(variable)
    }

    override fun export(property: KProperty1<Export, BooleanReference>): BooleanReference =
        export(boolean, property)

    override fun export(property: KProperty1<Export, ByteReference>): ByteReference =
        export(byte, property)

    override fun export(property: KProperty1<Export, ShortReference>): ShortReference =
        export(short, property)

    override fun export(property: KProperty1<Export, IntReference>): IntReference =
        export(int, property)

    override fun export(property: KProperty1<Export, LongReference>): LongReference =
        export(long, property)

    override fun export(property: KProperty1<Export, FloatReference>): FloatReference =
        export(float, property)

    override fun export(property: KProperty1<Export, DoubleReference>): DoubleReference =
        export(double, property)

    override fun export(property: KProperty1<Export, CharReference>): CharReference =
        export(char, property)

    override fun export(property: KProperty1<Export, StringReference>): StringReference =
        export(string, property)

    override fun export(property: KProperty1<Export, NullableStringReference>): NullableStringReference =
        export(nullableString, property)

    override fun export(property: KProperty1<Export, ByteArrayReference>): ByteArrayReference =
        export(byteArray, property)
}