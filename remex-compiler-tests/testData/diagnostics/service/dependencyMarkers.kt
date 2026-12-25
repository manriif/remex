// RUN_PIPELINE_TILL: FRONTEND

// FILE: Blob.kt
package test

import remex.annotation.Service

interface Blob {

    val bytes: Int

    fun read(<!DEFAULT_READS_HANDLE!>size: Int = bytes<!>): ByteArray

    fun append(text: String)

    <!NULLABILITY_OVERLOAD!>fun append(text: String?)<!>

    fun write(text: String)
}

@Service(id = "test.BlobService", resources = [Blob::class])
interface BlobService

// FILE: Service.kt
package test

import remex.annotation.Service

// The members of a marker are checked with the service that lists it, and a service that depends
// on it does not report them again. It still checks its own functions on that marker: the write
// of Blob, written in another file, differs from the one below only by nullability.
<!NULLABILITY_OVERLOAD!>@Service(id = "test.CopyService", dependencies = [BlobService::class])<!>
interface CopyService {

    fun Blob.copy(<!DEFAULT_READS_HANDLE!>size: Int = bytes<!>): ByteArray

    fun Blob.write(text: String?)
}
