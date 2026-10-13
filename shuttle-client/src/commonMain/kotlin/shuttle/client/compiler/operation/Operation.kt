package shuttle.client.compiler.operation

internal sealed interface Operation {

    sealed interface Unary : Operation

    sealed interface Binary : Operation

    object Arithmetic {

        data object Neg : Unary
        data object Inc : Unary
        data object Dec : Unary
        data object Add : Binary
        data object Sub : Binary
        data object Mul : Binary
        data object Div : Binary
        data object Rem : Binary
    }

    object Comparison {

        data object Eq : Binary
        data object Neq : Binary
        data object Lt : Binary
        data object Lte : Binary
        data object Gt : Binary
        data object Gte : Binary
        data object Contains : Operation
        data object ContainsUntil : Operation
        data object IsNull : Unary
        data object IsNotNull : Unary
    }

    object Bitwise {

        data object And : Binary
        data object Or : Binary
        data object Xor : Binary
        data object Not : Unary
        data object Shl : Binary
        data object Shr : Binary
        data object Ushr : Binary
    }

    object Logical {

        data object And : Binary
        data object Or : Binary
        data object Not : Unary
    }

    data object Progression : Operation
    data object ProgressionUntil : Operation
}