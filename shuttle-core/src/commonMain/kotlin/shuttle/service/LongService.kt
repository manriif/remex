package shuttle.service

import shuttle.annotation.Function
import shuttle.annotation.Service
import shuttle.model.IntModel
import shuttle.model.LongBoundsModel
import shuttle.model.LongIntModel
import shuttle.model.LongModel
import shuttle.model.LongPairModel
import shuttle.model.StringModel

@Service(
    id = "shuttle.builtin.LongService",
    functions = [
        Function("countOneBits", LongModel::class, IntModel::class),
        Function("countLeadingZeroBits", LongModel::class, IntModel::class),
        Function("countTrailingZeroBits", LongModel::class, IntModel::class),
        Function("takeHighestOneBit", LongModel::class, LongModel::class),
        Function("takeLowestOneBit", LongModel::class, LongModel::class),
        Function("absoluteValue", LongModel::class, LongModel::class),
        Function("sign", LongModel::class, IntModel::class),
        Function("coerceAtLeast", LongPairModel::class, LongModel::class),
        Function("coerceAtMost", LongPairModel::class, LongModel::class),
        Function("coerceIn", LongBoundsModel::class, LongModel::class),
        Function("mod", LongPairModel::class, LongModel::class),
        Function("floorDiv", LongPairModel::class, LongModel::class),
        Function("rotateLeft", LongIntModel::class, LongModel::class),
        Function("rotateRight", LongIntModel::class, LongModel::class),
        Function("toString", LongIntModel::class, StringModel::class),
    ]
)
public interface LongService