@file:Suppress("FunctionName")

package shuttle.client.compiler.reference.capability

import shuttle.reference.ByteReference
import shuttle.reference.ShortReference

internal interface IntegerNarrowable {

    fun ToByte(): ByteReference

    fun ToShort(): ShortReference
}