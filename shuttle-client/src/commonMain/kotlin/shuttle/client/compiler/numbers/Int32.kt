@file:Suppress("FunctionName")

package shuttle.client.compiler.numbers

import shuttle.client.compiler.characters.Character
import shuttle.client.compiler.enumerables.RangeSource

public sealed interface Int32 :
    Int32Base<Int32>,
    Integer<Int32>,
    RangeSource<Int32, Int32Range> {

    public fun ToChar(): Character
}