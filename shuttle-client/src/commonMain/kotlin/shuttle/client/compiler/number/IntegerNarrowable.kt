@file:Suppress("FunctionName")

package shuttle.client.compiler.number

public interface IntegerNarrowable {

    public fun ToByte(): ByteReference

    public fun ToShort(): ShortReference
}