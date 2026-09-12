package shuttle.client.compiler.numbers

public sealed interface SmallIntConvertible {

    public fun toByte(): Numeric.Int8

    public fun toShort(): Numeric.Int16
}