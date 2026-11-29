package io.github.haoxingsong.sandglass.model;

import java.util.function.LongSupplier;

/**
 * 单个倒计时实体。
 *
 * <p>剩余时间由「截止时间戳 - 当前时间戳」实时计算，而不是每秒递减，
 * 因此暂停、系统卡顿或掉帧都不会造成计时漂移。时间源可注入，便于单元测试。</p>
 *
 * <p>线程安全：所有状态读写均加锁，可被后台计时线程与 JavaFX 线程同时访问。</p>
 */
public final class CountdownTimer {

    private final String id;
    private final LongSupplier nanoClock;

    private String name;
    private long totalMillis;
    private long remainingMillis;
    private long deadlineNanos;
    private TimerState state = TimerState.IDLE;
    private String soundId;

    public CountdownTimer(String id, String name, long totalMillis, LongSupplier nanoClock) {
        this(id, name, totalMillis, totalMillis, null, nanoClock);
    }

    public CountdownTimer(String id, String name, long totalMillis, long remainingMillis, LongSupplier nanoClock) {
        this(id, name, totalMillis, remainingMillis, null, nanoClock);
    }

    public CountdownTimer(String id, String name, long totalMillis, long remainingMillis,
                          String soundId, LongSupplier nanoClock) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("倒计时 id 不能为空");
        }
        if (totalMillis <= 0) {
            throw new IllegalArgumentException("倒计时时长必须大于 0");
        }
        this.id = id;
        this.name = name;
        this.totalMillis = totalMillis;
        this.remainingMillis = Math.min(Math.max(0, remainingMillis), totalMillis);
        this.soundId = soundId;
        this.nanoClock = nanoClock;
    }

    /**
     * 从持久化记录恢复：运行中的倒计时恢复为暂停态并保留剩余时间。
     */
    public static CountdownTimer restored(String id, String name, long totalMillis, long remainingMillis,
                                          String savedState, String soundId, LongSupplier nanoClock) {
        CountdownTimer timer = new CountdownTimer(id, name, totalMillis, remainingMillis, soundId, nanoClock);
        TimerState state;
        try {
            state = savedState == null ? TimerState.IDLE : TimerState.valueOf(savedState);
        } catch (IllegalArgumentException exception) {
            state = TimerState.IDLE;
        }
        switch (state) {
            case RUNNING, PAUSED -> timer.state =
                    timer.remainingMillis <= 0 ? TimerState.FINISHED : TimerState.PAUSED;
            case FINISHED -> {
                timer.remainingMillis = 0;
                timer.state = TimerState.FINISHED;
            }
            case IDLE -> timer.remainingMillis = totalMillis;
        }
        return timer;
    }

    public String id() {
        return id;
    }

    public synchronized String name() {
        return name;
    }

    public synchronized long totalMillis() {
        return totalMillis;
    }

    public synchronized TimerState state() {
        return state;
    }

    public synchronized String soundId() {
        return soundId;
    }

    public synchronized void setSoundId(String soundId) {
        this.soundId = soundId;
    }

    /**
     * 当前剩余毫秒数：运行中以截止时间为准，其余状态使用快照值。
     */
    public synchronized long remainingMillis() {
        if (state == TimerState.RUNNING) {
            return currentRemainingMillis();
        }
        return remainingMillis;
    }

    /**
     * 剩余进度比例，1.0 表示满，0.0 表示结束。
     */
    public synchronized double progress() {
        if (totalMillis <= 0) {
            return 0;
        }
        double ratio = (double) remainingMillis() / totalMillis;
        return Math.max(0, Math.min(1, ratio));
    }

    public synchronized void start() {
        if (state == TimerState.RUNNING) {
            return;
        }
        if (state == TimerState.FINISHED || remainingMillis <= 0) {
            remainingMillis = totalMillis;
        }
        deadlineNanos = nanoClock.getAsLong() + remainingMillis * 1_000_000L;
        state = TimerState.RUNNING;
    }

    public synchronized void pause() {
        if (state != TimerState.RUNNING) {
            return;
        }
        long value = currentRemainingMillis();
        remainingMillis = value;
        state = value <= 0 ? TimerState.FINISHED : TimerState.PAUSED;
    }

    public synchronized void reset() {
        state = TimerState.IDLE;
        remainingMillis = totalMillis;
        deadlineNanos = 0;
    }

    /**
     * 编辑名称与时长：会恢复到空闲状态并重置剩余时间。
     */
    public synchronized void applyEdit(String newName, long newTotalMillis) {
        if (newTotalMillis <= 0) {
            throw new IllegalArgumentException("倒计时时长必须大于 0");
        }
        this.name = newName;
        this.totalMillis = newTotalMillis;
        this.remainingMillis = newTotalMillis;
        this.deadlineNanos = 0;
        this.state = TimerState.IDLE;
    }

    /**
     * 推进一次计时。仅在 RUNNING 状态下有效。
     *
     * @return 本次调用是否恰好使倒计时归零（用于触发提醒）
     */
    public synchronized boolean tick() {
        if (state != TimerState.RUNNING) {
            return false;
        }
        long value = currentRemainingMillis();
        if (value <= 0) {
            remainingMillis = 0;
            state = TimerState.FINISHED;
            return true;
        }
        remainingMillis = value;
        return false;
    }

    private long currentRemainingMillis() {
        long nanosLeft = deadlineNanos - nanoClock.getAsLong();
        if (nanosLeft <= 0) {
            return 0;
        }
        return nanosLeft / 1_000_000L;
    }
}
