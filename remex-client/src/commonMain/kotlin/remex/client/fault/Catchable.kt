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
package remex.client.fault

/**
 * A fault that programs catch, like an exception class in Kotlin, which `Catch`, `Is` and `As`
 * take.
 *
 * The companion of each fault model is one, as in `Catch(NoteNotFound) { ... }`.
 *
 * @param Model the model of the fault
 * @param Export what a program reads of the fault, the model whose fields are references
 */
public sealed interface Catchable<Model, Export>

/**
 * A fault that programs also create and throw, as in `Throw(NoteNotFound(id))`. An abstract fault
 * is only a [Catchable], since nothing creates it.
 */
public sealed interface ConcreteCatchable<Model, Export> : Catchable<Model, Export>