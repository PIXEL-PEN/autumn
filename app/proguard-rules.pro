# Add project specific ProGuard rules here.
# By default, the flags in this file are appended to flags specified
# in /Users/jeff/Development/android-sdk/tools/proguard/proguard-android.txt
# You can edit the include path and order by changing the proguardFiles
# directive in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# Add any project specific keep options here:

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}


# > Task :app:minifyFlavorAtestReleaseWithR8 FAILED
# ERROR: Missing classes detected while running R8. Please add the missing classes or apply additional keep rules that are generated in /home/runner/work/markor/markor/app/build/outputs/mapping/flavorAtestRelease/missing_rules.txt.
# ERROR: R8: Missing class java.awt.AlphaComposite (referenced from: java.awt.image.BufferedImage com.vladsch.flexmark.util.ImageUtils.makeRoundedCorner(java.awt.image.BufferedImage, int, int) and 1 other context)
-ignorewarnings

# ---- Autumn ----------------------------------------------------------------------------------
# Shrink and optimise, but keep names. Several things below are reached by name at runtime, and
# a release crash should be readable without a mapping file.
-dontobfuscate

# Shrink only: no optimisation. R8's optimiser merges classes it thinks are interchangeable, and
# it merged flexmark's parser factories into one another (and into an unrelated class), which
# broke flexmark's dependency resolver on start: every note and the HTML export crashed with
# "Dependent class ... is duplicated". Removing unused code is what makes the APK smaller; the
# optimiser adds little here and is where the risk is.
-dontoptimize

# The Markdown library identifies its parts by class at runtime (extensions, block and inline
# parser factories, node renderers), so it is kept whole.
-keep class com.vladsch.flexmark.** { *; }

# BuildConfig is read through reflection by name (GsContextUtils.getBuildConfigValue and
# getBuildConfigFields), so R8 cannot see that its fields are used.
-keep class net.pixelpen.journal.BuildConfig { *; }

# MainActivity lowers the pager's swipe sensitivity through these private fields, by name.
-keepclassmembers class androidx.viewpager2.widget.ViewPager2 { *** mRecyclerView; }
-keepclassmembers class androidx.recyclerview.widget.RecyclerView { int mTouchSlop; }

# The note view's JavaScript bridge; the default rules keep @JavascriptInterface methods, and
# this keeps the class they live in from being merged away.
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
