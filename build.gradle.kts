// Top-level build file where you can add configuration options common to all subprojects/modules.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
}

// ktlint runs from its CLI: the Gradle plugin does not see the sources of an AGP 9 module.
val ktlint by configurations.creating

dependencies {
    ktlint(variantOf(libs.ktlint.cli) { classifier("all") })
}

val ktlintSources = listOf("**/*.kt", "**/*.kts", "!**/build/**")

tasks.register<JavaExec>("ktlintCheck") {
    description = "Runs ktlint on all Kotlin sources."
    group = "verification"
    classpath = ktlint
    mainClass = "com.pinterest.ktlint.Main"
    args(ktlintSources)
}

tasks.register<JavaExec>("ktlintFormat") {
    description = "Fixes the Kotlin style violations ktlint can fix."
    group = "formatting"
    classpath = ktlint
    mainClass = "com.pinterest.ktlint.Main"
    args("--format")
    args(ktlintSources)
}

tasks.register<Copy>("copyGitHooks") {
    description = "Copy the git hooks from the scripts to the .git/hooks folder."
    group = "git hooks"
    from(file("${rootProject.rootDir}/scripts")) { include("pre-commit.sh", "commit-msg.sh") }
    into(file("${rootProject.rootDir}/.git/hooks"))
    rename { it.removeSuffix(".sh") }
    filePermissions { unix("rwxr-xr-x") }
}

// Ensure hooks are installed every time you build
tasks.named("prepareKotlinBuildScriptModel") {
    dependsOn("copyGitHooks")
}
