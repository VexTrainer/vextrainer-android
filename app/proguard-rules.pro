# Moshi
-keep class com.vextrainer.android.data.remote.dto.** { *; }
-keep @com.squareup.moshi.JsonClass class * { *; }
# Error-prone annotations used by Tink — not needed at runtime, suppress R8 warnings
-dontwarn com.google.errorprone.annotations.**
-keep class com.google.errorprone.annotations.** { *; }
-keepclassmembers class * {
    @com.squareup.moshi.FromJson *;
    @com.squareup.moshi.ToJson *;
}

# Retrofit
-keepattributes Signature, Exceptions, *Annotation*
-keep class retrofit2.** { *; }
-keepclassmembers,allowshrinking,allowobfuscation interface * {
    @retrofit2.http.* <methods>;
}

# OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**

# Hilt
-keep class dagger.hilt.** { *; }
-keep @dagger.hilt.android.lifecycle.HiltViewModel class * extends androidx.lifecycle.ViewModel { *; }

# Crashlytics: keep file names and line numbers so crash reports point at real lines
-keepattributes SourceFile,LineNumberTable
-keep public class * extends java.lang.Exception

# Kotlin
-keep class kotlin.Metadata { *; }

# Credential Manager (Sign in with Google): keep the Play services provider R8 would otherwise drop
-if class androidx.credentials.CredentialManager
-keep class androidx.credentials.playservices.** {
  *;
}
