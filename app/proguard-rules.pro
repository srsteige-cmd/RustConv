# Keep JNA classes and callbacks required by UniFFI at runtime
-keep class com.sun.jna.** { *; }
-keep class * implements com.sun.jna.Library { *; }
-keep class * extends com.sun.jna.Structure { *; }
-keep class * implements com.sun.jna.Callback { *; }
-dontwarn com.sun.jna.**
-dontwarn java.awt.**

# Keep generated UniFFI bindings
-keep class uniffi.** { *; }
