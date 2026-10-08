package shuttle.client.compiler.primitive.char

import shuttle.client.compiler.enumeration.ProgressionInternal
import shuttle.client.compiler.enumeration.RangeInternal
import shuttle.client.compiler.primitive.number.IntReference

public sealed class CharacterRange :
    RangeInternal<CharReference>,
    ProgressionInternal<CharReference, IntReference>