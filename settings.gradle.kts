pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven { url = uri("https://jitpack.io") }
    }
}

rootProject.name = "ToDo-List"
include(":app")

// ── Xenon-Commons source toggle ────────────────────────────────────────────────────────────
// Switch between the local source checkout and the published JitPack artifact with a single
// property, instead of commenting this block in and out:
//
//   gradle.properties            xenonCommonsLocal=true|false
//   command line                 ./gradlew :app:assembleDebug -PxenonCommonsLocal=false
//
// true  -> builds the library from `xenonCommonsPath` (edit + debug it from this IDE)
// false -> resolves com.github.Dinico414:Xenon-Commons from JitPack as normal
//
// The substitution must be explicit: the module publishes as `com.xenon.commons:mylibrary` while
// this app asks for `com.github.Dinico414:Xenon-Commons`, so Gradle's automatic coordinate match
// never fires.
//
// `false` is the safe default for anyone who does not have the checkout.
val xenonCommonsLocal = providers.gradleProperty("xenonCommonsLocal")
    .map(String::toBoolean)
    .getOrElse(false)
val xenonCommonsPath = providers.gradleProperty("xenonCommonsPath")
    .getOrElse("D:/Dokumente/GitHub/Xenon-Commons")

if (xenonCommonsLocal) {
    includeBuild(xenonCommonsPath) {
        dependencySubstitution {
            substitute(module("com.github.Dinico414:Xenon-Commons"))
                .using(project(":app:mylibrary"))
        }
    }
}
 