# Базовые правила сжатия для приложения "Ямастер"
-keepattributes *Annotation*, InnerClasses, Signature, EnclosingMethod

# Room: сохраняем сущности и сгенерированные классы
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keep class com.yamaster.manager.data.local.entities.** { *; }
-keep class com.yamaster.manager.data.local.Converters { *; }
-dontwarn androidx.room.paging.**

# WorkManager: воркеры создаются по имени класса через рефлексию
-keep public class * extends androidx.work.ListenableWorker { *; }
-keep public class * extends androidx.work.CoroutineWorker { *; }
-keep @androidx.hilt.work.HiltWorker class * { *; }
-keep class **_AssistedFactory { *; }
-dontwarn androidx.work.**

# Hilt / Dagger
-keep class dagger.hilt.** { *; }
-keep class javax.inject.** { *; }
-keep class * extends dagger.hilt.android.internal.managers.ViewComponentManager$FragmentContextWrapper

# Retrofit/OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn retrofit2.**
-keepclasseswithmembers class * {
    @retrofit2.http.* <methods>;
}

# Gson
-keepclassmembers,allowobfuscation class * {
    @com.google.gson.annotations.SerializedName <fields>;
}
-keep class com.google.gson.** { *; }

# ZXing (генерация QR)
-dontwarn com.google.zxing.**
-keep class com.google.zxing.** { *; }

# ML Kit (сканирование QR)
-dontwarn com.google.mlkit.**

# Модели домена, используемые в навигации/сериализации
-keep class com.yamaster.manager.domain.model.** { *; }

# Перечисления статусов/типов — используются в БД
-keepclassmembers enum com.yamaster.manager.** { *; }
