# Room
-keep @androidx.room.Entity class * { *; }
-keepclassmembers @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao class * { *; }
-keepclassmembers @androidx.room.Dao class * { *; }
-keep class * extends androidx.room.RoomDatabase { *; }
-keep class androidx.room.** { *; }

# Hilt
-keep class dagger.hilt.** { *; }
-keep @dagger.hilt.android.HiltAndroidApp class * { *; }
-keep @dagger.hilt.android.AndroidEntryPoint class * { *; }

# Kotlinx Serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keep,includedescriptorclasses class com.pospulse.**$$serializer { *; }
-keepclassmembers class com.pospulse.** {
    *** Companion;
}
-keepclasseswithmembers class com.pospulse.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Enums (used in Room TypeConverters)
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# BCrypt
-keep class org.mindrot.** { *; }
-keep class org.mindrot.jbcrypt.BCrypt { *; }

# iText7 PDF
-dontwarn com.itextpdf.**
-keep class com.itextpdf.** { *; }
-dontwarn org.bouncycastle.**
-keep class org.bouncycastle.** { *; }

# ML Kit
-keep class com.google.mlkit.** { *; }
-dontwarn com.google.mlkit.**

# CameraX
-keep class androidx.camera.** { *; }

# Coil
-dontwarn coil.**

# Kotlin coroutines
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}

# Keep Parcelable
-keepclassmembers class * implements android.os.Parcelable {
    public static final android.os.Parcelable$Creator CREATOR;
}

# General
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
