package shuttle.client.primitive

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import shuttle.adapter.ExportAdapter
import shuttle.adapter.self
import shuttle.client.adapter.ReferenceImportAdapter
import shuttle.client.dsl.reference.BooleanReference
import shuttle.client.dsl.reference.BuiltinReference
import shuttle.client.dsl.reference.ByteArrayReference
import shuttle.client.dsl.reference.ByteReference
import shuttle.client.dsl.reference.CharReference
import shuttle.client.dsl.reference.DoubleReference
import shuttle.client.dsl.reference.FloatReference
import shuttle.client.dsl.reference.FlowCollectorReference
import shuttle.client.dsl.reference.FlowReference
import shuttle.client.dsl.reference.IntReference
import shuttle.client.dsl.reference.LongReference
import shuttle.client.dsl.reference.OptionalReference
import shuttle.client.dsl.reference.ShortReference
import shuttle.client.dsl.reference.StringReference
import shuttle.primitive.BooleanPrimitive
import shuttle.primitive.BuiltinAdapter
import shuttle.primitive.BuiltinPrimitive
import shuttle.primitive.ByteArrayPrimitive
import shuttle.primitive.BytePrimitive
import shuttle.primitive.CharPrimitive
import shuttle.primitive.DoublePrimitive
import shuttle.primitive.FloatPrimitive
import shuttle.primitive.IntPrimitive
import shuttle.primitive.LongPrimitive
import shuttle.primitive.OptionalPrimitive
import shuttle.primitive.ShortPrimitive
import shuttle.primitive.StringPrimitive

// Adapts a builtin value, or its nullable form, to program inputs and outputs.
public sealed interface ReferenceValueAdapter<Value, Reference, Primitive> :
    ReferenceImportAdapter<Value, Reference>,
    ExportAdapter<Primitive, Value> {

    // Seen as a reference adapter only, so the reference import is picked.
    public val flow: ReferenceImportAdapter<Flow<Value>, FlowReference<Reference>>
        get() = ReferenceImportAdapter { importFlow(Flow<Value>::self, this@ReferenceValueAdapter) }

    public val collector: ReferenceImportAdapter<FlowCollector<Value>, FlowCollectorReference<Primitive>>
        get() = ReferenceImportAdapter {
            importFlowCollector(FlowCollector<Value>::self, this@ReferenceValueAdapter)
        }
}

public sealed interface ReferenceBuiltinAdapter<
        Value : Any,
        Reference : BuiltinReference<Reference>,
        Primitive : BuiltinPrimitive
        > : ReferenceValueAdapter<Value, Reference, Primitive>, BuiltinAdapter<Value, Primitive> {

    public val nullable: ReferenceValueAdapter<Value?, OptionalReference<Reference>, OptionalPrimitive<Primitive>>
}

///////////////////////////////////////////////////////////////////////////
// Access
///////////////////////////////////////////////////////////////////////////

public val Boolean.Companion.adapter: ReferenceBuiltinAdapter<Boolean, BooleanReference, BooleanPrimitive>
    get() = BooleanReferenceAdapter

public val Byte.Companion.adapter: ReferenceBuiltinAdapter<Byte, ByteReference, BytePrimitive>
    get() = ByteReferenceAdapter

public val Short.Companion.adapter: ReferenceBuiltinAdapter<Short, ShortReference, ShortPrimitive>
    get() = ShortReferenceAdapter

public val Int.Companion.adapter: ReferenceBuiltinAdapter<Int, IntReference, IntPrimitive>
    get() = IntReferenceAdapter

public val Long.Companion.adapter: ReferenceBuiltinAdapter<Long, LongReference, LongPrimitive>
    get() = LongReferenceAdapter

public val Float.Companion.adapter: ReferenceBuiltinAdapter<Float, FloatReference, FloatPrimitive>
    get() = FloatReferenceAdapter

public val Double.Companion.adapter: ReferenceBuiltinAdapter<Double, DoubleReference, DoublePrimitive>
    get() = DoubleReferenceAdapter

public val Char.Companion.adapter: ReferenceBuiltinAdapter<Char, CharReference, CharPrimitive>
    get() = CharReferenceAdapter

public val String.Companion.adapter: ReferenceBuiltinAdapter<String, StringReference, StringPrimitive>
    get() = StringReferenceAdapter

public val ByteArrayAdapter: ReferenceBuiltinAdapter<ByteArray, ByteArrayReference, ByteArrayPrimitive>
    get() = ByteArrayReferenceAdapter