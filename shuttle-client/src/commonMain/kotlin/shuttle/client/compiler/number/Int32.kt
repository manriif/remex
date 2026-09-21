@file:Suppress("FunctionName")

package shuttle.client.compiler.number

import shuttle.client.compiler.character.Character
import shuttle.client.compiler.enumeration.RangeSource

public sealed class Int32 :
    Numeric<Int, Int32>(),
    Int32Base<Int32>,
    Integer<Int32>,
    RangeSource<Int32, Int32Range> {

    public abstract fun ToChar(): Character
}