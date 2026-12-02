package remex.client.dsl

import remex.annotation.RemexGeneratedApi

/**
 * The value that a control flow gives, like an `If` with its `Else`, or a `Try`.
 *
 * Hold it with `by` to read it, as in `val size by If(...) { ... }.Else { ... }`. The variable then
 * holds the value of the branch that ran. A flow gives its value once, so a second `by` on the
 * same expression fails when the client builds the program.
 *
 * @param T the type of the value, like `StringReference`
 */
@SubclassOptInRequired(RemexGeneratedApi::class)
public interface Expression<T>
