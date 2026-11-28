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
    public final String privacyPolicyUrl;

    private VariantProperties(String variant, int versionCode, String versionName, String privacyPolicyUrl) {
        this.variant = variant;
        this.versionCode = versionCode;
        this.versionName = versionName;
        this.privacyPolicyUrl = privacyPolicyUrl;
    }

    public static VariantProperties read(Reader reader) throws IOException {
        Properties values = new Properties();
        values.load(reader);
        Set<String> required = Set.of("variant", "versionCode", "versionName");
        Set<String> allowed = Set.of("variant", "versionCode", "versionName", "privacyPolicyUrl");
        if (!values.stringPropertyNames().containsAll(required) ||
                !allowed.containsAll(values.stringPropertyNames()))
            throw new IllegalArgumentException("Expected variant, versionCode, versionName and optional privacyPolicyUrl");
        String variant = values.getProperty("variant").trim();
        String name = values.getProperty("versionName").trim();
        int code = Integer.parseInt(values.getProperty("versionCode").trim());
        if (!Set.of("common", "sendto", "send-sms").contains(variant) || code < 1 ||
                !name.matches("[0-9]+\\.[0-9]+\\.[0-9]+"))
            throw new IllegalArgumentException("Invalid variant metadata");
        String privacyPolicyUrl = values.getProperty("privacyPolicyUrl", "").trim();
        return new VariantProperties(variant, code, name,
                privacyPolicyUrl.startsWith("https://") ? privacyPolicyUrl : "");
    }
}
