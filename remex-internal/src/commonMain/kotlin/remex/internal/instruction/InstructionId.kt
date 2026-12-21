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
    NoWhenBranch(189u, NoWhenBranchRuntimeInstruction),

    ///////////////////////////////////////////////////////////////////////////
    // Stack
    ///////////////////////////////////////////////////////////////////////////

    Drop(4u, DropStackInstruction),
    Dup(5u, DupStackInstruction),

    ///////////////////////////////////////////////////////////////////////////
    // Literal
    ///////////////////////////////////////////////////////////////////////////

    PushNull(6u, NullLiteralInstruction),

    ///////////////////////////////////////////////////////////////////////////
    // Variable
    ///////////////////////////////////////////////////////////////////////////

    ConstantLoad(7u, ConstantLoadVariableInstruction.Codec),
    LocalLoad(8u, LocalLoadVariableInstruction.Codec),
    LocalStore(9u, LocalStoreVariableInstruction.Codec),
    LocalDeclare(10u, LocalDeclareVariableInstruction.Codec),
    LocalPull(11u, LocalPullVariableInstruction.Codec),
    LocalInc(12u, LocalIncVariableInstruction.Codec),
    LocalDec(13u, LocalDecVariableInstruction.Codec),
    LocalPush(14u, LocalPushVariableInstruction.Codec),

    ///////////////////////////////////////////////////////////////////////////
    // Jump
    ///////////////////////////////////////////////////////////////////////////

    JumpTo(15u, ToJumpInstruction.Codec),
    JumpIfFalse(16u, IfFalseJumpInstruction.Codec),
    JumpIfTrue(17u, IfTrueJumpInstruction.Codec),
    JumpIfNull(18u, IfNullJumpInstruction.Codec),
    JumpIfNotNull(19u, IfNotNullJumpInstruction.Codec),
    JumpIfCompare(20u, CompareJumpInstruction.Codec),
    JumpSwitch(21u, SwitchJumpInstruction.Codec),

    ///////////////////////////////////////////////////////////////////////////
    // Call
    ///////////////////////////////////////////////////////////////////////////

    Call(22u, CallInstruction.Codec),

    ///////////////////////////////////////////////////////////////////////////
    // Lambda
    ///////////////////////////////////////////////////////////////////////////

    LambdaImportCallback(23u, ImportCallbackLambdaInstruction.Codec),
    LambdaCreate(24u, CreateLambdaInstruction.Codec),

    ///////////////////////////////////////////////////////////////////////////
    // Arithmetic
    ///////////////////////////////////////////////////////////////////////////

    Add(25u, AddArithmeticOperationInstruction),
    Sub(26u, SubArithmeticOperationInstruction),
    Mul(27u, MulArithmeticOperationInstruction),
    Div(28u, DivArithmeticOperationInstruction),
    Rem(29u, RemArithmeticOperationInstruction),
    Neg(30u, NegArithmeticOperationInstruction),
    Inc(31u, IncArithmeticOperationInstruction),
    Dec(32u, DecArithmeticOperationInstruction),

    ///////////////////////////////////////////////////////////////////////////
    // Bitwise
    ///////////////////////////////////////////////////////////////////////////

    And(33u, AndBitwiseOperationInstruction),
    Or(34u, OrBitwiseOperationInstruction),
    Xor(35u, XorBitwiseOperationInstruction),
    Not(36u, NotBitwiseOperationInstruction),
    Shl(37u, ShlShiftBitwiseOperationInstruction),
    Shr(38u, ShrShiftBitwiseOperationInstruction),
    Ushr(39u, UshrShiftBitwiseOperationInstruction),

    ///////////////////////////////////////////////////////////////////////////
    // Comparison
    ///////////////////////////////////////////////////////////////////////////

    Eq(40u, EqComparisonOperationInstruction),
    Neq(41u, NeqComparisonOperationInstruction),
    Lt(42u, LtComparisonOperationInstruction),
    Lte(43u, LteComparisonOperationInstruction),
    Gt(44u, GtComparisonOperationInstruction),
    Gte(45u, GteComparisonOperationInstruction),
    Contains(46u, ContainsComparisonOperationInstruction),
    ContainsUntil(47u, ContainsUntilComparisonOperationInstruction),
    CompositeCompare(48u, CompositeComparisonOperationInstruction.Codec),
    IsNull(49u, IsNullComparisonOperationInstruction),
    IsNotNull(50u, IsNotNullComparisonOperationInstruction),

    ///////////////////////////////////////////////////////////////////////////
    // Logical
    ///////////////////////////////////////////////////////////////////////////

    LogicalNot(53u, NotLogicalOperationInstruction),

    ///////////////////////////////////////////////////////////////////////////
    // Progression
    ///////////////////////////////////////////////////////////////////////////

    Progression(54u, ProgressionOperationInstruction),
    ProgressionUntil(55u, ProgressionUntilOperationInstruction),
    ProgressionDownTo(56u, ProgressionDownToOperationInstruction),

    ///////////////////////////////////////////////////////////////////////////
    // Size
    ///////////////////////////////////////////////////////////////////////////

    Size(57u, SizeOperationInstruction),

    ///////////////////////////////////////////////////////////////////////////
    // Get
    ///////////////////////////////////////////////////////////////////////////

    Get(58u, GetOperationInstruction),

    ///////////////////////////////////////////////////////////////////////////
    // String
    ///////////////////////////////////////////////////////////////////////////

    StringConcat(185u, ConcatStringOperationInstruction),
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
    TaskReturnValues(190u, ReturnValuesTaskInstruction.Codec),
    TaskAwaitValues(191u, AwaitValuesTaskInstruction.Codec),

    ///////////////////////////////////////////////////////////////////////////
    // Mutex
    ///////////////////////////////////////////////////////////////////////////

    MutexCreate(96u, CreateMutexInstruction),
    MutexLock(97u, LockMutexInstruction),
    MutexUnlock(98u, UnlockMutexInstruction),

    ///////////////////////////////////////////////////////////////////////////
    // Time
    ///////////////////////////////////////////////////////////////////////////

    TimeMark(99u, MarkTimeInstruction),
    TimeElapsed(100u, ElapsedTimeInstruction),
    TimeDelay(101u, DelayTimeInstruction),
    TimeDelayDuration(102u, DelayDurationTimeInstruction),

    ///////////////////////////////////////////////////////////////////////////
    // Stream
    ///////////////////////////////////////////////////////////////////////////

    StreamImport(103u, ImportStreamInstruction.Codec),
    StreamImportNested(104u, ImportNestedStreamInstruction.Codec),
    StreamImportCollector(105u, ImportCollectorStreamInstruction.Codec),
    StreamProduce(106u, ProduceStreamInstruction.Codec),
    StreamEmit(107u, EmitStreamInstruction.Codec),
    StreamBuffer(108u, BufferStreamInstruction.Codec),
    StreamOpen(109u, OpenStreamInstruction),
    StreamNext(110u, NextStreamInstruction.Codec),
    StreamPull(111u, PullStreamInstruction.Codec),
    StreamPullLocal(112u, PullLocalStreamInstruction.Codec),
    StreamClose(113u, CloseStreamInstruction),

    ///////////////////////////////////////////////////////////////////////////
    // Resource
    ///////////////////////////////////////////////////////////////////////////

    ResourceClose(114u, CloseResourceInstruction),

    ///////////////////////////////////////////////////////////////////////////
    // List
    ///////////////////////////////////////////////////////////////////////////

    ListCreate(115u, CreateListInstruction.Codec),
    ListOfFlow(116u, ToListInstruction),
    ListGetOrNull(117u, GetOrNullListInstruction),
    ListFirst(118u, FirstListInstruction),
    ListLast(119u, LastListInstruction),
    ListFirstOrNull(120u, FirstOrNullListInstruction),
    ListLastOrNull(121u, LastOrNullListInstruction),
    ListIndexOf(122u, IndexOfListInstruction.Codec),
    ListLastIndexOf(123u, LastIndexOfListInstruction.Codec),
    ListContains(124u, ContainsListInstruction.Codec),
    ListSubList(125u, SubListInstruction),
    ListPlus(126u, PlusListInstruction),
    ListPlusElement(127u, PlusElementListInstruction.Codec),
    ListReversed(128u, ReversedListInstruction),
    ListEquals(129u, EqualsListInstruction),
    ListToSet(130u, ToSetInstruction),
    ListMinus(131u, MinusListInstruction),
    ListMinusElement(132u, MinusElementListInstruction.Codec),
    ListCopy(133u, CopyListInstruction),
    ListSet(134u, SetListInstruction.Codec),
    ListAdd(135u, AddListInstruction.Codec),
    ListAddSet(136u, AddSetInstruction.Codec),
    ListInsert(137u, InsertListInstruction.Codec),
    ListRemove(138u, RemoveListInstruction.Codec),
    ListRemoveAt(139u, RemoveAtListInstruction),
    ListAddAll(140u, AddAllListInstruction),
    ListRemoveAll(141u, RemoveAllListInstruction),
    ListRetainAll(142u, RetainAllListInstruction),
    ListClear(143u, ClearListInstruction),
    ListFill(144u, FillListInstruction.Codec),
    ListReplaceAll(145u, ReplaceAllListInstruction),
    ListSortBy(146u, SortByListInstruction),
    ListSortByDescending(147u, SortByDescendingListInstruction),
    ListRankComposite(148u, RankCompositeListInstruction.Codec),
    ListRequireElement(149u, RequireElementListInstruction),
    ListMaxIndex(150u, MaxIndexListInstruction),
    ListMinIndex(151u, MinIndexListInstruction),
    ListContainsAll(152u, ContainsAllListInstruction),
    ListDistinctBy(153u, DistinctByListInstruction),
    ListIntersect(154u, IntersectListInstruction),
    ListZip(155u, ZipListInstruction),
    ListChunked(156u, ChunkedListInstruction),
    ListWindowed(157u, WindowedListInstruction),
    ListTake(158u, TakeListInstruction),
    ListTakeLast(159u, TakeLastListInstruction),
    ListDrop(160u, DropListInstruction),
    ListDropLast(161u, DropLastListInstruction),
    ListShuffled(162u, ShuffledListInstruction),
    ListRandom(163u, RandomListInstruction),
    ListShuffle(164u, ShuffleListInstruction),
    ListInsertAll(165u, InsertAllListInstruction),
    ListSum(186u, SumListInstruction),
    ListJoinToString(187u, JoinToStringListInstruction),
    ListWiden(188u, WidenInstruction.Codec),

    ///////////////////////////////////////////////////////////////////////////
    // Map
    ///////////////////////////////////////////////////////////////////////////

    MapCreate(166u, CreateMapInstruction.Codec),
    MapOfCollection(167u, ToMapInstruction.Codec),
    MapGet(168u, GetMapInstruction.Codec),
    MapContainsKey(169u, ContainsKeyMapInstruction.Codec),
    MapContainsValue(170u, ContainsValueMapInstruction.Codec),
    MapKeys(171u, KeysMapInstruction),
    MapValues(172u, ValuesMapInstruction),
    MapEntries(173u, EntriesMapInstruction.Codec),
    MapCopy(174u, CopyMapInstruction),
    MapPlus(175u, PlusMapInstruction),
    MapPlusEntry(176u, PlusEntryMapInstruction.Codec),
    MapMinusKey(177u, MinusKeyMapInstruction.Codec),
    MapMinusKeys(178u, MinusKeysMapInstruction),
    MapPut(179u, PutMapInstruction.Codec),
    MapRemove(180u, RemoveMapInstruction.Codec),
    MapPutAll(181u, PutAllMapInstruction),

    ///////////////////////////////////////////////////////////////////////////
    // Sealed
    ///////////////////////////////////////////////////////////////////////////

    SealedCreate(182u, CreateSealedInstruction.Codec),
    SealedCase(183u, CaseSealedInstruction.Codec),
    SealedSwitch(184u, SwitchSealedInstruction.Codec);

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
