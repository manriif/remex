package shuttle.client.compiler.operation

internal sealed interface Operation {

    sealed interface OneSide : Operation

    sealed interface TwoSide : Operation

    sealed interface Arithmetic : Operation {

        data object Neg : Arithmetic, OneSide
        data object Inc : Arithmetic, OneSide
        data object Dec : Arithmetic, OneSide
        data object Add : Arithmetic, TwoSide
        data object Sub : Arithmetic, TwoSide
        data object Mul : Arithmetic, TwoSide
        data object Div : Arithmetic, TwoSide
        data object Rem : Arithmetic, TwoSide
    }

    sealed interface Comparison : Operation {

        data object Eq : Comparison, TwoSide
        data object Neq : Comparison, TwoSide
        data object Lt : Comparison, TwoSide
        data object Lte : Comparison, TwoSide
        data object Gt : Comparison, TwoSide
        data object Gte : Comparison, TwoSide
        data object Contains : Comparison
        data object IsNull : Comparison, OneSide
        data object IsNotNull : Comparison, OneSide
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

        data object And : Logical, TwoSide
        data object Or : Logical, TwoSide
        data object Not : Logical, OneSide
    }

    data object Progression : Operation
}