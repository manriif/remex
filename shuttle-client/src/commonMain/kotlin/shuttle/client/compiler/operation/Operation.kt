package shuttle.client.compiler.operation

internal sealed interface Operation {

    sealed interface OneSide : Operation

    sealed interface TwoSide : Operation

    sealed interface Arithmetic : Operation {

        data object Neg : OneSide
        data object Inc : OneSide
        data object Dec : OneSide
        data object Add : TwoSide
        data object Sub : TwoSide
        data object Mul : TwoSide
        data object Div : TwoSide
        data object Rem : TwoSide
    }

    sealed interface Comparison : Operation {

        sealed interface TwoSide : Comparison, Operation.TwoSide

        data object Eq : TwoSide
        data object Neq : TwoSide
        data object Lt : TwoSide
        data object Lte : TwoSide
        data object Gt : TwoSide
        data object Gte : TwoSide
        data object Contains : Comparison
    }

    sealed interface Bitwise : Operation {

        data object And : Bitwise, OneSide
        data object Or : Bitwise, OneSide
        data object Xor : Bitwise, OneSide
        data object Not : Bitwise, OneSide
        data object Shl : Bitwise, TwoSide
        data object Shr : Bitwise, TwoSide
        data object Ushr : Bitwise, TwoSide
    }

    sealed interface Logical : Operation {

        sealed interface TwoSide : Logical, Operation.TwoSide

        data object And : TwoSide
        data object Or : TwoSide
        data object Not : Logical, OneSide
    }
}