package remex.internal.session

import remex.internal.codec.Codec
import remex.internal.codec.byCode
import remex.transport.Reader
import remex.transport.Writer

/**
 * What follows the elements of a StreamElements message. The code of a status is its encoding,
 * whatever its place, so a new status takes the next free code, and a code never changes once
 * released.
 *
 * @property code the byte that encodes the status, unique among them
 */
public enum class StreamStatus(public val code: UByte) {

    // More elements may come
    Open(0u),

    End(1u),

    // Followed by the fault of the failure
    Failed(2u);

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    public companion object : Codec<StreamStatus> {

        private val byCode = entries.byCode { it.code }

        override fun Writer.encode(value: StreamStatus): Unit = writeByte(value.code.toByte())

        /**
         * @throws IllegalStateException if no status has the code
         */
        override fun Reader.decode(): StreamStatus {
            val code = readByte().toUByte()
            return byCode[code.toInt()]
                ?: throw IllegalStateException("Unknown stream status $code")
        }
    }
}
