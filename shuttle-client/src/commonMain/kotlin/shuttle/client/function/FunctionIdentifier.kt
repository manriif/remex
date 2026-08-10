package shuttle.client.function

public interface FunctionIdentifier {

    public val identifier: Short
}

///////////////////////////////////////////////////////////////////////////
// Factory
///////////////////////////////////////////////////////////////////////////

public fun FunctionIdentifier(identifier: Short): FunctionIdentifier =
    DefaultFunctionIdentifier(identifier)