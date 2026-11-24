package shuttle.internal.bytecode

public class Symbols(
    private val instructions: Map<Int, List<Symbol>>,
    private val constants: List<Symbol>,
    private val locals: List<Symbol>
) {

    // The labels placed at the instruction index, empty when there is none.
    public fun instruction(index: Int): List<Symbol> = instructions[index].orEmpty()

    public fun constant(index: Int): Symbol? = constants.getOrNull(index)

    public fun local(index: Int): Symbol? = locals.getOrNull(index)
}
