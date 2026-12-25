// RUN_PIPELINE_TILL: FRONTEND

package test

import remex.annotation.Model
import remex.client.dsl.BlockScope
import remex.client.dsl.reference.MutableListReference
import remex.reference.IntReference

@Model
class Version(val major: Int, val minor: Int) : Comparable<Version> {

    override fun compareTo(other: Version): Int =
        compareValuesBy(this, other, Version::major, Version::minor)
}

@Model
class Point(val x: Int, val y: Int)

@Model
class Tagged<T>(val tag: String, val value: T) : Comparable<Tagged<T>> {

    override fun compareTo(other: Tagged<T>): Int = tag.compareTo(other.tag)
}

@Model
sealed interface Step {

    @Model
    class Jump(val height: Int) : Step, Comparable<Jump> {

        override fun compareTo(other: Jump): Int = height.compareTo(other.height)
    }
}

// The twin of a model that implements Comparable compares like its class, and is a key. A model
// without an order is neither. Nor is a generic model or a case of a sealed hierarchy, whose
// values the server does not order.
fun BlockScope<Unit>.orders(
    versions: MutableListReference<Version.Reference>,
    points: MutableListReference<Point.Reference>,
    tagged: MutableListReference<Tagged.Reference<Int, IntReference>>,
    jumps: MutableListReference<Step.Jump.Reference>
) {
    val before by versions[0] LessThan versions[1]
    val unordered by points[0] <!NONE_APPLICABLE!>LessThan<!> points[1]
    val generic by tagged[0] <!NONE_APPLICABLE!>LessThan<!> tagged[1]
    val case by jumps[0] <!NONE_APPLICABLE!>LessThan<!> jumps[1]

    versions.Sort()
    points.<!NONE_APPLICABLE!>Sort<!>()
    tagged.<!NONE_APPLICABLE!>Sort<!>()
    jumps.<!NONE_APPLICABLE!>Sort<!>()
    Echo(before.ToString() + unordered.ToString() + generic.ToString() + case.ToString())
}
