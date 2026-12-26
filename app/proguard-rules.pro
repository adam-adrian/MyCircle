# Keep line numbers for cleaner crash stack traces
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Room entities, enums, and query projection data classes
-keep class id.halaqohku.app.data.db.** { *; }

# Keep BuildConfig fields
-keep class id.halaqohku.app.BuildConfig { *; }
