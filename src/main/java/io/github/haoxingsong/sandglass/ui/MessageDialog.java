package io.github.haoxingsong.sandglass.ui;

import io.github.haoxingsong.sandglass.model.Theme;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.stage.Stage;

/**
 * 简单的信息 / 错误提示对话框。
 */
public final class MessageDialog {

    private MessageDialog() {
    }

    public static void show(Stage owner, Theme theme, String title, String message) {
        ModalDialog dialog = new ModalDialog(owner, theme, title, 420);

        Label text = new Label(message);
        text.setWrapText(true);
        text.getStyleClass().add("dialog-message");
        dialog.setBody(text);

        Button ok = new Button("知道了");
        ok.getStyleClass().add("primary-button");
        ok.setDefaultButton(true);
        ok.setOnAction(event -> dialog.close());
        dialog.setButtons(ok);
        dialog.show();
    }
}
