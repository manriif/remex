package shuttle.session

import shuttle.codec.decodeList
import shuttle.codec.encodeCollection
import shuttle.transport.Reader
import shuttle.transport.Writer

// A flow a program returned, which the server runs again at each collection.
// Its producer starts at the entry, with the locals and inputs it reads, as they were when the
// program returned. A flow it reads is a closure too.
// A local holding a variable names it, so the closures sharing it share it again when collected.
public class FlowClosure(
    public val entry: Int,
    public val locals: List<Capture>,
    public val inputs: List<Capture>
) {

    // The value of a local, by its index, and the variable holding it, if any.
    public class Capture(
        public val index: Short,
        public val leaf: Leaf?,
        public val variable: Int? = null
    )

    public companion object {

        // The collector a collected closure emits to, apart from the collectors of the input.
        public const val COLLECTOR: Short = -1
    }
}

public fun Writer.encodeClosure(closure: FlowClosure) {
    writeInt(closure.entry)
    encodeCaptures(closure.locals)
    encodeCaptures(closure.inputs)
}

public fun Reader.decodeClosure(): FlowClosure =
    FlowClosure(entry = readInt(), locals = decodeCaptures(), inputs = decodeCaptures())

private fun Writer.encodeCaptures(captures: List<FlowClosure.Capture>) =
    encodeCollection(captures) { capture ->
        writeShort(capture.index)
        encodeLeaf(capture.leaf)
        writeBoolean(capture.variable != null)
        capture.variable?.let(::writeInt)
    }

private fun Reader.decodeCaptures(): List<FlowClosure.Capture> = decodeList {
    FlowClosure.Capture(
        index = readShort(),
        leaf = decodeLeaf(),
        variable = if (readBoolean()) readInt() else null
    )
}
