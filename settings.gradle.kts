pluginManagement {
    repositories { google(); mavenCentral(); gradlePluginPortal() }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories { google(); mavenCentral() }
}
rootProject.name = "CinematicLife"
include(
    ":app",
    ":core:common",
    ":core:engine",
    ":core:input",
    ":core:physics",
    ":core:ai",
    ":core:animation",
    ":core:graphics",
    ":core:assets",
    ":core:audio",
    ":core:save",
    ":domain",
    ":data",
    ":feature:gameplay"
)
