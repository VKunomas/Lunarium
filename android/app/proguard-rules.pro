-keepattributes *Annotation*

-keep class app.lunarium.UpdateChecker {
    *;
}

-keep interface app.lunarium.UpdateChecker$Callback {
    *;
}

-keep class * extends android.appwidget.AppWidgetProvider {
    *;
}

-keep class * extends androidx.glance.appwidget.GlanceAppWidgetReceiver {
    *;
}

-keep class * extends androidx.glance.appwidget.GlanceAppWidget {
    <init>(...);
}

-keep class * implements androidx.glance.appwidget.action.ActionCallback {
    public <init>();
    *;
}

-keep class app.lunarium.widget.CycleWidgetOpacityAction {
    public <init>();
    *;
}
