package shuttle.client.imports

import shuttle.client.compiler.evaluation.BooleanReference
import shuttle.client.compiler.primitive.array.ByteArrayReference
import shuttle.client.compiler.primitive.char.CharReference
import shuttle.client.compiler.primitive.number.ByteReference
import shuttle.client.compiler.primitive.number.DoubleReference
import shuttle.client.compiler.primitive.number.FloatReference
import shuttle.client.compiler.primitive.number.IntReference
import shuttle.client.compiler.primitive.number.LongReference
import shuttle.client.compiler.primitive.number.ShortReference
import shuttle.client.compiler.primitive.string.StringReference
import shuttle.client.compiler.reference.Reference
import kotlin.reflect.KProperty1

public interface ImportAdapter<Input, Import> {

    ///////////////////////////////////////////////////////////////////////////
    // Description
    ///////////////////////////////////////////////////////////////////////////

    public fun DescriptorScope<Import>.describe()

    public interface DescriptorScope<Import> {

        public fun property(property: KProperty1<Import, Reference.Primitive<*, *>>)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Conversion
    ///////////////////////////////////////////////////////////////////////////

    public fun ConverterScope<Input>.convert(): Import

    public interface ConverterScope<Input> {

        public fun import(property: KProperty1<Input, Boolean>): BooleanReference

        public fun import(property: KProperty1<Input, Byte>): ByteReference

        public fun import(property: KProperty1<Input, Short>): ShortReference

        public fun import(property: KProperty1<Input, Int>): IntReference

        public fun import(property: KProperty1<Input, Long>): LongReference

        public fun import(property: KProperty1<Input, Float>): FloatReference

        public fun import(property: KProperty1<Input, Double>): DoubleReference

        public fun import(property: KProperty1<Input, Char>): CharReference

        public fun import(property: KProperty1<Input, String>): StringReference

        public fun import(property: KProperty1<Input, ByteArray>): ByteArrayReference
    }
}