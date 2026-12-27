# Plasma Browser keeps WebView JavaScript bridges and module entry points.
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
-keep class com.plasmabrowser.app.modules.** { *; }
