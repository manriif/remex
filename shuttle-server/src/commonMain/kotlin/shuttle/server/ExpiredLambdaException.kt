package shuttle.server

// A lambda a program passed, called once the session that ran the program ended. A server
// implementation storing lambdas turns it into its own failure or default.
public class ExpiredLambdaException internal constructor() :
    IllegalStateException("The session of this lambda ended")
