plugins { java }

java {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
}
sourceSets.main { java.srcDir("../scripts/check-variant/src/main/java") }
