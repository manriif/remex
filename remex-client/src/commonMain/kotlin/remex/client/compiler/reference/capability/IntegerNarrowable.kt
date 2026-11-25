@file:Suppress("FunctionName")

package remex.client.compiler.reference.capability

import remex.reference.ByteReference
import remex.reference.ShortReference

internal interface IntegerNarrowable {

    fun ToByte(): ByteReference

    fun ToShort(): ShortReference
}