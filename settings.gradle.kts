pluginManagement {
    // Convention plugins shared by the library modules (aeapps.android.library)
    includeBuild("build-logic")


    /**
     * The pluginManagement.repositories block configures the
     * repositories Gradle uses to search or download the Gradle plugins and
     * their transitive dependencies. Gradle pre-configures support for remote
     * repositories such as JCenter, Maven Central, and Ivy. You can also use
     * local repositories or define your own remote repositories. The code below
     * defines the Gradle Plugin Portal, Google"s Maven repository,
     * and the Maven Central Repository as the repositories Gradle should use to look for its
     * dependencies.
     */

    repositories {
        gradlePluginPortal()
        google()
        mavenCentral()
        maven (url = "https://jitpack.io")
    }
}
@Suppress("UnstableApiUsage")
dependencyResolutionManagement {

    /**
     * The dependencyResolutionManagement.repositories
     * block is where you configure the repositories and dependencies used by
     * all modules in your project, such as libraries that you are using to
     * create your application. However, you should configure module-specific
     * dependencies in each module-level build.gradle file. For new projects,
     * Android Studio includes Google's Maven repository and the Maven Central
     * Repository by default, but it does not configure any dependencies (unless
     * you select a template that requires some).
     */

    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven ( url = "https://jitpack.io" )
    }
}
rootProject.name = "lib-aeapps"

include (":models")
include (":ui")
include (":utilities")
include (":contacts")
include (":contacts-picker")
include (":permissions")
include (":billing")
include (":support")
include (":tipjar")
include (":preferences")
include (":app-update")
include (":review")
include (":testing")
include (":aeapps")

include (":sample")

project(":models").projectDir = file("modules/models")
project(":ui").projectDir = file("modules/ui")
project(":utilities").projectDir = file("modules/utilities")
project(":contacts").projectDir = file("modules/contacts")
project(":contacts-picker").projectDir = file("modules/contacts-picker")
project(":permissions").projectDir = file("modules/permissions")
project(":billing").projectDir = file("modules/billing")
project(":support").projectDir = file("modules/support")
project(":tipjar").projectDir = file("modules/tipjar")
project(":preferences").projectDir = file("modules/preferences")
project(":app-update").projectDir = file("modules/app-update")
project(":review").projectDir = file("modules/review")
project(":testing").projectDir = file("modules/testing")

project(":aeapps").projectDir = file("modules/aeapps")

