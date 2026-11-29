package io.github.haoxingsong.sandglass.ui;

import io.github.haoxingsong.sandglass.model.Theme;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

/**
 * 主界面：品牌头部 + 倒计时卡片网格 + 空状态 + 底部状态栏。
 */
public final class MainView extends BorderPane {

    private static final String APP_ICON = "/io/github/haoxingsong/sandglass/images/app-64.png";

    private final Stage stage;
    private final FlowPane grid = new FlowPane();
    private final ScrollPane scroll;
    private final EmptyState emptyState;
    private final Label statsLabel = new Label();

    private Theme theme = Theme.DARK;
    private Button themeButton;

    public MainView(Stage stage) {
        this.stage = stage;
        getStyleClass().add("app-root");

        grid.getStyleClass().add("card-grid");
        grid.setHgap(20);
        grid.setVgap(20);
        grid.setPadding(new Insets(6, 34, 28, 34));
        grid.setPrefWrapLength(1080);

        scroll = new ScrollPane(grid);
        scroll.getStyleClass().add("content-scroll");
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);

        emptyState = new EmptyState(this::requestCreate);
        StackPane content = new StackPane(scroll, emptyState);
        StackPane.setAlignment(emptyState, Pos.CENTER);
        emptyState.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);

        setTop(buildHeader());
        setCenter(content);
        setBottom(buildFooter());

        refreshStats();
        refreshEmptyState();
    }

    private Node buildHeader() {
        HBox header = new HBox(12);
        header.getStyleClass().add("app-header");
        header.setAlignment(Pos.CENTER_LEFT);

        StackPane mark = new StackPane(UiSupport.imageView(APP_ICON, 38));
        mark.getStyleClass().add("brand-mark");

        Label title = new Label("Sandglass");
        title.getStyleClass().add("brand-title");

        Label subtitle = new Label("时之砂 · 让时间看得见");
        subtitle.getStyleClass().add("brand-sub");

        VBox brand = new VBox(1, title, subtitle);
        brand.setAlignment(Pos.CENTER_LEFT);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        themeButton = UiSupport.iconButton(Icons.MOON, "切换深浅主题", this::toggleTheme);
        Button settings = UiSupport.iconButton(Icons.SETTINGS, "设置", this::requestSettings);

        Button create = new Button("新建倒计时", Icons.of(Icons.PLUS, 16));
        create.getStyleClass().add("primary-button");
        create.setFocusTraversable(false);
        create.setOnAction(event -> requestCreate());

        HBox actions = new HBox(6, themeButton, settings, create);
        actions.setAlignment(Pos.CENTER_RIGHT);

        header.getChildren().addAll(mark, brand, spacer, actions);
        return header;
    }

    private Node buildFooter() {
        HBox footer = new HBox(10);
        footer.getStyleClass().add("app-footer");
        footer.setAlignment(Pos.CENTER_LEFT);

        Label hint = new Label("关闭窗口将最小化到系统托盘，计时继续");
        hint.getStyleClass().add("footer-text");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        statsLabel.getStyleClass().add("footer-text");

        footer.getChildren().addAll(hint, spacer, statsLabel);
        return footer;
    }

    private void toggleTheme() {
        theme = theme.toggled();
        if (getScene() != null) {
            ThemeManager.apply(getScene(), theme);
        }
        themeButton.setGraphic(Icons.of(theme == Theme.DARK ? Icons.MOON : Icons.SUN, 17));
    }

    private void requestCreate() {
        // 新建倒计时在 M2 实现
    }

    private void requestSettings() {
        // 设置面板在 M5 实现
    }

    private void refreshStats() {
        int count = grid.getChildren().size();
        statsLabel.setText(count + " 个倒计时");
    }

    private void refreshEmptyState() {
        boolean empty = grid.getChildren().isEmpty();
        emptyState.setVisible(empty);
        emptyState.setManaged(empty);
    }

    public Stage stage() {
        return stage;
    }
}
