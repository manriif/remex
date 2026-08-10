package shuttle

import shuttle.bytecode.Bytecode

public class Binary(
    public val code: Bytecode,
    public val constants: List<Value<*>>,
    public val locals: List<Value<*>>,
    public val imports: List<Short>,
    public val exports: List<Short>
)