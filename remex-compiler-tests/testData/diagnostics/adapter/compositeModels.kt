// RUN_PIPELINE_TILL: FRONTEND

package test

import remex.adapter.Mapper
import remex.annotation.Composite
import remex.annotation.Model
import remex.annotation.Service

interface Named

object NamedMapper : Mapper<Named, String> {

    override fun map(value: Named): String = value.toString()

    override fun unmap(transfer: String): Named = object : Named {}
}

object PointMapper : Mapper<Point, Long> {

    override fun map(value: Point): Long = value.x.toLong()

    override fun unmap(transfer: Long): Point = Point(transfer.toInt(), 0)
}

@Service(
    id = "test.NamedService",
    composites = [
        Composite(Named::class, NamedMapper::class),
        Composite(Point::class, PointMapper::class)
    ]
)
interface NamedService

// A class crosses as a model or as a composite, not both. A composite may map the class itself.
<!COMPOSITE_MODEL!>@Model<!>
class Point(val x: Int, val y: Int)

// It may also map a supertype of the class, sealed or not.
<!COMPOSITE_MODEL!>@Model<!>
class User(val name: String) : Named

<!COMPOSITE_MODEL!>@Model<!>
sealed interface Shape : Named {

    <!COMPOSITE_MODEL!>@Model<!>
    class Circle(val radius: Int) : Shape
}

// No composite maps this one.
@Model
class Plain(val value: Int)
