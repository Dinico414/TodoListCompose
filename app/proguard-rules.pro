# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# Preserve line numbers for better crash reporting
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# ---------------------------------------------------------------------------
# Firestore + kotlinx.serialization model protection
#
# Firestore maps documents to objects by REFLECTING ON FIELD NAMES, so R8 must
# not rename the model properties (`title` must stay `title`, not become `b`).
#
# These rules deliberately mirror the set that is proven working in the Notes
# app. An earlier version of this file added broad `kotlinx.serialization.**`
# and `com.xenonware.todolist.**` keeps, which kept the serialization runtime
# *and* the whole app from being optimized and broke serialization at runtime.
# Scope stays narrow on purpose.
# ---------------------------------------------------------------------------

# Firestore keep rules
-keepattributes Signature
-keepattributes *Annotation*
-keepattributes InnerClasses
-keep class com.google.firebase.firestore.** { *; }

# Keep data classes used with Firestore: preserves field names (required for
# reflection) and the no-arg constructor that Firestore requires.
-keep class com.xenonware.todolist.viewmodel.classes.** { *; }
-keepclassmembers class com.xenonware.todolist.viewmodel.classes.** {
    <init>(...);
    <fields>;
    <methods>;
}

# Keep enums used with Firestore/Serialization: constants are stored by name.
-keepclassmembers enum com.xenonware.todolist.viewmodel.classes.** {
    *;
}

# Kotlinx Serialization keep rules
-keepattributes *Annotation*, InnerClasses
-keep class kotlinx.serialization.json.** { *; }
-keepclassmembers class com.xenonware.todolist.viewmodel.classes.** {
    *** Companion;
}
-keep @kotlinx.serialization.Serializable class com.xenonware.todolist.viewmodel.classes.** { *; }
