@file:Suppress("FunctionName")

package shuttle.client.dsl.range

import shuttle.annotation.ShuttleGeneratedApi

@SubclassOptInRequired(ShuttleGeneratedApi::class)
public interface Progression<T, S> {

    public infix fun Step(value: S): Progression<T, S>
}
