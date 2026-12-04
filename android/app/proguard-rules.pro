# Capacitor core keep rules are included from :capacitor-android consumer rules.
# Additional keep rules for official Capacitor Android plugins & libraries.
-keep class com.getcapacitor.** { *; }
-keep class com.capacitorjs.** { *; }
-keep class io.ionic.** { *; }
-keep class com.chitchai.app.** { *; }

-keepattributes SourceFile,LineNumberTable,*Annotation*,Signature,InnerClasses,EnclosingMethod
-renamesourcefileattribute SourceFile

-dontwarn com.google.errorprone.annotations.**
-dontwarn javax.annotation.**
-dontwarn org.codehaus.mojo.animal_sniffer.**
