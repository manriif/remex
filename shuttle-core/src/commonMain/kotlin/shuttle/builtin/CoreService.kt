package shuttle.builtin

import shuttle.annotation.Fault
import shuttle.annotation.Service

@Service(
    id = "shuttle.builtin.CoreService",
    functions = [],
    faults = [
        Fault("kotlin.IllegalArgumentException", ThrowableMessage::class),
    ]
)
public interface CoreService