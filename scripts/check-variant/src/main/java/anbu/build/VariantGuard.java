package anbu.build;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipFile;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Element;

/** Fail closed on source, merged manifest, library provenance and packaged permissions. */
public final class VariantGuard {
    private static final String ANDROID = "http://schemas.android.com/apk/res/android";
    private static final Set<String> COMMON_FORBIDDEN = Set.of(
        "SEND_SMS", "SmsManager", "sendTextMessage", "sendMultipartTextMessage", "INTERNET");
    private static final Set<String> AUTO_FORBIDDEN = Set.of(
        "READ_SMS", "RECEIVE_SMS", "RECEIVE_MMS", "RECEIVE_WAP_PUSH", "READ_PHONE_STATE", "INTERNET");

    private static boolean automatic(String variant) { return "send-sms".equals(variant); }
    private static void require(boolean condition, String reason) {
        if (!condition) throw new IllegalStateException("Variant guard: " + reason);
    }
    public static void sources(Path source, String variant) throws IOException {
        Set<String> forbidden = automatic(variant) ? AUTO_FORBIDDEN : COMMON_FORBIDDEN;
        int declarations = 0;
        try (var paths = Files.walk(source)) {
            for (Path path : (Iterable<Path>) paths.filter(Files::isRegularFile)::iterator) {
                String text = Files.readString(path, StandardCharsets.ISO_8859_1);
                for (String token : forbidden)
                    require(!text.contains(token), "forbidden token " + token + " in " + source.relativize(path));
                if (path.getFileName().toString().equals("AndroidManifest.xml"))
                    declarations += permissions(Files.readAllBytes(path)).stream()
                        .filter("android.permission.SEND_SMS"::equals).count();
            }
        }
        require(declarations == (automatic(variant) ? 1 : 0), "unexpected source messaging permission count");
    }
    public static void manifest(Path file, String variant) throws IOException {
        checkPermissions(permissions(Files.readAllBytes(file)), variant);
    }
    public static void library(Path file) throws IOException {
        try (ZipFile zip = new ZipFile(file.toFile())) {
            var entry = zip.getEntry("AndroidManifest.xml");
            require(entry != null, "library manifest missing: " + file.getFileName());
            try (var input = zip.getInputStream(entry)) {
                for (String permission : permissions(input.readAllBytes()))
                    require(!messaging(permission), "library messaging permission: " + file.getFileName());
            }
        }
    }
    public static void apk(String output, String variant) {
        List<String> permissions = new ArrayList<>();
        for (String line : output.split("\\R")) {
            if (!line.trim().startsWith("uses-permission")) continue;
            Matcher matcher = Pattern.compile("name='([^']+)'").matcher(line);
            require(matcher.find(), "unrecognized packaged permission output");
            permissions.add(matcher.group(1));
        }
        require(!permissions.isEmpty(), "empty packaged permission output");
        checkPermissions(permissions, variant);
    }
    private static void checkPermissions(List<String> permissions, String variant) {
        require(permissions.stream().filter("android.permission.SEND_SMS"::equals).count() ==
            (automatic(variant) ? 1 : 0), "unexpected packaged/merged messaging permission count");
        for (String permission : permissions) {
            String name = permission.substring(permission.lastIndexOf('.') + 1);
            require(!name.equals("INTERNET"), "network permission");
            if (automatic(variant)) {
                require(!AUTO_FORBIDDEN.contains(name), "forbidden permission " + name);
                require(!messaging(permission) || name.equals("SEND_SMS"), "unexpected messaging permission " + name);
            } else require(!name.equals("SEND_SMS"), "messaging permission");
        }
    }
    private static boolean messaging(String name) {
        return name.contains("SMS") || name.contains("MMS") || name.contains("WAP_PUSH");
    }
    private static List<String> permissions(byte[] xml) {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(true);
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            var document = factory.newDocumentBuilder().parse(new ByteArrayInputStream(xml));
            var elements = document.getElementsByTagName("*");
            List<String> permissions = new ArrayList<>();
            for (int i = 0; i < elements.getLength(); i++) {
                Element element = (Element) elements.item(i);
                if (element.getTagName().startsWith("uses-permission"))
                    permissions.add(element.getAttributeNS(ANDROID, "name"));
            }
            return permissions;
        } catch (Exception error) { throw new IllegalStateException("Variant guard: unreadable manifest", error); }
    }
}
