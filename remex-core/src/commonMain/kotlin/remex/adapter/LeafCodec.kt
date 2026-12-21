package remex.adapter

import remex.annotation.RemexGeneratedApi

/**
 * Reads and writes the leaves of the values of a type, on both sides of the wire. The compiler
 * plugin generates it in the companion of each model, whose fields cross in the order of its
 * primary constructor.
 *
 * @param T the type of the values, like a model
 */
@RemexGeneratedApi
public interface LeafCodec<T> {

    /**
     * Reads a value, its leaves in order.
     */
    public fun LeafReader.read(): T

    /**
     * Writes the [value], its leaves in order.
     */
    public fun LeafWriter.write(value: T)

    /**
     * Passes the leaves of an absent value, which a nullable value has when it is null: a reader
     * skips them, a writer writes them null.
     */
    public fun Leaves.absent()

    /**
     * Reads a nullable value: its presence, then the value, or its leaves passed when it is
     * absent. A value that takes the null in its own leaf reads that leaf alone.
     */
    public fun LeafReader.readNullable(): T? {
        if (readNullableBoolean() == null) {
            absent()
            return null
        }

        return read()
    }

    /**
     * Writes a nullable [value], as [readNullable] reads it.
     */
    public fun LeafWriter.writeNullable(value: T?) {
        if (value == null) {
            writeNullableBoolean(null)
            absent()
        } else {
            writeNullableBoolean(true)
            write(value)
        }
    }

    /**
     * Passes the leaves of an absent nullable value: its presence, then its leaves. A value that
     * takes the null in its own leaf, like a builtin or a sealed one, passes that leaf alone.
     */
    public fun Leaves.absentNullable() {
        absent(1)
        absent()
    }
}
