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
import javafx.scene.paint.Paint;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.StrokeLineCap;
import javafx.util.Duration;

/**
 * 详情页的大号沙漏动画：上方沙子漏完后翻转，循环直到倒计时结束。
 *
 * <p>绘制上使用多层渐变、玻璃内阴影、镜面高光与金属端盖，营造接近实物沙漏的质感。</p>
 */
public final class HourglassView extends Pane {

    private static final double W = 260;
    private static final double H = 320;
    private static final double CX = 130;
    /** 单侧沙子漏完所需时间（秒）。 */
    private static final double CYCLE_SECONDS = 5.0;

    private final Canvas canvas = new Canvas(W, H);
    private final AnimationTimer animator;

    private Color sand;
    private Color sandLight;
    private Color sandDark;
    private Color glassRim;
    private Color glassEdge;
    private Color glassShadow;
    private Color glassFill;
    private Color highlight;

    private Paint pileGradient;
    private Paint sandSurfacePaint;
    private Paint capPaint;
    private Paint rivetPaint;
    private Paint streamPaint;
    private Paint streamCore;
    private Paint landingPaint;
    private Paint particlePaint;
    private Paint glowPaint;
    private Color capBevel;
    private Color capTopLight;
    private Color sandAccent;

    private boolean running;
    private boolean finished;
    private boolean flipping;
    private long lastNanos;
    private double phase;
    private double flow;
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
                double delta = (now - lastNanos) / 1_000_000_000.0;
                lastNanos = now;
                flow = (flow + delta * 1.8) % 1.0;
                phase += delta / CYCLE_SECONDS;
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
        if (dark) {
            sand = Color.web("#E9B877");
            sandLight = Color.web("#F8DCA8");
            sandDark = Color.web("#C4873A");
            glassRim = Color.web("#5E6B7B");
            glassEdge = Color.web("#A7B6C8", 0.75);
            glassShadow = Color.web("#04060A", 0.62);
            glassFill = Color.web("#FFFFFF", 0.045);
            highlight = Color.WHITE;
            capPaint = gradient("#4A5462", "#2E363F", "#1A1F26");
            capBevel = Color.web("#FFFFFF", 0.10);
            capTopLight = Color.web("#FFFFFF", 0.20);
            sandAccent = Color.web("#E9B877", 0.70);
            rivetPaint = gradient("#8B96A6", "#3A424D", "#22282F");
            glowPaint = glow(Color.web("#E9B877", 0.15), Color.web("#E9B877", 0.05));
        } else {
            sand = Color.web("#C98833");
            sandLight = Color.web("#E8B972");
            sandDark = Color.web("#9C5F1B");
            glassRim = Color.web("#B7A78C");
            glassEdge = Color.web("#FFFFFF", 0.85);
            glassShadow = Color.web("#6B5A42", 0.30);
            glassFill = Color.web("#FFFFFF", 0.42);
            highlight = Color.WHITE;
            capPaint = gradient("#F7F0E3", "#E2D6C1", "#C4B295");
            capBevel = Color.web("#FFFFFF", 0.55);
            capTopLight = Color.web("#FFFFFF", 0.75);
            sandAccent = Color.web("#C98833", 0.65);
            rivetPaint = gradient("#FFFFFF", "#D8CBB4", "#B5A48A");
            glowPaint = glow(Color.web("#C98833", 0.16), Color.web("#C98833", 0.05));
        }

        // 上下两堆沙各自使用同一套低对比渐变（按自身高度铺满），保证颜色一致
        pileGradient = new LinearGradient(0, 0, 0, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0, sand.interpolate(Color.WHITE, 0.18)),
                new Stop(1, sand));

        sandSurfacePaint = new LinearGradient(0, 0, 0, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0, sandLight.deriveColor(0, 1, 1.06, 0.55)),
                new Stop(1, sand.deriveColor(0, 1, 1, 0.05)));

        streamPaint = new LinearGradient(CX - 3, 0, CX + 3, 0, false, CycleMethod.NO_CYCLE,
                new Stop(0, sandDark.deriveColor(0, 1, 1, 0.9)),
                new Stop(0.5, sandLight.deriveColor(0, 1, 1, 0.95)),
                new Stop(1, sandDark.deriveColor(0, 1, 1, 0.9)));
        streamCore = sandLight.deriveColor(0, 1, 1, 0.9);
        landingPaint = sand.deriveColor(0, 1, 1, 0.45);
        particlePaint = sandLight.deriveColor(0, 1, 1, 0.7);

        draw();
    }

    private Paint gradient(String top, String mid, String bottom) {
        return new LinearGradient(0, 0, 0, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web(top)),
                new Stop(0.5, Color.web(mid)),
                new Stop(1, Color.web(bottom)));
    }

    private Paint glow(Color center, Color edge) {
        return new RadialGradient(0, 0, 0.5, 0.5, 0.5, true, CycleMethod.NO_CYCLE,
                new Stop(0, center),
                new Stop(0.55, edge),
                new Stop(1, Color.color(edge.getRed(), edge.getGreen(), edge.getBlue(), 0)));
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
        gc.setGlobalAlpha(1);

        // 环境光晕
        gc.setFill(glowPaint);
        gc.fillOval(6, 2, W - 12, H - 4);

        double topFraction = clamp01(1 - phase);
        double bottomFraction = clamp01(phase);
        double topSurface = 30 + (156 - 30) * (1 - topFraction);
        double bottomSurface = 294 - (294 - 170) * bottomFraction;

        // 玻璃内胆
        traceGlass(gc);
        gc.setFill(glassFill);
        gc.fill();

        // 沙子（整体裁剪在玻璃轮廓内）
        gc.save();
        traceGlass(gc);
        gc.clip();
        gc.setFill(pileGradient);
        gc.fillRect(40, topSurface, 180, 160 - topSurface);
        gc.fillRect(40, bottomSurface, 180, 300 - bottomSurface);
        gc.setFill(sandSurfacePaint);
        gc.fillOval(62, topSurface - 5, 136, 11);
        gc.fillOval(62, bottomSurface - 5, 136, 11);
        gc.restore();

        // 玻璃内阴影（覆盖在沙子上，模拟玻璃壁厚度）
        gc.save();
        traceGlass(gc);
        gc.clip();
        traceGlass(gc);
        gc.setStroke(glassShadow);
        gc.setLineWidth(10);
        gc.stroke();
        gc.setGlobalAlpha(0.45);
        gc.setLineWidth(4);
        gc.stroke();
        gc.restore();

        // 细沙流
        if (running && !finished && !flipping && topFraction > 0.02) {
            drawStream(gc, bottomSurface);
        }

        // 玻璃镜面高光
        gc.save();
        traceGlass(gc);
        gc.clip();
        drawGlare(gc, 82, 42, 64, 92, 99, 130);
        drawGlare(gc, 182, 186, 202, 236, 172, 278);
        gc.restore();

        // 玻璃轮廓
        traceGlass(gc);
        gc.setStroke(glassRim);
        gc.setLineWidth(2.1);
        gc.stroke();
        gc.setGlobalAlpha(0.55);
        gc.setStroke(glassEdge);
        gc.setLineWidth(0.9);
        gc.stroke();
        gc.setGlobalAlpha(1);

        // 上下金属端盖
        drawCap(gc, 36, 4, 188, 23);
        drawCap(gc, 36, 293, 188, 23);
    }

    private void drawStream(GraphicsContext gc, double bottomSurface) {
        double startY = 160;
        double endY = Math.max(startY + 6, bottomSurface + 1);

        gc.beginPath();
        gc.moveTo(CX - 1.0, startY);
        gc.lineTo(CX + 1.0, startY);
        gc.lineTo(CX + 2.2, endY);
        gc.lineTo(CX - 2.2, endY);
        gc.closePath();
        gc.setFill(streamPaint);
        gc.fill();

        gc.setStroke(streamCore);
        gc.setLineWidth(0.8);
        gc.strokeLine(CX, startY + 1, CX, endY - 1);

        // 落点溅开
        gc.setFill(landingPaint);
        gc.fillOval(CX - 7, endY - 2.5, 14, 5);

        // 下落颗粒
        gc.setFill(particlePaint);
        for (int i = 0; i < 5; i++) {
            double t = (flow + i * 0.21) % 1.0;
            double py = startY + (endY - startY) * t;
            double px = CX + Math.sin((t + i) * 9.7) * 1.5;
            gc.fillOval(px - 0.7, py - 0.7, 1.4, 1.4);
        }
    }

    private void drawGlare(GraphicsContext gc, double x, double y, double cx, double cy,
                           double x2, double y2) {
        gc.setLineCap(StrokeLineCap.ROUND);
        gc.setStroke(highlight);
        double[] widths = {7.0, 3.4, 1.5};
        double[] alphas = {0.05, 0.09, 0.15};
        for (int i = 0; i < widths.length; i++) {
            gc.setGlobalAlpha(alphas[i]);
            gc.setLineWidth(widths[i]);
            gc.beginPath();
            gc.moveTo(x, y);
            gc.quadraticCurveTo(cx, cy, x2, y2);
            gc.stroke();
        }
        gc.setGlobalAlpha(1);
    }

    private void drawCap(GraphicsContext gc, double x, double y, double w, double h) {
        gc.setFill(capPaint);
        gc.fillRoundRect(x, y, w, h, 10, 10);

        gc.setStroke(capBevel);
        gc.setLineWidth(1);
        gc.strokeRoundRect(x + 0.6, y + 0.6, w - 1.2, h - 1.2, 9, 9);

        gc.setStroke(capTopLight);
        gc.setLineWidth(1);
        gc.strokeLine(x + 12, y + 1.8, x + w - 12, y + 1.8);

        gc.setFill(sandAccent);
        gc.fillRoundRect(x + 14, y + h / 2 - 1, w - 28, 1.8, 1, 1);

        gc.setFill(rivetPaint);
        gc.fillOval(x + 7.5, y + h / 2 - 2.2, 4.4, 4.4);
        gc.fillOval(x + w - 11.9, y + h / 2 - 2.2, 4.4, 4.4);
    }

    private static double clamp01(double value) {
        return Math.max(0, Math.min(1, value));
    }

    private void traceGlass(GraphicsContext gc) {
        gc.beginPath();
        gc.moveTo(50, 24);
        gc.lineTo(210, 24);
        gc.bezierCurveTo(198, 92, 156, 146, 141, 154);
        gc.lineTo(141, 166);
        gc.bezierCurveTo(156, 174, 198, 228, 210, 296);
        gc.lineTo(50, 296);
        gc.bezierCurveTo(62, 228, 104, 174, 119, 166);
        gc.lineTo(119, 154);
        gc.bezierCurveTo(104, 146, 62, 92, 50, 24);
        gc.closePath();
    }
}
