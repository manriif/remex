package shuttle.service

import shuttle.annotation.Function
import shuttle.annotation.Service
import shuttle.model.IntBoundsModel
import shuttle.model.IntPairModel

@Service(
    id = "shuttle.builtin.IntService",
    functions = [
        Function("countOneBits", Int::class, Int::class),
        Function("countLeadingZeroBits", Int::class, Int::class),
        Function("countTrailingZeroBits", Int::class, Int::class),
        Function("takeHighestOneBit", Int::class, Int::class),
        Function("takeLowestOneBit", Int::class, Int::class),
        Function("absoluteValue", Int::class, Int::class),
        Function("sign", Int::class, Int::class),
        Function("coerceAtLeast", IntPairModel::class, Int::class),
        Function("coerceAtMost", IntPairModel::class, Int::class),
        Function("coerceIn", IntBoundsModel::class, Int::class),
        Function("mod", IntPairModel::class, Int::class),
        Function("floorDiv", IntPairModel::class, Int::class),
        Function("rotateLeft", IntPairModel::class, Int::class),
        Function("rotateRight", IntPairModel::class, Int::class),
        Function("toString", IntPairModel::class, String::class),
    ]
)
public interface IntService