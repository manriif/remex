package shuttle.client.compiler.references

import shuttle.client.external.ImportExtractor

/**
 * Resolvable with no variables.
 */
internal object EmptyResolvable : Reference.Resolvable<Nothing, Unit>

/**
 * Import resolvable.
 */
internal class TransientImport<Imports, T>(val extractor: ImportExtractor<Imports, T>) :
    Reference.Resolvable<Imports, T>

/**
 * Export resolvable.
 */
internal class TransientExport<Imports, T>(val variables: List<UninitializedVariable<Imports, *>>) :
    Reference.Resolvable<Imports, T>