package shuttle.compiler.fir.service.check

import org.jetbrains.kotlin.diagnostics.DiagnosticReporter
import org.jetbrains.kotlin.diagnostics.reportOn
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.analysis.checkers.context.CheckerContext
import org.jetbrains.kotlin.fir.analysis.checkers.declaration.FirDeclarationChecker
import org.jetbrains.kotlin.fir.analysis.checkers.unsubstitutedScope
import org.jetbrains.kotlin.fir.declarations.FirRegularClass
import org.jetbrains.kotlin.fir.declarations.getAnnotationByClassId
import org.jetbrains.kotlin.fir.declarations.hasAnnotation
import org.jetbrains.kotlin.fir.declarations.utils.isAbstract
import org.jetbrains.kotlin.fir.delegatedWrapperData
import org.jetbrains.kotlin.fir.moduleData
import org.jetbrains.kotlin.fir.resolve.toRegularClassSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirNamedFunctionSymbol
import org.jetbrains.kotlin.fir.types.isSomeFunctionType
import org.jetbrains.kotlin.fir.types.isSuspendOrKSuspendFunctionType
import org.jetbrains.kotlin.platform.JsPlatform
import org.jetbrains.kotlin.platform.WasmPlatform
import shuttle.compiler.Shuttle
import shuttle.compiler.fir.ShuttleErrors
import shuttle.compiler.fir.service.ServiceFunction
import shuttle.compiler.fir.service.implementedService

// A callback of the client that is not suspend makes the server wait for the client on a thread
// of its own. So the function taking one is implemented @Blocking, like Kotlin's runBlocking needs
// a thread, and never by a server compiled for JS or Wasm, where nothing could wait. A client
// calls it from any platform, the callback running on its side.
internal object WaitingCallbackChecker : FirDeclarationChecker<FirRegularClass>(Common) {

    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(declaration: FirRegularClass) {
        val session = context.session
        val serverService = Shuttle.Annotation.ServerService.classId
        val annotation = declaration.getAnnotationByClassId(serverService, session) ?: return
        val service = declaration.symbol.implementedService(session) ?: return
        val waiting = service.functions.filter { it.signature.waitingCallback != null }

        if (waiting.isEmpty()) {
            return
        }

        val threadless = session.moduleData.platform.componentPlatforms.any { platform ->
            platform is JsPlatform || platform is WasmPlatform
        }

        waiting.forEach { function ->
            if (threadless) {
                val error = ShuttleErrors.CALLBACK_WITHOUT_THREADS
                reporter.reportOn(annotation.source, error, function.name)

                return@forEach
            }

            declaration.implementations(function).forEach { implementation ->
                if (!implementation.blocking(declaration, session)) {
                    reporter.reportOn(
                        implementation.source ?: annotation.source,
                        ShuttleErrors.CALLBACK_NOT_BLOCKING,
                        function.name
                    )
                }
            }
        }
    }

    // The functions that may implement it: its name, its parameters, the receiver first, and a
    // function type that is not suspend where its callback is.
    context(context: CheckerContext)
    private fun FirRegularClass.implementations(
        function: ServiceFunction
    ): List<FirNamedFunctionSymbol> {
        val signature = function.signature
        val receivers = if (signature.receiver != null) 1 else 0
        val count = receivers + signature.parameters.size
        val callback = receivers + signature.parameters.indexOf(signature.waitingCallback)
        val session = context.session
        val found = mutableListOf<FirNamedFunctionSymbol>()

        symbol.unsubstitutedScope().processFunctionsByName(function.name) { candidate ->
            val parameters = candidate.valueParameterSymbols
            val type = parameters.getOrNull(callback)?.resolvedReturnType

            val waits = type != null && type.isSomeFunctionType(session) &&
                    !type.isSuspendOrKSuspendFunctionType(session)

            if (!candidate.isAbstract && parameters.size == count && waits) {
                found += candidate
            }
        }

        return found
    }

    // Marked itself, or its class, or for a delegated member the function it calls or the
    // declared class of its delegate, like the server registers it.
    private fun FirNamedFunctionSymbol.blocking(
        server: FirRegularClass,
        session: FirSession
    ): Boolean {
        val blocking = Shuttle.Annotation.Blocking.classId

        if (hasAnnotation(blocking, session) || server.symbol.hasAnnotation(blocking, session)) {
            return true
        }

        val wrapped = delegatedWrapperData?.wrapped?.symbol ?: return false
        val owner = wrapped.dispatchReceiverType?.toRegularClassSymbol(session)

        return wrapped.hasAnnotation(blocking, session) ||
                owner?.hasAnnotation(blocking, session) == true
    }
}
