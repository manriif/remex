package shuttle.builtin

public interface BuiltinEnvironment {

    public val core: CoreService
    public val int: IntService
    public val string: StringService
}