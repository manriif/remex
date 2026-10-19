package shuttle.model

import shuttle.annotation.Input
import shuttle.annotation.Output
import shuttle.annotation.Receiver
import kotlin.jvm.JvmInline
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector

@Input
@Output
@Receiver
@JvmInline
public value class IntModel(public val value: Int)

@Input
@Output
@Receiver
@JvmInline
public value class StringModel(public val value: String)

@Input
@Output
@Receiver
public data class Test(
    public val boolean: Boolean,
    public val byte: Byte,
    public val short: Short,
    public val int: Int,
    public val long: Long,
    public val float: Float,
    public val double: Double,
    public val char: Char,
    public val string: String,
    public val byteArray: ByteArray,
    public val nullableBoolean: Boolean?,
    public val nullableByte: Byte?,
    public val nullableShort: Short?,
    public val nullableInt: Int?,
    public val nullableLong: Long?,
    public val nullableFloat: Float?,
    public val nullableDouble: Double?,
    public val nullableChar: Char?,
    public val nullableString: String?,
    public val nullableByteArray: ByteArray?,
    public val booleanFlow: Flow<Boolean>,
    public val nullableBooleanFlow: Flow<Boolean?>,
    public val booleanFlowCollector: FlowCollector<Boolean>,
    public val nullableBooleanFlowCollector: FlowCollector<Boolean?>,
)