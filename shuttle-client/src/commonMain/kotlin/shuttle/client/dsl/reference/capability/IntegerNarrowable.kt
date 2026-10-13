@file:Suppress("FunctionName")

package shuttle.client.dsl.reference.capability

import shuttle.client.dsl.reference.ByteReference
import shuttle.client.dsl.reference.ShortReference

public interface IntegerNarrowable {

    public fun ToByte(): ByteReference

    public fun ToShort(): ShortReference
}