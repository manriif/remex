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

public class ExternalLoad(public val index: Short) : Instruction() {

    override val instructionId: InstructionId
        get() = InstructionId.ExternalLoad

    internal companion object Codec : InstructionCodec<ExternalLoad> {

        override fun BufferWriter.write(value: ExternalLoad) {
            writeShort(value.index)
        }

        override fun BufferReader.read(): ExternalLoad = ExternalLoad(
            index = readShort()
        )
    }
}

public class ExternalStore(public val index: Short) : Instruction() {

    override val instructionId: InstructionId
        get() = InstructionId.ExternalStore

    internal companion object Codec : InstructionCodec<ExternalStore> {

        override fun BufferWriter.write(value: ExternalStore) {
            writeShort(value.index)
        }

        override fun BufferReader.read(): ExternalStore = ExternalStore(
            index = readShort()
        )
    }
}

public class ExternalImport(public val index: Short) : Instruction() {

    override val instructionId: InstructionId
        get() = InstructionId.ExternalImport

    internal companion object Codec : InstructionCodec<ExternalImport> {

        override fun BufferWriter.write(value: ExternalImport) {
            writeShort(value.index)
        }

        override fun BufferReader.read(): ExternalImport = ExternalImport(
            index = readShort()
        )
    }
}

public class ExternalExport(public val index: Short) : Instruction() {

    override val instructionId: InstructionId
        get() = InstructionId.ExternalExport

    internal companion object Codec : InstructionCodec<ExternalExport> {

        override fun BufferWriter.write(value: ExternalExport) {
            writeShort(value.index)
        }

        override fun BufferReader.read(): ExternalExport = ExternalExport(
            index = readShort()
        )
    }
}