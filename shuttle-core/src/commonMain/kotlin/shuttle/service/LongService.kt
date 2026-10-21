package shuttle.service

import shuttle.annotation.Function
import shuttle.annotation.Service
import shuttle.model.LongBoundsModel
import shuttle.model.LongIntModel
import shuttle.model.LongPairModel

@Service(
    id = "shuttle.builtin.LongService",
    functions = [
        Function("countOneBits", Long::class, Int::class),
        Function("countLeadingZeroBits", Long::class, Int::class),
        Function("countTrailingZeroBits", Long::class, Int::class),
        Function("takeHighestOneBit", Long::class, Long::class),
        Function("takeLowestOneBit", Long::class, Long::class),
        Function("absoluteValue", Long::class, Long::class),
        Function("sign", Long::class, Int::class),
        Function("coerceAtLeast", LongPairModel::class, Long::class),
        Function("coerceAtMost", LongPairModel::class, Long::class),
        Function("coerceIn", LongBoundsModel::class, Long::class),
        Function("mod", LongPairModel::class, Long::class),
        Function("floorDiv", LongPairModel::class, Long::class),
        Function("rotateLeft", LongIntModel::class, Long::class),
        Function("rotateRight", LongIntModel::class, Long::class),
        Function("toString", LongIntModel::class, String::class),
    ]
)
public interface LongService