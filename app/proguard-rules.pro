# Room and Compose supply their consumer rules through their AARs.
# Keep only the generated Room database entry point loaded by reflection.
-keep class com.kghc4232.anbu.data.db.AppDatabase_Impl { public <init>(); }
# WorkManager also opens its generated Room database through a reflected constructor.
-keep class androidx.work.impl.WorkDatabase_Impl { public <init>(); }
