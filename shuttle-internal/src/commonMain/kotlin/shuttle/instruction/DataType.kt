package shuttle.instruction

public enum class DataType(public val id: Byte) {
    Boolean(0),
    Byte(1),
    Short(2),
    Int(3),
    Long(4),
    Float(5),
    Double(6),
    ByteArray(7),
    String(8),
    NullableString(9);

    public companion object {

        private val DataTypes = DataType.entries.associateBy(DataType::id)

        public fun from(id: Byte): DataType = checkNotNull(DataTypes[id]) {
            "Unknown data type: $id"
        }
    }
}