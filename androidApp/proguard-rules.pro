# Ads, UMP and Play Billing ship their own consumer rules.
# Keep line numbers for readable crash stacks in Play Console.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# AdMob pulls in WorkManager with Room 2.2.5, whose consumer rule keeps Room
# database classes but not their constructors. R8 full mode (AGP 9) then strips
# WorkDatabase_Impl.<init>() and the app crashes at startup in
# WorkManagerInitializer ("Failed to create an instance of WorkDatabase").
-keep class * extends androidx.room.RoomDatabase { <init>(); }
