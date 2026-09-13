package shuttle.client.compiler.operations

internal sealed interface Operation {

    sealed interface Arithmetic : Operation {

        sealed interface SinglePop : Arithmetic

        sealed interface TwoPop : Arithmetic

        data object Neg : SinglePop
        data object Inc : SinglePop
        data object Dec : SinglePop
        data object Add : TwoPop
        data object Sub : TwoPop
        data object Mul : TwoPop
        data object Div : TwoPop
        data object Rem : TwoPop
    }

    sealed interface Comparison : Operation {

        sealed interface TwoPop : Comparison

        data object Eq : TwoPop
        data object Neq : TwoPop
        data object Lt : TwoPop
        data object Lte : TwoPop
        data object Gt : TwoPop
        data object Gte : TwoPop
        data object Contains : Comparison
    }

    sealed interface Bitwise : Operation {

        data object And : Bitwise
        data object Or : Bitwise
        data object Xor : Bitwise
        data object Not : Bitwise
        data object Shl : Bitwise
        data object Shr : Bitwise
        data object Ushr : Bitwise
    }

    sealed interface Logical : Operation {

        sealed interface AndOr : Logical

        data object And : AndOr
        data object Or : AndOr
        data object Not : Logical
    }
}