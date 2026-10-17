package shuttle.builtin

import shuttle.annotation.Function
import shuttle.annotation.Service

@Service(
    id = "shuttle.builtin.StringService",
    functions = [
        Function("lowercase", StringPrimitive::class, StringPrimitive::class)
    ]
)
public interface StringService