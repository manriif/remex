package test

import kotlinx.coroutines.flow.Flow
import shuttle.annotation.Input
import shuttle.annotation.Output

typealias Id = Int
typealias OptionalId = Int?
typealias Ids = Flow<Id>
typealias NestedAlias = Nested

@Input
class Model(
    val id: Id,
    val optionalId: OptionalId,
    val ids: Ids,
    val nested: NestedAlias,
)

@Input
class Nested(val value: Int)

@Output
class Result(val id: Id, val nested: ResultNested)

@Output
class ResultNested(val value: Int)
