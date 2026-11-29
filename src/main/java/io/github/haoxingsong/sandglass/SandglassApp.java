package io.github.haoxingsong.sandglass;

import io.github.haoxingsong.sandglass.ui.MainView;
import io.github.haoxingsong.sandglass.ui.ThemeManager;
import io.github.haoxingsong.sandglass.ui.WindowChrome;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Rectangle2D;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.stage.Screen;
import javafx.stage.Stage;

import java.util.Objects;

/**
 * Sandglass（时之砂）JavaFX 应用入口。
 */
public final class SandglassApp extends Application {

    private Stage stage;
    private MainView view;

    @Override
    public void start(Stage primaryStage) {
        // 关闭窗口只隐藏到托盘，不能因为最后一个窗口隐藏就退出 JavaFX。
        Platform.setImplicitExit(false);
        this.stage = primaryStage;

        view = new MainView(primaryStage);
        Rectangle2D visual = Screen.getPrimary().getVisualBounds();
        double width = Math.min(1180, Math.max(900, visual.getWidth() - 80));
        double height = Math.min(780, Math.max(560, visual.getHeight() - 80));
        Scene scene = new Scene(view, width, height);
        ThemeManager.apply(scene, view.theme());

        primaryStage.setScene(scene);
        primaryStage.setTitle("Sandglass · 时之砂");
        primaryStage.getIcons().addAll(
                new Image(resource("/io/github/haoxingsong/sandglass/images/app-32.png")),
                new Image(resource("/io/github/haoxingsong/sandglass/images/app-64.png")),
                new Image(resource("/io/github/haoxingsong/sandglass/images/app-128.png")),
                new Image(resource("/io/github/haoxingsong/sandglass/images/app-256.png")));
        primaryStage.setMinWidth(880);
        primaryStage.setMinHeight(560);
        primaryStage.show();
        WindowChrome.apply(primaryStage, view.theme());
    }

    private static String resource(String path) {
        return Objects.requireNonNull(SandglassApp.class.getResource(path), path).toExternalForm();
    }

    @Override
    public void stop() {
        if (view != null) {
            view.dispose();
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
