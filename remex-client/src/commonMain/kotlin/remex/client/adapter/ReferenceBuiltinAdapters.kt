package remex.client.adapter

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import remex.adapter.BuiltinAdapter
import remex.adapter.ExportAdapter
import remex.adapter.FlowExportAdapter
import remex.adapter.self
import remex.reference.BooleanReference
import remex.reference.BuiltinReference
import remex.reference.ByteArrayReference
import remex.reference.ByteReference
import remex.reference.CharReference
import remex.reference.DoubleReference
import remex.reference.FloatReference
import remex.reference.FlowCollectorReference
import remex.reference.FlowReference
import remex.reference.IntReference
import remex.reference.LongReference
import remex.reference.OptionalReference
import remex.reference.ShortReference
import remex.reference.StringReference

/**
 * Adapts a builtin value, or its nullable form, to program inputs and outputs. It crosses both
 * ways, like a type argument of a generic [remex.annotation.ProgramInOut] model.
 */
public sealed interface ReferenceValueAdapter<Value, Reference> :
    ReferenceInOutAdapter<Value, Reference> {

    /**
     * The adapter of flows of the values of this adapter.
     */
    public val flow: ReferenceFlowAdapter<Value, Reference>
        get() = ReferenceFlowAdapterImpl(this)

    /**
     * The adapter of flow collectors of the values of this adapter.
     */
    public val collector:
        ReferenceImportAdapter<FlowCollector<Value>, FlowCollectorReference<Reference>>
        get() = ReferenceImportAdapter {
            importFlowCollector(FlowCollector<Value>::self, this@ReferenceValueAdapter)
        }
}

/**
 * Adapts a flow of builtin values to program inputs and outputs.
 */
public sealed interface ReferenceFlowAdapter<Value, Reference> :
    ReferenceImportAdapter<Flow<Value>, FlowReference<Reference>>,
    ExportAdapter<FlowReference<Reference>, Flow<Value>>

/**
 * The adapter of a builtin value in programs, like `Int.adapter`.
 */
public sealed interface ReferenceBuiltinAdapter<
        Value : Any,
        Reference : BuiltinReference<Reference>
        > : ReferenceValueAdapter<Value, Reference>, BuiltinAdapter<Value, Reference> {

    /**
     * The adapter of the nullable values of this adapter.
     */
    public val nullable: ReferenceValueAdapter<Value?, OptionalReference<Reference>>
}

///////////////////////////////////////////////////////////////////////////
// Access
///////////////////////////////////////////////////////////////////////////

/**
 * The adapter of this builtin, which reads and writes its values in programs.
 */
public val Boolean.Companion.adapter: ReferenceBuiltinAdapter<Boolean, BooleanReference>
    get() = BooleanReferenceAdapter

/**
 * The adapter of this builtin, which reads and writes its values in programs.
 */
public val Byte.Companion.adapter: ReferenceBuiltinAdapter<Byte, ByteReference>
    get() = ByteReferenceAdapter

/**
 * The adapter of this builtin, which reads and writes its values in programs.
 */
public val Short.Companion.adapter: ReferenceBuiltinAdapter<Short, ShortReference>
    get() = ShortReferenceAdapter

/**
 * The adapter of this builtin, which reads and writes its values in programs.
 */
public val Int.Companion.adapter: ReferenceBuiltinAdapter<Int, IntReference>
    get() = IntReferenceAdapter

/**
 * The adapter of this builtin, which reads and writes its values in programs.
 */
public val Long.Companion.adapter: ReferenceBuiltinAdapter<Long, LongReference>
    get() = LongReferenceAdapter

/**
 * The adapter of this builtin, which reads and writes its values in programs.
 */
public val Float.Companion.adapter: ReferenceBuiltinAdapter<Float, FloatReference>
    get() = FloatReferenceAdapter

/**
 * The adapter of this builtin, which reads and writes its values in programs.
 */
public val Double.Companion.adapter: ReferenceBuiltinAdapter<Double, DoubleReference>
    get() = DoubleReferenceAdapter

/**
 * The adapter of this builtin, which reads and writes its values in programs.
 */
public val Char.Companion.adapter: ReferenceBuiltinAdapter<Char, CharReference>
    get() = CharReferenceAdapter

/**
 * The adapter of this builtin, which reads and writes its values in programs.
 */
public val String.Companion.adapter: ReferenceBuiltinAdapter<String, StringReference>
    get() = StringReferenceAdapter

/**
 * Returns the adapter of byte arrays, since `ByteArray` has no companion.
 */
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

/**
 * Adapts a flow of model outputs, like the flow of a builtin adapter.
 */
public val <Export, Value> ExportAdapter<Export, Value>.flow:
    ExportAdapter<FlowReference<Export>, Flow<Value>>
    get() = FlowExportAdapter(this)
