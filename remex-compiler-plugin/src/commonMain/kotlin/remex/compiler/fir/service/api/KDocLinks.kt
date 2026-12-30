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

import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.CodeBlock

// A link by a single name, [name] or [label][name]. A Markdown link goes on with a parenthesis.
private val Link = Regex("""(\[[^]\n]*])?\[([A-Za-z_][A-Za-z0-9_]*)](?![(\[])""")

/**
 * Rewrites the links of a KDoc that a generated declaration takes from the service, so that they
 * resolve in the generated file. The service writes them for its own file: `[open]` for one of
 * its members, `[Locked]` for a class of its package.
 *
 * @property callables what a member of the service is named in the generated file, when its name
 * changes there: `Open` among the programs, the full name of the program among the direct calls.
 * @property classes the class that a short name of the service stands for, or null.
 */
internal class KDocLinks(
    private val callables: Map<String, String>,
    private val classes: (String) -> ClassName?
) {

    /**
     * The [text] with its links rewritten. The names in [own] are those of the documented
     * declaration, like its parameters, and stay as they are.
     */
    fun rewrite(text: String, own: Set<String>): CodeBlock {
        val code = CodeBlock.builder()

        // Every other part of a split by backticks is a code span, which holds no link.
        text.split('`').forEachIndexed { index, part ->
            if (index > 0) {
                code.add("%L", "`")
            }

            if (index % 2 == 1) {
                code.add("%L", part)
                return@forEachIndexed
            }

            var end = 0

            Link.findAll(part).forEach { match ->
                val [label, name] = match.destructured

                code.add("%L", part.substring(end, match.range.first))
                code.add(link(label, name, own) ?: CodeBlock.of("%L", match.value))
                end = match.range.last + 1
            }

            code.add("%L", part.substring(end))
        }

        return code.build()
    }

    // The link to what the name becomes, shown as the service wrote it, or null to keep it.
    private fun link(label: String, name: String, own: Set<String>): CodeBlock? {
        if (name in own) {
            return null
        }

        val shown = label.ifEmpty { "[$name]" }
        val callable = callables[name]

        return when {
            callable == null -> classes(name)?.let { CodeBlock.of("%L[%T]", shown, it) }
            // A name of the file itself needs no label.
            label.isEmpty() && '.' !in callable -> CodeBlock.of("[%L]", callable)
            else -> CodeBlock.of("%L[%L]", shown, callable)
        }
    }
}
