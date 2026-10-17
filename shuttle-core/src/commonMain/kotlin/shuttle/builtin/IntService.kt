package shuttle.builtin

import shuttle.annotation.Function
import shuttle.annotation.Service

@Service(
    id = "shuttle.builtin.IntService",
    functions = [
        Function("countTrailingZeroBits", IntPrimitive::class, IntPrimitive::class)
    ]
)
public interface IntService