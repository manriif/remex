package remex.gradle

import org.gradle.api.provider.Property

/**
 * Configures Remex in a project, as the `remex { }` extension.
 *
 * ```kotlin
 * remex {
 *     // Records the source lines of programs in release builds too
 *     sourcePositions = true
 * }
 * ```
 */
public abstract class RemexExtension {

    /**
     * Whether programs record the source line of their statements, so that a failing program tells
     * where it stopped. When it is unset, every compilation records them except release builds.
     */
    public abstract val sourcePositions: Property<Boolean>
}
