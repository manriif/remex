package shuttle.client.adapter

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import shuttle.adapter.ExportAdapter
import shuttle.adapter.self
import shuttle.reference.BooleanReference
import shuttle.reference.BuiltinAdapter
import shuttle.reference.BuiltinReference
import shuttle.reference.ByteArrayReference
import shuttle.reference.ByteReference
import shuttle.reference.CharReference
import shuttle.reference.DoubleReference
import shuttle.reference.FloatReference
import shuttle.reference.IntReference
import shuttle.reference.LongReference
import shuttle.reference.OptionalReference
import shuttle.reference.ShortReference
import shuttle.reference.StringReference
import shuttle.reference.Reference
import shuttle.reference.FlowExportAdapter
import shuttle.reference.FlowReference
import shuttle.reference.FlowCollectorReference

// Adapts a builtin value, or its nullable form, to program inputs and outputs. It transfers both
// ways, like a type argument of a generic program transfer model.
public sealed interface ReferenceValueAdapter<Value, Reference> :
    ReferenceTransferAdapter<Value, Reference> {

    public val flow: ReferenceFlowAdapter<Value, Reference>
        get() = ReferenceFlowAdapterImpl(this)

    public val collector:
        ReferenceImportAdapter<FlowCollector<Value>, FlowCollectorReference<Reference>>
        get() = ReferenceImportAdapter {
            importFlowCollector(FlowCollector<Value>::self, this@ReferenceValueAdapter)
        }
}

// Adapts a flow of builtin values to program inputs and outputs.
public sealed interface ReferenceFlowAdapter<Value, Reference> :
    ReferenceImportAdapter<Flow<Value>, FlowReference<Reference>>,
    ExportAdapter<FlowReference<Reference>, Flow<Value>>

public sealed interface ReferenceBuiltinAdapter<
        Value : Any,
        Reference : BuiltinReference<Reference>
        > : ReferenceValueAdapter<Value, Reference>, BuiltinAdapter<Value, Reference> {

    public val nullable: ReferenceValueAdapter<Value?, OptionalReference<Reference>>
}

///////////////////////////////////////////////////////////////////////////
// Access
///////////////////////////////////////////////////////////////////////////

public val Boolean.Companion.adapter: ReferenceBuiltinAdapter<Boolean, BooleanReference>
    get() = BooleanReferenceAdapter

public val Byte.Companion.adapter: ReferenceBuiltinAdapter<Byte, ByteReference>
    get() = ByteReferenceAdapter

public val Short.Companion.adapter: ReferenceBuiltinAdapter<Short, ShortReference>
    get() = ShortReferenceAdapter

public val Int.Companion.adapter: ReferenceBuiltinAdapter<Int, IntReference>
    get() = IntReferenceAdapter

public val Long.Companion.adapter: ReferenceBuiltinAdapter<Long, LongReference>
    get() = LongReferenceAdapter

public val Float.Companion.adapter: ReferenceBuiltinAdapter<Float, FloatReference>
    get() = FloatReferenceAdapter

public val Double.Companion.adapter: ReferenceBuiltinAdapter<Double, DoubleReference>
    get() = DoubleReferenceAdapter

public val Char.Companion.adapter: ReferenceBuiltinAdapter<Char, CharReference>
    get() = CharReferenceAdapter

public val String.Companion.adapter: ReferenceBuiltinAdapter<String, StringReference>
    get() = StringReferenceAdapter

public val ByteArrayAdapter: ReferenceBuiltinAdapter<ByteArray, ByteArrayReference>
    get() = ByteArrayReferenceAdapter

///////////////////////////////////////////////////////////////////////////
// Flow
///////////////////////////////////////////////////////////////////////////

// Seen as a reference adapter only, so the reference import is picked.
private class ReferenceFlowAdapterImpl<Value, Reference>(
    private val element: ReferenceValueAdapter<Value, Reference>
) : ReferenceFlowAdapter<Value, Reference>,
    ExportAdapter<FlowReference<Reference>, Flow<Value>> by FlowExportAdapter(element) {

    override fun ReferenceImporter<Flow<Value>>.create(): FlowReference<Reference> =
        importFlow(Flow<Value>::self, element)
}

// Adapts a flow of model outputs, like the flow of a builtin adapter.
public val <Export, Value> ExportAdapter<Export, Value>.flow:
    ExportAdapter<FlowReference<Export>, Flow<Value>>
    get() = FlowExportAdapter(this)
