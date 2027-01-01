pluginManagement {
    repositories { google(); mavenCentral(); gradlePluginPortal() }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories { google(); mavenCentral() }
}
rootProject.name = "SainikSchoolPrep"
// core: content, learning engine, tracing and save format in plain Kotlin (no Android), unit-tested on the JVM.
// app: the Android app (Jetpack Compose screens, audio, storage).
include(":core")
include(":app")

// Fonts. The app's text font, Synonym, may not be passed on, so it is not in this repository: tools/get_fonts.sh gets
// it from Fontshare into fonts/brand (git ignores it). Without it the build uses Hind (fonts/open, SIL OFL).
// The copies below are made before every build. A release passes -PrequireBrandFonts=true, and stops without Synonym.
run {
    val fonts = mapOf("medium" to "Medium", "semibold" to "SemiBold", "bold" to "Bold")
    val brand = fonts.keys.associateWith { file("fonts/brand/synonym_$it.otf") }
    val haveBrand = brand.values.all { it.isFile }
    if (!haveBrand && providers.gradleProperty("requireBrandFonts").orNull == "true")
        throw GradleException("Synonym is missing: run bash tools/get_fonts.sh, then build again.")
    val places = mapOf("app/src/main/res/font" to fonts.keys)
    for ((folder, weights) in places) for (w in weights) {
        val from = if (haveBrand) brand.getValue(w) else file("fonts/open/Hind-${fonts[w]}.ttf")
        val to = file("$folder/synonym_$w.otf")
        if (!to.isFile || !to.readBytes().contentEquals(from.readBytes())) from.copyTo(to, overwrite = true)
    }
}
