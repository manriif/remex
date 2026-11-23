// RUN_PIPELINE_TILL: FRONTEND

package test

import shuttle.annotation.ClientService
import shuttle.annotation.Service

// The generated declarations carry the deprecation of what they call or pass, and their files
// suppress the uses they make of it.
@Deprecated("Use Strong")
interface Weak {

    fun read(): Int
}

@Service(id = "test.CipherService", handles = [<!DEPRECATION!>Weak<!>::class])
interface CipherService {

    @Deprecated("Use current", level = DeprecationLevel.ERROR)
    fun legacy(): Int

    fun current(): Int

    fun <!DEPRECATION!>Weak<!>.size(): Int
}

@ClientService(CipherService::class)
class CipherClientService

interface Cursor {

    fun next(): Int
}

// A deprecated service deprecates the members of its markers too, unless they have their own.
@Deprecated("Use CipherService")
@Service(id = "test.LegacyService", handles = [Cursor::class])
interface LegacyService {

    fun count(): Int
}

@ClientService(<!DEPRECATION!>LegacyService<!>::class)
class LegacyClientService
