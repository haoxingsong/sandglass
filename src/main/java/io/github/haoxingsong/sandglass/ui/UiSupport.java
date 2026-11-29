package io.github.haoxingsong.sandglass.ui;

import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.util.Duration;

import java.net.URL;
import java.util.Objects;

/**
 * 一些复用的 UI 小工具。
 */
public final class UiSupport {

    private static final String TOOLTIP_STYLE = """
            -fx-background-color: #232833;
            -fx-text-fill: #E9EBEF;
            -fx-font-size: 11.5px;
            -fx-background-radius: 8;
            -fx-padding: 6 9 6 9;
            """;

    private UiSupport() {
    }

    public static String resourceUrl(String resource) {
        URL url = UiSupport.class.getResource(resource);
        return Objects.requireNonNull(url, "缺少资源: " + resource).toExternalForm();
    }

    public static Image image(String resource) {
        return new Image(resourceUrl(resource));
    }

    public static ImageView imageView(String resource, double size) {
        ImageView view = new ImageView(image(resource));
        view.setFitWidth(size);
        view.setFitHeight(size);
        view.setPreserveRatio(true);
        view.setSmooth(true);
        return view;
    }

    public static Button iconButton(String iconPath, String tooltip, Runnable action) {
        Button button = new Button();
        button.setGraphic(Icons.of(iconPath, 17));
        button.getStyleClass().add("icon-button");
        button.setFocusTraversable(false);
        attachTooltip(button, tooltip);
        if (action != null) {
            button.setOnAction(event -> action.run());
        }
        return button;
    }

    public static Button actionsButton(String iconPath, String tooltip, Runnable action) {
        Button button = iconButton(iconPath, tooltip, action);
        button.getStyleClass().add("action-button");
        return button;
    }

    public static void attachTooltip(javafx.scene.control.Control control, String text) {
        if (text == null || text.isBlank()) {
            return;
        }
        Tooltip tooltip = new Tooltip(text);
        tooltip.setShowDelay(Duration.millis(380));
        tooltip.setStyle(TOOLTIP_STYLE);
        control.setTooltip(tooltip);
    }

    public static HBox chip(String text, String styleClass) {
        Label label = new Label(text);
        label.getStyleClass().add("chip");
        if (styleClass != null) {
            label.getStyleClass().add(styleClass);
        }
        HBox box = new HBox(label);
        box.setAlignment(Pos.CENTER_LEFT);
        return box;
    }
}
