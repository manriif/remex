@file:Suppress("FunctionName")

package shuttle.client.compiler.reference

import shuttle.client.compiler.comparison.Equatable

public sealed interface Reference<T> {

    public sealed interface Evaluated<T> : Reference<T>, Equatable<T>

    public sealed interface Argument<T> : Reference<T>

    public sealed interface Input<T> : Argument<T>

    public sealed interface Output<T> : Argument<T>, Evaluated<T>

    public sealed interface Primitive<T> : Argument<T>, Evaluated<T>
}