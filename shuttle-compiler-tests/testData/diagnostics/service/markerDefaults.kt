// RUN_PIPELINE_TILL: FRONTEND

package test

import shuttle.annotation.Service

// A default of a marker member may read neither its marker nor a parameter holding one, like a
// default of the service body.
interface Blob {

    val bytes: Int

    fun read(<!DEFAULT_READS_HANDLE!>size: Int = bytes<!>, offset: Int = 0): ByteArray

    fun copy(<!DEFAULT_READS_HANDLE!>size: Int = this.bytes<!>): ByteArray

    fun slice(from: Int, to: Int = from + 1): ByteArray

    // The workaround: the server computes a null size from the blob itself.
    fun readAll(size: Int? = null): ByteArray
}

interface Buffer {

    val byteSize: Long
}

interface Connection {

    fun deserialize(buffer: Buffer, <!DEFAULT_READS_HANDLE!>size: Long = buffer.byteSize<!>)
}

@Service(
    id = "test.BlobService",
    resources = [Blob::class, Connection::class],
    handles = [Buffer::class]
)
interface BlobService
