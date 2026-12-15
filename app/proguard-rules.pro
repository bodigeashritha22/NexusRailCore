# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Uncomment this to preserve the line number information for
# debugging stack traces.
#-keepattributes SourceFile,LineNumberTable

# If you keep the line number information, uncomment this to
# hide the original source file name.
# Preserve generic signatures and model classes for Retrofit + Gson in release builds
# Preserve generic type information required by Retrofit
-keepattributes Signature

# Preserve annotations
-keepattributes *Annotation*

# Preserve Retrofit API interface and methods
-keep interface com.nexusrail.core.network.ApiService {
    *;
}

# Preserve Retrofit HTTP annotations
-keepclassmembers,allowshrinking,allowobfuscation interface * {
    @retrofit2.http.* <methods>;
}
-keepattributes Signature,InnerClasses,EnclosingMethod
-keep class com.nexusrail.core.model.** { *; }
-keepclassmembers class com.nexusrail.core.model.** { *; }