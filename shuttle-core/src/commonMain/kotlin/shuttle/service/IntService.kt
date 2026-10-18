package shuttle.service

import shuttle.annotation.Function
import shuttle.annotation.Service
import shuttle.model.IntModel

@Service(
    id = "shuttle.builtin.IntService",
    functions = [
        Function("countTrailingZeroBits", IntModel::class, IntModel::class)
    ]
)
public interface IntService