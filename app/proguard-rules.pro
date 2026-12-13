# Preserve line numbers and source file names for Play Console crash symbolication
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Sherpa-ONNX native JNI classes and callbacks
-keep class com.k2fsa.sherpa.onnx.** { *; }
-dontwarn com.k2fsa.sherpa.onnx.**

# Google Play Billing Library
-keep class com.android.billingclient.api.** { *; }

# Room entities, DAOs, and generated implementations
-keep class com.example.data.local.** { *; }
-keep class * extends androidx.room.RoomDatabase
-dontwarn androidx.room.paging.**

# AI models & Colosseum domain models
-keep class com.example.data.ai.** { *; }
-keep class com.example.data.colosseum.** { *; }

# Firebase AI Logic & App Check
-keep class com.google.firebase.** { *; }
-dontwarn com.google.firebase.**
-dontwarn kotlinx.coroutines.**
