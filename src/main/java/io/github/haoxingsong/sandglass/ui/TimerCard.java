package io.github.haoxingsong.sandglass.ui;

import io.github.haoxingsong.sandglass.model.CountdownTimer;
import io.github.haoxingsong.sandglass.model.TimerState;
import io.github.haoxingsong.sandglass.util.TimeFormat;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.ParallelTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.TranslateTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.Label;
import javafx.scene.control.OverrunStyle;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Arc;
import javafx.scene.shape.ArcType;
import javafx.util.Duration;
import javafx.event.EventTarget;

import java.util.Locale;

/**
 * 单张倒计时卡片：名称、状态、环形进度、大号剩余时间与操作按钮。
 */
public final class TimerCard extends StackPane {

    public interface Actions {

        void toggle(TimerCard card);

        void reset(TimerCard card);

        void edit(TimerCard card);

        void delete(TimerCard card);

        void open(TimerCard card);
    }

    private static final double CARD_WIDTH = 300;
    private static final double CARD_HEIGHT = 304;

    private final CountdownTimer timer;
    private final Actions actions;

    private final Label nameLabel = new Label();
    private final Label chipLabel = new Label();
    private final Label timeLabel = new Label();
    private final Label totalLabel = new Label();
    private final Arc progressArc;
    private final Button primaryButton = new Button();
    private final Region glow = new Region();

    private TimerState renderedState;
    private String renderedName;
    private FadeTransition finishFlash;

    public TimerCard(CountdownTimer timer, Actions actions) {
        this.timer = timer;
        this.actions = actions;

        getStyleClass().add("card-holder");
        setPrefSize(CARD_WIDTH, CARD_HEIGHT);
        setMinSize(CARD_WIDTH, CARD_HEIGHT);
        setMaxSize(CARD_WIDTH, CARD_HEIGHT);

        VBox body = new VBox(12);
        body.getStyleClass().add("card");
        body.setPadding(new Insets(18, 18, 16, 18));

        HBox header = buildHeader();
        progressArc = buildProgressArc();
        StackPane ring = buildRing(progressArc);
        HBox footer = buildFooter();

        body.getChildren().addAll(header, ring, footer);

        glow.getStyleClass().add("card-glow");
        glow.setOpacity(0);
        glow.setMouseTransparent(true);

        getChildren().addAll(body, glow);

        body.setOnMouseClicked(event -> {
            if (event.getButton() == MouseButton.PRIMARY && !isControl(event.getTarget())) {
                actions.open(this);
            }
        });

        setOnMouseEntered(event -> animateHover(true));
        setOnMouseExited(event -> animateHover(false));

        refreshAll();
        playEntrance();
    }

    /** 判断点击是否落在按钮等交互控件上，避免打开详情页与按钮操作冲突。 */
    private boolean isControl(EventTarget target) {
        if (!(target instanceof Node node)) {
            return false;
        }
        for (Node current = node; current != null && current != this; current = current.getParent()) {
            if (current instanceof ButtonBase) {
                return true;
            }
        }
        return false;
    }

    private void playEntrance() {
        setOpacity(0);
        setTranslateY(12);

        FadeTransition fade = new FadeTransition(Duration.millis(260), this);
        fade.setToValue(1);

        TranslateTransition rise = new TranslateTransition(Duration.millis(260), this);
        rise.setToY(0);
        rise.setInterpolator(Interpolator.EASE_OUT);

        new ParallelTransition(fade, rise).play();
    }

    private HBox buildHeader() {
        HBox header = new HBox(8);
        header.setAlignment(Pos.CENTER_LEFT);

        nameLabel.getStyleClass().add("card-name");
        nameLabel.setMaxWidth(132);
        nameLabel.setTextOverrun(OverrunStyle.ELLIPSIS);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        chipLabel.getStyleClass().add("chip");

        Button editButton = UiSupport.iconButton(Icons.EDIT, "编辑", () -> actions.edit(this));
        editButton.getStyleClass().add("card-edit");

        header.getChildren().addAll(nameLabel, spacer, chipLabel, editButton);
        return header;
    }

    private Arc buildProgressArc() {
        Arc arc = new Arc(86, 86, 68, 68, 90, -360);
        arc.setType(ArcType.OPEN);
        arc.getStyleClass().add("ring-progress");
        return arc;
    }

    private StackPane buildRing(Arc progress) {
        Pane ringPane = new Pane();
        ringPane.setPrefSize(172, 172);
        ringPane.setMinSize(172, 172);
        ringPane.setMaxSize(172, 172);

        Arc track = new Arc(86, 86, 68, 68, 90, -360);
        track.setType(ArcType.OPEN);
        track.getStyleClass().add("ring-track");

        ringPane.getChildren().addAll(track, progress);

        timeLabel.getStyleClass().add("time-label");
        totalLabel.getStyleClass().add("time-sub");

        VBox timeBox = new VBox(3, timeLabel, totalLabel);
        timeBox.setAlignment(Pos.CENTER);
        timeBox.setMouseTransparent(true);

        StackPane stack = new StackPane(ringPane, timeBox);
        stack.setAlignment(Pos.CENTER);
        stack.setPrefHeight(172);
        stack.setMinHeight(172);
        return stack;
    }

    private HBox buildFooter() {
        primaryButton.getStyleClass().add("card-primary");
        primaryButton.setMaxWidth(Double.MAX_VALUE);
        primaryButton.setFocusTraversable(false);
        primaryButton.setOnAction(event -> actions.toggle(this));
        HBox.setHgrow(primaryButton, Priority.ALWAYS);

        Button resetButton = UiSupport.actionsButton(Icons.REPLAY, "重置", () -> actions.reset(this));

        Button deleteButton = UiSupport.actionsButton(Icons.DELETE, "删除", () -> actions.delete(this));
        deleteButton.getStyleClass().add("danger-action");

        HBox footer = new HBox(8, primaryButton, resetButton, deleteButton);
        footer.setAlignment(Pos.CENTER);
        return footer;
    }

    /**
     * 高频刷新：只更新剩余时间与环形进度。
     */
    public void refresh() {
        timeLabel.setText(TimeFormat.format(timer.remainingMillis()));
        progressArc.setLength(-360.0 * timer.progress());

        TimerState state = timer.state();
        if (state != renderedState || !timer.name().equals(renderedName)) {
            refreshState(state);
        }
    }

    /**
     * 全量刷新：操作按钮/编辑后调用。
     */
    public void refreshAll() {
        timeLabel.setText(TimeFormat.format(timer.remainingMillis()));
        progressArc.setLength(-360.0 * timer.progress());
        refreshState(timer.state());
    }

    private void refreshState(TimerState state) {
        renderedState = state;
        renderedName = timer.name();

        nameLabel.setText(timer.name());
        totalLabel.setText("共 " + TimeFormat.format(timer.totalMillis()));

        chipLabel.setText(state.displayName());
        chipLabel.getStyleClass().removeAll("chip-idle", "chip-running", "chip-paused", "chip-finished");
        chipLabel.getStyleClass().add("chip-" + state.name().toLowerCase(Locale.ROOT));

        timeLabel.getStyleClass().removeAll("time-paused", "time-finished");
        progressArc.getStyleClass().removeAll("ring-progress-paused", "ring-progress-finished");

        switch (state) {
            case IDLE -> setPrimary("开始", Icons.PLAY);
            case RUNNING -> setPrimary("暂停", Icons.PAUSE);
            case PAUSED -> {
                setPrimary("继续", Icons.PLAY);
                timeLabel.getStyleClass().add("time-paused");
                progressArc.getStyleClass().add("ring-progress-paused");
            }
            case FINISHED -> {
                setPrimary("重新开始", Icons.REPLAY);
                timeLabel.getStyleClass().add("time-finished");
                progressArc.getStyleClass().add("ring-progress-finished");
            }
        }

        if (state == TimerState.FINISHED) {
            startFinishFlash();
        } else {
            stopFinishFlash();
        }
    }

    private void setPrimary(String text, String icon) {
        primaryButton.setText(text);
        primaryButton.setGraphic(Icons.of(icon, 15));
    }

    private void startFinishFlash() {
        if (finishFlash != null) {
            return;
        }
        finishFlash = new FadeTransition(Duration.millis(700), glow);
        finishFlash.setFromValue(0);
        finishFlash.setToValue(0.9);
        finishFlash.setAutoReverse(true);
        finishFlash.setCycleCount(6);
        finishFlash.setOnFinished(event -> {
            glow.setOpacity(0.25);
            finishFlash = null;
        });
        finishFlash.play();
    }

    private void stopFinishFlash() {
        if (finishFlash != null) {
            finishFlash.stop();
            finishFlash = null;
        }
        glow.setOpacity(0);
    }

    private void animateHover(boolean hovered) {
        double scale = hovered ? 1.012 : 1.0;

        ScaleTransition zoom = new ScaleTransition(Duration.millis(150), this);
        zoom.setToX(scale);
        zoom.setToY(scale);
        zoom.setInterpolator(Interpolator.EASE_OUT);

        TranslateTransition lift = new TranslateTransition(Duration.millis(150), this);
        lift.setToY(hovered ? -3 : 0);
        lift.setInterpolator(Interpolator.EASE_OUT);

        new ParallelTransition(zoom, lift).play();
    }

    public CountdownTimer timer() {
        return timer;
    }
}
