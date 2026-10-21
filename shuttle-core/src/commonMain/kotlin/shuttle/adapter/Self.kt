package shuttle.adapter

/**
 * Returns the receiver itself.
 * `Model::self` lets the adapter scopes take the model as its own leaf.
 */
public val <T> T.self: T
    get() = this