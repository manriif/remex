package shuttle.service

import shuttle.annotation.Function
import shuttle.annotation.Service
import shuttle.model.IntBoundsModel
import shuttle.model.IntModel
import shuttle.model.IntPairModel
import shuttle.model.StringModel

@Service(
    id = "shuttle.builtin.IntService",
    functions = [
        Function("countOneBits", IntModel::class, IntModel::class),
        Function("countLeadingZeroBits", IntModel::class, IntModel::class),
        Function("countTrailingZeroBits", IntModel::class, IntModel::class),
        Function("takeHighestOneBit", IntModel::class, IntModel::class),
        Function("takeLowestOneBit", IntModel::class, IntModel::class),
        Function("absoluteValue", IntModel::class, IntModel::class),
        Function("sign", IntModel::class, IntModel::class),
        Function("coerceAtLeast", IntPairModel::class, IntModel::class),
        Function("coerceAtMost", IntPairModel::class, IntModel::class),
        Function("coerceIn", IntBoundsModel::class, IntModel::class),
        Function("mod", IntPairModel::class, IntModel::class),
        Function("floorDiv", IntPairModel::class, IntModel::class),
        Function("rotateLeft", IntPairModel::class, IntModel::class),
        Function("rotateRight", IntPairModel::class, IntModel::class),
        Function("toString", IntPairModel::class, StringModel::class),
    ]
)
public interface IntService