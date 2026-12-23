package test

import kotlinx.coroutines.flow.Flow
import remex.adapter.Mapper
import remex.annotation.Composite
import remex.annotation.Fault
import remex.annotation.Model
import remex.annotation.Service
import remex.stdlib.IllegalStateException

class Code(val value: Int)

object CodeMapper : Mapper<Code, Int> {

    override fun map(value: Code): Int = value.value

    override fun unmap(transfer: Int): Code = Code(transfer)
}

@Model
class Origin(val table: String, val column: String?)

// A model with a nullable builtin, a nullable model, a nullable composite and a nullable list.
@Model
class Column(
    val name: String,
    val type: String?,
    val origin: Origin?,
    val code: Code?,
    val tags: List<String>?
)

// A defaulted nullable field, which a program may leave out.
@Model
class Options(val limit: Int? = 10, val label: String = "none")

@Model
sealed interface Cell {

    @Model
    class Text(val text: String?) : Cell

    @Model
    class Number(val value: Long) : Cell

    @Model
    data object Empty : Cell
}

@Model
class Page<T>(val items: List<T>, val next: T?)

@Fault
class Rejected(val reason: String?) : IllegalStateException(reason)

// The service and the models that a client module and a server module share. This module has
// neither the client nor the server, so nothing generated here reaches them.
@Service(
    id = "test.SharedService",
    composites = [Composite(Code::class, CodeMapper::class)],
    faults = [Rejected::class]
)
interface SharedService {

    fun column(name: String, options: Options): Column?

    fun cells(row: Int): Flow<Cell>

    fun page(size: Int): Page<Column>
}
