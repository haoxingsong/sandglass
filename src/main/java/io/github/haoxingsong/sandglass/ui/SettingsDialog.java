package io.github.haoxingsong.sandglass.ui;

import io.github.haoxingsong.sandglass.model.AppSettings;
import io.github.haoxingsong.sandglass.model.CloseBehavior;
import io.github.haoxingsong.sandglass.model.SoundRecord;
import io.github.haoxingsong.sandglass.model.Theme;
import io.github.haoxingsong.sandglass.service.BuiltinSound;
import io.github.haoxingsong.sandglass.service.SoundLibrary;
import io.github.haoxingsong.sandglass.service.SoundService;
import io.github.haoxingsong.sandglass.util.AppVersion;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import java.io.IOException;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * 设置面板：外观主题、关闭行为、提示音管理。
 */
public final class SettingsDialog {

    private SettingsDialog() {
    }

    public static void show(Stage owner, Theme theme, AppSettings settings, SoundLibrary library,
                            SoundService soundService, Consumer<String> errorHandler,
                            Consumer<Theme> onThemeChanged, Consumer<CloseBehavior> onBehaviorChanged,
                            Runnable onSoundsChanged, Runnable onCheckUpdates, String dataPath) {
        ModalDialog dialog = new ModalDialog(owner, theme, "设置", 560);
        Theme[] currentTheme = {theme};
        Supplier<Theme> themeSupplier = () -> currentTheme[0];

        ToggleGroup themeGroup = new ToggleGroup();
        RadioButton dark = radio("深色", themeGroup, theme == Theme.DARK);
        RadioButton light = radio("浅色", themeGroup, theme == Theme.LIGHT);
        HBox themeRow = new HBox(20, dark, light);
        themeRow.setAlignment(Pos.CENTER_LEFT);

        themeGroup.selectedToggleProperty().addListener((observable, oldValue, selected) -> {
            if (selected == null) {
                return;
            }
            Theme chosen = selected == dark ? Theme.DARK : Theme.LIGHT;
            if (chosen == currentTheme[0]) {
                return;
            }
            currentTheme[0] = chosen;
            ThemeManager.apply(dialog.scene(), chosen);
            onThemeChanged.accept(chosen);
        });

        ToggleGroup behaviorGroup = new ToggleGroup();
        RadioButton minimize = radio("最小化到系统托盘", behaviorGroup,
                settings.closeBehavior() == CloseBehavior.MINIMIZE_TO_TRAY);
        RadioButton exit = radio("直接退出应用", behaviorGroup,
                settings.closeBehavior() == CloseBehavior.EXIT);
        VBox behaviorBox = new VBox(8, minimize, exit);

        behaviorGroup.selectedToggleProperty().addListener((observable, oldValue, selected) -> {
            if (selected == null) {
                return;
            }
            onBehaviorChanged.accept(selected == minimize
                    ? CloseBehavior.MINIMIZE_TO_TRAY : CloseBehavior.EXIT);
        });

        SoundSettingsPane soundPane = new SoundSettingsPane(dialog, library, soundService,
                errorHandler, themeSupplier, onSoundsChanged);

        Label about = new Label("Sandglass " + AppVersion.VERSION + " · MIT License");
        about.getStyleClass().add("setting-hint");

        Button checkUpdates = new Button("检查更新");
        checkUpdates.getStyleClass().add("ghost-button");
        checkUpdates.setOnAction(event -> {
            dialog.close();
            onCheckUpdates.run();
        });

        HBox aboutRow = new HBox(12, about, checkUpdates);
        aboutRow.setAlignment(Pos.CENTER_LEFT);

        Label dataLabel = new Label("数据目录：" + dataPath);
        dataLabel.getStyleClass().add("setting-hint");
        dataLabel.setWrapText(true);

        VBox content = new VBox(18,
                section("外观", themeRow),
                section("关闭窗口时", behaviorBox),
                section("提示音", soundPane),
                section("关于", new VBox(8, aboutRow, dataLabel)));
        dialog.setBody(content);

        Button done = new Button("完成");
        done.getStyleClass().add("primary-button");
        done.setDefaultButton(true);
        done.setOnAction(event -> dialog.close());
        dialog.setButtons(done);
        dialog.show();
    }

    private static RadioButton radio(String text, ToggleGroup group, boolean selected) {
        RadioButton button = new RadioButton(text);
        button.setToggleGroup(group);
        button.setSelected(selected);
        return button;
    }

    private static VBox section(String title, Node... content) {
        Label label = new Label(title);
        label.getStyleClass().add("section-title");
        VBox box = new VBox(10);
        box.getStyleClass().add("settings-section");
        box.getChildren().add(label);
        box.getChildren().addAll(content);
        return box;
    }

    /**
     * 提示音列表：内置音可试听，自定义音频还可删除与导入。
     */
    private static final class SoundSettingsPane extends VBox {

        private final ModalDialog dialog;
        private final SoundLibrary library;
        private final SoundService soundService;
        private final Consumer<String> errorHandler;
        private final Supplier<Theme> themeSupplier;
        private final Runnable onChanged;
        private final VBox rows = new VBox(8);

        SoundSettingsPane(ModalDialog dialog, SoundLibrary library, SoundService soundService,
                          Consumer<String> errorHandler, Supplier<Theme> themeSupplier, Runnable onChanged) {
            this.dialog = dialog;
            this.library = library;
            this.soundService = soundService;
            this.errorHandler = errorHandler;
            this.themeSupplier = themeSupplier;
            this.onChanged = onChanged;

            setSpacing(10);

            Label hint = new Label("每个倒计时可选择不同提示音，支持导入 MP3 / WAV / M4A / AAC / AIFF。");
            hint.getStyleClass().add("setting-hint");
            hint.setWrapText(true);

            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);

            Button importButton = new Button("导入音频", Icons.of(Icons.IMPORT, 15));
            importButton.getStyleClass().add("ghost-button");
            importButton.setFocusTraversable(false);
            importButton.setMinWidth(Region.USE_PREF_SIZE);
            importButton.setOnAction(event -> importSound());

            HBox header = new HBox(10, hint, spacer, importButton);
            header.setAlignment(Pos.CENTER_LEFT);

            ScrollPane scroll = new ScrollPane(rows);
            scroll.getStyleClass().add("content-scroll");
            scroll.setFitToWidth(true);
            scroll.setMaxHeight(190);
            scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);

            getChildren().addAll(header, scroll);
            refresh();
        }

        private void refresh() {
            rows.getChildren().clear();
            for (BuiltinSound sound : BuiltinSound.values()) {
                rows.getChildren().add(createRow(sound.displayName(), "内置", sound.id(), false));
            }
            for (SoundRecord record : library.importedRecords()) {
                rows.getChildren().add(createRow(record.name(), "自定义", record.id(), true));
            }
            if (library.importedRecords().isEmpty()) {
                Label empty = new Label("尚未导入自定义音频");
                empty.getStyleClass().add("setting-hint");
                empty.setOpacity(0.8);
                rows.getChildren().add(empty);
            }
        }

        private Node createRow(String name, String badgeText, String soundId, boolean custom) {
            HBox row = new HBox(10);
            row.getStyleClass().add("sound-row");
            row.setAlignment(Pos.CENTER_LEFT);

            Label nameLabel = new Label(name);
            nameLabel.getStyleClass().add("sound-name");

            Label badge = new Label(badgeText);
            badge.getStyleClass().addAll("badge", custom ? "badge-custom" : "badge-builtin");

            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);

            Button preview = UiSupport.iconButton(Icons.VOLUME, "试听", () -> preview(soundId));
            preview.getStyleClass().add("card-edit");

            row.getChildren().addAll(nameLabel, badge, spacer, preview);

            if (custom) {
                Button delete = UiSupport.iconButton(Icons.DELETE, "删除", () -> confirmDelete(soundId, name));
                delete.getStyleClass().addAll("card-edit", "danger-action");
                row.getChildren().add(delete);
            }
            return row;
        }

        private void preview(String soundId) {
            boolean started = soundService.play(library.resolveUrl(soundId), null);
            if (!started) {
                errorHandler.accept("无法播放该提示音");
            }
        }

        private void confirmDelete(String soundId, String name) {
            ConfirmDialog.show(dialog.stage(), themeSupplier.get(), "删除提示音",
                    "确定要删除「" + name + "」吗？使用它的倒计时会回退到内置铃声。",
                    "删除", () -> {
                        library.remove(soundId);
                        refresh();
                        onChanged.run();
                    });
        }

        private void importSound() {
            FileChooser chooser = new FileChooser();
            chooser.setTitle("导入提示音");
            chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter(
                    "音频文件 (*.mp3, *.wav, *.m4a, *.aac, *.aiff)",
                    "*.mp3", "*.wav", "*.m4a", "*.aac", "*.aiff", "*.aif"));
            File file = chooser.showOpenDialog(dialog.stage());
            if (file == null) {
                return;
            }
            try {
                SoundLibrary.Option imported = library.importFile(file.toPath());
                refresh();
                onChanged.run();
                soundService.play(library.resolveUrl(imported.id()), null);
            } catch (IOException exception) {
                errorHandler.accept("导入音频失败：" + exception.getMessage());
            }
        }
    }
}
