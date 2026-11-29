package io.github.haoxingsong.sandglass.ui;

import io.github.haoxingsong.sandglass.model.Theme;
import io.github.haoxingsong.sandglass.update.UpdateInfo;
import io.github.haoxingsong.sandglass.update.UpdateService;
import io.github.haoxingsong.sandglass.util.AppVersion;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TextArea;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.awt.Desktop;
import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * 发现新版本后的提示与下载 / 安装对话框。
 */
public final class UpdateDialog {

    private UpdateDialog() {
    }

    public static void show(Stage owner, Theme theme, UpdateService service, UpdateInfo info) {
        ModalDialog dialog = new ModalDialog(owner, theme, "发现新版本", 540);

        Label headline = new Label("时之砂 " + info.version() + " 已发布");
        headline.getStyleClass().add("dialog-title");

        Label current = new Label("当前版本 " + AppVersion.VERSION + " · 最新版本 " + info.version());
        current.getStyleClass().add("dialog-message");

        TextArea notes = new TextArea(info.notes().isBlank()
                ? "该版本没有填写更新说明，可打开发布页查看详情。" : info.notes());
        notes.setEditable(false);
        notes.setWrapText(true);
        notes.setPrefRowCount(8);
        notes.getStyleClass().add("update-notes");

        VBox body = new VBox(10, headline, current, notes);
        dialog.setBody(body);

        Button later = new Button("稍后再说");
        later.getStyleClass().add("ghost-button");
        later.setOnAction(event -> dialog.close());

        Button page = new Button("打开发布页");
        page.getStyleClass().add("ghost-button");
        page.setOnAction(event -> openPage(owner, theme, info.pageUrl()));

        Button update = new Button("立即更新");
        update.getStyleClass().add("primary-button");
        update.setDefaultButton(true);
        update.setOnAction(event -> startDownload(dialog, owner, theme, service, info));

        dialog.setButtons(later, page, update);
        dialog.show();
    }

    private static void startDownload(ModalDialog dialog, Stage owner, Theme theme,
                                      UpdateService service, UpdateInfo info) {
        Label status = new Label("正在下载安装包… 0%");
        status.getStyleClass().add("dialog-message");

        ProgressBar progress = new ProgressBar(0);
        progress.getStyleClass().add("update-progress");
        progress.setMaxWidth(Double.MAX_VALUE);

        dialog.setBody(new VBox(12, status, progress));

        boolean[] cancelled = {false};
        dialog.stage().setOnHidden(event -> cancelled[0] = true);
        Button cancel = new Button("取消");
        cancel.getStyleClass().add("ghost-button");
        cancel.setOnAction(event -> {
            cancelled[0] = true;
            dialog.close();
        });
        dialog.setButtons(cancel);

        Path target = Paths.get(System.getProperty("java.io.tmpdir", "."),
                "Sandglass-" + info.version() + ".msi");

        Thread worker = new Thread(() -> {
            try {
                service.download(info, target, fraction -> Platform.runLater(() -> {
                    progress.setProgress(fraction);
                    status.setText("正在下载安装包… " + Math.round(fraction * 100) + "%");
                }), () -> cancelled[0]);
                if (cancelled[0]) {
                    Files.deleteIfExists(target);
                    return;
                }
                Platform.runLater(() -> showReady(dialog, owner, theme, target));
            } catch (Exception exception) {
                try {
                    Files.deleteIfExists(target);
                } catch (IOException ignored) {
                    // 忽略清理失败
                }
                if (cancelled[0]) {
                    return;
                }
                Platform.runLater(() -> {
                    dialog.close();
                    MessageDialog.show(owner, theme, "更新失败",
                            "下载安装包失败：" + exception.getMessage());
                });
            }
        }, "sandglass-update-download");
        worker.setDaemon(true);
        worker.start();
    }

    private static void showReady(ModalDialog dialog, Stage owner, Theme theme, Path installer) {
        Label text = new Label("安装包已下载完成。点击「立即安装」后应用将退出，"
                + "并启动安装程序完成更新。");
        text.setWrapText(true);
        text.getStyleClass().add("dialog-message");
        dialog.setBody(text);

        Button later = new Button("稍后安装");
        later.getStyleClass().add("ghost-button");
        later.setOnAction(event -> dialog.close());

        Button install = new Button("立即安装");
        install.getStyleClass().add("primary-button");
        install.setDefaultButton(true);
        install.setOnAction(event -> {
            try {
                new ProcessBuilder("msiexec", "/i", installer.toString(), "/passive", "/norestart")
                        .start();
            } catch (IOException exception) {
                MessageDialog.show(owner, theme, "更新失败",
                        "无法启动安装程序：" + exception.getMessage());
                return;
            }
            dialog.close();
            PauseTransition wait = new PauseTransition(Duration.millis(1200));
            wait.setOnFinished(done -> Platform.exit());
            wait.play();
        });

        dialog.setButtons(later, install);
    }

    private static void openPage(Stage owner, Theme theme, String url) {
        if (url == null || url.isBlank()) {
            return;
        }
        try {
            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().browse(URI.create(url));
            }
        } catch (IOException | RuntimeException exception) {
            MessageDialog.show(owner, theme, "打开失败", "无法打开浏览器，请手动访问：\n" + url);
        }
    }
}
