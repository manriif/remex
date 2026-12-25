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
@file:Suppress("FunctionName")

package remex.client.dsl.reference

import remex.client.compiler.reference.ReferenceInternal
import remex.reference.BooleanReference

/**
 * The job of a task that a program launched, like Kotlin's `Job`, which `Launch` returns.
 *
 * `Join()`, `Cancel()` and `CancelAndJoin()` act on it.
 */
public abstract class JobReference internal constructor() : ReferenceInternal<JobReference> {

    /**
     * Tells whether the job is still running, like Kotlin's `isActive`.
     */
    public abstract fun IsActive(): BooleanReference

    /**
     * Tells whether the job completed, normally, by a failure or by its cancellation, like Kotlin's
     * `isCompleted`.
     */
    public abstract fun IsCompleted(): BooleanReference

    /**
     * Tells whether the job was cancelled, or failed, like Kotlin's `isCancelled`.
     */
    public abstract fun IsCancelled(): BooleanReference
}

/**
 * The job of a task that gives a value, like Kotlin's `Deferred`, which `Async` returns. `Await()`
 * reads the value.
 *
 * It is passed with its exact type, unlike Kotlin's `Deferred`: a
 * `DeferredReference<IntReference>` does not stand for a
 * `DeferredReference<OptionalReference<IntReference>>`. Its task returns the value as its own type
 * lays it out, and a nullable model has a presence that a model lacks. Give the `Async` the type
 * of the place instead, as in `Async<OptionalReference<IntReference>> { count }`.
 *
 * @param T the type of the value
 */
public abstract class DeferredReference<T> internal constructor() : JobReference() {

    /**
     * How the value that the task gives is laid out. `Await` reads the value itself from the task
     * that it waited for. Null when the task never gives a value, like one that always throws,
     * which Kotlin types Nothing.
     */
    internal abstract val result: T?
}