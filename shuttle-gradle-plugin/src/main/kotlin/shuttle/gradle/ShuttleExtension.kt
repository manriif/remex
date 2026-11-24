package shuttle.gradle

import org.gradle.api.provider.Property

public abstract class ShuttleExtension {

    // Whether programs record the source line of their statements, so a failing program tells
    // where it stopped. Unset, every compilation records them except release builds.
    public abstract val sourcePositions: Property<Boolean>
}
