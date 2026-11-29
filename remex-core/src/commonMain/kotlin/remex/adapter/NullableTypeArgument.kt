package remex.adapter

import remex.annotation.RemexGeneratedApi

/**
 * Stands for the adapter of a field typed by a nullable type parameter, like `next: T?`, since
 * its twin knows no adapter of its type arguments.
 *
 * The field travels behind its own presence, whatever the argument.
 */
@RemexGeneratedApi
public object NullableTypeArgument
