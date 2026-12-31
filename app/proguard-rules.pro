# ProGuard / R8 keep rules for Compass

# Keep manifest-declared activities and AppWidgetProvider entry points intact
-keep public class com.example.MainActivity
-keep public class com.example.widget.CompassWidgetConfigureActivity
-keep public class com.example.widget.CompassWidgetProvider {
    public <init>();
}

# Keep ViewModels instantiated via reflection by Lifecycle / Compose viewModel()
-keepclassmembers class * extends androidx.lifecycle.AndroidViewModel {
    public <init>(android.app.Application);
}
-keepclassmembers class * extends androidx.lifecycle.ViewModel {
    public <init>();
}

# Keep enum names and valueOf/values used for SharedPreferences persistence
-keep enum com.example.ui.theme.ThemeMode { *; }
-keep enum com.example.ui.theme.ContrastLevel { *; }
-keep enum com.example.sensor.NorthReference { *; }
-keep enum com.example.sensor.SmoothingMode { *; }
