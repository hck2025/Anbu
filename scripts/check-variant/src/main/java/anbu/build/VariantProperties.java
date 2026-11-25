package anbu.build;

import java.io.IOException;
import java.io.Reader;
import java.util.Properties;
import java.util.Set;

/** Shared by Gradle configuration and the filtered JVM tests. */
public final class VariantProperties {
    public final String variant;
    public final int versionCode;
    public final String versionName;

    private VariantProperties(String variant, int versionCode, String versionName) {
        this.variant = variant;
        this.versionCode = versionCode;
        this.versionName = versionName;
    }

    public static VariantProperties read(Reader reader) throws IOException {
        Properties values = new Properties();
        values.load(reader);
        if (!values.stringPropertyNames().equals(Set.of("variant", "versionCode", "versionName")))
            throw new IllegalArgumentException("Expected variant, versionCode and versionName only");
        String variant = values.getProperty("variant").trim();
        String name = values.getProperty("versionName").trim();
        int code = Integer.parseInt(values.getProperty("versionCode").trim());
        if (!Set.of("common", "sendto", "send-sms").contains(variant) || code < 1 ||
                !name.matches("[0-9]+\\.[0-9]+\\.[0-9]+"))
            throw new IllegalArgumentException("Invalid variant metadata");
        return new VariantProperties(variant, code, name);
    }
}
