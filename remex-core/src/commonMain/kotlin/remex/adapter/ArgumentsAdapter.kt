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
