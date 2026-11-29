package io.github.haoxingsong.sandglass.service;

import io.github.haoxingsong.sandglass.model.CountdownTimer;
import io.github.haoxingsong.sandglass.model.TimerState;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.Executor;

/**
 * 计时引擎：单线程 {@link ScheduledExecutorService} 每 50ms 推进一次所有运行中的倒计时，
 * 并把回调投递到 UI 线程（构造时注入，通常是 {@code Platform::runLater}）。
 */
public final class TimerEngine implements AutoCloseable {

    public interface Listener {

        void onTick(CountdownTimer timer);

        void onFinished(CountdownTimer timer);
    }

    private static final long TICK_INTERVAL_MILLIS = 50;

    private final Executor uiExecutor;
    private final ScheduledExecutorService scheduler;
    private final Map<String, CountdownTimer> timers = new ConcurrentHashMap<>();
    private final List<Listener> listeners = new CopyOnWriteArrayList<>();

    private ScheduledFuture<?> tickTask;

    public TimerEngine(Executor uiExecutor) {
        this.uiExecutor = uiExecutor;
        this.scheduler = Executors.newSingleThreadScheduledExecutor(runnable -> {
            Thread thread = new Thread(runnable, "sandglass-timer");
            thread.setDaemon(true);
            return thread;
        });
    }

    public void start() {
        if (tickTask != null) {
            return;
        }
        tickTask = scheduler.scheduleAtFixedRate(this::tickAll, 0, TICK_INTERVAL_MILLIS, TimeUnit.MILLISECONDS);
    }

    public void register(CountdownTimer timer) {
        timers.put(timer.id(), timer);
    }

    public void unregister(String timerId) {
        timers.remove(timerId);
    }

    public void addListener(Listener listener) {
        listeners.add(listener);
    }

    public void removeListener(Listener listener) {
        listeners.remove(listener);
    }

    private void tickAll() {
        for (CountdownTimer timer : timers.values()) {
            if (timer.state() != TimerState.RUNNING) {
                continue;
            }
            boolean finished = timer.tick();
            if (finished) {
                uiExecutor.execute(() -> listeners.forEach(listener -> listener.onFinished(timer)));
            } else {
                uiExecutor.execute(() -> listeners.forEach(listener -> listener.onTick(timer)));
            }
        }
    }

    @Override
    public void close() {
        if (tickTask != null) {
            tickTask.cancel(true);
            tickTask = null;
        }
        scheduler.shutdownNow();
        timers.clear();
        listeners.clear();
    }
}
