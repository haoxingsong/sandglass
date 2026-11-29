package io.github.haoxingsong.sandglass.service;

import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;

import java.net.URL;
import java.util.function.Consumer;

/**
 * 提示音播放服务，基于 JavaFX Media/MediaPlayer。
 *
 * <p>任意时刻只播放一个音频；播放结束、出错或被停止时都会通过回调通知调用方。</p>
 */
public final class SoundService implements AutoCloseable {

    private final Consumer<String> errorHandler;

    private MediaPlayer player;
    private Runnable onStopped;
    private boolean playing;

    public SoundService(Consumer<String> errorHandler) {
        this.errorHandler = errorHandler;
    }

    /**
     * 播放提示音。
     *
     * @return 是否成功开始播放
     */
    public boolean play(URL url, Runnable onStopped) {
        stopInternal();
        if (url == null) {
            errorHandler.accept("提示音文件不存在");
            return false;
        }
        try {
            Media media = new Media(url.toExternalForm());
            MediaPlayer mediaPlayer = new MediaPlayer(media);
            mediaPlayer.setVolume(0.85);
            mediaPlayer.setOnReady(mediaPlayer::play);
            mediaPlayer.setOnEndOfMedia(this::stop);
            mediaPlayer.setOnError(() -> {
                String detail = media.getError() == null ? "未知错误" : media.getError().getMessage();
                errorHandler.accept("无法播放提示音：" + detail);
                stopInternal();
            });
            player = mediaPlayer;
            this.onStopped = onStopped;
            playing = true;
            return true;
        } catch (RuntimeException exception) {
            errorHandler.accept("无法播放提示音：" + exception.getMessage());
            return false;
        }
    }

    public void stop() {
        stopInternal();
    }

    public boolean isPlaying() {
        return playing;
    }

    private void stopInternal() {
        MediaPlayer current = player;
        Runnable callback = onStopped;
        boolean wasPlaying = playing;
        player = null;
        onStopped = null;
        playing = false;
        if (current != null) {
            try {
                current.stop();
            } catch (RuntimeException ignored) {
                // 忽略停止时的异常
            }
            current.dispose();
        }
        if (wasPlaying && callback != null) {
            callback.run();
        }
    }

    @Override
    public void close() {
        stopInternal();
    }
}
