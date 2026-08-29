package shuttle.client.program

import shuttle.ShuttleBinary
import shuttle.bytecode.DebugSymbols
import shuttle.client.external.ExportResolver
import shuttle.client.external.Instantiator
import shuttle.client.external.ImportResolver

internal class Program<Imports, Exports>(
    val identifier: Short,
    val name: String,
    val instantiator: Instantiator<Exports>,
    val importResolvers: List<ImportResolver<Imports, *>>,
    val exportResolvers: List<ExportResolver<*>>,
    val symbols: DebugSymbols?,
    val binary: ShuttleBinary
)