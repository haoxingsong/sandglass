package io.github.haoxingsong.sandglass.ui;

import io.github.haoxingsong.sandglass.model.CountdownTimer;
import io.github.haoxingsong.sandglass.model.Theme;
import io.github.haoxingsong.sandglass.service.SoundLibrary;
import io.github.haoxingsong.sandglass.service.SoundService;
import io.github.haoxingsong.sandglass.util.TimeFormat;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import java.io.IOException;
import java.util.function.Consumer;

/**
 * 新建 / 编辑倒计时对话框。
 */
public final class TimerEditorDialog {

    public interface SaveHandler {
        void save(String name, long millis, String soundId);
    }

    private TimerEditorDialog() {
    }

    public static void show(Stage owner, Theme theme, CountdownTimer timer, SoundLibrary library,
                            SoundService soundService, Consumer<String> errorHandler, SaveHandler onSave) {
        boolean editing = timer != null;
        ModalDialog dialog = new ModalDialog(owner, theme, editing ? "编辑倒计时" : "新建倒计时", 500);

        TextField nameField = new TextField(editing ? timer.name() : "");
        nameField.setPromptText("例如：番茄专注、泡面");
        nameField.setMaxWidth(Double.MAX_VALUE);

        long initial = editing ? timer.totalMillis() : 3 * 60_000L;
        Spinner<Integer> hours = createSpinner(99, TimeFormat.hours(initial));
        Spinner<Integer> minutes = createSpinner(59, TimeFormat.minutes(initial));
        Spinner<Integer> seconds = createSpinner(59, TimeFormat.seconds(initial));

        HBox durationRow = new HBox(8, hours, unit("时"), minutes, unit("分"), seconds, unit("秒"));
        durationRow.setAlignment(Pos.CENTER_LEFT);

        FlowPane presets = new FlowPane(8, 8);
        presets.setPrefWrapLength(430);
        int[] presetMinutes = {1, 3, 5, 10, 25, 45};
        for (int value : presetMinutes) {
            Button preset = new Button(value + " 分钟");
            preset.getStyleClass().add("preset-chip");
            preset.setFocusTraversable(false);
            preset.setOnAction(event -> applyPreset(hours, minutes, seconds, value));
            presets.getChildren().add(preset);
        }

        ComboBox<SoundLibrary.Option> soundCombo = new ComboBox<>();
        soundCombo.getItems().setAll(library.options());
        soundCombo.getSelectionModel().select(library.find(editing ? timer.soundId() : SoundLibrary.DEFAULT_ID));
        soundCombo.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(soundCombo, Priority.ALWAYS);

        boolean[] previewing = {false};

        Button preview = new Button("试听");
        preview.getStyleClass().add("ghost-button");
        preview.setFocusTraversable(false);
        preview.setOnAction(event -> {
            SoundLibrary.Option selected = soundCombo.getSelectionModel().getSelectedItem();
            String id = selected == null ? SoundLibrary.DEFAULT_ID : selected.id();
            boolean started = soundService.play(library.resolveUrl(id), () -> previewing[0] = false);
            previewing[0] = started;
            if (!started) {
                errorHandler.accept("无法试听该提示音");
            }
        });

        Button importButton = new Button("导入…");
        importButton.getStyleClass().add("ghost-button");
        importButton.setFocusTraversable(false);
        importButton.setOnAction(event -> {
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
                soundCombo.getItems().setAll(library.options());
                soundCombo.getSelectionModel().select(imported);
                soundService.play(library.resolveUrl(imported.id()), () -> previewing[0] = false);
                previewing[0] = true;
            } catch (IOException exception) {
                errorHandler.accept("导入音频失败：" + exception.getMessage());
            }
        });

        HBox soundRow = new HBox(8, soundCombo, preview, importButton);
        soundRow.setAlignment(Pos.CENTER_LEFT);

        Label error = new Label();
        error.getStyleClass().add("form-error");
        error.setVisible(false);
        error.setManaged(false);

        VBox content = new VBox(16,
                field("名称", nameField),
                field("时长", durationRow, presets),
                field("提示音", soundRow),
                error);
        dialog.setBody(content);

        dialog.stage().setOnHidden(event -> {
            if (previewing[0]) {
                soundService.stop();
            }
        });

        Button cancel = new Button("取消");
        cancel.getStyleClass().add("ghost-button");
        cancel.setOnAction(event -> dialog.close());

        Button save = new Button(editing ? "保存" : "创建");
        save.getStyleClass().add("primary-button");
        save.setDefaultButton(true);
        save.setOnAction(event -> {
            String name = nameField.getText() == null ? "" : nameField.getText().trim();
            if (name.isEmpty()) {
                showError(error, "请输入倒计时名称");
                nameField.requestFocus();
                return;
            }
            int h = readValue(hours);
            int m = readValue(minutes);
            int s = readValue(seconds);
            if (m > 59 || s > 59) {
                showError(error, "分钟和秒需在 0 - 59 之间");
                return;
            }
            long millis = TimeFormat.toMillis(h, m, s);
            if (millis <= 0) {
                showError(error, "时长需大于 0");
                return;
            }
            SoundLibrary.Option selected = soundCombo.getSelectionModel().getSelectedItem();
            String soundId = selected == null ? SoundLibrary.DEFAULT_ID : selected.id();
            dialog.close();
            onSave.save(name, millis, soundId);
        });

        dialog.setButtons(cancel, save);
        dialog.show();
        nameField.requestFocus();
        nameField.selectAll();
    }

    private static Spinner<Integer> createSpinner(int max, int initial) {
        Spinner<Integer> spinner = new Spinner<>(
                new SpinnerValueFactory.IntegerSpinnerValueFactory(0, max, Math.min(initial, max)));
        spinner.setEditable(true);
        spinner.setPrefWidth(76);
        spinner.getStyleClass().add("time-spinner");
        spinner.getEditor().setTextFormatter(new TextFormatter<>(change ->
                change.getControlNewText().matches("\\d{0,2}") ? change : null));
        return spinner;
    }

    private static void applyPreset(Spinner<Integer> hours, Spinner<Integer> minutes,
                                    Spinner<Integer> seconds, int totalMinutes) {
        long millis = totalMinutes * 60_000L;
        hours.getValueFactory().setValue(TimeFormat.hours(millis));
        minutes.getValueFactory().setValue(TimeFormat.minutes(millis));
        seconds.getValueFactory().setValue(TimeFormat.seconds(millis));
    }

    private static int readValue(Spinner<Integer> spinner) {
        String text = spinner.getEditor().getText();
        if (text == null || text.isBlank()) {
            return 0;
        }
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException exception) {
            return spinner.getValue();
        }
    }

    private static VBox field(String labelText, Node... controls) {
        Label label = new Label(labelText);
        label.getStyleClass().add("field-label");
        VBox box = new VBox(8);
        box.getChildren().add(label);
        box.getChildren().addAll(controls);
        return box;
    }

    private static Label unit(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("unit-label");
        return label;
    }

    private static void showError(Label error, String message) {
        error.setText(message);
        error.setVisible(true);
        error.setManaged(true);
    }
}
