package shuttle.service

import shuttle.annotation.Function
import shuttle.annotation.Service
import shuttle.model.StringModel

@Service(
    id = "shuttle.builtin.StringService",
    functions = [
        Function("lowercase", StringModel::class, StringModel::class)
    ]
)
public interface StringService