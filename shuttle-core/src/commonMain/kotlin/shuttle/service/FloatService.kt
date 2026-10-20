package shuttle.service

import shuttle.annotation.Function
import shuttle.annotation.Service
import shuttle.model.BooleanModel
import shuttle.model.FloatBoundsModel
import shuttle.model.FloatIntModel
import shuttle.model.FloatModel
import shuttle.model.FloatPairModel
import shuttle.model.IntModel
import shuttle.model.LongModel

@Service(
    id = "shuttle.builtin.FloatService",
    functions = [
        Function("absoluteValue", FloatModel::class, FloatModel::class),
        Function("sign", FloatModel::class, FloatModel::class),
        Function("isNaN", FloatModel::class, BooleanModel::class),
        Function("isInfinite", FloatModel::class, BooleanModel::class),
        Function("isFinite", FloatModel::class, BooleanModel::class),
        Function("roundToInt", FloatModel::class, IntModel::class),
        Function("roundToLong", FloatModel::class, LongModel::class),
        Function("pow", FloatPairModel::class, FloatModel::class),
        Function("pow", FloatIntModel::class, FloatModel::class),
        Function("withSign", FloatPairModel::class, FloatModel::class),
        Function("withSign", FloatIntModel::class, FloatModel::class),
        Function("coerceAtLeast", FloatPairModel::class, FloatModel::class),
        Function("coerceAtMost", FloatPairModel::class, FloatModel::class),
        Function("coerceIn", FloatBoundsModel::class, FloatModel::class),
    ]
)
public interface FloatService