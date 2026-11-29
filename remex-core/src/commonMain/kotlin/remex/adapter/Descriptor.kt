package remex.adapter

/**
 * Describes the import of a function: the leaves that its call sends, in order.
 *
 * Remex generates it on the companion of each model that functions take.
 *
 * @param Import the type of the twin
 */
public fun interface Descriptor<Import> {

    /**
     * Gives each property of the import, in order, with what describes its value.
     */
    public fun DescriptorScope<Import>.describe()
}
