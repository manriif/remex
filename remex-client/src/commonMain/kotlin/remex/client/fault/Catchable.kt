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