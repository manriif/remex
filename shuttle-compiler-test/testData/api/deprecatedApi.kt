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
