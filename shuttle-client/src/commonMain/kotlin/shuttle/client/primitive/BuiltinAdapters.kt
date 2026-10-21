package shuttle.client.primitive

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import shuttle.adapter.ExportAdapter
import shuttle.client.adapter.ReferenceImportAdapter
import shuttle.client.dsl.reference.BuiltinReference
import shuttle.client.dsl.reference.FlowCollectorReference
import shuttle.client.dsl.reference.FlowReference
import shuttle.client.dsl.reference.OptionalReference
import shuttle.client.dsl.reference.BooleanReference
import shuttle.client.dsl.reference.ByteArrayReference
import shuttle.client.dsl.reference.ByteReference
import shuttle.client.dsl.reference.CharReference
import shuttle.client.dsl.reference.DoubleReference
import shuttle.client.dsl.reference.FloatReference
import shuttle.client.dsl.reference.IntReference
import shuttle.client.dsl.reference.LongReference
import shuttle.client.dsl.reference.ShortReference
import shuttle.client.dsl.reference.StringReference
import shuttle.primitive.BuiltinPrimitive
import shuttle.primitive.BooleanPrimitive
import shuttle.primitive.ByteArrayPrimitive
import shuttle.primitive.BytePrimitive
import shuttle.primitive.CharPrimitive
import shuttle.primitive.DoublePrimitive
import shuttle.primitive.FloatPrimitive
import shuttle.primitive.IntPrimitive
import shuttle.primitive.LongPrimitive
import shuttle.primitive.ShortPrimitive
import shuttle.primitive.StringPrimitive
import shuttle.primitive.OptionalPrimitive

// Adapts a builtin value, or its nullable form, to program inputs and outputs.
public sealed interface ValueAdapter<Value, Reference, Primitive> :
    ReferenceImportAdapter<Value, Reference>,
    ExportAdapter<Primitive, Value> {

    public val flow: ReferenceImportAdapter<Flow<Value>, FlowReference<Reference>>

    public val collector: ReferenceImportAdapter<FlowCollector<Value>, FlowCollectorReference<Primitive>>
}

public sealed interface BuiltinAdapter<
        Value : Any,
        Reference : BuiltinReference<Reference>,
        Primitive : BuiltinPrimitive
        > : ValueAdapter<Value, Reference, Primitive> {

    public val nullable: ValueAdapter<Value?, OptionalReference<Reference>, OptionalPrimitive<Primitive>>
}

///////////////////////////////////////////////////////////////////////////
// Access
///////////////////////////////////////////////////////////////////////////

public val Boolean.Companion.adapter: BuiltinAdapter<Boolean, BooleanReference, BooleanPrimitive>
    get() = BooleanAdapterImpl

public val Byte.Companion.adapter: BuiltinAdapter<Byte, ByteReference, BytePrimitive>
    get() = ByteAdapterImpl

public val Short.Companion.adapter: BuiltinAdapter<Short, ShortReference, ShortPrimitive>
    get() = ShortAdapterImpl

public val Int.Companion.adapter: BuiltinAdapter<Int, IntReference, IntPrimitive>
    get() = IntAdapterImpl

public val Long.Companion.adapter: BuiltinAdapter<Long, LongReference, LongPrimitive>
    get() = LongAdapterImpl

public val Float.Companion.adapter: BuiltinAdapter<Float, FloatReference, FloatPrimitive>
    get() = FloatAdapterImpl

public val Double.Companion.adapter: BuiltinAdapter<Double, DoubleReference, DoublePrimitive>
    get() = DoubleAdapterImpl

public val Char.Companion.adapter: BuiltinAdapter<Char, CharReference, CharPrimitive>
    get() = CharAdapterImpl

public val String.Companion.adapter: BuiltinAdapter<String, StringReference, StringPrimitive>
    get() = StringAdapterImpl

// ByteArray has no companion object.
public fun ByteArrayAdapter(): BuiltinAdapter<ByteArray, ByteArrayReference, ByteArrayPrimitive> =
    ByteArrayAdapterImpl