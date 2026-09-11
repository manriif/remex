package shuttle.client.compiler.references

public abstract class PrimitiveReference<T>
internal constructor(internal val variable: ReadableVariable<T>) :
    ArgumentReference<T> by PrimitiveArgumentDelegate(variable),
    Reference.Primitive<T>