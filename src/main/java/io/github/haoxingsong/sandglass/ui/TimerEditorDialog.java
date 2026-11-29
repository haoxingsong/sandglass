package io.github.haoxingsong.sandglass.ui;

import io.github.haoxingsong.sandglass.model.CountdownTimer;
import io.github.haoxingsong.sandglass.model.Theme;
import io.github.haoxingsong.sandglass.util.TimeFormat;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.util.function.BiConsumer;

/**
 * 新建 / 编辑倒计时对话框。
 */
public final class TimerEditorDialog {

    private TimerEditorDialog() {
    }

    public static void show(Stage owner, Theme theme, CountdownTimer timer, BiConsumer<String, Long> onSave) {
        boolean editing = timer != null;
        ModalDialog dialog = new ModalDialog(owner, theme, editing ? "编辑倒计时" : "新建倒计时", 470);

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
        presets.setPrefWrapLength(400);
        int[] presetMinutes = {1, 3, 5, 10, 25, 45};
        for (int value : presetMinutes) {
            Button preset = new Button(value + " 分钟");
            preset.getStyleClass().add("preset-chip");
            preset.setFocusTraversable(false);
            preset.setOnAction(event -> applyPreset(hours, minutes, seconds, value));
            presets.getChildren().add(preset);
        }

        Label error = new Label();
        error.getStyleClass().add("form-error");
        error.setVisible(false);
        error.setManaged(false);

        VBox content = new VBox(16,
                field("名称", nameField),
                field("时长", durationRow, presets),
                error);
        dialog.setBody(content);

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
            dialog.close();
            onSave.accept(name, millis);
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
