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

// Compile against the Xenon-Commons source checkout
includeBuild("D:/Dokumente/GitHub/Xenon-Commons") {
    dependencySubstitution {
        substitute(module("com.github.Dinico414:Xenon-Commons"))
            .using(project(":app:mylibrary"))
    }
}
 