package shuttle.builtin

import shuttle.annotation.Environment

@Environment(
    CoreService::class,
    IntService::class,
    StringService::class
)
public interface BuiltinEnvironment {

    public val core: CoreService
    public val int: IntService
    public val string: StringService
}