package io.github.haoxingsong.sandglass.ui;

import io.github.haoxingsong.sandglass.model.AppData;
import io.github.haoxingsong.sandglass.model.AppSettings;
import io.github.haoxingsong.sandglass.model.CountdownTimer;
import io.github.haoxingsong.sandglass.model.Theme;
import io.github.haoxingsong.sandglass.model.TimerRecord;
import io.github.haoxingsong.sandglass.model.TimerState;
import io.github.haoxingsong.sandglass.service.StorageService;
import io.github.haoxingsong.sandglass.service.TimerEngine;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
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
import javafx.util.Duration;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 主界面：品牌头部 + 倒计时卡片网格 + 空状态 + 底部状态栏。
 */
public final class MainView extends BorderPane implements TimerCard.Actions {

    private static final String APP_ICON = "/io/github/haoxingsong/sandglass/images/app-64.png";

    private final Stage stage;
    private final TimerEngine engine;
    private final StorageService storage;
    private final AppData loadedData;
    private final Timeline autoSave;
    private final FlowPane grid = new FlowPane();
    private final ScrollPane scroll;
    private final EmptyState emptyState;
    private final Label statsLabel = new Label();

    private final Map<String, TimerCard> cards = new LinkedHashMap<>();
    private final List<CountdownTimer> timers = new ArrayList<>();

    private AppSettings settings;
    private Theme theme = Theme.DARK;
    private Button themeButton;

    public MainView(Stage stage) {
        this.stage = stage;
        this.storage = StorageService.createDefault();
        this.loadedData = storage.load();
        this.settings = loadedData.settings();
        this.theme = settings.theme();
        this.engine = new TimerEngine(Platform::runLater);
        this.autoSave = new Timeline(new KeyFrame(Duration.seconds(5), event -> scheduleAutoSave()));
        this.autoSave.setCycleCount(Animation.INDEFINITE);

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

        engine.addListener(new TimerEngine.Listener() {
            @Override
            public void onTick(CountdownTimer timer) {
                updateCard(timer);
            }

            @Override
            public void onFinished(CountdownTimer timer) {
                updateCard(timer);
                refreshStats();
            }
        });
        engine.start();
        restoreTimers();
        autoSave.play();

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

        themeButton = UiSupport.iconButton(theme == Theme.DARK ? Icons.MOON : Icons.SUN,
                "切换深浅主题", this::toggleTheme);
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

    private void requestCreate() {
        TimerEditorDialog.show(stage, theme, null, (name, millis) -> {
            addTimer(new CountdownTimer(UUID.randomUUID().toString(), name, millis, System::nanoTime));
            persist();
        });
    }

    private void addTimer(CountdownTimer timer) {
        TimerCard card = new TimerCard(timer, this);
        cards.put(timer.id(), card);
        timers.add(timer);
        engine.register(timer);
        grid.getChildren().add(card);
        refreshEmptyState();
        refreshStats();
    }

    private void restoreTimers() {
        for (TimerRecord record : loadedData.timers()) {
            try {
                addTimer(CountdownTimer.restored(record.id(), record.name(), record.totalMillis(),
                        record.remainingMillis(), record.state(), System::nanoTime));
            } catch (RuntimeException exception) {
                System.err.println("[Sandglass] 忽略无法恢复的倒计时: " + exception.getMessage());
            }
        }
    }

    private void updateCard(CountdownTimer timer) {
        TimerCard card = cards.get(timer.id());
        if (card != null) {
            card.refresh();
        }
    }

    @Override
    public void toggle(TimerCard card) {
        CountdownTimer timer = card.timer();
        if (timer.state() == TimerState.RUNNING) {
            timer.pause();
        } else {
            timer.start();
        }
        card.refreshAll();
        refreshStats();
        persist();
    }

    @Override
    public void reset(TimerCard card) {
        card.timer().reset();
        card.refreshAll();
        refreshStats();
        persist();
    }

    @Override
    public void edit(TimerCard card) {
        CountdownTimer timer = card.timer();
        TimerEditorDialog.show(stage, theme, timer, (name, millis) -> {
            timer.applyEdit(name, millis);
            card.refreshAll();
            refreshStats();
            persist();
        });
    }

    @Override
    public void delete(TimerCard card) {
        CountdownTimer timer = card.timer();
        ConfirmDialog.show(stage, theme, "删除倒计时",
                "确定要删除「" + timer.name() + "」吗？删除后不可恢复。",
                "删除", () -> {
                    engine.unregister(timer.id());
                    cards.remove(timer.id());
                    timers.remove(timer);
                    grid.getChildren().remove(card);
                    refreshEmptyState();
                    refreshStats();
                    persist();
                });
    }

    private void toggleTheme() {
        theme = theme.toggled();
        settings = settings.withTheme(theme);
        if (getScene() != null) {
            ThemeManager.apply(getScene(), theme);
        }
        themeButton.setGraphic(Icons.of(theme == Theme.DARK ? Icons.MOON : Icons.SUN, 17));
        persist();
    }

    private void requestSettings() {
        // 设置面板在 M5 实现
    }

    private void scheduleAutoSave() {
        boolean running = timers.stream().anyMatch(timer -> timer.state() == TimerState.RUNNING);
        if (running) {
            persist();
        }
    }

    private void persist() {
        List<TimerRecord> records = new ArrayList<>(timers.size());
        for (CountdownTimer timer : timers) {
            records.add(new TimerRecord(timer.id(), timer.name(), timer.totalMillis(),
                    timer.remainingMillis(), timer.state().name()));
        }
        AppData data = new AppData(AppData.CURRENT_VERSION, settings, records);
        try {
            storage.save(data);
        } catch (IOException exception) {
            System.err.println("[Sandglass] 保存数据失败: " + exception.getMessage());
        }
    }

    private void refreshStats() {
        long running = timers.stream().filter(timer -> timer.state() == TimerState.RUNNING).count();
        String text = timers.size() + " 个倒计时";
        if (running > 0) {
            text += " · " + running + " 个运行中";
        }
        statsLabel.setText(text);
    }

    private void refreshEmptyState() {
        boolean empty = grid.getChildren().isEmpty();
        emptyState.setVisible(empty);
        emptyState.setManaged(empty);
    }

    public void dispose() {
        autoSave.stop();
        persist();
        engine.close();
    }

    public Theme theme() {
        return theme;
    }

    public Stage stage() {
        return stage;
    }
}
