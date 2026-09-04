package shuttle.client.compiler.references

import shuttle.client.exports.Exporter
import shuttle.client.exports.UnitExporter

internal class ResolvableReference<Input, Export, Output>(
    val export: Export,
    val exporter: Exporter<Export, Output>
) : Reference.Resolvable<Input>

///////////////////////////////////////////////////////////////////////////
// Unit
///////////////////////////////////////////////////////////////////////////

internal val UnitReference: Reference.Resolvable<Unit> = ResolvableReference(Unit, UnitExporter)