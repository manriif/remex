package shuttle.client.environment

import shuttle.builtin.BuiltinEnvironment
import shuttle.client.function.FunctionFactory

public interface ClientEnvironment : BuiltinEnvironment {

    ///////////////////////////////////////////////////////////////////////////
    // Factory
    ///////////////////////////////////////////////////////////////////////////

    public interface Factory<Environment : ClientEnvironment> {

        public fun create(factory: FunctionFactory): Environment
    }
}