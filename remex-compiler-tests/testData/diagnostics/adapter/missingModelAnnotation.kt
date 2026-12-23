// RUN_PIPELINE_TILL: FRONTEND

package test

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import remex.annotation.Model

// A model holds models, alone or as the elements of a stream.
@Model
class Holder(
    val plain: <!MISSING_MODEL_ANNOTATION!>Plain<!>,
    val flow: <!MISSING_MODEL_ANNOTATION!>Flow<Plain><!>,
    val collector: <!MISSING_MODEL_ANNOTATION!>FlowCollector<Plain><!>,
    val nested: Nested,
    val nestedFlow: Flow<Nested>
)

class Plain(val value: Int)

@Model
class Nested(val value: Int)
