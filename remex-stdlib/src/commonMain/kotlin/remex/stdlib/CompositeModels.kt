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
package remex.stdlib

import remex.annotation.Model

/**
 * A duration as it crosses the wire, its nanoseconds included.
 *
 * @property seconds the whole seconds of the duration
 * @property nanoseconds the nanoseconds within its last second
 */
@Model
public class DurationParts(
    public val seconds: Long,
    public val nanoseconds: Int
)

/**
 * An instant as it crosses the wire.
 *
 * @property epochSeconds the seconds from the epoch, 1970-01-01T00:00:00Z
 * @property nanosecondsOfSecond the nanoseconds within its second
 */
@Model
public class InstantParts(
    public val epochSeconds: Long,
    public val nanosecondsOfSecond: Int
)

/**
 * A uuid as it crosses the wire.
 *
 * @property mostSignificantBits the 64 most significant bits
 * @property leastSignificantBits the 64 least significant bits
 */
@Model
public class UuidParts(
    public val mostSignificantBits: Long,
    public val leastSignificantBits: Long
)

/**
 * A regex as it crosses the wire, its options as flags, one bit per option code.
 *
 * @property pattern the pattern of the regex
 * @property options its options as flags, one bit per option code
 */
@Model
public class RegexParts(
    public val pattern: String,
    public val options: Int
)
