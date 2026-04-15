# Moshi / Retrofit
-keepclasseswithmembers class * {
    @com.squareup.moshi.* <methods>;
}
-keep @com.squareup.moshi.JsonClass class *
-keepclassmembers class kotlin.Metadata { *; }
