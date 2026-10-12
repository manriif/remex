package shuttle.client.compiler.operation

internal sealed interface Operation {

    sealed interface Unary : Operation

    sealed interface Binary : Operation

    sealed interface Arithmetic : Operation {

        data object Neg : Arithmetic, Unary
        data object Inc : Arithmetic, Unary
        data object Dec : Arithmetic, Unary
        data object Add : Arithmetic, Binary
        data object Sub : Arithmetic, Binary
        data object Mul : Arithmetic, Binary
        data object Div : Arithmetic, Binary
        data object Rem : Arithmetic, Binary
    }

    sealed interface Comparison : Operation {

        data object Eq : Comparison, Binary
        data object Neq : Comparison, Binary
        data object Lt : Comparison, Binary
        data object Lte : Comparison, Binary
        data object Gt : Comparison, Binary
        data object Gte : Comparison, Binary
        data object Contains : Comparison
        data object IsNull : Comparison, Unary
        data object IsNotNull : Comparison, Unary
    }

    sealed interface Bitwise : Operation {

        data object And : Bitwise, Unary
        data object Or : Bitwise, Unary
        data object Xor : Bitwise, Unary
        data object Not : Bitwise, Unary
        data object Shl : Bitwise, Binary
        data object Shr : Bitwise, Binary
        data object Ushr : Bitwise, Binary
    }

    sealed interface Logical : Operation {

        data object And : Logical, Binary
        data object Or : Logical, Binary
        data object Not : Logical, Unary
    }

    data object Progression : Operation
}