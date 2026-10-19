package shuttle.plugins.compiler.fir.adapter

import org.jetbrains.kotlin.GeneratedDeclarationKey
import org.jetbrains.kotlin.fir.FirSession
import shuttle.plugins.compiler.Shuttle

internal class ImportAdapterDeclarationExtension(session: FirSession) :
    AbstractImportAdapterDeclarationExtension(
        session = session,
        generatorKey = ImportAdapterSupertypeExtension.Companion,
        predicate = Shuttle.Annotation.Input.predicate,
        adapterClassId = Shuttle.Adapter.ImportAdapter.classId
    ) {

    companion object : GeneratedDeclarationKey()
}