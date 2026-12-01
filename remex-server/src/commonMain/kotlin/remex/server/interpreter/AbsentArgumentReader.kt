package remex.server.interpreter

import kotlin.reflect.KClass
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import remex.server.adapter.CallArgumentReader
import remex.server.adapter.FunctionArgumentReader
import remex.server.adapter.FunctionResultWriter
import remex.server.adapter.ResourceArgumentReader
import remex.server.adapter.ServiceLambdaCall

/**
 * Reads a field that the client does not know, whose leaves never came. Every value is absent,
 * like below an absent model, where only nullable reads happen.
 */
internal class AbsentArgumentReader(private val all: BooleanArray) : CallArgumentReader {

    override fun readNullableBoolean(): Boolean? = null

    override fun readNullableByte(): Byte? = null

    override fun readNullableShort(): Short? = null

    override fun readNullableInt(): Int? = null

    override fun readNullableLong(): Long? = null

    override fun readNullableFloat(): Float? = null

    override fun readNullableDouble(): Double? = null

    override fun readNullableChar(): Char? = null

    override fun readNullableString(): String? = null

    override fun readNullableByteArray(): ByteArray? = null

    override fun readNullableCase(key: Long): Int? = null

    override fun <T : AutoCloseable> readNullableResource(type: KClass<T>): T? = null

    override fun <T : Any> readNullableHandle(type: KClass<T>): T? = null

    override fun <T> readNullableList(element: (elements: ResourceArgumentReader) -> T): List<T>? =
        null

    override fun <T> readNullableSet(element: (elements: ResourceArgumentReader) -> T): Set<T>? =
        null

    override fun <K, V> readNullableMap(
        key: (entries: ResourceArgumentReader) -> K,
        value: (entries: ResourceArgumentReader) -> V
    ): Map<K, V>? = null

    override fun <T> readNullableSealed(
        key: Long,
        first: Short,
        cases: Int,
        read: (index: Int, fields: ResourceArgumentReader) -> T
    ): T? = null

    override fun readGeneric(): Any? = null

    override fun <T> readNullableFlow(element: (elements: FunctionArgumentReader) -> T): Flow<T>? =
        null

    override fun <T> readNullableFlowCollector(
        element: (value: T, results: FunctionResultWriter) -> Unit
    ): FlowCollector<T>? = null

    override fun <F : Function<*>> readNullableLambda(read: () -> F): F? = null

    // A model below the field is absent too, its fields read here.
    override fun knownFields(key: Long): BooleanArray = all

    override fun absent(): CallArgumentReader = this

    ///////////////////////////////////////////////////////////////////////////
    // Values
    ///////////////////////////////////////////////////////////////////////////

    override fun readBoolean(): Boolean = none()

    override fun readByte(): Byte = none()

    override fun readShort(): Short = none()

    override fun readInt(): Int = none()

    override fun readLong(): Long = none()

    override fun readFloat(): Float = none()

    override fun readDouble(): Double = none()

    override fun readChar(): Char = none()

    override fun readString(): String = none()

    override fun readByteArray(): ByteArray = none()

    override fun readCase(key: Long): Int = none()

    override fun <T : AutoCloseable> readResource(type: KClass<T>): T = none()

    override fun <T : Any> readHandle(type: KClass<T>): T = none()

    override fun <T> readList(element: (elements: ResourceArgumentReader) -> T): List<T> = none()

    override fun <T> readSet(element: (elements: ResourceArgumentReader) -> T): Set<T> = none()

    override fun <K, V> readMap(
        key: (entries: ResourceArgumentReader) -> K,
        value: (entries: ResourceArgumentReader) -> V
    ): Map<K, V> = none()

    override fun <T> readSealed(
        key: Long,
        first: Short,
        cases: Int,
        read: (index: Int, fields: ResourceArgumentReader) -> T
    ): T = none()

    override fun <T> readFlow(element: (elements: FunctionArgumentReader) -> T): Flow<T> = none()

    override fun <T> readFlowCollector(
        element: (value: T, results: FunctionResultWriter) -> Unit
    ): FlowCollector<T> = none()

    override fun <F : Function<*>> readLambda(
        type: String,
        function: (call: ServiceLambdaCall) -> F
    ): F = none()

    override fun <F : Function<*>> readCallback(
        type: String,
        function: (call: ServiceLambdaCall) -> F
    ): F = none()

    override fun missingField(key: Long, position: Int): Nothing = none()

    override fun knowsInput(index: Int, inputs: Int): Boolean = none()

    // Only nullable reads happen below an absent value.
    private fun none(): Nothing = error("A field that the client does not know has no value")
}
