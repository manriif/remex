package shuttle.client.exports

import shuttle.client.compiler.evaluation.BooleanReference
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
import kotlin.reflect.KProperty1

public interface FunctionExportAdapter<Export, Output> : ExportAdapter<Export, Output> {

    public fun Scope<Export>.describe(): Export

    public interface Scope<Export> {

        public fun export(property: KProperty1<Export, BooleanReference>): BooleanReference

        public fun export(property: KProperty1<Export, ByteReference>): ByteReference

        public fun export(property: KProperty1<Export, ShortReference>): ShortReference

        public fun export(property: KProperty1<Export, IntReference>): IntReference

        public fun export(property: KProperty1<Export, LongReference>): LongReference

        public fun export(property: KProperty1<Export, FloatReference>): FloatReference

        public fun export(property: KProperty1<Export, DoubleReference>): DoubleReference

        public fun export(property: KProperty1<Export, CharReference>): CharReference

        public fun export(property: KProperty1<Export, StringReference>): StringReference

        public fun export(property: KProperty1<Export, NullableStringReference>): NullableStringReference

        public fun export(property: KProperty1<Export, ByteArrayReference>): ByteArrayReference
    }
}