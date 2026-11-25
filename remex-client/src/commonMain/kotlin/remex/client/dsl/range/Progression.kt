@file:Suppress("FunctionName")

package remex.client.dsl.range

import remex.annotation.RemexGeneratedApi

@SubclassOptInRequired(RemexGeneratedApi::class)
public interface Progression<T, S> {

    public infix fun Step(value: S): Progression<T, S>
}
