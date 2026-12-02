@file:Suppress("FunctionName")

package remex.client.dsl.reference

import remex.client.compiler.reference.HandleReferenceImpl
import remex.client.compiler.reference.ReferenceInternal.Companion.referenceImpl
import remex.reference.HandleReference
import remex.reference.ResourceReference

/**
 * Returns this resource as the handle of its marker, to pass where a function expects the handle.
 *
 * A resource marker that extends a handle marker inherits its members in programs, but Kotlin
 * cannot pass the resource as the handle on its own.
 */
public fun <T> ResourceReference<T>.AsHandle(): HandleReference<T> =
    HandleReferenceImpl(referenceImpl.operand)
