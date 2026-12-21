package remex.adapter

import remex.annotation.RemexGeneratedApi

private const val NO_ELEMENT = "An empty collection has no elements"

/**
 * Adapts `Unit`, which has no leaf. It is the input of an invocable that takes nothing, and the
 * output of one that gives nothing.
 */
@RemexGeneratedApi
public object UnitAdapter : Adapter<Unit, Unit> {

    override fun LeafReader.read() {}

    override fun LeafWriter.write(value: Unit) {}

    override fun Leaves.absent() {}
}

/**
 * Stands for the adapter of the elements of an empty collection whose elements have no adapter at
 * hand, like an empty `vararg` of a type parameter. It has no element to adapt.
 */
@RemexGeneratedApi
public class NoElementAdapter<Reference> : Adapter<Nothing, Reference> {

    override fun LeafReader.read(): Nothing = error(NO_ELEMENT)

    override fun LeafWriter.write(value: Nothing): Unit = error(NO_ELEMENT)

    override fun Leaves.absent(): Unit = error(NO_ELEMENT)
}
