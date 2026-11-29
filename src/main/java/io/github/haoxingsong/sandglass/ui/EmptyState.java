package io.github.haoxingsong.sandglass.ui;

import javafx.animation.Interpolator;
import javafx.animation.TranslateTransition;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.Pane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

/**
 * 空状态：没有倒计时时的引导页，避免出现一片空白。
 */
public final class EmptyState extends VBox {

    public EmptyState(Runnable onCreate) {
        getStyleClass().add("empty-state");
        setAlignment(Pos.CENTER);
        setSpacing(12);

        Label title = new Label("还没有倒计时");
        title.getStyleClass().add("empty-title");

        Label hint = new Label("创建一个倒计时，让时间真正开始流动");
        hint.getStyleClass().add("empty-hint");

        Button create = new Button("创建第一个倒计时", Icons.of(Icons.PLUS, 16));
        create.getStyleClass().add("primary-button");
        create.setFocusTraversable(false);
        if (onCreate != null) {
            create.setOnAction(event -> onCreate.run());
        }

        getChildren().addAll(buildArt(), title, hint, create);
    }

    private static Pane buildArt() {
        Pane art = new Pane();
        art.setPrefSize(170, 190);
        art.setMinSize(170, 190);
        art.setMaxSize(170, 190);
        art.setMouseTransparent(true);

        Circle halo = new Circle(85, 98, 66);
        halo.getStyleClass().add("empty-halo");

        Rectangle topBar = new Rectangle(32, 30, 106, 10);
        topBar.setArcWidth(10);
        topBar.setArcHeight(10);
        topBar.getStyleClass().add("empty-frame");

        Rectangle bottomBar = new Rectangle(32, 150, 106, 10);
        bottomBar.setArcWidth(10);
        bottomBar.setArcHeight(10);
        bottomBar.getStyleClass().add("empty-frame");

        Polygon topSand = new Polygon(42, 40, 128, 40, 85, 90);
        topSand.getStyleClass().add("empty-sand");

        Polygon bottomSand = new Polygon(42, 150, 128, 150, 85, 100);
        bottomSand.getStyleClass().add("empty-sand-dim");

        Rectangle stream = new Rectangle(82, 88, 6, 14);
        stream.setArcWidth(6);
        stream.setArcHeight(6);
        stream.getStyleClass().add("empty-stream");

        art.getChildren().addAll(halo, topSand, bottomSand, stream, topBar, bottomBar);

        TranslateTransition floaty = new TranslateTransition(Duration.seconds(3.4), art);
        floaty.setFromY(-5);
        floaty.setToY(5);
        floaty.setAutoReverse(true);
        floaty.setCycleCount(TranslateTransition.INDEFINITE);
        floaty.setInterpolator(Interpolator.EASE_BOTH);
        floaty.play();

        return art;
    }
}
