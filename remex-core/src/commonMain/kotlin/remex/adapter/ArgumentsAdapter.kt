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

/**
 * Adapts the arguments of a function, in the order of its parameters, each with the adapter of
 * its parameter. A function that takes more than one plain value crosses through it, so it needs
 * no model of its own.
 *
 * A parameter with a default may be left out, so it has the adapter of its nullable type, and a
 * nullable one a [DefaultedAdapter] of it.
 *
 * The client writes the arguments of a direct call with it. The server reads each parameter by
 * itself, so it never reads them back.
 */
@RemexGeneratedApi
public class ArgumentsAdapter(private vararg val parameters: Adapter<*, *>) :
    ModelAdapter<Array<Any?>, Arguments> {

    /**
     * Returns the arguments of a call in a program: the reference of each, in the order of the
     * parameters. A parameter that the program leaves out has `Null`.
     */
    public operator fun invoke(vararg arguments: Any?): Arguments {
        require(arguments.size == parameters.size) {
            "The function takes ${parameters.size} arguments, not ${arguments.size}"
        }

        return Arguments(this, arguments)
    }

    @Suppress("UNCHECKED_CAST")
    override fun fields(scope: FieldScope, twin: Arguments?): Arguments {
        val values = Array(parameters.size) { index ->
            scope.field(ARGUMENT, twin?.values?.get(index), parameters[index] as Adapter<*, Any?>)
        }

        return Arguments(this, values)
    }

    override fun LeafReader.read(): Array<Any?> = error("The arguments of a call are only sent")

    @Suppress("UNCHECKED_CAST")
    override fun LeafWriter.write(value: Array<Any?>) {
        parameters.forEachIndexed { index, parameter ->
            with(parameter as Adapter<Any?, *>) { write(value[index]) }
        }
    }

    override fun Leaves.absent() {
        parameters.forEach { with(it) { absent() } }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    private companion object {

        // No scope reads the name of an argument, which only its position tells apart.
        const val ARGUMENT = "argument"
    }
}

/**
 * The arguments of a call in a program, in the order of the parameters of the function.
 */
@RemexGeneratedApi
public class Arguments internal constructor(
    private val adapter: ArgumentsAdapter,
    internal val values: Array<out Any?>
) : Twin<Arguments> {

    override fun descriptor(): TwinDescriptor<Arguments> = adapter
}
