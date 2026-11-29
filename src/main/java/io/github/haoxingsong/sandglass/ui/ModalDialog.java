package io.github.haoxingsong.sandglass.ui;

import io.github.haoxingsong.sandglass.model.Theme;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

/**
 * 无系统边框的模态对话框基类：圆角面板、柔和阴影、可拖动、ESC 关闭。
 */
public class ModalDialog {

    private final Stage owner;
    private final Stage stage = new Stage();
    private final Scene scene;
    private final VBox body = new VBox(14);
    private final HBox footer = new HBox(10);

    private double dragOffsetX;
    private double dragOffsetY;

    public ModalDialog(Stage owner, Theme theme, String title, double width) {
        this.owner = owner;

        stage.initOwner(owner);
        stage.initModality(Modality.APPLICATION_MODAL);
        stage.initStyle(StageStyle.TRANSPARENT);
        stage.setTitle(title);
        stage.setResizable(false);

        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("dialog-title");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button closeButton = UiSupport.iconButton(Icons.CLOSE, "关闭", this::close);

        HBox header = new HBox(10, titleLabel, spacer, closeButton);
        header.getStyleClass().add("dialog-header");
        header.setAlignment(Pos.CENTER_LEFT);

        body.getStyleClass().add("dialog-body");

        footer.getStyleClass().add("dialog-footer");
        footer.setAlignment(Pos.CENTER_RIGHT);

        VBox surface = new VBox(header, body, footer);
        surface.getStyleClass().add("dialog-surface");
        surface.setPrefWidth(width);
        surface.setMaxWidth(width);

        StackPane root = new StackPane(surface);
        root.getStyleClass().add("dialog-root");
        root.setPadding(new Insets(30));

        scene = new Scene(root);
        scene.setFill(Color.TRANSPARENT);
        ThemeManager.apply(scene, theme);
        scene.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ESCAPE) {
                close();
            }
        });

        header.setOnMousePressed(event -> {
            dragOffsetX = event.getScreenX() - stage.getX();
            dragOffsetY = event.getScreenY() - stage.getY();
        });
        header.setOnMouseDragged(event -> {
            stage.setX(event.getScreenX() - dragOffsetX);
            stage.setY(event.getScreenY() - dragOffsetY);
        });

        stage.setScene(scene);
    }

    public void setBody(Node content) {
        body.getChildren().setAll(content);
    }

    public void setButtons(Node... buttons) {
        footer.getChildren().setAll(buttons);
    }

    public void show() {
        stage.sizeToScene();
        stage.show();
        if (owner != null && owner.isShowing()) {
            stage.setX(Math.round(owner.getX() + (owner.getWidth() - stage.getWidth()) / 2));
            stage.setY(Math.round(owner.getY() + (owner.getHeight() - stage.getHeight()) / 2));
        }
    }

    public void close() {
        stage.close();
    }

    public Stage stage() {
        return stage;
    }

    public Scene scene() {
        return scene;
    }
}
