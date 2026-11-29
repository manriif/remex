package remex.adapter

import remex.annotation.RemexGeneratedApi

/**
 * Tells how the client answers the server that calls one of its callbacks back.
 *
 * @property values the adapters that read the values of a call, like the elements of a collector
 * @property result the adapter that writes the result, like the elements of a flow, or `null` for
 * `Unit`
 * @property call calls the callback with the values read
 */
@RemexGeneratedApi
public class ClientCallbackAdapter<F : Function<*>>(
    public val values: List<ExportAdapter<*, *>>,
    public val result: ImportAdapter<*, *>?,
    public val call: suspend (callback: F, values: List<Any?>) -> Any?
)
