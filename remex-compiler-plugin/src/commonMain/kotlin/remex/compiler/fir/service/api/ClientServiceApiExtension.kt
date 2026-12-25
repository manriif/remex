/**
 * Copyright (C) 2026 Maanrifa Bacar Ali
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package remex.compiler.fir.service.api

import org.jetbrains.kotlin.diagnostics.DiagnosticReporter
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.analysis.checkers.context.CheckerContext
import org.jetbrains.kotlin.fir.analysis.checkers.declaration.DeclarationCheckers
import org.jetbrains.kotlin.fir.analysis.checkers.declaration.FirDeclarationChecker
import org.jetbrains.kotlin.fir.analysis.extensions.FirAdditionalCheckersExtension
import org.jetbrains.kotlin.fir.declarations.FirRegularClass
import org.jetbrains.kotlin.fir.declarations.hasAnnotation
import remex.compiler.Remex
import remex.compiler.fir.service.implementedService
import remex.compiler.fir.service.implementedServiceId
import java.io.File

/**
 * Where the generated API is written, and the source roots whose client services get one.
 */
internal class ApiGeneration(val output: File, val sources: List<File>)

/**
 * Runs once declarations are resolved.
 * So it also works while user code calls an API not generated yet.
 */
internal class ClientServiceApiExtension(session: FirSession, generation: ApiGeneration) :
    FirAdditionalCheckersExtension(session) {

    private val writer = ClientServiceApiWriter(generation)

    override val declarationCheckers: DeclarationCheckers = object : DeclarationCheckers() {

        override val regularClassCheckers: Set<FirDeclarationChecker<FirRegularClass>> =
            setOf(writer)
    }
}

private class ClientServiceApiWriter(private val generation: ApiGeneration) :
    FirDeclarationChecker<FirRegularClass>(Common) {

    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(declaration: FirRegularClass) {
        val session = context.session

        if (!declaration.hasAnnotation(Remex.Annotation.ClientService.classId, session)) {
            return
        }

        val path = context.containingFile?.path?.let(::File) ?: return

        if (generation.sources.none { path.startsWith(it) }) {
            return
        }

        val service = declaration.symbol.implementedService(session) ?: return
        val serviceId = declaration.symbol.implementedServiceId(session) ?: return

        ClientServiceApi(session, declaration.symbol.classId, serviceId, service).files()
            .forEach { it.writeTo(generation.output) }
    }
}
