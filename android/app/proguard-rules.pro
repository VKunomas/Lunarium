-keepattributes JavascriptInterface
-keepattributes *Annotation*

-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

-keep class app.mooncover.MainActivity$AppBridge {
    <methods>;
}

-keep class app.mooncover.MainActivity {
    *;
}

-keep class app.mooncover.UpdateChecker {
    *;
}

-keep interface app.mooncover.UpdateChecker$Callback {
    *;
}
