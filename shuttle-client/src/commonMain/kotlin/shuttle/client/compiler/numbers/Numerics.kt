package shuttle.client.compiler.numbers

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.instructions.VariableInstructionResolver
import shuttle.client.compiler.references.ReadableVariable

internal sealed interface NumericImpl : Numeric {

    fun addLoadInstruction(block: Block)
}

internal abstract class DefaultNumeric<T>(protected val variable: ReadableVariable<T>) :
    NumericImpl {

    override fun addLoadInstruction(block: Block) {
        block.addInstruction(VariableInstructionResolver.Load(variable))
    }

    override fun compareTo(other: Numeric): Numeric.Int32 {
        TODO("Not yet implemented")
    }

    override fun toInt(): Numeric.Int32 {
        TODO("Not yet implemented")
    }

    override fun toLong(): Numeric.Int64 {
        TODO("Not yet implemented")
    }

    override fun toFloat(): Numeric.Float32 {
        TODO("Not yet implemented")
    }

    override fun toDouble(): Numeric.Float64 {
        TODO("Not yet implemented")
    }
}

///////////////////////////////////////////////////////////////////////////
// Int8
///////////////////////////////////////////////////////////////////////////

internal interface Int8Number : NumericImpl, Numeric.Int8

internal class Int8NumberImpl(variable: ReadableVariable<Byte>) :
    DefaultNumeric<Byte>(variable),
    Int8Number {

}

///////////////////////////////////////////////////////////////////////////
// Int16
///////////////////////////////////////////////////////////////////////////

internal interface Int16Number : NumericImpl, Numeric.Int16

internal class Int16NumberImpl(variable: ReadableVariable<Short>) :
    DefaultNumeric<Short>(variable),
    Int16Number {

}

///////////////////////////////////////////////////////////////////////////
// Int32
///////////////////////////////////////////////////////////////////////////

internal interface Int32Number : NumericImpl, Numeric.Int32

internal class Int32NumberImpl(variable: ReadableVariable<Int>) :
    DefaultNumeric<Int>(variable),
    Int32Number {

}

///////////////////////////////////////////////////////////////////////////
// Int64
///////////////////////////////////////////////////////////////////////////

internal interface Int64Number : NumericImpl, Numeric.Int64

internal class Int64NumberImpl(variable: ReadableVariable<Long>) :
    DefaultNumeric<Long>(variable),
    Int64Number {

    override fun rangeTo(other: Numeric): Int64Range {
        TODO("Not yet implemented")
    }
}

///////////////////////////////////////////////////////////////////////////
// Float32
///////////////////////////////////////////////////////////////////////////

internal interface Float32Number : NumericImpl, Numeric.Float32

internal class Float32NumberImpl(variable: ReadableVariable<Float>) :
    DefaultNumeric<Float>(variable),
    Float32Number {
}

///////////////////////////////////////////////////////////////////////////
// Float64
///////////////////////////////////////////////////////////////////////////

internal interface Float64Number : NumericImpl, Numeric.Float64

internal class Float64NumberImpl(variable: ReadableVariable<Double>) :
    DefaultNumeric<Double>(variable),
    Float64Number {
}