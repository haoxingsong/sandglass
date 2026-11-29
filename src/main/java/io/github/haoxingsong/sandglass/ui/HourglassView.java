package io.github.haoxingsong.sandglass.ui;

import io.github.haoxingsong.sandglass.model.Theme;
import io.github.haoxingsong.sandglass.model.TimerState;
import javafx.animation.AnimationTimer;
import javafx.animation.Interpolator;
import javafx.animation.ScaleTransition;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.util.Duration;

/**
 * 详情页的大号沙漏动画：上方沙子漏完后翻转，循环直到倒计时结束。
 */
public final class HourglassView extends Pane {

    private static final double W = 260;
    private static final double H = 320;
    /** 单侧沙子漏完所需时间（秒）。 */
    private static final double CYCLE_SECONDS = 5.0;

    private final Canvas canvas = new Canvas(W, H);
    private final AnimationTimer animator;

    private Color sand = Color.web("#E7B36A");
    private Color glass = Color.web("#46515F");
    private Color cap = Color.web("#2A3038");
    private Color capEdge = Color.web("#1A1F26");
    private Color glassFill = Color.web("#FFFFFF", 0.035);

    private boolean running;
    private boolean finished;
    private boolean flipping;
    private long lastNanos;
    private double phase;
    private ScaleTransition shrink;
    private ScaleTransition grow;

    public HourglassView() {
        getStyleClass().add("hourglass");
        setPrefSize(W + 20, H + 20);
        setMinSize(W + 20, H + 20);
        setMaxSize(W + 20, H + 20);
        getChildren().add(canvas);
        canvas.setLayoutX(10);
        canvas.setLayoutY(10);
        setTheme(Theme.DARK);

        animator = new AnimationTimer() {
            @Override
            public void handle(long now) {
                if (!running || finished || flipping) {
                    lastNanos = 0;
                    return;
                }
                if (lastNanos == 0) {
                    lastNanos = now;
                    return;
                }
                phase += (now - lastNanos) / 1_000_000_000.0 / CYCLE_SECONDS;
                lastNanos = now;
                if (phase >= 1.0) {
                    phase = 1.0;
                    draw();
                    playFlip();
                } else {
                    draw();
                }
            }
        };
        animator.start();
    }

    public void setTheme(Theme theme) {
        boolean dark = theme == Theme.DARK;
        sand = Color.web(dark ? "#E7B36A" : "#BE7F2E");
        glass = Color.web(dark ? "#46515F" : "#CDBFA8");
        cap = Color.web(dark ? "#2A3038" : "#E2D7C6");
        capEdge = Color.web(dark ? "#1A1F26" : "#CFC2AC");
        glassFill = Color.web("#FFFFFF", dark ? 0.035 : 0.55);
        draw();
    }

    public void setState(TimerState state) {
        switch (state) {
            case RUNNING -> {
                if (finished) {
                    phase = 0;
                }
                finished = false;
                running = true;
                lastNanos = 0;
            }
            case PAUSED -> running = false;
            case IDLE -> {
                stopFlip();
                phase = 0;
                running = false;
                finished = false;
            }
            case FINISHED -> {
                stopFlip();
                phase = 1;
                running = false;
                finished = true;
            }
        }
        draw();
    }

    public void dispose() {
        animator.stop();
        stopFlip();
    }

    private void playFlip() {
        flipping = true;
        shrink = new ScaleTransition(Duration.millis(140), canvas);
        shrink.setToY(0);
        shrink.setInterpolator(Interpolator.EASE_IN);
        shrink.setOnFinished(event -> {
            phase = 0;
            draw();
            grow = new ScaleTransition(Duration.millis(170), canvas);
            grow.setToY(1);
            grow.setInterpolator(Interpolator.EASE_OUT);
            grow.setOnFinished(done -> {
                flipping = false;
                lastNanos = 0;
            });
            grow.play();
        });
        shrink.play();
    }

    private void stopFlip() {
        if (shrink != null) {
            shrink.stop();
            shrink = null;
        }
        if (grow != null) {
            grow.stop();
            grow = null;
        }
        flipping = false;
        canvas.setScaleY(1);
    }

    private void draw() {
        GraphicsContext gc = canvas.getGraphicsContext2D();
        gc.clearRect(0, 0, W, H);

        // 玻璃内胆底色
        traceGlass(gc);
        gc.setFill(glassFill);
        gc.fill();

        double topFraction = Math.max(0, Math.min(1, 1 - phase));
        double bottomFraction = Math.max(0, Math.min(1, phase));

        // 上方沙子
        gc.save();
        traceTopBulb(gc);
        gc.clip();
        double topSurface = 28 + (153 - 28) * (1 - topFraction);
        gc.setFill(sand);
        gc.fillRect(56, topSurface, 148, 156 - topSurface);
        gc.restore();

        // 下方沙子
        gc.save();
        traceBottomBulb(gc);
        gc.clip();
        double bottomSurface = 292 - (292 - 167) * bottomFraction;
        gc.setFill(sand);
        gc.fillRect(56, bottomSurface, 148, 294 - bottomSurface);
        gc.restore();

        // 细沙流
        if (running && !finished && topFraction > 0.03) {
            gc.setStroke(sand.deriveColor(0, 1, 1, 0.85));
            gc.setLineWidth(2.4);
            gc.strokeLine(130, 154, 130, 166);
        }

        // 玻璃轮廓
        traceGlass(gc);
        gc.setStroke(glass);
        gc.setLineWidth(2.2);
        gc.stroke();

        // 上下端盖
        LinearGradient capFill = new LinearGradient(0, 0, 0, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0, cap.interpolate(Color.WHITE, 0.12)), new Stop(1, capEdge));
        gc.setFill(capFill);
        gc.fillRoundRect(40, 6, 180, 22, 9, 9);
        gc.fillRoundRect(40, 292, 180, 22, 9, 9);

        gc.setFill(sand.deriveColor(0, 1, 1, 0.55));
        gc.fillRect(56, 11, 148, 2);
        gc.fillRect(56, 297, 148, 2);
    }

    private void traceGlass(GraphicsContext gc) {
        gc.beginPath();
        gc.moveTo(56, 24);
        gc.lineTo(204, 24);
        gc.quadraticCurveTo(192, 100, 141, 154);
        gc.lineTo(141, 166);
        gc.quadraticCurveTo(192, 220, 204, 296);
        gc.lineTo(56, 296);
        gc.quadraticCurveTo(68, 220, 119, 166);
        gc.lineTo(119, 154);
        gc.quadraticCurveTo(68, 100, 56, 24);
        gc.closePath();
    }

    private void traceTopBulb(GraphicsContext gc) {
        gc.beginPath();
        gc.moveTo(60, 28);
        gc.lineTo(200, 28);
        gc.quadraticCurveTo(188, 98, 139, 153);
        gc.lineTo(121, 153);
        gc.quadraticCurveTo(72, 98, 60, 28);
        gc.closePath();
    }

    private void traceBottomBulb(GraphicsContext gc) {
        gc.beginPath();
        gc.moveTo(121, 167);
        gc.lineTo(139, 167);
        gc.quadraticCurveTo(188, 222, 200, 292);
        gc.lineTo(60, 292);
        gc.quadraticCurveTo(72, 222, 121, 167);
        gc.closePath();
    }
}
