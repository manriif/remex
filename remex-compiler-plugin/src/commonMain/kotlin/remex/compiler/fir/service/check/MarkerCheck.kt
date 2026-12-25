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
package remex.compiler.fir.service.check

import org.jetbrains.kotlin.diagnostics.DiagnosticReporter
import org.jetbrains.kotlin.diagnostics.reportOn
import org.jetbrains.kotlin.fir.analysis.checkers.context.CheckerContext
import remex.compiler.fir.RemexErrors
import remex.compiler.Remex.Annotation.Service as ServiceAnnotation

/**
 * The server functions of each marker are an interface named like it, so two markers never share
 * a name.
 */
internal object MarkerCheck : ServiceCheck {

    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(service: CheckedService) {
        val markers = service.classEntries(ServiceAnnotation.resources, position = 4) +
                service.classEntries(ServiceAnnotation.handles, position = 5)

        markers.groupBy { [marker, _] -> marker.shortClassName }.forEach { [name, same] ->
            same.drop(1).forEach { [_, source] ->
                reporter.reportOn(source, RemexErrors.MARKER_INTERFACE_CLASH, name)
            }
        }
    }
}
