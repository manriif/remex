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

public class InitializedLoad(public val index: Short) : Instruction() {

    override val instructionId: InstructionId
        get() = InstructionId.InitializedLoad

    internal companion object Codec : InstructionCodec<InitializedLoad> {

        override fun BufferWriter.write(value: InitializedLoad) {
            writeShort(value.index)
        }

        override fun BufferReader.read(): InitializedLoad = InitializedLoad(
            index = readShort()
        )
    }
}

public class InitializedStore(public val index: Short) : Instruction() {

    override val instructionId: InstructionId
        get() = InstructionId.InitializedStore

    internal companion object Codec : InstructionCodec<InitializedStore> {

        override fun BufferWriter.write(value: InitializedStore) {
            writeShort(value.index)
        }

        override fun BufferReader.read(): InitializedStore = InitializedStore(
            index = readShort()
        )
    }
}

public class UninitializedLoad(public val index: Short) : Instruction() {

    override val instructionId: InstructionId
        get() = InstructionId.UninitializedLoad

    internal companion object Codec : InstructionCodec<UninitializedLoad> {

        override fun BufferWriter.write(value: UninitializedLoad) {
            writeShort(value.index)
        }

        override fun BufferReader.read(): UninitializedLoad = UninitializedLoad(
            index = readShort()
        )
    }
}

public class UninitializedStore(public val index: Short) : Instruction() {

    override val instructionId: InstructionId
        get() = InstructionId.UninitializedStore

    internal companion object Codec : InstructionCodec<UninitializedStore> {

        override fun BufferWriter.write(value: UninitializedStore) {
            writeShort(value.index)
        }

        override fun BufferReader.read(): UninitializedStore = UninitializedStore(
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

public class ExportStore(public val index: Short) : Instruction() {

    override val instructionId: InstructionId
        get() = InstructionId.ExportStore

    internal companion object Codec : InstructionCodec<ExportStore> {

        override fun BufferWriter.write(value: ExportStore) {
            writeShort(value.index)
        }

        override fun BufferReader.read(): ExportStore = ExportStore(
            index = readShort()
        )
    }
}

public class ExportPush(public val index: Short) : Instruction() {

    override val instructionId: InstructionId
        get() = InstructionId.ExportPush

    internal companion object Codec : InstructionCodec<ExportPush> {

        override fun BufferWriter.write(value: ExportPush) {
            writeShort(value.index)
        }

        override fun BufferReader.read(): ExportPush = ExportPush(
            index = readShort()
        )
    }
}