package shuttle.client.compiler.references

import shuttle.client.external.Exporter
import shuttle.client.external.Importer

/**
 * Base for all [Reference] implementations.
 */
internal sealed class ResolvableImpl<Imports, T> : ReferenceImpl<Imports, T>()

/**
 * Resolvable with no variables.
 */
internal object UnitResolvable : ResolvableImpl<Nothing, Unit>()

/**
 * Import resolvable.
 */
internal class ImportResolvable<Imports, T>(val resolver: Importer.Resolver<Imports, T>) :
    ResolvableImpl<Imports, T>()

/**
 * Export resolvable.
 */
internal class ExportResolvable<Imports, T>(val exporter: Exporter<T>) :
    ResolvableImpl<Imports, T>()