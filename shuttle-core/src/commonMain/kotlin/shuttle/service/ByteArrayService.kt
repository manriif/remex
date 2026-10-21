package shuttle.service

import shuttle.annotation.Function
import shuttle.annotation.Service
import shuttle.model.ByteArrayPairModel
import shuttle.model.ByteArrayRangeModel

@Service(
    id = "shuttle.builtin.ByteArrayService",
    functions = [
        Function("copyOfRange", ByteArrayRangeModel::class, ByteArray::class),
        Function("contentEquals", ByteArrayPairModel::class, Boolean::class),
        Function("plus", ByteArrayPairModel::class, ByteArray::class),
        Function("decodeToString", ByteArray::class, String::class),
    ]
)
public interface ByteArrayService