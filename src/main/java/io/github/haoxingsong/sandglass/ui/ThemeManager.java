package io.github.haoxingsong.sandglass.ui;

import io.github.haoxingsong.sandglass.model.Theme;
import javafx.scene.Scene;

import java.net.URL;
import java.util.Objects;

/**
 * 负责把基础样式与主题样式挂载到任意 {@link Scene}（主窗口、对话框共用）。
 */
public final class ThemeManager {

    private static final String BASE_STYLESHEET = "/io/github/haoxingsong/sandglass/css/base.css";

    private ThemeManager() {
    }

    public static void apply(Scene scene, Theme theme) {
        scene.getStylesheets().setAll(
                url(BASE_STYLESHEET),
                url(theme.stylesheet()));
    }

    public static String baseStylesheet() {
        return url(BASE_STYLESHEET);
    }

    private static String url(String resource) {
        URL url = ThemeManager.class.getResource(resource);
        return Objects.requireNonNull(url, "缺少样式资源: " + resource).toExternalForm();
    }
}
