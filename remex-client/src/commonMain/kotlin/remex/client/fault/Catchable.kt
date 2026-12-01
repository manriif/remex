package remex.client.fault

/**
 * A fault programs catch.
 */
public sealed interface Catchable<Model, Export>

/**
 * A fault programs also create and throw. An abstract fault is only a Catchable.
 */
public sealed interface ConcreteCatchable<Model, Export> : Catchable<Model, Export>