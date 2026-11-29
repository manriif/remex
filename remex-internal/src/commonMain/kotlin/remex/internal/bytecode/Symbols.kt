package remex.internal.bytecode

/**
 * The symbols of a program, for its debug output: the labels of its instructions, its constants and
 * its locals.
 */
public class Symbols(
    private val instructions: Map<Int, List<Symbol>>,
    private val constants: List<Symbol>,
    private val locals: List<Symbol>
) {

    /**
     * The labels placed at the instruction index, empty when there is none.
     */
    public fun instruction(index: Int): List<Symbol> = instructions[index].orEmpty()

    /**
     * Returns the symbol of the constant at [index], if any.
     */
    public fun constant(index: Int): Symbol? = constants.getOrNull(index)

    /**
     * Returns the symbol of the local at [index], if any.
     */
    public fun local(index: Int): Symbol? = locals.getOrNull(index)
}
