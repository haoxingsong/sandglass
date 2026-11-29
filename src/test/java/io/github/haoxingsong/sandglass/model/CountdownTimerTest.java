package io.github.haoxingsong.sandglass.model;

import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CountdownTimerTest {

    private final AtomicLong nanos = new AtomicLong(1_000_000_000L);

    private CountdownTimer timer(long totalSeconds) {
        return new CountdownTimer("timer-1", "测试", totalSeconds * 1000, nanos::get);
    }

    private void advanceMillis(long millis) {
        nanos.addAndGet(millis * 1_000_000L);
    }

    @Test
    void startsIdleWithFullRemaining() {
        CountdownTimer timer = timer(60);
        assertEquals(TimerState.IDLE, timer.state());
        assertEquals(60_000, timer.remainingMillis());
        assertEquals(1.0, timer.progress(), 1e-9);
    }

    @Test
    void tickComputesRemainingFromDeadline() {
        CountdownTimer timer = timer(60);
        timer.start();
        assertEquals(TimerState.RUNNING, timer.state());

        advanceMillis(1_500);
        timer.tick();
        assertEquals(58_500, timer.remainingMillis());

        advanceMillis(8_500);
        timer.tick();
        assertEquals(50_000, timer.remainingMillis());
    }

    @Test
    void pauseFreezesRemainingTime() {
        CountdownTimer timer = timer(60);
        timer.start();
        advanceMillis(10_000);
        timer.pause();

        assertEquals(TimerState.PAUSED, timer.state());
        assertEquals(50_000, timer.remainingMillis());

        advanceMillis(30_000);
        assertEquals(50_000, timer.remainingMillis());
    }

    @Test
    void resumeContinuesFromPausedValue() {
        CountdownTimer timer = timer(60);
        timer.start();
        advanceMillis(20_000);
        timer.pause();
        timer.start();
        assertEquals(TimerState.RUNNING, timer.state());

        advanceMillis(5_000);
        timer.tick();
        assertEquals(35_000, timer.remainingMillis());
    }

    @Test
    void tickReportsFinishExactlyOnce() {
        CountdownTimer timer = timer(5);
        timer.start();

        advanceMillis(4_000);
        assertFalse(timer.tick());
        assertEquals(TimerState.RUNNING, timer.state());

        advanceMillis(1_001);
        assertTrue(timer.tick());
        assertEquals(TimerState.FINISHED, timer.state());
        assertEquals(0, timer.remainingMillis());
        assertFalse(timer.tick());
    }

    @Test
    void resetRestoresIdleAndFullDuration() {
        CountdownTimer timer = timer(60);
        timer.start();
        advanceMillis(15_000);
        timer.pause();
        timer.reset();

        assertEquals(TimerState.IDLE, timer.state());
        assertEquals(60_000, timer.remainingMillis());
    }

    @Test
    void startAfterFinishRestartsFromFullDuration() {
        CountdownTimer timer = timer(3);
        timer.start();
        advanceMillis(3_100);
        assertTrue(timer.tick());

        timer.start();
        assertEquals(TimerState.RUNNING, timer.state());
        assertEquals(3_000, timer.remainingMillis());
    }

    @Test
    void editResetsTimerAndKeepsNewDuration() {
        CountdownTimer timer = timer(60);
        timer.start();
        advanceMillis(5_000);

        timer.applyEdit("新的名字", 90_000);
        assertEquals("新的名字", timer.name());
        assertEquals(TimerState.IDLE, timer.state());
        assertEquals(90_000, timer.remainingMillis());
        assertEquals(90_000, timer.totalMillis());
    }

    @Test
    void progressReflectsRemainingRatio() {
        CountdownTimer timer = timer(100);
        timer.start();
        advanceMillis(25_000);
        timer.tick();
        assertEquals(0.75, timer.progress(), 1e-9);
    }

    @Test
    void rejectsNonPositiveDuration() {
        assertThrows(IllegalArgumentException.class,
                () -> new CountdownTimer("bad", "非法", 0, nanos::get));
        assertThrows(IllegalArgumentException.class,
                () -> new CountdownTimer("bad", "非法", -1, nanos::get));
    }

    @Test
    void restoredRunningTimerBecomesPausedWithRemainingTime() {
        CountdownTimer timer = CountdownTimer.restored("r1", "恢复", 60_000, 42_000, "RUNNING",
                "builtin:pulse", nanos::get);
        assertEquals(TimerState.PAUSED, timer.state());
        assertEquals(42_000, timer.remainingMillis());
        assertEquals(60_000, timer.totalMillis());
        assertEquals("builtin:pulse", timer.soundId());
    }

    @Test
    void restoredPausedTimerKeepsRemainingTime() {
        CountdownTimer timer = CountdownTimer.restored("r2", "恢复", 60_000, 15_000, "PAUSED",
                null, nanos::get);
        assertEquals(TimerState.PAUSED, timer.state());
        assertEquals(15_000, timer.remainingMillis());
    }

    @Test
    void restoredIdleTimerStartsWithFullDuration() {
        CountdownTimer timer = CountdownTimer.restored("r3", "恢复", 60_000, 20_000, "IDLE",
                null, nanos::get);
        assertEquals(TimerState.IDLE, timer.state());
        assertEquals(60_000, timer.remainingMillis());
    }

    @Test
    void restoredFinishedTimerStaysFinished() {
        CountdownTimer timer = CountdownTimer.restored("r4", "恢复", 60_000, 0, "FINISHED",
                null, nanos::get);
        assertEquals(TimerState.FINISHED, timer.state());
        assertEquals(0, timer.remainingMillis());
    }

    @Test
    void unknownSavedStateFallsBackToIdle() {
        CountdownTimer timer = CountdownTimer.restored("r5", "恢复", 60_000, 30_000, "BROKEN",
                null, nanos::get);
        assertEquals(TimerState.IDLE, timer.state());
        assertEquals(60_000, timer.remainingMillis());
    }

    @Test
    void soundSelectionCanBeChangedWithoutResettingTimer() {
        CountdownTimer timer = timer(60);
        timer.start();
        advanceMillis(5_000);
        timer.tick();

        timer.setSoundId("builtin:pulse");
        assertEquals("builtin:pulse", timer.soundId());
        assertEquals(TimerState.RUNNING, timer.state());
    }
}
