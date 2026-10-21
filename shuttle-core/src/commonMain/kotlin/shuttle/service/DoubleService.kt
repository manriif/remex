package shuttle.service

import shuttle.annotation.Function
import shuttle.annotation.Service
import shuttle.model.DoubleBoundsModel
import shuttle.model.DoubleIntModel
import shuttle.model.DoublePairModel

@Service(
    id = "shuttle.builtin.DoubleService",
    functions = [
        Function("absoluteValue", Double::class, Double::class),
        Function("sign", Double::class, Double::class),
        Function("isNaN", Double::class, Boolean::class),
        Function("isInfinite", Double::class, Boolean::class),
        Function("isFinite", Double::class, Boolean::class),
        Function("roundToInt", Double::class, Int::class),
        Function("roundToLong", Double::class, Long::class),
        Function("pow", DoublePairModel::class, Double::class),
        Function("pow", DoubleIntModel::class, Double::class),
        Function("withSign", DoublePairModel::class, Double::class),
        Function("withSign", DoubleIntModel::class, Double::class),
        Function("coerceAtLeast", DoublePairModel::class, Double::class),
        Function("coerceAtMost", DoublePairModel::class, Double::class),
        Function("coerceIn", DoubleBoundsModel::class, Double::class),
    ]
)
public interface DoubleService