package test

import kotlinx.coroutines.flow.Flow
import remex.annotation.Model

typealias Id = Int
typealias OptionalId = Int?
typealias Ids = Flow<Id>
typealias NestedAlias = Nested

@Model
class Model(
    val id: Id,
    val optionalId: OptionalId,
    val ids: Ids,
    val nested: NestedAlias,
)

@Model
class Nested(val value: Int)

@Model
class Result(val id: Id, val nested: ResultNested)

@Model
class ResultNested(val value: Int)
