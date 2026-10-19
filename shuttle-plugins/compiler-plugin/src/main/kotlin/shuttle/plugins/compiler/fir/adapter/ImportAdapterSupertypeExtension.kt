package shuttle.plugins.compiler.fir.adapter

import org.jetbrains.kotlin.GeneratedDeclarationKey
import org.jetbrains.kotlin.fir.FirSession
import shuttle.plugins.compiler.Shuttle

internal class ImportAdapterSupertypeExtension(session: FirSession) :
    AbstractImportAdapterSupertypeExtension(
        session = session,
        predicate = Shuttle.Annotation.Input.parentPredicate,
    ) {

    companion object : GeneratedDeclarationKey()
}