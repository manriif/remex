package remex.annotation

/**
 * Marks a model that programs take as their input, directly or inside another model.
 *
 * The client passes an instance of the class when it runs the program, and the program reads its
 * fields as references. It may hold flows and flow collectors, which live as long as the program.
 * A model that programs also return is a [ProgramInOut] one.
 */
@Target(CLASS)
@Retention(BINARY)
public annotation class ProgramInput
