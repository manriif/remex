package shuttle

import shuttle.bytecode.Bytecode
import shuttle.instruction.DataType

public class ShuttleBinary(
    public val code: Bytecode,
    public val constants: List<Value<*>>,
    public val locals: List<Value<*>>,
    public val externals: List<DataType>
)