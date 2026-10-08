package shuttle.client.compiler.primitive.number

import shuttle.client.compiler.block.StackValueSource

internal sealed interface NumberReferenceInternal<N : NumberReference<N>> :
    NumberReference<N>,
    StackValueSource.Owner {

    companion object {

        val <N : NumberReference<N>> NumberReference<N>.impl: NumberReferenceInternal<N>
            get() = when (this) {
                is NumberReferenceInternal -> this
            }
    }
}