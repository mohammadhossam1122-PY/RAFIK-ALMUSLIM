# Proguard Rules for Rafiq Al-Muslim
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Room database
-keep class * extends androidx.room.RoomDatabase
-dontwarn androidx.room.paging.**

# Moshi and Retrofit
-keepclassmembers class * {
    @com.squareup.moshi.* <fields>;
}
-keep class com.squareup.moshi.** { *; }
-dontwarn com.squareup.moshi.**

# Coroutines
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-dontwarn kotlinx.coroutines.**

# App Data Models
-keep class com.example.data.model.** { *; }
-keep class com.rafiqalmuslim.app.data.model.** { *; }
