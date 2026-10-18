package shuttle.service

import shuttle.annotation.Fault
import shuttle.annotation.Service
import shuttle.model.ThrowableModel

@Service(
    id = "shuttle.builtin.CoreService",
    functions = [],
    faults = [
        Fault("kotlin.IllegalArgumentException", ThrowableModel::class),
    ]
)
public interface CoreService