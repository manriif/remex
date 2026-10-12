package shuttle.client.adapter

import shuttle.client.dsl.reference.BooleanReference
import shuttle.client.dsl.reference.ByteArrayReference
import shuttle.client.dsl.reference.CharReference
import shuttle.client.dsl.reference.ByteReference
import shuttle.client.dsl.reference.DoubleReference
import shuttle.client.dsl.reference.FloatReference
import shuttle.client.dsl.reference.IntReference
import shuttle.client.dsl.reference.LongReference
import shuttle.client.dsl.reference.ShortReference
import shuttle.client.dsl.reference.StringReference
import shuttle.client.dsl.reference.PrimitiveReference
import kotlin.reflect.KProperty1

public interface ExportAdapter<Export, Output> {

    ///////////////////////////////////////////////////////////////////////////
    // Description
    ///////////////////////////////////////////////////////////////////////////

    public fun DescriptorScope<Export>.describe(): Export

    public interface DescriptorScope<Export> {

        public fun export(property: KProperty1<Export, BooleanReference>): BooleanReference

        public fun export(property: KProperty1<Export, ByteReference>): ByteReference

        public fun export(property: KProperty1<Export, ShortReference>): ShortReference

        public fun export(property: KProperty1<Export, IntReference>): IntReference

        public fun export(property: KProperty1<Export, LongReference>): LongReference

        public fun export(property: KProperty1<Export, FloatReference>): FloatReference

        public fun export(property: KProperty1<Export, DoubleReference>): DoubleReference

        public fun export(property: KProperty1<Export, CharReference>): CharReference

        public fun export(property: KProperty1<Export, StringReference>): StringReference

        public fun export(property: KProperty1<Export, ByteArrayReference>): ByteArrayReference
    }

    ///////////////////////////////////////////////////////////////////////////
    // Conversion
    ///////////////////////////////////////////////////////////////////////////

    public fun ConverterScope.convert(export: Export): Output

    public interface ConverterScope {

        public val <T> PrimitiveReference<T, *>.value: T
    }
}