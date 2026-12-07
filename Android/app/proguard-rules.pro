# R8 reads these on top of proguard-android-optimize.txt. Compose, libsu and the
# coroutines library ship their own consumer rules, so nothing here keeps them whole;
# the Application class, the activity, the tile service and the receiver are kept by
# the manifest.

# The root helper calls main by name from app_process, not from Java, so R8
# cannot see the caller.
-keep class com.virtualap.app.NativeTether {
    public static void main(java.lang.String[]);
}

# Verbose logging is dead weight in a release build.
-assumenosideeffects class android.util.Log {
    public static *** d(...);
    public static *** v(...);
    public static *** i(...);
}
