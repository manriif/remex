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
package remex.client.program

import remex.adapter.Adapter
import remex.client.dsl.BlockScope
import remex.client.invocable.Invocable

/**
 * Creates the programs of a client, from the adapters of their input and output and from their
 * body.
 *
 * A program is the delegate of a `val`, whose name it takes. Its body is written with the program
 * DSL, and gives the output as its last expression, or returns it early with `Return(value)`. The
 * client builds the program at its first call, and installs it on the server once per session.
 *
 * ```kotlin
 * val purge by client.programs.creating(String.adapter, Int.adapter) { query ->
 *     var deleted by 0
 *
 *     For(Search(query)) { _, note ->
 *         Delete(note.Id)
 *         deleted += Literal(1)
 *     }
 *
 *     deleted
 * }
 *
 * val deleted = purge("draft")
 * ```
 *
 * @param Environment the services of the client, which the body calls
 */
public interface ProgramFactory<Environment> {

    /**
     * Creates a program that takes an input and gives an output.
     *
     * [input] adapts the input, like `String.adapter` or the companion of a `@Model`. [output]
     * adapts the output, like `Int.adapter`, or `Int.adapter.flow` for a flow. [build] gets the
     * input as a reference.
     *
     * ```kotlin
     * val count by client.programs.creating(String.adapter, Int.adapter) { query ->
     *     Search(query).Size
     * }
     *
     * val total = count("kotlin")
     * ```
     */
    public fun <Input, Import : Any, Export : Any, Output> creating(
        input: Adapter<Input, Import>,
        output: Adapter<Output, Export>,
        build: context(Environment) BlockScope<Export>.(Import) -> Export
    ): Invocable.Provider<Input, Import, Export, Output>

    /**
     * Creates a program without input that gives an output, which runs with `program()`.
     *
     * Name the parameter, as in `creating(output = Int.adapter) { ... }`, since an adapter
     * fits an input as well.
     *
     * ```kotlin
     * val all by client.programs.creating(output = Int.adapter) {
     *     Search(Literal("")).Size
     * }
     *
     * val total = all()
     * ```
     */
    public fun <Export : Any, Output> creating(
        output: Adapter<Output, Export>,
        build: context(Environment) BlockScope<Export>.() -> Export
    ): Invocable.Provider<Unit, Unit, Export, Output>

    /**
     * Creates a program that takes an input and gives no output, like
     * `creating(String.adapter) { query -> ... }`.
     */
    public fun <Input, Import : Any> creating(
        input: Adapter<Input, Import>,
        build: context(Environment) BlockScope<Unit>.(Import) -> Unit
    ): Invocable.Provider<Input, Import, Unit, Unit>

    /**
     * Creates a program with neither input nor output, which runs with `program()`.
     */
    public fun creating(
        build: context(Environment) BlockScope<Unit>.() -> Unit
    ): Invocable.Provider<Unit, Unit, Unit, Unit>
}
