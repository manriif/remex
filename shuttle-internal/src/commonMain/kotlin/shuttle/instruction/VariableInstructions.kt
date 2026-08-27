package shuttle.instruction

import shuttle.bytecode.BufferReader
import shuttle.bytecode.BufferWriter

public class ConstantLoad(public val index: Short) : Instruction() {

    override val instructionId: InstructionId
        get() = InstructionId.ConstantLoad

    internal companion object Codec : InstructionCodec<ConstantLoad> {

        override fun BufferWriter.write(value: ConstantLoad) {
            writeShort(value.index)
        }

        override fun BufferReader.read(): ConstantLoad = ConstantLoad(
            index = readShort()
        )
    }
}

public class LocalLoad(public val index: Short) : Instruction() {

    override val instructionId: InstructionId
        get() = InstructionId.LocalLoad

    internal companion object Codec : InstructionCodec<LocalLoad> {

        override fun BufferWriter.write(value: LocalLoad) {
            writeShort(value.index)
        }

        override fun BufferReader.read(): LocalLoad = LocalLoad(
            index = readShort()
        )
    }
}

public class LocalStore(public val index: Short) : Instruction() {

    override val instructionId: InstructionId
        get() = InstructionId.LocalStore

    internal companion object Codec : InstructionCodec<LocalStore> {

        override fun BufferWriter.write(value: LocalStore) {
            writeShort(value.index)
        }

        override fun BufferReader.read(): LocalStore = LocalStore(
            index = readShort()
        )
    }
}

public class ImportLoad(public val index: Short) : Instruction() {

    override val instructionId: InstructionId
        get() = InstructionId.ImportLoad

    internal companion object Codec : InstructionCodec<ImportLoad> {

        override fun BufferWriter.write(value: ImportLoad) {
            writeShort(value.index)
        }

        override fun BufferReader.read(): ImportLoad = ImportLoad(
            index = readShort()
        )
    }
}

public class ImportStore(public val index: Short) : Instruction() {

    override val instructionId: InstructionId
        get() = InstructionId.ImportStore

    internal companion object Codec : InstructionCodec<ImportStore> {

        override fun BufferWriter.write(value: ImportStore) {
            writeShort(value.index)
        }

        override fun BufferReader.read(): ImportStore = ImportStore(
            index = readShort()
        )
    }
}

public class ImportPull(public val index: Short) : Instruction() {

    override val instructionId: InstructionId
        get() = InstructionId.ImportPull

    internal companion object Codec : InstructionCodec<ImportPull> {

        override fun BufferWriter.write(value: ImportPull) {
            writeShort(value.index)
        }

        override fun BufferReader.read(): ImportPull = ImportPull(
            index = readShort()
        )
    }
}

public class ImportPush(public val index: Short) : Instruction() {

    override val instructionId: InstructionId
        get() = InstructionId.ImportPush

    internal companion object Codec : InstructionCodec<ImportPush> {

        override fun BufferWriter.write(value: ImportPush) {
            writeShort(value.index)
        }

        override fun BufferReader.read(): ImportPush = ImportPush(
            index = readShort()
        )
    }
}