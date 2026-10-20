package shuttle.service

import shuttle.annotation.Function
import shuttle.annotation.Service
import shuttle.model.BooleanModel
import shuttle.model.ByteArrayModel
import shuttle.model.CharModel
import shuttle.model.IntModel
import shuttle.model.NullableCharModel
import shuttle.model.NullableDoubleModel
import shuttle.model.NullableIntModel
import shuttle.model.NullableLongModel
import shuttle.model.StringCharModel
import shuttle.model.StringIntModel
import shuttle.model.StringModel
import shuttle.model.StringPadModel
import shuttle.model.StringPairModel
import shuttle.model.StringRangeModel
import shuttle.model.StringReplaceModel

@Service(
    id = "shuttle.builtin.StringService",
    functions = [
        Function("lowercase", StringModel::class, StringModel::class),
        Function("uppercase", StringModel::class, StringModel::class),
        Function("trim", StringModel::class, StringModel::class),
        Function("trimStart", StringModel::class, StringModel::class),
        Function("trimEnd", StringModel::class, StringModel::class),
        Function("reversed", StringModel::class, StringModel::class),
        Function("isBlank", StringModel::class, BooleanModel::class),
        Function("isNotBlank", StringModel::class, BooleanModel::class),
        Function("first", StringModel::class, CharModel::class),
        Function("last", StringModel::class, CharModel::class),
        Function("firstOrNull", StringModel::class, NullableCharModel::class),
        Function("lastOrNull", StringModel::class, NullableCharModel::class),
        Function("get", StringIntModel::class, CharModel::class),
        Function("substring", StringIntModel::class, StringModel::class),
        Function("substring", StringRangeModel::class, StringModel::class),
        Function("take", StringIntModel::class, StringModel::class),
        Function("drop", StringIntModel::class, StringModel::class),
        Function("takeLast", StringIntModel::class, StringModel::class),
        Function("dropLast", StringIntModel::class, StringModel::class),
        Function("repeat", StringIntModel::class, StringModel::class),
        Function("indexOf", StringPairModel::class, IntModel::class),
        Function("indexOf", StringCharModel::class, IntModel::class),
        Function("lastIndexOf", StringPairModel::class, IntModel::class),
        Function("lastIndexOf", StringCharModel::class, IntModel::class),
        Function("removePrefix", StringPairModel::class, StringModel::class),
        Function("removeSuffix", StringPairModel::class, StringModel::class),
        Function("replace", StringReplaceModel::class, StringModel::class),
        Function("padStart", StringPadModel::class, StringModel::class),
        Function("padEnd", StringPadModel::class, StringModel::class),
        Function("toIntOrNull", StringModel::class, NullableIntModel::class),
        Function("toLongOrNull", StringModel::class, NullableLongModel::class),
        Function("toDoubleOrNull", StringModel::class, NullableDoubleModel::class),
        Function("encodeToByteArray", StringModel::class, ByteArrayModel::class),
    ]
)
public interface StringService