package test

import kotlinx.coroutines.flow.Flow
import remex.annotation.FunctionInput
import remex.annotation.FunctionOutput

typealias Id = Int
typealias OptionalId = Int?
typealias Ids = Flow<Id>
typealias NestedAlias = Nested

@FunctionInput
class Model(
    val id: Id,
    val optionalId: OptionalId,
    val ids: Ids,
    val nested: NestedAlias,
)

@FunctionInput
class Nested(val value: Int)

@FunctionOutput
class Result(val id: Id, val nested: ResultNested)

@FunctionOutput
class ResultNested(val value: Int)
