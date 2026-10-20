package shuttle.service

import shuttle.annotation.Function
import shuttle.annotation.Service
import shuttle.model.BooleanModel
import shuttle.model.CharModel
import shuttle.model.IntModel
import shuttle.model.NullableIntModel
import shuttle.model.StringModel

@Service(
    id = "shuttle.builtin.CharService",
    functions = [
        Function("isDigit", CharModel::class, BooleanModel::class),
        Function("isLetter", CharModel::class, BooleanModel::class),
        Function("isLetterOrDigit", CharModel::class, BooleanModel::class),
        Function("isWhitespace", CharModel::class, BooleanModel::class),
        Function("isUpperCase", CharModel::class, BooleanModel::class),
        Function("isLowerCase", CharModel::class, BooleanModel::class),
        Function("uppercaseChar", CharModel::class, CharModel::class),
        Function("lowercaseChar", CharModel::class, CharModel::class),
        Function("uppercase", CharModel::class, StringModel::class),
        Function("lowercase", CharModel::class, StringModel::class),
        Function("digitToInt", CharModel::class, IntModel::class),
        Function("digitToIntOrNull", CharModel::class, NullableIntModel::class),
    ]
)
public interface CharService