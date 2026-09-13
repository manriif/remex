@file:Suppress("FunctionName")

package shuttle.client.compiler.numeric

import shuttle.client.compiler.character.Character
import shuttle.client.compiler.enumeration.RangeSource

public sealed interface Int32 :
    Int32Base<Int32>,
    Integer<Int32>,
    RangeSource<Int32, Int32Range> {

    public fun ToChar(): Character
}