package io.github.haoxingsong.sandglass.service;

import javax.imageio.ImageIO;
import java.awt.Image;
import java.awt.MenuItem;
import java.awt.PopupMenu;
import java.awt.SystemTray;
import java.awt.TrayIcon;
import java.io.IOException;
import java.io.InputStream;

/**
 * 系统托盘：常驻图标、右键菜单与气泡通知。
 *
 * <p>注意：AWT 回调运行在 EDT 上，调用方需自行切换到 JavaFX 线程。</p>
 */
public final class TrayService implements AutoCloseable {

    private static final String ICON_RESOURCE = "/io/github/haoxingsong/sandglass/images/app-32.png";

    private final Runnable onShowWindow;
    private final Runnable onExit;
    private TrayIcon trayIcon;
    private boolean installed;

    public TrayService(Runnable onShowWindow, Runnable onExit) {
        this.onShowWindow = onShowWindow;
        this.onExit = onExit;
    }

    public boolean install() {
        if (installed || !SystemTray.isSupported()) {
            return false;
        }
        try (InputStream stream = TrayService.class.getResourceAsStream(ICON_RESOURCE)) {
            if (stream == null) {
                return false;
            }
            Image image = ImageIO.read(stream);
            trayIcon = new TrayIcon(image, "Sandglass · 时之砂");
            trayIcon.setImageAutoSize(true);
            trayIcon.addActionListener(event -> onShowWindow.run());

            PopupMenu menu = new PopupMenu();
            MenuItem show = new MenuItem("显示主窗口");
            show.addActionListener(event -> onShowWindow.run());
            MenuItem exit = new MenuItem("退出 Sandglass");
            exit.addActionListener(event -> onExit.run());
            menu.add(show);
            menu.addSeparator();
            menu.add(exit);
            trayIcon.setPopupMenu(menu);

            SystemTray.getSystemTray().add(trayIcon);
            installed = true;
            return true;
        } catch (IOException | java.awt.AWTException exception) {
            System.err.println("[Sandglass] 无法创建系统托盘: " + exception.getMessage());
            return false;
        }
    }

    public boolean isInstalled() {
        return installed;
    }

    public void notifyFinished(String timerName) {
        if (!installed || trayIcon == null) {
            return;
        }
        trayIcon.displayMessage("时间到 · " + timerName, "该倒计时已完成", TrayIcon.MessageType.INFO);
    }

    public void notifyInfo(String message) {
        if (!installed || trayIcon == null) {
            return;
        }
        trayIcon.displayMessage("Sandglass · 时之砂", message, TrayIcon.MessageType.NONE);
    }

    @Override
    public void close() {
        if (trayIcon != null) {
            SystemTray.getSystemTray().remove(trayIcon);
            trayIcon = null;
        }
        installed = false;
    }
}
