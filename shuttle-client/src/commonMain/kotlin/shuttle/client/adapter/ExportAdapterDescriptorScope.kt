package shuttle.client.adapter

import shuttle.client.dsl.reference.BooleanReference
import shuttle.client.compiler.reference.PrimitiveType
import shuttle.client.dsl.reference.ByteArrayReference
import shuttle.client.dsl.reference.CharReference
import shuttle.client.dsl.reference.ByteReference
import shuttle.client.dsl.reference.DoubleReference
import shuttle.client.dsl.reference.FloatReference
import shuttle.client.dsl.reference.IntReference
import shuttle.client.dsl.reference.LongReference
import shuttle.client.dsl.reference.ShortReference
import shuttle.client.dsl.reference.StringReference
import shuttle.client.dsl.reference.PrimitiveReferenceInternal.Companion.impl
import shuttle.client.dsl.reference.PrimitiveReference
import shuttle.client.compiler.variable.VariableRegistry
import shuttle.closeable.UnsafeCloseableScope
import kotlin.reflect.KProperty1

internal class ExportAdapterDescriptorScope<Export>(
    private val registry: VariableRegistry,
    private val exports: MutableMap<KProperty1<Export, PrimitiveReference<*, *>>, ExportEntry<Export, *>>
) : ExportAdapter.DescriptorScope<Export>,
    UnsafeCloseableScope() {

    private fun <T, P : PrimitiveReference<T, P>> export(
        type: PrimitiveType<T, P>,
        property: KProperty1<Export, P>
    ): P = notClosed {
        val variable = registry.createUninitialized(property.name, type.valueType)
        val reference = type(variable)
        val export = ExportEntry<Export, P>(variable, reference.impl)

        check(exports.put(property, export) == null) {
            "Property $property was already exported"
        }

        return reference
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

    override fun export(property: KProperty1<Export, ByteArrayReference>): ByteArrayReference =
        export(byteArray, property)
}