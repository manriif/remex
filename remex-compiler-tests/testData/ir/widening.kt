package test

import remex.annotation.Model
import remex.client.adapter.adapter
import remex.client.dsl.BlockScope
import remex.client.dsl.reference.MutableListReference
import remex.reference.IntReference
import remex.reference.ListReference
import remex.reference.MapReference
import remex.reference.OptionalReference
import remex.reference.PairReference
import remex.reference.SealedReference
import remex.reference.StringReference

@Model
class Spot(val x: Int, val y: Int)

@Model
class Box<T>(val value: T)

@Model
class Found(val name: String, val spot: Spot?)

@Model
class Slot<T>(val held: T?)

@Model
sealed interface Figure {

    @Model
    class Disc(val radius: Int) : Figure

    @Model
    data object Blank : Figure
}

// A model given where a nullable one is takes its presence, so a literal that Kotlin types with
// nullable elements is laid out so from its creation. A builtin takes the null in its own leaf.
fun BlockScope<Unit>.literals(spot: Spot.Reference, count: IntReference) {
    val spots: MutableListReference<OptionalReference<Spot.Reference>> = MutableListOf(spot)
    val numbers: ListReference<OptionalReference<IntReference>> = ListOf(count)
}

// A list of models given as a list of nullable ones is widened where Kotlin widens its type: in a
// variable, a returned value or the result of a lambda.
fun BlockScope<Unit>.places(
    spots: ListReference<Spot.Reference>
): ListReference<OptionalReference<Spot.Reference>> {
    val wide: ListReference<OptionalReference<Spot.Reference>> = spots
    val run: () -> ListReference<OptionalReference<Spot.Reference>> = { spots }

    return spots
}

// The elements of a spread array are widened too, each keeping its kind, which the array holds.
fun BlockScope<Unit>.spreads(spot: Spot.Reference, others: Array<ListReference<Spot.Reference>>) {
    val nested = ListOf<ListReference<OptionalReference<Spot.Reference>>>(ListOf(spot), *others)
}

// Null takes the null leaves of the type of its place: a builtin, a model or a list of models. The
// optional of an optional is a defaulted field, which Null leaves out, and Null alone stays Null.
fun BlockScope<Unit>.nulls() {
    val count: OptionalReference<IntReference> = Null
    val spot: OptionalReference<Spot.Reference> = Null
    val spots: OptionalReference<ListReference<Spot.Reference>> = Null
    val left: OptionalReference<OptionalReference<IntReference>> = Null
    val nothing = Null
}

// Null takes the null leaves of a generic model too, whose adapter is built from those of its type
// arguments: a nullable builtin, a list of nullable models, a pair or a map.
fun BlockScope<Unit>.genericNulls() {
    val number: OptionalReference<Box.Reference<Int?, OptionalReference<IntReference>>> = Null

    val list: OptionalReference<
        Box.Reference<List<Spot?>, ListReference<OptionalReference<Spot.Reference>>>
    > = Null

    val pair: OptionalReference<
        Box.Reference<Pair<Int, String>, PairReference<IntReference, StringReference>>
    > = Null

    val map: OptionalReference<
        Box.Reference<
            Map<String, Int?>,
            MapReference<StringReference, OptionalReference<IntReference>>
        >
    > = Null
}

// A twin that a program builds is shaped where it is built, when its model has a nullable field:
// through the factory of its model or through its constructor, for a generic model too. Its
// module may be without the client, which shapes it. A twin without such a field is left as it is.
fun BlockScope<Unit>.twins(name: StringReference, spot: Spot.Reference, count: IntReference) {
    val found = Found(name, Null)
    val built = Found.Reference(name, spot)
    val slot = Slot(Int.adapter, count)
    val plain = Spot(count, count)
}

// The twin of a case given as a value of its sealed class is one leaf there, which may hold any
// case: in a variable, an element of a mutable list or the result of a task. So is a value given
// where the place may be null. A value typed like its place, or a twin kept as one, is left as it
// is.
fun BlockScope<Unit>.cases(radius: IntReference, figure: SealedReference<Figure>) {
    val wide: SealedReference<Figure> = Figure.Disc(radius)
    val absent: SealedReference<Figure?> = figure
    val figures = MutableListOf<SealedReference<Figure>>(Figure.Disc(radius), Figure.Blank())
    val task = Async<SealedReference<Figure>> { Figure.Disc(radius) }
    val same: SealedReference<Figure> = figure
    val disc = Figure.Disc(radius)
}
