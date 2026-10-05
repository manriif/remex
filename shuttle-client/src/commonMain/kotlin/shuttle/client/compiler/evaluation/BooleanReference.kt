package shuttle.client.compiler.evaluation

import shuttle.client.compiler.reference.PrimitiveReference

public sealed class BooleanReference :
    PrimitiveReference<BooleanReference>,
    Evaluation