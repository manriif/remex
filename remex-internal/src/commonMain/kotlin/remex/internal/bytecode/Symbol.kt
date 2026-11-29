package remex.internal.bytecode

/**
 * A named symbol of a program, for its debug output: a label, a constant or a local.
 *
 * @property name its name in the program
 * @property scope the path of the block that declared it
 */
public data class Symbol(val name: String, val scope: String)
