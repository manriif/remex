/**
 * Copyright (C) 2026 Maanrifa Bacar Ali
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package remex.adapter

import remex.annotation.RemexGeneratedApi
import remex.reference.SealedReference

/**
 * Adapts a type to Remex. It reads and writes the values of the type as the leaves that they
 * cross as, and it is what the client builds their references from.
 *
 * A builtin, a collection, a flow, a pair or a nullable value has its own adapter. Remex
 * generates the adapter of a model on its companion. Every adapter is one of these, so no other
 * class implements it.
 *
 * Two adapters of the same type are equal, even when each was built where it is used, like two
 * `Int.adapter.list`. The adapter of an array is equal only to itself.
 *
 * @param Value the Kotlin type
 * @param Reference the type that programs hold its values as
 */
public sealed interface Adapter<Value, Reference> : LeafCodec<Value>

/**
 * The adapter of a value that crosses as one leaf: a builtin, a handle, a collection, a map, a
 * flow, a callback or a sealed value.
 */
public sealed interface LeafAdapter<Value, Reference> : Adapter<Value, Reference>

/**
 * The adapter of a model, which also describes its twin.
 *
 * Remex generates it on the companion of the model, on a model that is an object, and as the
 * adapter of a generic model.
 */
@SubclassOptInRequired(RemexGeneratedApi::class)
public interface ModelAdapter<Value, Reference> :
    Adapter<Value, Reference>,
    TwinDescriptor<Reference>

/**
 * The adapter of a sealed model. A value is one leaf, which tells its case.
 *
 * Remex generates it on the companion of the sealed class.
 */
@SubclassOptInRequired(RemexGeneratedApi::class)
public interface SealedAdapter<M : Any> : LeafAdapter<M, SealedReference<M>>, SealedType<M>
