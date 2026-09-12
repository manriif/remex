package shuttle.client.compiler.orderables

import shuttle.client.compiler.numbers.Numeric

public interface Orderable<in T> {

    public fun compareTo(other: T): Numeric.Int32
}