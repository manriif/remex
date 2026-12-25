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
package remex.internal.instruction

import remex.internal.bytecode.BufferReader
import remex.internal.bytecode.BufferWriter
import remex.internal.codec.byCode

/**
 * The instructions of the bytecode, each with how it is encoded. Related instructions follow each
 * other, and the code of an instruction is its encoding, whatever its place. So a new instruction
 * goes in its group, with the next free code, and a code never changes once released.
 *
 * @property code the byte that encodes the instruction, unique among them
 * @property codec how the operands of the instruction are written and read
 */
internal enum class InstructionId(val code: UByte, val codec: InstructionCodec<*>) {

    ///////////////////////////////////////////////////////////////////////////
    // Runtime
    ///////////////////////////////////////////////////////////////////////////

    Abort(0u, AbortRuntimeInstruction),
    RequireNotNull(1u, RequireNotNullRuntimeInstruction),
    Require(2u, RequireRuntimeInstruction),
    Echo(3u, EchoRuntimeInstruction),
    NoWhenBranch(4u, NoWhenBranchRuntimeInstruction),

    ///////////////////////////////////////////////////////////////////////////
    // Stack
    ///////////////////////////////////////////////////////////////////////////

    Drop(5u, DropStackInstruction),
    Dup(6u, DupStackInstruction),

    ///////////////////////////////////////////////////////////////////////////
    // Literal
    ///////////////////////////////////////////////////////////////////////////

    PushNull(7u, NullLiteralInstruction),

    ///////////////////////////////////////////////////////////////////////////
    // Variable
    ///////////////////////////////////////////////////////////////////////////

    ConstantLoad(8u, ConstantLoadVariableInstruction.Codec),
    LocalLoad(9u, LocalLoadVariableInstruction.Codec),
    LocalStore(10u, LocalStoreVariableInstruction.Codec),
    LocalDeclare(11u, LocalDeclareVariableInstruction.Codec),
    LocalPull(12u, LocalPullVariableInstruction.Codec),
    LocalInc(13u, LocalIncVariableInstruction.Codec),
    LocalDec(14u, LocalDecVariableInstruction.Codec),
    LocalPush(15u, LocalPushVariableInstruction.Codec),

    ///////////////////////////////////////////////////////////////////////////
    // Jump
    ///////////////////////////////////////////////////////////////////////////

    JumpTo(16u, ToJumpInstruction.Codec),
    JumpIfFalse(17u, IfFalseJumpInstruction.Codec),
    JumpIfTrue(18u, IfTrueJumpInstruction.Codec),
    JumpIfNull(19u, IfNullJumpInstruction.Codec),
    JumpIfNotNull(20u, IfNotNullJumpInstruction.Codec),
    JumpIfCompare(21u, CompareJumpInstruction.Codec),
    JumpSwitch(22u, SwitchJumpInstruction.Codec),

    ///////////////////////////////////////////////////////////////////////////
    // Call
    ///////////////////////////////////////////////////////////////////////////

    Call(23u, CallInstruction.Codec),

    ///////////////////////////////////////////////////////////////////////////
    // Lambda
    ///////////////////////////////////////////////////////////////////////////

    LambdaImportCallback(24u, ImportCallbackLambdaInstruction.Codec),
    LambdaCreate(25u, CreateLambdaInstruction.Codec),

    ///////////////////////////////////////////////////////////////////////////
    // Arithmetic
    ///////////////////////////////////////////////////////////////////////////

    Add(26u, AddArithmeticOperationInstruction),
    Sub(27u, SubArithmeticOperationInstruction),
    Mul(28u, MulArithmeticOperationInstruction),
    Div(29u, DivArithmeticOperationInstruction),
    Rem(30u, RemArithmeticOperationInstruction),
    Neg(31u, NegArithmeticOperationInstruction),
    Inc(32u, IncArithmeticOperationInstruction),
    Dec(33u, DecArithmeticOperationInstruction),

    ///////////////////////////////////////////////////////////////////////////
    // Bitwise
    ///////////////////////////////////////////////////////////////////////////

    And(34u, AndBitwiseOperationInstruction),
    Or(35u, OrBitwiseOperationInstruction),
    Xor(36u, XorBitwiseOperationInstruction),
    Not(37u, NotBitwiseOperationInstruction),
    Shl(38u, ShlShiftBitwiseOperationInstruction),
    Shr(39u, ShrShiftBitwiseOperationInstruction),
    Ushr(40u, UshrShiftBitwiseOperationInstruction),

    ///////////////////////////////////////////////////////////////////////////
    // Comparison
    ///////////////////////////////////////////////////////////////////////////

    Eq(41u, EqComparisonOperationInstruction),
    Neq(42u, NeqComparisonOperationInstruction),
    Lt(43u, LtComparisonOperationInstruction),
    Lte(44u, LteComparisonOperationInstruction),
    Gt(45u, GtComparisonOperationInstruction),
    Gte(46u, GteComparisonOperationInstruction),
    Contains(47u, ContainsComparisonOperationInstruction),
    ContainsUntil(48u, ContainsUntilComparisonOperationInstruction),
    OrderedCompare(49u, OrderedComparisonOperationInstruction.Codec),
    IsNull(50u, IsNullComparisonOperationInstruction),
    IsNotNull(51u, IsNotNullComparisonOperationInstruction),

    ///////////////////////////////////////////////////////////////////////////
    // Logical
    ///////////////////////////////////////////////////////////////////////////

    LogicalNot(52u, NotLogicalOperationInstruction),

    ///////////////////////////////////////////////////////////////////////////
    // Progression
    ///////////////////////////////////////////////////////////////////////////

    Progression(53u, ProgressionOperationInstruction),
    ProgressionUntil(54u, ProgressionUntilOperationInstruction),
    ProgressionDownTo(55u, ProgressionDownToOperationInstruction),

    ///////////////////////////////////////////////////////////////////////////
    // Size
    ///////////////////////////////////////////////////////////////////////////

    Size(56u, SizeOperationInstruction),

    ///////////////////////////////////////////////////////////////////////////
    // Get
    ///////////////////////////////////////////////////////////////////////////

    Get(57u, GetOperationInstruction),

    ///////////////////////////////////////////////////////////////////////////
    // String
    ///////////////////////////////////////////////////////////////////////////

    StringConcat(58u, ConcatStringOperationInstruction),
    StringContains(59u, ContainsStringOperationInstruction.Codec),
    StringStartsWith(60u, StartsWithStringOperationInstruction.Codec),
    StringEndsWith(61u, EndsWithStringOperationInstruction.Codec),
    StringSplit(62u, SplitStringListInstruction),
    StringLines(63u, LinesStringListInstruction),
    StringChars(64u, CharsStringListInstruction),

    ///////////////////////////////////////////////////////////////////////////
    // Byte array
    ///////////////////////////////////////////////////////////////////////////

    ByteArrayBytes(65u, BytesListInstruction),
    ByteArrayCreate(66u, CreateByteArrayInstruction),
    ByteArraySet(67u, SetByteArrayInstruction),

    ///////////////////////////////////////////////////////////////////////////
    // Conversion
    ///////////////////////////////////////////////////////////////////////////

    ToByte(68u, ByteConversionInstruction),
    ToShort(69u, ShortConversionInstruction),
    ToInt(70u, IntConversionInstruction),
    ToLong(71u, LongConversionInstruction),
    ToFloat(72u, FloatConversionInstruction),
    ToDouble(73u, DoubleConversionInstruction),
    ToChar(74u, CharConversionInstruction),
    ToString(75u, StringConversionInstruction),
    CompositeToString(76u, CompositeStringConversionInstruction.Codec),

    ///////////////////////////////////////////////////////////////////////////
    // Exception
    ///////////////////////////////////////////////////////////////////////////

    ExceptionCatchEnter(77u, CatchEnterExceptionInstruction.Codec),
    ExceptionCatchLeave(78u, CatchLeaveExceptionInstruction),
    ExceptionCreate(79u, CreateExceptionInstruction.Codec),
    ExceptionPull(80u, PullExceptionInstruction.Codec),
    ExceptionCheck(81u, CheckExceptionInstruction.Codec),
    ExceptionCast(82u, CastExceptionInstruction.Codec),
    ExceptionCause(83u, CauseExceptionInstruction),
    ExceptionMessage(84u, MessageExceptionInstruction),
    ExceptionThrow(85u, ThrowExceptionInstruction),

    ///////////////////////////////////////////////////////////////////////////
    // Task
    ///////////////////////////////////////////////////////////////////////////

    TaskLaunch(86u, LaunchTaskInstruction.Codec),
    TaskEnd(87u, EndTaskInstruction),
    TaskReturn(88u, ReturnTaskInstruction),
    TaskJoin(89u, JoinTaskInstruction),
    TaskAwait(90u, AwaitTaskInstruction),
    TaskAwaitTimeout(91u, AwaitTimeoutTaskInstruction),
    TaskCancel(92u, CancelTaskInstruction),
    TaskIsActive(93u, IsActiveTaskInstruction),
    TaskIsCompleted(94u, IsCompletedTaskInstruction),
    TaskIsCancelled(95u, IsCancelledTaskInstruction),
    TaskReturnValues(96u, ReturnValuesTaskInstruction.Codec),
    TaskAwaitValues(97u, AwaitValuesTaskInstruction.Codec),

    ///////////////////////////////////////////////////////////////////////////
    // Mutex
    ///////////////////////////////////////////////////////////////////////////

    MutexCreate(98u, CreateMutexInstruction),
    MutexLock(99u, LockMutexInstruction),
    MutexUnlock(100u, UnlockMutexInstruction),

    ///////////////////////////////////////////////////////////////////////////
    // Time
    ///////////////////////////////////////////////////////////////////////////

    TimeMark(101u, MarkTimeInstruction),
    TimeElapsed(102u, ElapsedTimeInstruction),
    TimeDelay(103u, DelayTimeInstruction),
    TimeDelayDuration(104u, DelayDurationTimeInstruction),

    ///////////////////////////////////////////////////////////////////////////
    // Stream
    ///////////////////////////////////////////////////////////////////////////

    StreamImport(105u, ImportStreamInstruction.Codec),
    StreamImportNested(106u, ImportNestedStreamInstruction.Codec),
    StreamImportCollector(107u, ImportCollectorStreamInstruction.Codec),
    StreamProduce(108u, ProduceStreamInstruction.Codec),
    StreamEmit(109u, EmitStreamInstruction.Codec),
    StreamBuffer(110u, BufferStreamInstruction.Codec),
    StreamOpen(111u, OpenStreamInstruction),
    StreamNext(112u, NextStreamInstruction.Codec),
    StreamPull(113u, PullStreamInstruction.Codec),
    StreamPullLocal(114u, PullLocalStreamInstruction.Codec),
    StreamClose(115u, CloseStreamInstruction),

    ///////////////////////////////////////////////////////////////////////////
    // Resource
    ///////////////////////////////////////////////////////////////////////////

    ResourceClose(116u, CloseResourceInstruction),

    ///////////////////////////////////////////////////////////////////////////
    // List
    ///////////////////////////////////////////////////////////////////////////

    ListCreate(117u, CreateListInstruction.Codec),
    ListOfFlow(118u, ToListInstruction),
    ListGetOrNull(119u, GetOrNullListInstruction),
    ListFirst(120u, FirstListInstruction),
    ListLast(121u, LastListInstruction),
    ListFirstOrNull(122u, FirstOrNullListInstruction),
    ListLastOrNull(123u, LastOrNullListInstruction),
    ListIndexOf(124u, IndexOfListInstruction.Codec),
    ListLastIndexOf(125u, LastIndexOfListInstruction.Codec),
    ListContains(126u, ContainsListInstruction.Codec),
    ListSubList(127u, SubListInstruction),
    ListPlus(128u, PlusListInstruction),
    ListPlusElement(129u, PlusElementListInstruction.Codec),
    ListReversed(130u, ReversedListInstruction),
    ListEquals(131u, EqualsListInstruction),
    ListToSet(132u, ToSetInstruction),
    ListMinus(133u, MinusListInstruction),
    ListMinusElement(134u, MinusElementListInstruction.Codec),
    ListCopy(135u, CopyListInstruction),
    ListSet(136u, SetListInstruction.Codec),
    ListAdd(137u, AddListInstruction.Codec),
    ListAddSet(138u, AddSetInstruction.Codec),
    ListInsert(139u, InsertListInstruction.Codec),
    ListRemove(140u, RemoveListInstruction.Codec),
    ListRemoveAt(141u, RemoveAtListInstruction),
    ListAddAll(142u, AddAllListInstruction),
    ListRemoveAll(143u, RemoveAllListInstruction),
    ListRetainAll(144u, RetainAllListInstruction),
    ListClear(145u, ClearListInstruction),
    ListFill(146u, FillListInstruction.Codec),
    ListReplaceAll(147u, ReplaceAllListInstruction),
    ListSortBy(148u, SortByListInstruction),
    ListSortByDescending(149u, SortByDescendingListInstruction),
    ListRankOrdered(150u, RankOrderedListInstruction.Codec),
    ListRequireElement(151u, RequireElementListInstruction),
    ListMaxIndex(152u, MaxIndexListInstruction),
    ListMinIndex(153u, MinIndexListInstruction),
    ListContainsAll(154u, ContainsAllListInstruction),
    ListDistinctBy(155u, DistinctByListInstruction),
    ListIntersect(156u, IntersectListInstruction),
    ListZip(157u, ZipListInstruction),
    ListChunked(158u, ChunkedListInstruction),
    ListWindowed(159u, WindowedListInstruction),
    ListTake(160u, TakeListInstruction),
    ListTakeLast(161u, TakeLastListInstruction),
    ListDrop(162u, DropListInstruction),
    ListDropLast(163u, DropLastListInstruction),
    ListShuffled(164u, ShuffledListInstruction),
    ListRandom(165u, RandomListInstruction),
    ListShuffle(166u, ShuffleListInstruction),
    ListInsertAll(167u, InsertAllListInstruction),
    ListSum(168u, SumListInstruction),
    ListJoinToString(169u, JoinToStringListInstruction),
    ListWiden(170u, WidenInstruction.Codec),

    ///////////////////////////////////////////////////////////////////////////
    // Map
    ///////////////////////////////////////////////////////////////////////////

    MapCreate(171u, CreateMapInstruction.Codec),
    MapOfCollection(172u, ToMapInstruction.Codec),
    MapGet(173u, GetMapInstruction.Codec),
    MapContainsKey(174u, ContainsKeyMapInstruction.Codec),
    MapContainsValue(175u, ContainsValueMapInstruction.Codec),
    MapKeys(176u, KeysMapInstruction),
    MapValues(177u, ValuesMapInstruction),
    MapEntries(178u, EntriesMapInstruction.Codec),
    MapCopy(179u, CopyMapInstruction),
    MapPlus(180u, PlusMapInstruction),
    MapPlusEntry(181u, PlusEntryMapInstruction.Codec),
    MapMinusKey(182u, MinusKeyMapInstruction.Codec),
    MapMinusKeys(183u, MinusKeysMapInstruction),
    MapPut(184u, PutMapInstruction.Codec),
    MapRemove(185u, RemoveMapInstruction.Codec),
    MapPutAll(186u, PutAllMapInstruction),

    ///////////////////////////////////////////////////////////////////////////
    // Sealed
    ///////////////////////////////////////////////////////////////////////////

    SealedCreate(187u, CreateSealedInstruction.Codec),
    SealedCase(188u, CaseSealedInstruction.Codec),
    SealedSwitch(189u, SwitchSealedInstruction.Codec);

    /**
     * An instruction without operands is its own encoding.
     */
    constructor(code: UByte, instruction: Instruction) :
        this(code, SelfInstructionCodec(instruction))

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    companion object {

        private val byCode = entries.byCode { it.code }

        /**
         * Returns the instruction that [code] encodes, or `null` when none does.
         */
        fun of(code: UByte): InstructionId? = byCode[code.toInt()]
    }
}

///////////////////////////////////////////////////////////////////////////
// Self codec
///////////////////////////////////////////////////////////////////////////

private class SelfInstructionCodec<I : Instruction>(private val value: I) : InstructionCodec<I> {

    override fun BufferWriter.write(value: I) = Unit

    override fun BufferReader.read(): I = value
}
