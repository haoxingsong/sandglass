package io.github.haoxingsong.sandglass.ui;

import io.github.haoxingsong.sandglass.model.AppData;
import io.github.haoxingsong.sandglass.model.AppSettings;
import io.github.haoxingsong.sandglass.model.CloseBehavior;
import io.github.haoxingsong.sandglass.model.CountdownTimer;
import io.github.haoxingsong.sandglass.model.Theme;
import io.github.haoxingsong.sandglass.model.TimerRecord;
import io.github.haoxingsong.sandglass.model.TimerState;
import io.github.haoxingsong.sandglass.service.SoundLibrary;
import io.github.haoxingsong.sandglass.service.SoundService;
import io.github.haoxingsong.sandglass.service.StorageService;
import io.github.haoxingsong.sandglass.service.TimerEngine;
import io.github.haoxingsong.sandglass.service.TrayService;
import io.github.haoxingsong.sandglass.update.UpdateInfo;
import io.github.haoxingsong.sandglass.update.UpdateService;
import io.github.haoxingsong.sandglass.util.AppVersion;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.PauseTransition;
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
import java.net.URL;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * 主界面：品牌头部 + 倒计时卡片网格 + 空状态 + 底部状态栏。
 */
public final class MainView extends BorderPane implements TimerCard.Actions {

    private static final String APP_ICON = "/io/github/haoxingsong/sandglass/images/app-64.png";

    private final Stage stage;
    private final TimerEngine engine;
    private final StorageService storage;
    private final SoundLibrary soundLibrary;
    private final SoundService soundService;
    private final TrayService trayService;
    private final UpdateService updateService = new UpdateService(AppVersion.VERSION);
    private final AppData loadedData;
    private final Timeline autoSave;
    private final FlowPane grid = new FlowPane();
    private final ScrollPane scroll;
    private final StackPane content = new StackPane();
    private final EmptyState emptyState;
    private final Label statsLabel = new Label();
    private final HBox ringingBar = new HBox(10);
    private final Label ringingLabel = new Label();

    private final Map<String, TimerCard> cards = new LinkedHashMap<>();
    private final List<CountdownTimer> timers = new ArrayList<>();

    private AppSettings settings;
    private Theme theme = Theme.DARK;
    private Button themeButton;
    private FocusView focusView;
    private CountdownTimer focusedTimer;
    private boolean checkingUpdate;

    public MainView(Stage stage) {
        this.stage = stage;
        this.storage = StorageService.createDefault();
        this.loadedData = storage.load();
        this.settings = loadedData.settings();
        this.theme = settings.theme();
        this.engine = new TimerEngine(Platform::runLater);
        this.autoSave = new Timeline(new KeyFrame(Duration.seconds(5), event -> scheduleAutoSave()));
        this.autoSave.setCycleCount(Animation.INDEFINITE);
        this.soundLibrary = new SoundLibrary(storage, loadedData.sounds());
        this.soundService = new SoundService(message ->
                Platform.runLater(() -> MessageDialog.show(stage, theme, "提示音", message)));
        this.trayService = new TrayService(
                () -> Platform.runLater(this::showWindow),
                () -> Platform.runLater(this::requestExit));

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
        content.getChildren().addAll(scroll, emptyState);
        StackPane.setAlignment(emptyState, Pos.CENTER);
        emptyState.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);

        setTop(buildHeader());
        setCenter(content);
        setBottom(buildBottom());

        stage.setOnCloseRequest(event -> {
            event.consume();
            if (settings.closeBehavior() == CloseBehavior.MINIMIZE_TO_TRAY) {
                minimizeToTray();
            } else {
                requestExit();
            }
        });

        engine.addListener(new TimerEngine.Listener() {
            @Override
            public void onTick(CountdownTimer timer) {
                updateCard(timer);
                if (timer == focusedTimer && focusView != null) {
                    focusView.refresh();
                }
            }

            @Override
            public void onFinished(CountdownTimer timer) {
                updateCard(timer);
                if (timer == focusedTimer && focusView != null) {
                    focusView.refresh();
                }
                refreshStats();
                handleTimerFinished(timer);
            }
        });
        engine.start();
        restoreTimers();
        autoSave.play();
        trayService.install();

        refreshStats();
        refreshEmptyState();

        PauseTransition updateDelay = new PauseTransition(Duration.seconds(2.5));
        updateDelay.setOnFinished(event -> checkForUpdates(false));
        updateDelay.play();
    }

    /**
     * 检查 GitHub 上的最新版本；manual 为 true 时在无更新/失败时给出提示。
     */
    private void checkForUpdates(boolean manual) {
        if (checkingUpdate) {
            return;
        }
        checkingUpdate = true;

        Thread worker = new Thread(() -> {
            Optional<UpdateInfo> found;
            try {
                found = updateService.check();
            } catch (Exception exception) {
                Platform.runLater(() -> {
                    checkingUpdate = false;
                    if (manual) {
                        MessageDialog.show(stage, theme, "检查更新",
                                "检查更新失败：" + exception.getMessage());
                    }
                });
                return;
            }
            Platform.runLater(() -> {
                checkingUpdate = false;
                if (found.isPresent()) {
                    UpdateDialog.show(stage, theme, updateService, found.get());
                } else if (manual) {
                    MessageDialog.show(stage, theme, "检查更新",
                            "当前已是最新版本（" + AppVersion.VERSION + "）。");
                }
            });
        }, "sandglass-update-check");
        worker.setDaemon(true);
        worker.start();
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

    private Node buildBottom() {
        ringingBar.getStyleClass().add("ringing-bar");
        ringingBar.setAlignment(Pos.CENTER_LEFT);

        Node icon = Icons.of(Icons.VOLUME, 16);
        ringingLabel.getStyleClass().add("ringing-text");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button stopButton = new Button("停止响铃");
        stopButton.getStyleClass().add("ringing-stop");
        stopButton.setFocusTraversable(false);
        stopButton.setOnAction(event -> stopRinging());

        ringingBar.getChildren().setAll(icon, ringingLabel, spacer, stopButton);
        ringingBar.setVisible(false);
        ringingBar.setManaged(false);

        HBox wrapper = new HBox(ringingBar);
        wrapper.setPadding(new Insets(0, 34, 2, 34));
        HBox.setHgrow(ringingBar, Priority.ALWAYS);

        VBox bottom = new VBox(wrapper, buildFooter());
        return bottom;
    }

    private void handleTimerFinished(CountdownTimer timer) {
        URL url = soundLibrary.resolveUrl(timer.soundId());
        boolean started = soundService.play(url, this::hideRingingBar);
        if (started) {
            ringingLabel.setText("正在响铃 · " + timer.name());
            setRingingBarVisible(true);
        }
        if (!isWindowFocused()) {
            trayService.notifyFinished(timer.name());
        }
        persist();
    }

    private void setRingingBarVisible(boolean visible) {
        ringingBar.setVisible(visible);
        ringingBar.setManaged(visible);
    }

    private void hideRingingBar() {
        setRingingBarVisible(false);
    }

    private void stopRinging() {
        soundService.stop();
        hideRingingBar();
    }

    private boolean isWindowFocused() {
        return stage.isShowing() && stage.isFocused() && !stage.isIconified();
    }

    private void showWindow() {
        if (!stage.isShowing()) {
            stage.show();
        }
        stage.setIconified(false);
        stage.toFront();
        stage.requestFocus();
    }

    private void showSoundError(String message) {
        MessageDialog.show(stage, theme, "提示音", message);
    }

    private void requestCreate() {
        TimerEditorDialog.show(stage, theme, null, soundLibrary, soundService, this::showSoundError,
                (name, millis, soundId) -> {
                    addTimer(new CountdownTimer(UUID.randomUUID().toString(), name, millis, millis,
                            soundId, System::nanoTime));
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
                        record.remainingMillis(), record.state(), record.soundId(), System::nanoTime));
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
        requestEdit(card.timer());
    }

    private void requestEdit(CountdownTimer timer) {
        TimerEditorDialog.show(stage, theme, timer, soundLibrary, soundService, this::showSoundError,
                (name, millis, soundId) -> {
                    timer.applyEdit(name, millis);
                    timer.setSoundId(soundId);
                    TimerCard card = cards.get(timer.id());
                    if (card != null) {
                        card.refreshAll();
                    }
                    if (focusView != null) {
                        focusView.refresh();
                    }
                    refreshStats();
                    persist();
                });
    }

    @Override
    public void open(TimerCard card) {
        openFocus(card.timer());
    }

    private void openFocus(CountdownTimer timer) {
        closeFocus();
        focusedTimer = timer;
        focusView = new FocusView(timer, theme, new FocusView.Actions() {
            @Override
            public void back() {
                closeFocus();
            }

            @Override
            public void toggle() {
                if (timer.state() == TimerState.RUNNING) {
                    timer.pause();
                } else {
                    timer.start();
                }
                refreshCard(timer);
                refreshStats();
                persist();
            }

            @Override
            public void reset() {
                timer.reset();
                refreshCard(timer);
                refreshStats();
                persist();
            }

            @Override
            public void edit() {
                requestEdit(timer);
            }
        });
        scroll.setVisible(true);
        scroll.setManaged(true);
        setCenter(focusView);
    }

    private void closeFocus() {
        if (focusView == null) {
            return;
        }
        focusView.dispose();
        focusView = null;
        focusedTimer = null;
        setCenter(content);
        refreshEmptyState();
    }

    private void refreshCard(CountdownTimer timer) {
        TimerCard card = cards.get(timer.id());
        if (card != null) {
            card.refreshAll();
        }
        if (focusView != null) {
            focusView.refresh();
        }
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
        applyTheme(theme.toggled());
    }

    private void applyTheme(Theme newTheme) {
        if (newTheme == theme) {
            return;
        }
        theme = newTheme;
        if (getScene() != null) {
            ThemeManager.apply(getScene(), theme);
        }
        WindowChrome.apply(stage, theme);
        themeButton.setGraphic(Icons.of(theme == Theme.DARK ? Icons.MOON : Icons.SUN, 17));
        if (focusView != null) {
            focusView.setTheme(theme);
        }
        settings = settings.withTheme(theme);
        persist();
    }

    private void requestSettings() {
        SettingsDialog.show(stage, theme, settings, soundLibrary, soundService, this::showSoundError,
                this::applyTheme,
                behavior -> {
                    settings = settings.withCloseBehavior(behavior);
                    persist();
                },
                this::persist,
                () -> checkForUpdates(true),
                storage.dataDir().toString());
    }

    private long runningCount() {
        return timers.stream().filter(timer -> timer.state() == TimerState.RUNNING).count();
    }

    private void minimizeToTray() {
        if (trayService.isInstalled()) {
            stage.hide();
            trayService.notifyInfo("Sandglass 已在后台运行，倒计时继续。");
        } else {
            stage.setIconified(true);
        }
    }

    private void requestExit() {
        long running = runningCount();
        if (running == 0) {
            Platform.exit();
            return;
        }
        showWindow();
        ConfirmDialog.show(stage, theme, "退出 Sandglass",
                "还有 " + running + " 个倒计时正在运行。退出后会保存当前进度，下次启动时以暂停状态恢复。",
                "退出", Platform::exit);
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
                    timer.remainingMillis(), timer.state().name(), timer.soundId()));
        }
        AppData data = new AppData(AppData.CURRENT_VERSION, settings, records,
                soundLibrary.importedRecords());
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
        if (focusView != null) {
            focusView.dispose();
        }
        soundService.close();
        trayService.close();
        engine.close();
    }

    public Theme theme() {
        return theme;
    }

    public Stage stage() {
        return stage;
    }
}
