# Project-specific ProGuard / R8 rules.
# Release minification is currently disabled in app/build.gradle.kts (isMinifyEnabled = false).

# Preserve @JavascriptInterface methods invoked from the captcha WebView if R8 is enabled.
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
