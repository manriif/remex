/**
 * Copyright (C) 2026 Maanrifa Bacar Ali
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
@file:Suppress("FunctionName")

package remex.client.dsl

import remex.adapter.Mapper
import remex.adapter.SealedObjectMapper
import remex.annotation.RemexGeneratedApi
import remex.annotation.Suspending
import remex.client.dsl.flow.Conditional
import remex.client.dsl.flow.DoWhileCondition
import remex.client.dsl.flow.DoWhileScope
import remex.client.dsl.flow.EnumWhenScope
import remex.client.dsl.flow.ExhaustiveWhen
import remex.client.dsl.flow.If
import remex.client.dsl.flow.LoopControl
import remex.client.dsl.flow.NullableEnumWhenScope
import remex.client.dsl.flow.NullableSealedObjectWhenScope
import remex.client.dsl.flow.NullableSealedWhenScope
import remex.client.dsl.flow.NullableWhenScope
import remex.client.dsl.flow.RangeWhenScope
import remex.client.dsl.flow.SealedObjectWhenScope
import remex.client.dsl.flow.SealedWhenScope
import remex.client.dsl.flow.SubjectWhenScope
import remex.client.dsl.flow.Try
import remex.client.dsl.flow.WhenScope
import remex.client.dsl.range.Progression
import remex.client.dsl.reference.Condition
import remex.client.dsl.reference.MutableEntryReference
import remex.client.dsl.reference.MutableMapReference
import remex.client.dsl.reference.ThrowableReference
import remex.client.invocable.Invocable
import remex.reference.ArrayReference
import remex.reference.BooleanReference
import remex.reference.BuiltinReference
import remex.reference.ByteArrayReference
import remex.reference.ByteReference
import remex.reference.CharReference
import remex.reference.CollectionReference
import remex.reference.ComparableReference
import remex.reference.CompositeReference
import remex.reference.DoubleReference
import remex.reference.EnumReference
import remex.reference.FloatReference
import remex.reference.FlowReference
import remex.reference.IntReference
import remex.reference.LongReference
import remex.reference.MapReference
import remex.reference.OptionalReference
import remex.reference.Reference
import remex.reference.ResourceReference
import remex.reference.SealedObjectReference
import remex.reference.SealedReference
import remex.reference.ShortReference
import remex.reference.StringReference
import remex.reference.TypedReference
import kotlin.properties.PropertyDelegateProvider
import kotlin.properties.ReadOnlyProperty
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty

/**
 * The scope of a block of a program, which writes its statements: its variables, control flows,
 * loops and tasks, on top of the expressions of [ExpressionScope].
 *
 * The code of a block runs on the client, once, when the client builds the program at its first
 * call. It records statements, which the server runs. A reference, like an `IntReference`, stands
 * for a value that only the server computes, so the scope has its own control flows, like [If] and
 * [For], which run on the server.
 *
 * ```kotlin
 * val purge by client.programs.creating(String.adapter, Int.adapter) { query ->
 *     var deleted by 0
 *
 *     For(Search(query)) { _, note ->
 *         If(note.Title.StartsWith("Draft")) {
 *             Delete(note.Id)
 *             deleted += Literal(1)
 *         }
 *     }
 *
 *     deleted
 * }
 * ```
 *
 * A Kotlin `if` or `for` still works on Kotlin values, for example to write a statement per
 * element of a Kotlin list, but it runs while the program is recorded. A mistake that the types
 * cannot stop, like a second `Else` given to an `If` kept in a variable, fails when the client
 * builds the program, so its first call throws an `IllegalStateException`.
 *
 * @param Return the type that [Return] gives back
 */
@BlockDsl
public interface BlockScope<Return> :
    ExpressionScope<Return>,
    StreamScope,
    TimeScope<Return>,
    ConcurrentScope<Return>,
    CollectionScope<Return> {

    ///////////////////////////////////////////////////////////////////////////
    // Properties
    ///////////////////////////////////////////////////////////////////////////

    /**
     * The delegate of a `val` or a `var` that holds a value of the program, which `by` creates.
     */
    public typealias MutableProperty<P> = ReadWriteProperty<Any?, P>

    ///////////////////////////////////////////////////////////////////////////
    // Source
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Enters the frame of [function], called from [enclosing], and returns it.
     *
     * The compiler plugin calls it at the start of a function that writes statements, when it
     * records source positions, so that a failure tells the line of each frame. A lambda that runs
     * as a task of its own enters a frame too, named after the call that it is written in.
     */
    @RemexGeneratedApi
    public fun SourceEnter(function: String?, enclosing: SourceCall?): SourceCall

    /**
     * Returns the frame that the program is in. The compiler plugin calls it when it records source
     * positions.
     */
    @RemexGeneratedApi
    public fun SourceCurrent(): SourceCall

    /**
     * Tells the [line] of [file] of the next statement of [call]. The compiler plugin calls it
     * before each statement when it records source positions.
     */
    @RemexGeneratedApi
    public fun SourceLine(call: SourceCall, file: String, line: Int)

    /**
     * Exits the frame of [call], when the function that entered it returns. The compiler plugin
     * calls it when it records source positions.
     */
    @RemexGeneratedApi
    public fun SourceExit(call: SourceCall)

    ///////////////////////////////////////////////////////////////////////////
    // Runtime
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Ends the program at once with [exitCode], like Kotlin's `exitProcess`.
     *
     * The call fails with a `ProgramAbortedException` that holds the code. No `Try` of the program
     * catches it.
     *
     * ```kotlin
     * If(quota LessThan Literal(0)) {
     *     Abort(Literal(2))
     * }
     * ```
     */
    public fun Abort(exitCode: IntReference): Nothing

    /**
     * Throws [throwable], like Kotlin's `throw`.
     *
     * A `Catch` of its fault in an enclosing `Try` handles it. Otherwise the call fails with it, as
     * an exception of the client.
     *
     * ```kotlin
     * If(amount LessThan Literal(0)) {
     *     Throw(IllegalArgumentException(Literal("negative amount")))
     * }
     * ```
     */
    public fun Throw(throwable: ThrowableReference): Nothing

    /**
     * Returns [value] at once from the body that this scope belongs to, like Kotlin's `return`.
     *
     * In the body of a program, it gives the output of the program. In the body of an `Async`, it
     * gives the value of the task. A `Finally` that it leaves runs first.
     */
    public fun Return(value: Return): Nothing

    /**
     * Writes [message] to the `echoes` of the `Call` that runs the program, like a log line.
     *
     * A program run with `invoke` rather than `call` drops its echoes.
     */
    public fun Echo(message: StringReference)

    /**
     * Writes [message] to the `echoes` of the `Call` that runs the program, like a log line.
     *
     * A program run with `invoke` rather than `call` drops its echoes.
     */
    public fun Echo(message: String)

    ///////////////////////////////////////////////////////////////////////////
    // Invocation
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Calls this program or service function without output from inside the program, with
     * [import] as its input. A program called this way runs in place, within the same round trip.
     */
    public operator fun <I> Invocable<*, I, Unit, Unit>.invoke(import: I)

    /**
     * Calls this program or service function without input or output from inside the program. A
     * program called this way runs in place, within the same round trip.
     */
    public operator fun Invocable<Unit, Unit, Unit, Unit>.invoke()

    /**
     * Calls this service function without output with [import] and the [lambdas] that the server
     * calls while it runs, a null one standing for a nullable lambda that the program leaves out.
     * The generated function of the service calls it.
     */
    @RemexGeneratedApi
    public operator fun <I> Invocable<*, I, Unit, Unit>.invoke(
        import: I,
        lambdas: List<ServiceLambda?>
    )

    ///////////////////////////////////////////////////////////////////////////
    // Resources
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Closes the resource on the server, like Kotlin's `close`.
     *
     * The run closes the resources that the program opened when it ends, except those that it
     * returns or emits. Closing one earlier frees it sooner.
     *
     * A close that fails raises its failure in the program, as the fault that a service declares
     * for it or the one of the standard library that fits it. The server tries to close the
     * resource again later.
     */
    @Suspending
    public fun ResourceReference<*>.Close()

    /**
     * Runs [body] with this resource, then closes it, whether the body completes or fails, like
     * Kotlin's `use`.
     *
     * The whole gives the value of the body, which a `val` holds with `by`.
     *
     * ```kotlin
     * val lines by Open(path).Use { file ->
     *     file.ReadLines()
     * }
     * ```
     */
    @IgnorableReturnValue
    @Suspending
    public fun <S : ResourceReference<*>, T> S.Use(
        body: @BlockDsl BlockScope<Return>.(resource: S) -> T
    ): Expression<T>

    ///////////////////////////////////////////////////////////////////////////
    // Variables and lambdas
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Holds [value] in a variable of the program, like `var element by Variable(value)`, whatever
     * its type. The inline functions of the stdlib, which are generic over their values, call it.
     */
    @RemexGeneratedApi
    public fun <T> Variable(value: T): PropertyDelegateProvider<Any?, MutableProperty<T>>

    /**
     * Defines a lambda once, where it is written, for the service functions that take lambdas.
     *
     * Each function that it is passed to gets the same lambda, so one function can remove a
     * listener that another one added. A lambda held by a plain Kotlin `val` is created again at
     * each call, so the server sees a new one each time.
     *
     * ```kotlin
     * val listener: BlockScope<Nothing>.(IntReference) -> Unit by Lambda { value ->
     *     Echo(value.ToString())
     * }
     *
     * AddListener(listener)
     * RemoveListener(listener)
     * ```
     */
    public fun <B : Function<*>> Lambda(
        body: B
    ): PropertyDelegateProvider<Any?, ReadOnlyProperty<Any?, B>>

    ///////////////////////////////////////////////////////////////////////////
    // Kotlin values
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Holds this Kotlin value in the program, like Kotlin's `val` or `var`, as in `var count by 0`.
     *
     * A `val` is a constant of the program. A `var` is a variable that the program changes with
     * `=` or operators like `+=`, and that the tasks it launches share.
     */
    public operator fun Boolean.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<BooleanReference>

    /**
     * Holds this Kotlin value in the program, like Kotlin's `val` or `var`, as in `var count by 0`.
     *
     * A `val` is a constant of the program. A `var` is a variable that the program changes with
     * `=` or operators like `+=`, and that the tasks it launches share.
     */
    public operator fun Byte.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<ByteReference>

    /**
     * Holds this Kotlin value in the program, like Kotlin's `val` or `var`, as in `var count by 0`.
     *
     * A `val` is a constant of the program. A `var` is a variable that the program changes with
     * `=` or operators like `+=`, and that the tasks it launches share.
     */
    public operator fun Short.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<ShortReference>

    /**
     * Holds this Kotlin value in the program, like Kotlin's `val` or `var`, as in `var count by 0`.
     *
     * A `val` is a constant of the program. A `var` is a variable that the program changes with
     * `=` or operators like `+=`, and that the tasks it launches share.
     */
    public operator fun Int.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<IntReference>

    /**
     * Holds this Kotlin value in the program, like Kotlin's `val` or `var`, as in `var count by 0`.
     *
     * A `val` is a constant of the program. A `var` is a variable that the program changes with
     * `=` or operators like `+=`, and that the tasks it launches share.
     */
    public operator fun Long.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<LongReference>

    /**
     * Holds this Kotlin value in the program, like Kotlin's `val` or `var`, as in `var count by 0`.
     *
     * A `val` is a constant of the program. A `var` is a variable that the program changes with
     * `=` or operators like `+=`, and that the tasks it launches share.
     */
    public operator fun Float.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<FloatReference>

    /**
     * Holds this Kotlin value in the program, like Kotlin's `val` or `var`, as in `var count by 0`.
     *
     * A `val` is a constant of the program. A `var` is a variable that the program changes with
     * `=` or operators like `+=`, and that the tasks it launches share.
     */
    public operator fun Double.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<DoubleReference>

    /**
     * Holds this Kotlin value in the program, like Kotlin's `val` or `var`, as in `var count by 0`.
     *
     * A `val` is a constant of the program. A `var` is a variable that the program changes with
     * `=` or operators like `+=`, and that the tasks it launches share.
     */
    public operator fun Char.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<CharReference>

    /**
     * Holds this Kotlin value in the program, like Kotlin's `val` or `var`, as in `var count by 0`.
     *
     * A `val` is a constant of the program. A `var` is a variable that the program changes with
     * `=` or operators like `+=`, and that the tasks it launches share.
     */
    public operator fun String.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<StringReference>

    /**
     * Holds this Kotlin value in the program, like Kotlin's `val` or `var`, as in `var count by 0`.
     *
     * A `val` is a constant of the program. A `var` is a variable that the program changes with
     * `=` or operators like `+=`, and that the tasks it launches share.
     */
    public operator fun ByteArray.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<ByteArrayReference>

    ///////////////////////////////////////////////////////////////////////////
    // Snapshots
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Holds the value of this reference or this model, computed once, like Kotlin's `val` or
     * `var`, as in `val total by price * quantity` or `val summary by Summary(total, titles)`.
     *
     * A reference held with `=` is computed again at each use instead, so it follows the changes of
     * what it reads. A `var` is a variable that the tasks the program launches share.
     *
     * ```kotlin
     * val stored by list.Size
     * val live = list.Size
     *
     * list.Add(item)
     * // stored keeps the old size, live gives the new one
     * ```
     *
     * A variable takes the type of its first value. Like in Kotlin, give it a wider type when it
     * must hold more: a nullable type, which takes `Null`, or the sealed class of a case, which
     * takes the other cases.
     *
     * ```kotlin
     * var title: OptionalReference<StringReference> by text
     * var shape: SealedReference<Shape> by Shape.Circle(radius)
     *
     * title = Null
     * shape = Shape.Square(side)
     * ```
     */
    public operator fun <R : Reference> R.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<R>

    /**
     * Holds this composite value, read once, like Kotlin's `val` or `var`, as in
     * `val deadline by now + timeout`.
     *
     * A `var` is a variable that the tasks the program launches share.
     */
    public operator fun <T, M : Mapper<*, *>> CompositeReference<T, M>.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<CompositeReference<T, M>>

    /**
     * Holds the value of this control flow, which is the value of the branch that ran, as in
     * `val size by If(...) { ... }.Else { ... }`.
     *
     * A flow gives its value once. A `var` is a variable that the tasks the program launches share.
     */
    public operator fun <T> Expression<T>.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<T>

    ///////////////////////////////////////////////////////////////////////////
    // Control flows
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Runs [body] and handles the faults that it throws, like Kotlin's `try`.
     *
     * [Try.Catch] adds a branch for a fault and its descendants, and [Try.Finally] a block that
     * runs last, whatever happened. The whole gives the value of the body, or of the `Catch` that
     * ran, which a `val` holds with `by`. A fault that no `Catch` handles runs the `Finally`, then
     * goes on to the enclosing `Try`, or fails the program.
     *
     * ```kotlin
     * val number by Try {
     *     text.ToInt()
     * }.Catch(NumberFormatException) { failure ->
     *     Echo(failure.Message OrElse Literal("not a number"))
     *     Literal(0)
     * }.Finally {
     *     Echo("parsed")
     * }
     * ```
     *
     * Blocks that end with different types need a type argument, like `Try<Unit> { ... }` for a
     * statement.
     *
     * Chain the branches on the `Try`. One kept in a Kotlin variable takes no branch once its value
     * is read or after the next statement, and a single `Finally`. A branch given later fails when
     * the client builds the program.
     */
    public fun <T> Try(body: @BlockDsl BlockScope<Return>.() -> T): Try<Return, T>

    /**
     * Runs [body] when [condition] holds, like Kotlin's `if`.
     *
     * [If.ElseIf] adds a branch for another condition, and [Conditional.Else] the branch that runs
     * when none holds. With an `Else`, the whole gives the value of the branch that ran, which a
     * `val` holds with `by`. Without one, it is a statement.
     *
     * ```kotlin
     * val size by If(total GreaterThan Literal(1000)) {
     *     Literal("large")
     * }.ElseIf(total GreaterThan Literal(100)) {
     *     Literal("medium")
     * }.Else {
     *     Literal("small")
     * }
     * ```
     *
     * Branches that end with different types need a type argument, like `If<Unit>(...)` for a
     * statement, or `If<SealedReference<Shape>>(...)` for the cases of a sealed model.
     *
     * Chain the branches on the `If`. One kept in a Kotlin variable takes its branches until the
     * next statement, and a single `Else`. A branch given later fails when the client builds the
     * program:
     *
     * ```kotlin
     * val check = If(ready) { Echo("ready") }
     * Echo("checked")
     * check.Else { Echo("waiting") } // Fails, since the Echo above closed the If
     * ```
     */
    @IgnorableReturnValue
    public fun <T> If(
        condition: Condition,
        body: @BlockDsl BlockScope<Return>.() -> T
    ): If<Return, T>

    /**
     * Runs the first branch whose condition holds, like Kotlin's `when` without a subject.
     *
     * Each branch is a condition followed by its body. [Conditional.Else] adds the branch that runs
     * when no condition holds, and gives the value of the whole.
     *
     * ```kotlin
     * val size by When {
     *     (total GreaterThan Literal(1000)) { Literal("large") }
     *     (total GreaterThan Literal(100)) { Literal("medium") }
     * }.Else {
     *     Literal("small")
     * }
     * ```
     *
     * The body runs on the client, so a Kotlin loop can write the branches, like one per entry of a
     * Kotlin map.
     */
    @IgnorableReturnValue
    public fun <T> When(body: @BlockDsl WhenScope<Return, T>.() -> Unit): Conditional<Return, T>

    /**
     * Runs the first branch that the case of [value] matches, like Kotlin's `when` on a sealed
     * class.
     *
     * `Is` takes a case and gives the value as that case. `In` takes a sealed class below the root,
     * or collections that may hold the value, as [SealedWhenScope] lists.
     *
     * ```kotlin
     * val label by When(shape) {
     *     Is(Shape.Circle) { circle -> circle.Radius.ToString() }
     *     Is(Shape.Square) { square -> square.Side.ToString() }
     * }
     * ```
     *
     * Like Kotlin's, the `When` covers every case or takes an `Else`, and gives its value without
     * one when it covers them all, as [ExhaustiveWhen] tells.
     */
    @IgnorableReturnValue
    public fun <M : Any, T> When(
        value: SealedReference<M>,
        body: @BlockDsl SealedWhenScope<Return, M, T>.() -> Unit
    ): ExhaustiveWhen<Return, T>

    /**
     * Runs the first branch that the case of [value] matches, like Kotlin's `when` on a nullable
     * sealed class. A null value runs the branch of `Is(Null)`, or the `Else`.
     *
     * The other branches are those of the `When` on a sealed value, as [SealedWhenScope] lists.
     *
     * ```kotlin
     * val label by When(shape) {
     *     Is(Null) { Literal("none") }
     *     Is(Shape.Circle) { circle -> circle.Radius.ToString() }
     *     Is(Shape.Square) { square -> square.Side.ToString() }
     * }
     * ```
     *
     * The `When` covers every case and `Null`, or takes an `Else`, as [ExhaustiveWhen] tells.
     */
    // An extension, so the member stays first for a value that is not null, and the two do not
    // share an erasure, which Kotlin/Wasm would mix up.
    @IgnorableReturnValue
    public fun <M : Any, T> BlockScope<Return>.When(
        value: SealedReference<M?>,
        body: @BlockDsl NullableSealedWhenScope<Return, M, T>.() -> Unit
    ): ExhaustiveWhen<Return, T>

    /**
     * Runs the first branch that the entry of [value] matches, like Kotlin's `when` on an enum.
     *
     * `Is` takes entries, and `In` collections that may hold the entry, as [EnumWhenScope] lists.
     *
     * ```kotlin
     * val label by When(level) {
     *     Is(Level.Low, Level.Medium) { Literal("calm") }
     *     Is(Level.High) { Literal("alert") }
     * }
     * ```
     *
     * Like Kotlin's, the `When` covers every entry or takes an `Else`, and gives its value without
     * one when it covers them all, as [ExhaustiveWhen] tells.
     */
    @IgnorableReturnValue
    public fun <E : Enum<E>, T> When(
        value: EnumReference<E>,
        body: @BlockDsl EnumWhenScope<Return, E, T>.() -> Unit
    ): ExhaustiveWhen<Return, T>

    /**
     * Runs the first branch that the entry of [value] matches, like Kotlin's `when` on a nullable
     * enum. A null value runs the branch of `Is(Null)`, or the `Else`.
     *
     * The other branches are those of the `When` on an enum, as [EnumWhenScope] lists.
     *
     * ```kotlin
     * val label by When(level) {
     *     Is(Null) { Literal("unknown") }
     *     Is(Level.Low, Level.Medium) { Literal("calm") }
     *     Is(Level.High) { Literal("alert") }
     * }
     * ```
     *
     * The `When` covers every entry and `Null`, or takes an `Else`, as [ExhaustiveWhen] tells.
     */
    @IgnorableReturnValue
    public fun <E : Enum<E>, T> When(
        value: OptionalReference<EnumReference<E>>,
        body: @BlockDsl NullableEnumWhenScope<Return, E, T>.() -> Unit
    ): ExhaustiveWhen<Return, T>

    /**
     * Runs the first branch that [value] matches, like Kotlin's `when (value)` on a `Boolean`.
     *
     * A branch takes the values that [value] equals, or the collections that hold it, as
     * [SubjectWhenScope] lists. The server reads [value] once, before the branches.
     *
     * ```kotlin
     * val state by When(active) {
     *     Equals(true) { Literal("on") }
     *     Equals(false) { Literal("off") }
     * }
     * ```
     *
     * Like Kotlin's, the `When` covers `true` and `false` or takes an `Else`, as [ExhaustiveWhen]
     * tells. Only the Kotlin values count, not a reference like `Literal(true)`.
     */
    @IgnorableReturnValue
    public fun <T> When(
        value: BooleanReference,
        body: @BlockDsl SubjectWhenScope<Return, BooleanReference, Boolean, T>.() -> Unit
    ): ExhaustiveWhen<Return, T>

    /**
     * Runs the first branch that [value] matches, like Kotlin's `when (value)`.
     *
     * A branch takes the values that [value] equals, or the ranges and collections that hold it, as
     * [RangeWhenScope] lists. The server reads [value] once, before the branches.
     */
    @IgnorableReturnValue
    public fun <T> When(
        value: ByteReference,
        body: @BlockDsl RangeWhenScope<Return, ByteReference, Byte, T>.() -> Unit
    ): Conditional<Return, T>

    /**
     * Runs the first branch that [value] matches, like Kotlin's `when (value)`.
     *
     * A branch takes the values that [value] equals, or the ranges and collections that hold it, as
     * [RangeWhenScope] lists. The server reads [value] once, before the branches.
     */
    @IgnorableReturnValue
    public fun <T> When(
        value: ShortReference,
        body: @BlockDsl RangeWhenScope<Return, ShortReference, Short, T>.() -> Unit
    ): Conditional<Return, T>

    /**
     * Runs the first branch that [value] matches, like Kotlin's `when (value)`.
     *
     * A branch takes the values that [value] equals, or the ranges and collections that hold it, as
     * [RangeWhenScope] lists. The server reads [value] once, before the branches.
     *
     * ```kotlin
     * val size by When(count) {
     *     Equals(0) { Literal("none") }
     *     In(1..9) { Literal("few") }
     * }.Else {
     *     Literal("many")
     * }
     * ```
     */
    @IgnorableReturnValue
    public fun <T> When(
        value: IntReference,
        body: @BlockDsl RangeWhenScope<Return, IntReference, Int, T>.() -> Unit
    ): Conditional<Return, T>

    /**
     * Runs the first branch that [value] matches, like Kotlin's `when (value)`.
     *
     * A branch takes the values that [value] equals, or the ranges and collections that hold it, as
     * [RangeWhenScope] lists. The server reads [value] once, before the branches.
     *
     * ```kotlin
     * val size by When(bytes) {
     *     Equals(0L) { Literal("empty") }
     *     In(1L..1023L) { Literal("small") }
     * }.Else {
     *     Literal("large")
     * }
     * ```
     */
    @IgnorableReturnValue
    public fun <T> When(
        value: LongReference,
        body: @BlockDsl RangeWhenScope<Return, LongReference, Long, T>.() -> Unit
    ): Conditional<Return, T>

    /**
     * Runs the first branch that [value] matches, like Kotlin's `when (value)`.
     *
     * A branch takes the values that [value] equals, or the ranges and collections that hold it, as
     * [RangeWhenScope] lists. The server reads [value] once, before the branches.
     */
    @IgnorableReturnValue
    public fun <T> When(
        value: FloatReference,
        body: @BlockDsl RangeWhenScope<Return, FloatReference, Float, T>.() -> Unit
    ): Conditional<Return, T>

    /**
     * Runs the first branch that [value] matches, like Kotlin's `when (value)`.
     *
     * A branch takes the values that [value] equals, or the ranges and collections that hold it, as
     * [RangeWhenScope] lists. The server reads [value] once, before the branches.
     */
    @IgnorableReturnValue
    public fun <T> When(
        value: DoubleReference,
        body: @BlockDsl RangeWhenScope<Return, DoubleReference, Double, T>.() -> Unit
    ): Conditional<Return, T>

    /**
     * Runs the first branch that [value] matches, like Kotlin's `when (value)`.
     *
     * A branch takes the values that [value] equals, or the ranges and collections that hold it, as
     * [RangeWhenScope] lists. The server reads [value] once, before the branches.
     *
     * ```kotlin
     * val kind by When(letter) {
     *     Equals('a', 'e', 'i', 'o', 'u') { Literal("vowel") }
     *     In('0'..'9') { Literal("digit") }
     * }.Else {
     *     Literal("other")
     * }
     * ```
     */
    @IgnorableReturnValue
    public fun <T> When(
        value: CharReference,
        body: @BlockDsl RangeWhenScope<Return, CharReference, Char, T>.() -> Unit
    ): Conditional<Return, T>

    /**
     * Runs the first branch that [value] matches, like Kotlin's `when (value)`.
     *
     * A branch takes the values that [value] equals, or the ranges and collections that hold it, as
     * [RangeWhenScope] lists. The server reads [value] once, before the branches.
     *
     * ```kotlin
     * val state by When(status) {
     *     Equals("draft", "new") { Literal("open") }
     *     Equals("done") { Literal("closed") }
     * }.Else {
     *     Literal("unknown")
     * }
     * ```
     */
    @IgnorableReturnValue
    public fun <T> When(
        value: StringReference,
        body: @BlockDsl RangeWhenScope<Return, StringReference, String, T>.() -> Unit
    ): Conditional<Return, T>

    /**
     * Runs the first branch that [value] matches, like Kotlin's `when (value)` on a nullable
     * builtin, like an `Int?`.
     *
     * A branch takes the values that [value] equals, `Null` included, or the ranges and collections
     * that hold it, as [NullableWhenScope] lists. The server reads [value] once, before the
     * branches.
     *
     * ```kotlin
     * val size by When(count) {
     *     Equals(Null) { Literal("unknown") }
     *     Equals(0) { Literal("none") }
     *     In(1..9) { Literal("few") }
     * }.Else {
     *     Literal("many")
     * }
     * ```
     */
    // An extension, so the members stay first for a subject that is not null, and its erasure
    // differs from that of the When of a nullable enum, which Kotlin/Wasm would mix up with it.
    @IgnorableReturnValue
    public fun <V, K : Comparable<K>, T> BlockScope<Return>.When(
        value: OptionalReference<V>,
        body: @BlockDsl NullableWhenScope<Return, V, K, T>.() -> Unit
    ): Conditional<Return, T> where V : ComparableReference<V>, V : TypedReference<K>

    /**
     * Runs the first branch that [value] matches, like Kotlin's `when (value)` on a composite.
     *
     * The generated `When` of the composite calls it, with [literal] to turn the Kotlin values of
     * its branches into references.
     */
    @RemexGeneratedApi
    @IgnorableReturnValue
    public fun <V : Reference, K, T> When(
        value: V,
        literal: (K) -> V,
        body: @BlockDsl SubjectWhenScope<Return, V, K, T>.() -> Unit
    ): Conditional<Return, T>

    /**
     * Runs the first branch that [value] matches, like Kotlin's `when (value)` on a composite of a
     * comparable type, whose branches also take ranges.
     *
     * The generated `When` of the composite calls it, with [literal] to turn the Kotlin values of
     * its branches into references.
     */
    @RemexGeneratedApi
    @IgnorableReturnValue
    public fun <K : Comparable<K>, M : Mapper<*, *>, T> When(
        value: CompositeReference<K, M>,
        literal: (K) -> CompositeReference<K, M>,
        body: @BlockDsl RangeWhenScope<Return, CompositeReference<K, M>, K, T>.() -> Unit
    ): Conditional<Return, T>

    /**
     * Runs the first branch that [value] matches, like Kotlin's `when (value)` on an enum that a
     * composite maps.
     *
     * The generated `When` of the composite calls it, with [literal] to turn the Kotlin values of
     * its branches into references, and the [entries] of the enum. Like Kotlin's, the `When`
     * covers every entry with `Equals` or takes an `Else`, as [ExhaustiveWhen] tells.
     */
    @RemexGeneratedApi
    @IgnorableReturnValue
    public fun <K : Comparable<K>, M : Mapper<*, *>, T> When(
        value: CompositeReference<K, M>,
        literal: (K) -> CompositeReference<K, M>,
        entries: List<K>,
        body: @BlockDsl RangeWhenScope<Return, CompositeReference<K, M>, K, T>.() -> Unit
    ): ExhaustiveWhen<Return, T>

    /**
     * Runs the first branch that [value] matches, like Kotlin's `when` on a sealed hierarchy of
     * objects that a composite maps.
     *
     * The generated `When` of the composite calls it, with the [objects] of the hierarchy and
     * [literal] to turn each object into a reference.
     */
    @RemexGeneratedApi
    @IgnorableReturnValue
    public fun <M : Any, P : Mapper<M, *>, T> When(
        value: CompositeReference<M, P>,
        objects: SealedObjectMapper<M>,
        literal: (M) -> CompositeReference<M, P>,
        body: @BlockDsl SealedObjectWhenScope<Return, M, CompositeReference<M, P>, T>.() -> Unit
    ): ExhaustiveWhen<Return, T>

    /**
     * Runs the first branch that [value] matches, like Kotlin's `when` on a nullable object of a
     * sealed hierarchy that a composite maps. A null value runs the branch of `Is(Null)`, or the
     * `Else`.
     *
     * The generated `When` of the composite calls it, with the [objects] of the hierarchy and
     * [literal] to turn each object into a reference.
     */
    @RemexGeneratedApi
    @IgnorableReturnValue
    public fun <M : Any, P : Mapper<M, *>, T> When(
        value: OptionalReference<CompositeReference<M, P>>,
        objects: SealedObjectMapper<M>,
        literal: (M) -> CompositeReference<M, P>,
        body: @BlockDsl NullableSealedObjectWhenScope<
            Return,
            M,
            CompositeReference<M, P>,
            T
        >.() -> Unit
    ): ExhaustiveWhen<Return, T>

    /**
     * Runs the first branch that [value] matches, like Kotlin's `when` on a sealed hierarchy of
     * objects.
     *
     * The generated `When` of the hierarchy calls it, with its [objects].
     */
    @RemexGeneratedApi
    @IgnorableReturnValue
    public fun <M : Any, T> When(
        value: SealedObjectReference<M>,
        objects: SealedObjectMapper<M>,
        body: @BlockDsl SealedObjectWhenScope<Return, M, SealedObjectReference<M>, T>.() -> Unit
    ): ExhaustiveWhen<Return, T>

    /**
     * Runs the first branch that [value] matches, like Kotlin's `when` on a nullable object of a
     * sealed hierarchy. A null value runs the branch of `Is(Null)`, or the `Else`.
     *
     * The generated `When` of the hierarchy calls it, with its [objects].
     */
    @RemexGeneratedApi
    @IgnorableReturnValue
    public fun <M : Any, T> When(
        value: OptionalReference<SealedObjectReference<M>>,
        objects: SealedObjectMapper<M>,
        body: @BlockDsl NullableSealedObjectWhenScope<
            Return,
            M,
            SealedObjectReference<M>,
            T
        >.() -> Unit
    ): ExhaustiveWhen<Return, T>

    /**
     * Runs [body], then runs it again while the condition that ends it holds, like Kotlin's
     * `do while`.
     *
     * The body ends with `While(condition)`, which the server tests after each turn, so the body
     * runs at least once. The body gets the [LoopControl] of the loop, whose `Continue()` goes to
     * the condition.
     *
     * ```kotlin
     * var attempts by 0
     *
     * Do {
     *     attempts += Literal(1)
     *     While(attempts LessThan Literal(3))
     * }
     * ```
     */
    public fun Do(body: @BlockDsl DoWhileScope<Return>.(LoopControl) -> DoWhileCondition)

    /**
     * Runs [body] while [condition] holds, like Kotlin's `while`.
     *
     * The server tests [condition] before each turn, and runs the functions it calls each time. The
     * body gets the [LoopControl] of the loop.
     *
     * ```kotlin
     * var count by 0
     *
     * While(count LessThan Literal(10)) {
     *     count += Literal(1)
     * }
     * ```
     */
    public fun While(
        condition: Condition,
        body: @BlockDsl BlockScope<Return>.(LoopControl) -> Unit
    )

    /**
     * Runs [body] while the condition that [condition] gives holds, like `While`. [condition] runs
     * before each turn.
     *
     * The compiler plugin passes the condition of every `While` this way, so the functions it calls
     * run before each turn, like in Kotlin.
     */
    @RemexGeneratedApi
    public fun While(
        condition: BlockScope<Return>.() -> Condition,
        body: @BlockDsl BlockScope<Return>.(LoopControl) -> Unit
    )

    /**
     * Runs [body] for each value of [progression], like Kotlin's `for` over a range.
     *
     * The body gets the [LoopControl] of the loop and the value.
     *
     * ```kotlin
     * For(Literal(3) DownTo Literal(1)) { _, countdown ->
     *     Echo(countdown.ToString())
     * }
     * ```
     */
    public fun <T : BuiltinReference<T>> For(
        progression: Progression<T, *>,
        body: @BlockDsl BlockScope<Return>.(control: LoopControl, value: T) -> Unit
    )

    /**
     * Collects [flow] and runs [body] for each element, like Kotlin's `collect`.
     *
     * The loop suspends while it waits for the next element, and ends when the flow completes. The
     * body gets the [LoopControl] of the loop, whose `Break()` stops the collection.
     */
    @Suspending
    public fun <T> For(
        flow: FlowReference<T>,
        body: @BlockDsl BlockScope<Return>.(control: LoopControl, value: T) -> Unit
    )

    /**
     * Runs [body] for each element of [collection], in order, like Kotlin's `for`.
     *
     * The body gets the [LoopControl] of the loop and the element.
     *
     * ```kotlin
     * var total by 0
     *
     * For(prices) { _, price ->
     *     total += price
     * }
     * ```
     */
    public fun <T> For(
        collection: CollectionReference<T>,
        body: @BlockDsl BlockScope<Return>.(control: LoopControl, value: T) -> Unit
    )

    /**
     * Runs [body] for each entry of [map], in order, like Kotlin's `for` over a map.
     *
     * The body gets the [LoopControl] of the loop and the entry, which splits into its key and its
     * value.
     *
     * ```kotlin
     * For(stock) { _, (item, count) ->
     *     Echo(item + Literal(": ") + count.ToString())
     * }
     * ```
     */
    // An extension, so the For of a mutable map, a member, wins for one: Kotlin would find two
    // members whose lambdas take different entries ambiguous.
    public fun <K, V> BlockScope<Return>.For(
        map: MapReference<K, V>,
        body: @BlockDsl BlockScope<Return>.(control: LoopControl, entry: Map.Entry<K, V>) -> Unit
    )

    /**
     * Runs [body] for each entry of [map], in order, like Kotlin's `for` over a mutable map.
     *
     * The body gets the [LoopControl] of the loop and the entry, whose `SetValue` changes the value
     * in the map.
     *
     * ```kotlin
     * For(prices) { _, entry ->
     *     entry.SetValue(entry.value * Literal(2))
     * }
     * ```
     */
    public fun <K, V> For(
        map: MutableMapReference<K, V>,
        body: @BlockDsl BlockScope<Return>.(
            control: LoopControl,
            entry: MutableEntryReference<K, V>
        ) -> Unit
    )

    /**
     * Runs [body] for each element of [array], in order, like Kotlin's `for`.
     *
     * The body gets the [LoopControl] of the loop and the element.
     */
    public fun <T> For(
        array: ArrayReference<T>,
        body: @BlockDsl BlockScope<Return>.(control: LoopControl, value: T) -> Unit
    )
}