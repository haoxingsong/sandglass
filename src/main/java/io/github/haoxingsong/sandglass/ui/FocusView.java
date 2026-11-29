package io.github.haoxingsong.sandglass.ui;

import io.github.haoxingsong.sandglass.model.CountdownTimer;
import io.github.haoxingsong.sandglass.model.Theme;
import io.github.haoxingsong.sandglass.model.TimerState;
import io.github.haoxingsong.sandglass.util.TimeFormat;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.Locale;

/**
 * 倒计时详情页：大号沙漏动画 + 剩余时间 + 操作按钮。
 */
public final class FocusView extends VBox {

    public interface Actions {

        void back();

        void toggle();

        void reset();

        void edit();
    }

    private final CountdownTimer timer;
    private final Actions actions;
    private final HourglassView hourglass = new HourglassView();
    private final Label nameLabel = new Label();
    private final Label chipLabel = new Label();
    private final Label timeLabel = new Label();
    private final Label totalLabel = new Label();
    private final Button primaryButton = new Button();

    private TimerState renderedState;
    private String renderedName;

    public FocusView(CountdownTimer timer, Theme theme, Actions actions) {
        this.timer = timer;
        this.actions = actions;

        getStyleClass().add("focus-view");
        setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        hourglass.setTheme(theme);

        getChildren().addAll(buildTop(), buildCenter(), buildControls());
        refresh();
    }

    private HBox buildTop() {
        Button back = new Button("返回列表", Icons.of(Icons.ARROW_BACK, 16));
        back.getStyleClass().add("ghost-button");
        back.setFocusTraversable(false);
        back.setOnAction(event -> actions.back());

        nameLabel.getStyleClass().add("focus-title");
        chipLabel.getStyleClass().add("chip");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button edit = UiSupport.iconButton(Icons.EDIT, "编辑", actions::edit);

        HBox top = new HBox(12, back, nameLabel, chipLabel, spacer, edit);
        top.getStyleClass().add("focus-top");
        top.setAlignment(Pos.CENTER_LEFT);
        return top;
    }

    private VBox buildCenter() {
        timeLabel.getStyleClass().add("focus-time");
        totalLabel.getStyleClass().add("focus-total");

        Label hint = new Label("沙漏每漏完一次自动翻转，直到倒计时结束");
        hint.getStyleClass().add("focus-hint");

        VBox center = new VBox(4, hourglass, timeLabel, totalLabel, hint);
        center.getStyleClass().add("focus-center");
        center.setAlignment(Pos.CENTER);
        VBox.setVgrow(center, Priority.ALWAYS);
        return center;
    }

    private HBox buildControls() {
        primaryButton.getStyleClass().add("primary-button");
        primaryButton.getStyleClass().add("focus-primary");
        primaryButton.setFocusTraversable(false);
        primaryButton.setOnAction(event -> actions.toggle());

        Button resetButton = new Button("重置", Icons.of(Icons.REPLAY, 15));
        resetButton.getStyleClass().add("ghost-button");
        resetButton.setFocusTraversable(false);
        resetButton.setOnAction(event -> actions.reset());

        HBox controls = new HBox(10, primaryButton, resetButton);
        controls.getStyleClass().add("focus-controls");
        controls.setAlignment(Pos.CENTER);
        return controls;
    }

    /** 高频刷新：时间文本与状态。 */
    public void refresh() {
        timeLabel.setText(TimeFormat.format(timer.remainingMillis()));
        totalLabel.setText("共 " + TimeFormat.format(timer.totalMillis()));

        TimerState state = timer.state();
        if (state != renderedState || !timer.name().equals(renderedName)) {
            renderedState = state;
            renderedName = timer.name();

            nameLabel.setText(timer.name());
            chipLabel.setText(state.displayName());
            chipLabel.getStyleClass().removeAll("chip-idle", "chip-running", "chip-paused", "chip-finished");
            chipLabel.getStyleClass().add("chip-" + state.name().toLowerCase(Locale.ROOT));

            timeLabel.getStyleClass().removeAll("time-paused", "time-finished");

            switch (state) {
                case IDLE -> setPrimary("开始", Icons.PLAY);
                case RUNNING -> setPrimary("暂停", Icons.PAUSE);
                case PAUSED -> {
                    setPrimary("继续", Icons.PLAY);
                    timeLabel.getStyleClass().add("time-paused");
                }
                case FINISHED -> {
                    setPrimary("重新开始", Icons.REPLAY);
                    timeLabel.getStyleClass().add("time-finished");
                }
            }
            hourglass.setState(state);
        }
    }

    public void setTheme(Theme theme) {
        hourglass.setTheme(theme);
    }

    public void dispose() {
        hourglass.dispose();
    }

    private void setPrimary(String text, String icon) {
        primaryButton.setText(text);
        primaryButton.setGraphic(Icons.of(icon, 15));
    }
}
