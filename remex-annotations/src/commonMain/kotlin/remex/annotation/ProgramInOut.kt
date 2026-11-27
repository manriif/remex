package remex.annotation

/**
 * Marks a model that programs both take and return, as a [ProgramInput] and a [ProgramOutput]
 * model at once. It cannot hold flows nor flow collectors.
 */
@Target(CLASS)
@Retention(BINARY)
public annotation class ProgramInOut
