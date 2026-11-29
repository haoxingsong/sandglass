package io.github.haoxingsong.sandglass.ui;

import io.github.haoxingsong.sandglass.model.Theme;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.stage.Stage;

/**
 * 通用确认对话框（删除、退出等）。
 */
public final class ConfirmDialog {

    private ConfirmDialog() {
    }

    public static void show(Stage owner, Theme theme, String title, String message,
                            String confirmText, Runnable onConfirm) {
        ModalDialog dialog = new ModalDialog(owner, theme, title, 420);

        Label text = new Label(message);
        text.setWrapText(true);
        text.getStyleClass().add("dialog-message");
        dialog.setBody(text);

        Button cancel = new Button("取消");
        cancel.getStyleClass().add("ghost-button");
        cancel.setOnAction(event -> dialog.close());

        Button confirm = new Button(confirmText);
        confirm.getStyleClass().add("danger-button");
        confirm.setOnAction(event -> {
            dialog.close();
            onConfirm.run();
        });

        dialog.setButtons(cancel, confirm);
        dialog.show();
    }
}
