package shuttle.service

import shuttle.annotation.Function
import shuttle.annotation.Service
import shuttle.model.FloatBoundsModel
import shuttle.model.FloatIntModel
import shuttle.model.FloatPairModel

@Service(
    id = "shuttle.builtin.FloatService",
    functions = [
        Function("absoluteValue", Float::class, Float::class),
        Function("sign", Float::class, Float::class),
        Function("isNaN", Float::class, Boolean::class),
        Function("isInfinite", Float::class, Boolean::class),
        Function("isFinite", Float::class, Boolean::class),
        Function("roundToInt", Float::class, Int::class),
        Function("roundToLong", Float::class, Long::class),
        Function("pow", FloatPairModel::class, Float::class),
        Function("pow", FloatIntModel::class, Float::class),
        Function("withSign", FloatPairModel::class, Float::class),
        Function("withSign", FloatIntModel::class, Float::class),
        Function("coerceAtLeast", FloatPairModel::class, Float::class),
        Function("coerceAtMost", FloatPairModel::class, Float::class),
        Function("coerceIn", FloatBoundsModel::class, Float::class),
    ]
)
public interface FloatService