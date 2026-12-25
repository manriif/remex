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
package remex.client.compiler

import remex.client.dsl.SourceCall

/**
 * A frame of the source writing a program: the call writing it, its line once known, then the
 * frame below. A frame never changes, so an instruction keeps the frames it was written in.
 * A visit is a lambda of the call running inside the frame of another one, which leaves once that
 * other call writes again.
 */
internal class SourceFrame(
    val call: SourceCall,
    val position: SourcePosition?,
    val caller: SourceFrame?,
    val visit: Boolean = false
) {

    fun at(position: SourcePosition): SourceFrame = SourceFrame(call, position, caller, visit)
}

/**
 * The line of the source file that wrote a program statement.
 */
internal data class SourcePosition(val file: String, val line: Int)

///////////////////////////////////////////////////////////////////////////
// Stack
///////////////////////////////////////////////////////////////////////////

/**
 * The frames once a statement of the call tells its line. The frame of the call comes back on top,
 * the visits above it left. Without it, a lambda of the call runs inside another call, which it
 * visits.
 */
internal fun SourceFrame?.line(call: SourceCall, position: SourcePosition): SourceFrame {
    var frame = this

    while (frame != null && frame.call !== call && frame.visit) {
        frame = frame.caller
    }

    return if (frame != null && frame.call === call) {
        frame.at(position)
    } else {
        SourceFrame(call, position, caller = this, visit = true)
    }
}

/**
 * The frames once the call returns, its frame and the visits above it left.
 */
internal fun SourceFrame?.exit(call: SourceCall): SourceFrame? {
    var frame = this

    while (frame != null && frame.call !== call) {
        frame = frame.caller
    }

    return if (frame == null) this else frame.caller
}
