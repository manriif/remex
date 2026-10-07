package shuttle.client.compiler.reference

import shuttle.client.exports.ExportMap
import shuttle.client.imports.ExportImporter
import shuttle.client.imports.PullImporter
import shuttle.client.imports.PullMap
import shuttle.client.imports.PullResolver
import kotlin.reflect.KProperty1

internal class ImportedInputReference<Parent, Input, T>(
    private val pullMap: PullMap<Parent>,
    private val resolver: PullResolver<Parent, Input>,
    private val property: KProperty1<Input, T>,
) : ReferenceInternal<T>,
    Reference.Input<T> {

    override fun createImporter() = PullImporter(pullMap, resolver[property])
}

internal class ExportedInputReference<T>(private val exportMap: ExportMap) :
    ReferenceInternal<T>,
    Reference.Input<T> {

    override fun createImporter() = ExportImporter<T>(exportMap)
}