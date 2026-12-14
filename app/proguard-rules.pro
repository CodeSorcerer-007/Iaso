# Keep Kotlin Serialization generated serializers & companions
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.SerializationKt
-keep,includedescriptorclasses class com.iaso.app.core.backup.**$$serializer { *; }
-keepclassmembers class com.iaso.app.core.backup.** {
    *** Companion;
}
-keepclasseswithmembers class com.iaso.app.core.backup.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Room entities & DAOs
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**
