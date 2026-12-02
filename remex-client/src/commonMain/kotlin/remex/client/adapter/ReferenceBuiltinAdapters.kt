package remex.client.adapter

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import remex.adapter.BuiltinAdapter
import remex.adapter.ExportAdapter
import remex.adapter.FlowExportAdapter
import remex.adapter.InOutAdapter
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
 * The adapter of a builtin value or of its nullable form, which reads it as the input of a program
 * and writes it as its output, like `Int.adapter` or `Int.adapter.nullable`.
 *
 * It also fits a type argument of a generic model or function, as in `Page.Adapter(Int.adapter)`
 * or `client.echo(Int.adapter.nullable, null)`.
 *
 * @param Value the Kotlin type, like `Int`
 * @param Reference the reference that programs hold, like `IntReference`
 */
public sealed interface ReferenceValueAdapter<Value, Reference> :
    ReferenceInOutAdapter<Value, Reference>,
    InOutAdapter<Value, Reference> {

    /**
     * The adapter of a flow of these values, for a program that takes or returns a flow, as in
     * `creating(Int.adapter, Int.adapter.flow) { ... }`.
     */
    public val flow: ReferenceFlowAdapter<Value, Reference>
        get() = ReferenceFlowAdapterImpl(this)

    /**
     * The adapter of a flow collector of these values, which a program emits into.
     */
    public val collector: ReferenceImportAdapter<FlowCollector<Value>, FlowCollectorReference<Reference>>
        get() = ReferenceImportAdapter {
            importFlowCollector(FlowCollector<Value>::self, this@ReferenceValueAdapter)
        }
}

/**
 * The adapter of a flow of builtin values, like `Int.adapter.flow`, for the input or the output of
 * a program.
 */
public sealed interface ReferenceFlowAdapter<Value, Reference> :
    ReferenceImportAdapter<Flow<Value>, FlowReference<Reference>>,
    ExportAdapter<FlowReference<Reference>, Flow<Value>>

/**
 * The adapter of a builtin value in programs, like `Int.adapter`.
 *
 * It reads the input of a program and writes its output, and gives the adapters of the nullable
 * values, the flows and the collectors of the builtin.
 */
public sealed interface ReferenceBuiltinAdapter<
        Value : Any,
        Reference : BuiltinReference<Reference>
        > : ReferenceValueAdapter<Value, Reference>, BuiltinAdapter<Value, Reference> {

    /**
     * The adapter of the nullable form of this builtin, like `Int.adapter.nullable` for an `Int?`.
     */
    public val nullable: ReferenceValueAdapter<Value?, OptionalReference<Reference>>
}

///////////////////////////////////////////////////////////////////////////
// Access
///////////////////////////////////////////////////////////////////////////

/**
 * The adapter of `Boolean` values, for the input or the output of a program, as in
 * `creating(Boolean.adapter, Int.adapter) { ... }`.
 */
public val Boolean.Companion.adapter: ReferenceBuiltinAdapter<Boolean, BooleanReference>
    get() = BooleanReferenceAdapter

/**
 * The adapter of `Byte` values, for the input or the output of a program, as in
 * `creating(Byte.adapter, Int.adapter) { ... }`.
 */
public val Byte.Companion.adapter: ReferenceBuiltinAdapter<Byte, ByteReference>
    get() = ByteReferenceAdapter

/**
 * The adapter of `Short` values, for the input or the output of a program, as in
 * `creating(Short.adapter, Int.adapter) { ... }`.
 */
public val Short.Companion.adapter: ReferenceBuiltinAdapter<Short, ShortReference>
    get() = ShortReferenceAdapter

/**
 * The adapter of `Int` values, for the input or the output of a program, as in
 * `creating(Int.adapter, Int.adapter) { ... }`.
 */
public val Int.Companion.adapter: ReferenceBuiltinAdapter<Int, IntReference>
    get() = IntReferenceAdapter

/**
 * The adapter of `Long` values, for the input or the output of a program, as in
 * `creating(Long.adapter, Int.adapter) { ... }`.
 */
public val Long.Companion.adapter: ReferenceBuiltinAdapter<Long, LongReference>
    get() = LongReferenceAdapter

/**
 * The adapter of `Float` values, for the input or the output of a program, as in
 * `creating(Float.adapter, Int.adapter) { ... }`.
 */
public val Float.Companion.adapter: ReferenceBuiltinAdapter<Float, FloatReference>
    get() = FloatReferenceAdapter

/**
 * The adapter of `Double` values, for the input or the output of a program, as in
 * `creating(Double.adapter, Int.adapter) { ... }`.
 */
public val Double.Companion.adapter: ReferenceBuiltinAdapter<Double, DoubleReference>
    get() = DoubleReferenceAdapter

/**
 * The adapter of `Char` values, for the input or the output of a program, as in
 * `creating(Char.adapter, Int.adapter) { ... }`.
 */
public val Char.Companion.adapter: ReferenceBuiltinAdapter<Char, CharReference>
    get() = CharReferenceAdapter

/**
 * The adapter of `String` values, for the input or the output of a program, as in
 * `creating(String.adapter, Int.adapter) { ... }`.
 */
public val String.Companion.adapter: ReferenceBuiltinAdapter<String, StringReference>
    get() = StringReferenceAdapter

/**
 * The adapter of byte arrays, for the input or the output of a program. `ByteArray` has no
 * companion, so it takes this name instead of `ByteArray.adapter`.
 */
public val ByteArrayAdapter: ReferenceBuiltinAdapter<ByteArray, ByteArrayReference>
    get() = ByteArrayReferenceAdapter

///////////////////////////////////////////////////////////////////////////
// Flow
///////////////////////////////////////////////////////////////////////////

private class ReferenceFlowAdapterImpl<Value, Reference>(
    private val element: ReferenceValueAdapter<Value, Reference>
) : ReferenceFlowAdapter<Value, Reference>,
    ExportAdapter<FlowReference<Reference>, Flow<Value>> by FlowExportAdapter(element) {

    // Seen as a reference adapter only, so the reference import is picked.
    override fun ReferenceImporter<Flow<Value>>.create(): FlowReference<Reference> {
        val reference: ReferenceImportAdapter<Value, Reference> = element
        return importFlow(Flow<Value>::self, reference)
    }
}

/**
 * The adapter of a flow of these models, like `Summary.flow`, for a program that returns a flow.
 */
public val <Export, Value> ExportAdapter<Export, Value>.flow: ExportAdapter<FlowReference<Export>, Flow<Value>>
    get() = FlowExportAdapter(this)
