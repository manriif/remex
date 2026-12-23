package remex.compiler.runners

/**
 * Compiles a module that declares services and models without the client nor the server on its
 * classpath, like the one that a client module and a server module share. So what the plugin
 * generates there reaches neither.
 */
open class AbstractJvmSharedModuleTest : AbstractJvmIrTextTest() {

    override val shared: Boolean
        get() = true
}
