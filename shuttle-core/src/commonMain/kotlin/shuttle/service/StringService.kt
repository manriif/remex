package shuttle.service

import shuttle.annotation.Function
import shuttle.annotation.Service
import shuttle.model.NullableCharModel
import shuttle.model.NullableDoubleModel
import shuttle.model.NullableIntModel
import shuttle.model.NullableLongModel
import shuttle.model.StringCharModel
import shuttle.model.StringIntModel
import shuttle.model.StringPadModel
import shuttle.model.StringPairModel
import shuttle.model.StringRangeModel
import shuttle.model.StringReplaceModel

@Service(
    id = "shuttle.builtin.StringService",
    functions = [
        Function("lowercase", String::class, String::class),
        Function("uppercase", String::class, String::class),
        Function("trim", String::class, String::class),
        Function("trimStart", String::class, String::class),
        Function("trimEnd", String::class, String::class),
        Function("reversed", String::class, String::class),
        Function("isBlank", String::class, Boolean::class),
        Function("isNotBlank", String::class, Boolean::class),
        Function("first", String::class, Char::class),
        Function("last", String::class, Char::class),
        Function("firstOrNull", String::class, NullableCharModel::class),
        Function("lastOrNull", String::class, NullableCharModel::class),
        Function("substring", StringIntModel::class, String::class),
        Function("substring", StringRangeModel::class, String::class),
        Function("take", StringIntModel::class, String::class),
        Function("drop", StringIntModel::class, String::class),
        Function("takeLast", StringIntModel::class, String::class),
        Function("dropLast", StringIntModel::class, String::class),
        Function("repeat", StringIntModel::class, String::class),
        Function("indexOf", StringPairModel::class, Int::class),
        Function("indexOf", StringCharModel::class, Int::class),
        Function("lastIndexOf", StringPairModel::class, Int::class),
        Function("lastIndexOf", StringCharModel::class, Int::class),
        Function("removePrefix", StringPairModel::class, String::class),
        Function("removeSuffix", StringPairModel::class, String::class),
        Function("replace", StringReplaceModel::class, String::class),
        Function("padStart", StringPadModel::class, String::class),
        Function("padEnd", StringPadModel::class, String::class),
        Function("toIntOrNull", String::class, NullableIntModel::class),
        Function("toLongOrNull", String::class, NullableLongModel::class),
        Function("toDoubleOrNull", String::class, NullableDoubleModel::class),
        Function("encodeToByteArray", String::class, ByteArray::class),
    ]
)
public interface StringService