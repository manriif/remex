package shuttle.service

import shuttle.annotation.Function
import shuttle.annotation.Service
import shuttle.model.BooleanModel
import shuttle.model.ByteArrayIntModel
import shuttle.model.ByteArrayModel
import shuttle.model.ByteArrayPairModel
import shuttle.model.ByteArrayRangeModel
import shuttle.model.ByteModel
import shuttle.model.StringModel

@Service(
    id = "shuttle.builtin.ByteArrayService",
    functions = [
        Function("get", ByteArrayIntModel::class, ByteModel::class),
        Function("copyOfRange", ByteArrayRangeModel::class, ByteArrayModel::class),
        Function("contentEquals", ByteArrayPairModel::class, BooleanModel::class),
        Function("plus", ByteArrayPairModel::class, ByteArrayModel::class),
        Function("decodeToString", ByteArrayModel::class, StringModel::class),
    ]
)
public interface ByteArrayService