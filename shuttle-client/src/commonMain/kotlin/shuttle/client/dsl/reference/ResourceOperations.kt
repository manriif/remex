@file:Suppress("FunctionName")

package shuttle.client.dsl.reference

import shuttle.client.compiler.reference.HandleReferenceImpl
import shuttle.client.compiler.reference.ReferenceInternal.Companion.referenceImpl
import shuttle.reference.HandleReference
import shuttle.reference.ResourceReference

// A resource is a handle of every marker it extends, like a Ksqlite Buffer is a ReadableBuffer.
// Kotlin would upcast it on its own, but a resource reference cannot be a handle reference too,
// since each is its own optional.
public fun <T> ResourceReference<T>.AsHandle(): HandleReference<T> =
    HandleReferenceImpl(referenceImpl.operand)
