# Room and Compose supply their consumer rules through their AARs.
# Keep only the generated Room database entry point loaded by reflection.
-keep class com.kghc4232.anbu.data.db.AppDatabase_Impl { public <init>(); }
