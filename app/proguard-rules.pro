# KasFlo ProGuard / R8 Rules
-keepattributes SourceFile,LineNumberTable
-keepattributes Signature,InnerClasses,EnclosingMethod

# Tesseract4Android & Leptonica JNI native bridges (must preserve class/method names)
-keep class com.googlecode.tesseract.android.** { *; }
-keep class com.googlecode.leptonica.android.** { *; }
-dontwarn com.googlecode.tesseract.android.**
-dontwarn com.googlecode.leptonica.android.**

# Room Entities & Database generated classes
-keep class com.example.data.local.** { *; }

# BroadcastReceivers & Home Screen Widget providers
-keep class com.example.widget.** { *; }
-keep class com.example.data.update.PackageReplacedReceiver { *; }
-keep class com.example.data.update.UpdateInstallResultReceiver { *; }
