package shuttle.service

import shuttle.annotation.Function
import shuttle.annotation.Service
import shuttle.model.BooleanModel
import shuttle.model.DoubleBoundsModel
import shuttle.model.DoubleIntModel
import shuttle.model.DoubleModel
import shuttle.model.DoublePairModel
import shuttle.model.IntModel
import shuttle.model.LongModel

@Service(
    id = "shuttle.builtin.DoubleService",
    functions = [
        Function("absoluteValue", DoubleModel::class, DoubleModel::class),
        Function("sign", DoubleModel::class, DoubleModel::class),
        Function("isNaN", DoubleModel::class, BooleanModel::class),
        Function("isInfinite", DoubleModel::class, BooleanModel::class),
        Function("isFinite", DoubleModel::class, BooleanModel::class),
        Function("roundToInt", DoubleModel::class, IntModel::class),
        Function("roundToLong", DoubleModel::class, LongModel::class),
        Function("pow", DoublePairModel::class, DoubleModel::class),
        Function("pow", DoubleIntModel::class, DoubleModel::class),
        Function("withSign", DoublePairModel::class, DoubleModel::class),
        Function("withSign", DoubleIntModel::class, DoubleModel::class),
        Function("coerceAtLeast", DoublePairModel::class, DoubleModel::class),
        Function("coerceAtMost", DoublePairModel::class, DoubleModel::class),
        Function("coerceIn", DoubleBoundsModel::class, DoubleModel::class),
    ]
)
public interface DoubleService