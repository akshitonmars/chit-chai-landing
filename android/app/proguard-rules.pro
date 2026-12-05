# Capacitor core and plugin keep rules
-keep class com.getcapacitor.** { *; }
-keep class com.capacitorjs.** { *; }
-keep class io.ionic.** { *; }
-keep class com.outsystems.** { *; }
-keep class com.chitchai.app.** { *; }

# Keep Kotlin reflection / coroutines / annotations
-keep class kotlin.Metadata { *; }
-keepclassmembers class kotlinx.coroutines.** { *; }

# Keep Gson, Play Services, Firebase, MLKit, and AndroidX Startup components
-keep class com.google.gson.** { *; }
-keep class com.google.android.gms.maps.** { *; }
-keep class * extends com.google.android.gms.maps.OnMapsSdkInitializedCallback { *; }
-keep class com.google.maps.android.** { *; }
-keep class com.google.firebase.** { *; }
-keep class com.google.mlkit.** { *; }
-keep class * extends androidx.startup.Initializer { *; }

-keepattributes SourceFile,LineNumberTable,*Annotation*,Signature,InnerClasses,EnclosingMethod
-renamesourcefileattribute SourceFile

-dontwarn com.google.errorprone.annotations.**
-dontwarn javax.annotation.**
-dontwarn org.codehaus.mojo.animal_sniffer.**
