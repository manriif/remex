package shuttle.service

import shuttle.annotation.Function
import shuttle.annotation.Service
import shuttle.model.NullableIntModel

@Service(
    id = "shuttle.builtin.CharService",
    functions = [
        Function("isDigit", Char::class, Boolean::class),
        Function("isLetter", Char::class, Boolean::class),
        Function("isLetterOrDigit", Char::class, Boolean::class),
        Function("isWhitespace", Char::class, Boolean::class),
        Function("isUpperCase", Char::class, Boolean::class),
        Function("isLowerCase", Char::class, Boolean::class),
        Function("uppercaseChar", Char::class, Char::class),
        Function("lowercaseChar", Char::class, Char::class),
        Function("uppercase", Char::class, String::class),
        Function("lowercase", Char::class, String::class),
        Function("digitToInt", Char::class, Int::class),
        Function("digitToIntOrNull", Char::class, NullableIntModel::class),
    ]
)
public interface CharService