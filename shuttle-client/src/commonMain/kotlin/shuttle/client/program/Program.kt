package shuttle.client.program

import shuttle.ShuttleBinary
import shuttle.bytecode.DebugSymbols
import shuttle.client.external.Exporter
import shuttle.client.external.Instantiator
import shuttle.client.external.Importer

internal class Program<Imports, Exports>(
    val identifier: Short,
    val name: String,
    val instantiator: Instantiator<Exports>,
    val importers: List<Importer<Imports, *>>,
    val exporters: List<Exporter<*>>,
    val symbols: DebugSymbols?,
    val binary: ShuttleBinary
)