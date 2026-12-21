package remex.client.field

import remex.internal.session.Layout

/**
 * The layout of the leaf of one field of an input, a value, a resource, a collection or a sealed
 * value, which the program gives the server. It is found once the table is built, so the element
 * of a model holding itself points to its own place.
 */
internal fun interface FieldLayout {

    fun layout(layouts: LayoutBuilder): Layout
}
