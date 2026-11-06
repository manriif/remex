package shuttle.instruction

import shuttle.bytecode.BufferReader
import shuttle.bytecode.BufferWriter

internal enum class InstructionId(val codec: InstructionCodec<*>) {
    // V0
    Abort(AbortRuntimeInstruction),
    RequireNotNull(RequireNotNullRuntimeInstruction),
    Echo(EchoRuntimeInstruction),
    Call(CallInstruction.Codec),
    Drop(DropStackInstruction),
    Dup(DupStackInstruction),
    JumpTo(ToJumpInstruction.Codec),
    JumpIfFalse(IfFalseJumpInstruction.Codec),
    JumpIfTrue(IfTrueJumpInstruction.Codec),
    JumpIfNull(IfNullJumpInstruction.Codec),
    JumpIfNotNull(IfNotNullJumpInstruction.Codec),
    ConstantLoad(ConstantLoadVariableInstruction.Codec),
    LocalLoad(LocalLoadVariableInstruction.Codec),
    LocalStore(LocalStoreVariableInstruction.Codec),
    LocalDeclare(LocalDeclareVariableInstruction.Codec),
    LocalPull(LocalPullVariableInstruction.Codec),
    LocalPush(LocalPushVariableInstruction.Codec),
    StreamImport(ImportStreamInstruction.Codec),
    StreamImportNested(ImportNestedStreamInstruction.Codec),
    StreamImportCollector(ImportCollectorStreamInstruction.Codec),
    StreamOpen(OpenStreamInstruction),
    StreamNext(NextStreamInstruction),
    StreamPull(PullStreamInstruction.Codec),
    StreamClose(CloseStreamInstruction),
    TaskLaunch(LaunchTaskInstruction.Codec),
    TaskEnd(EndTaskInstruction),
    TaskReturn(ReturnTaskInstruction),
    TaskJoin(JoinTaskInstruction),
    TaskAwait(AwaitTaskInstruction),
    TaskCancel(CancelTaskInstruction),
    TaskIsActive(IsActiveTaskInstruction),
    TaskIsCompleted(IsCompletedTaskInstruction),
    TaskIsCancelled(IsCancelledTaskInstruction),
    MutexCreate(CreateMutexInstruction),
    MutexLock(LockMutexInstruction),
    MutexUnlock(UnlockMutexInstruction),
    ExceptionCatchEnter(CatchEnterExceptionInstruction.Codec),
    ExceptionCatchLeave(CatchLeaveExceptionInstruction),
    ExceptionCheck(CheckExceptionInstruction.Codec),
    ExceptionThrow(ThrowExceptionInstruction),
    PushNull(NullLiteralInstruction),
    Add(AddArithmeticOperationInstruction),
    Sub(SubArithmeticOperationInstruction),
    Mul(MulArithmeticOperationInstruction),
    Div(DivArithmeticOperationInstruction),
    Rem(RemArithmeticOperationInstruction),
    Neg(NegArithmeticOperationInstruction),
    Inc(IncArithmeticOperationInstruction),
    Dec(DecArithmeticOperationInstruction),
    And(AndBitwiseOperationInstruction),
    Or(OrBitwiseOperationInstruction),
    Xor(XorBitwiseOperationInstruction),
    Not(NotBitwiseOperationInstruction),
    Shl(ShlShiftBitwiseOperationInstruction),
    Shr(ShrShiftBitwiseOperationInstruction),
    Ushr(UshrShiftBitwiseOperationInstruction),
    Eq(EqComparisonOperationInstruction),
    Neq(NeqComparisonOperationInstruction),
    Lt(LtComparisonOperationInstruction),
    Lte(LteComparisonOperationInstruction),
    Gt(GtComparisonOperationInstruction),
    Gte(GteComparisonOperationInstruction),
    Contains(ContainsComparisonOperationInstruction),
    ContainsUntil(ContainsUntilComparisonOperationInstruction),
    IsNull(IsNullComparisonOperationInstruction),
    IsNotNull(IsNotNullComparisonOperationInstruction),
    LogicalAnd(AndLogicalOperationInstruction),
    LogicalOr(OrLogicalOperationInstruction),
    LogicalNot(NotLogicalOperationInstruction),
    Progression(ProgressionOperationInstruction),
    ProgressionUntil(ProgressionUntilOperationInstruction),
    ProgressionDownTo(ProgressionDownToOperationInstruction),
    Size(SizeOperationInstruction),
    StringContains(ContainsStringOperationInstruction.Codec),
    StringStartsWith(StartsWithStringOperationInstruction.Codec),
    StringEndsWith(EndsWithStringOperationInstruction.Codec),
    ToByte(ByteConversionInstruction),
    ToShort(ShortConversionInstruction),
    ToInt(IntConversionInstruction),
    ToLong(LongConversionInstruction),
    ToFloat(FloatConversionInstruction),
    ToDouble(DoubleConversionInstruction),
    ToChar(CharConversionInstruction),
    ToString(StringConversionInstruction),
    Get(GetOperationInstruction),
    ExceptionCreate(CreateExceptionInstruction.Codec),
    StreamProduce(ProduceStreamInstruction.Codec),
    StreamEmit(EmitStreamInstruction.Codec),
    ExceptionPull(PullExceptionInstruction.Codec),
    ResourceClose(CloseResourceInstruction),
    TimeMark(MarkTimeInstruction),
    TimeElapsed(ElapsedTimeInstruction),
    TimeDelay(DelayTimeInstruction),
    TimeDelayDuration(DelayDurationTimeInstruction),
    TaskAwaitTimeout(AwaitTimeoutTaskInstruction);

    // An instruction without operands is its own encoding.
    constructor(instruction: Instruction) : this(SelfInstructionCodec(instruction))
}

///////////////////////////////////////////////////////////////////////////
// Self codec
///////////////////////////////////////////////////////////////////////////

private class SelfInstructionCodec<I : Instruction>(private val value: I) : InstructionCodec<I> {

    override fun BufferWriter.write(value: I) = Unit

    override fun BufferReader.read(): I = value
}
