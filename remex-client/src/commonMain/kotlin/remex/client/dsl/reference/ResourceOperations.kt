@file:Suppress("FunctionName")

package remex.client.dsl.reference

import remex.client.compiler.reference.HandleReferenceImpl
import remex.client.compiler.reference.ReferenceInternal.Companion.referenceImpl
import remex.reference.HandleReference
import remex.reference.ResourceReference

// A resource is a handle of every marker it extends, like a Ksqlite Buffer is a ReadableBuffer.
// Kotlin would upcast it on its own, but a resource reference cannot be a handle reference too,
// since each is its own optional.
public fun <T> ResourceReference<T>.AsHandle(): HandleReference<T> =
    HandleReferenceImpl(referenceImpl.operand)
