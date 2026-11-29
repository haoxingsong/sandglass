package io.github.haoxingsong.sandglass.util;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * 应用版本号：构建时由 Maven 资源过滤写入 version.properties。
 */
public final class AppVersion {

    public static final String VERSION = load();

    private AppVersion() {
    }

    private static String load() {
        try (InputStream in = AppVersion.class.getResourceAsStream(
                "/io/github/haoxingsong/sandglass/version.properties")) {
            if (in == null) {
                return "0.0.0";
            }
            Properties properties = new Properties();
            properties.load(in);
            String version = properties.getProperty("version", "").trim();
            return version.isEmpty() ? "0.0.0" : version;
        } catch (IOException exception) {
            return "0.0.0";
        }
    }
}
