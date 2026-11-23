// RUN_PIPELINE_TILL: FRONTEND
@file:OptIn(Experimental::class, Internal::class)

package test

import shuttle.annotation.ClientService
import shuttle.annotation.Service

// The generated declarations carry the opt-in markers of what they call or pass, from the
// function, its handle marker, its service or its types, and their files opt in to the uses they
// make of them. Other annotations are not forwarded.
@RequiresOptIn
annotation class Delicate

@RequiresOptIn
annotation class Experimental

@RequiresOptIn
annotation class Internal

@Experimental
interface Raw {

    fun read(): Int
}

@Internal
@Service(id = "test.CipherService", handles = [Raw::class])
interface CipherService {

    @Delicate
    fun legacy(): Int

    fun current(): Int

    fun Raw.size(): Int
}

@ClientService(CipherService::class)
class CipherClientService
