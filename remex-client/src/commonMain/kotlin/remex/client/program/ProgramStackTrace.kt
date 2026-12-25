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
package remex.client.program

/**
 * Where a program failed in its source, like a Kotlin stack trace, the innermost frame first.
 *
 * The exception that a failed call throws carries it as a suppressed exception, as does each cause
 * that the program raised. The client records the source lines unless the program is compiled for
 * a release, which the `remex { sourcePositions }` setting can change. A failure outside the
 * instructions of the program, like an internal error, has no frame.
 */
public class ProgramStackTrace internal constructor(
    /**
     * The frames of the program, the innermost first.
     */
    public val frames: List<ProgramFrame>
) : Throwable(frames.joinToString(separator = "\n") { "at $it" })

/**
 * A line of a program, like a frame of a Kotlin stack trace, shown as `function(file:line)`.
 *
 * The function of a program body is the program, named after its `val`. A lambda that runs as a
 * task of its own belongs to the function that writes it.
 */
public data class ProgramFrame(val function: String, val file: String, val line: Int) {

    override fun toString(): String = "$function($file:$line)"
}

///////////////////////////////////////////////////////////////////////////
// Extensions
///////////////////////////////////////////////////////////////////////////

/**
 * Where a program raised this exception, or `null` when the exception carries no trace.
 *
 * An exception carries none when its program was compiled for a release, which records no source
 * line, and when it failed outside the instructions of a program.
 *
 * ```kotlin
 * try {
 *     checked(-5)
 * } catch (exception: NoteNotFoundException) {
 *     // Prints the frame of the failure, like checked(Notes.kt:3), or null in a release
 *     println(exception.programStackTrace?.frames?.first())
 * }
 * ```
 */
public val Throwable.programStackTrace: ProgramStackTrace?
    get() = suppressedExceptions.firstNotNullOfOrNull { it as? ProgramStackTrace }
