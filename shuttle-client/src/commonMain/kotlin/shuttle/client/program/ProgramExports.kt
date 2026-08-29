package shuttle.client.program

import shuttle.client.external.Instantiator
import shuttle.client.external.UnitInstantiator

internal class ProgramExportImpl<Exports>(val instantiator: Instantiator<Exports>):
    ProgramExport<Exports>

internal val UnitProgramExport = ProgramExportImpl(UnitInstantiator)

