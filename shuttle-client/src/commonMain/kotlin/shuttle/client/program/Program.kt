package shuttle.client.program

import shuttle.ShuttleBinary
import shuttle.bytecode.DebugSymbols
import shuttle.client.external.Exporter
import shuttle.client.external.ImportResolver

internal class Program<Imports, Exports>(
    val identifier: Short,
    val name: String,
    val exporter: Exporter<Exports>,
    val resolvers: List<ImportResolver<Imports, *>>,
    val symbols: DebugSymbols?,
    val binary: ShuttleBinary
)