package io.github.haoxingsong.sandglass.ui;

import com.sun.jna.Library;
import com.sun.jna.Native;
import com.sun.jna.Pointer;
import com.sun.jna.platform.win32.Kernel32;
import com.sun.jna.platform.win32.User32;
import com.sun.jna.platform.win32.WinDef;
import com.sun.jna.ptr.IntByReference;
import io.github.haoxingsong.sandglass.model.Theme;
import javafx.stage.Stage;

/**
 * 让 Windows 原生标题栏跟随应用的深浅主题。
 *
 * <p>JavaFX 无法直接修改系统标题栏颜色，这里通过 DWM 的沉浸式深色模式与标题栏配色属性实现。
 * 非 Windows 系统或系统版本过低时静默跳过，保持原生外观。</p>
 */
public final class WindowChrome {

    private static final int DWMWA_USE_IMMERSIVE_DARK_MODE = 20;
    private static final int DWMWA_BORDER_COLOR = 34;
    private static final int DWMWA_CAPTION_COLOR = 35;
    private static final int DWMWA_TEXT_COLOR = 36;

    /** COLORREF 为 0x00BBGGRR。 */
    private static final int DARK_CAPTION = 0x00140F0D;   // #0D0F14
    private static final int DARK_BORDER = 0x0038302A;    // #2A3038
    private static final int DARK_TEXT = 0x00F2ECE8;      // #E8ECF2
    private static final int LIGHT_CAPTION = 0x00E4EEF3;  // #F3EEE4
    private static final int LIGHT_BORDER = 0x00BACDD8;   // #D8CDBA
    private static final int LIGHT_TEXT = 0x0020262A;     // #2A2620

    private static final boolean WINDOWS = System.getProperty("os.name", "")
            .toLowerCase().contains("win");

    private WindowChrome() {
    }

    public static void apply(Stage stage, Theme theme) {
        if (!WINDOWS || stage == null || stage.getTitle() == null) {
            return;
        }
        try {
            WinDef.HWND hwnd = findWindow(stage.getTitle());
            if (hwnd == null) {
                return;
            }
            boolean dark = theme == Theme.DARK;
            set(hwnd, DWMWA_USE_IMMERSIVE_DARK_MODE, dark ? 1 : 0);
            set(hwnd, DWMWA_CAPTION_COLOR, dark ? DARK_CAPTION : LIGHT_CAPTION);
            set(hwnd, DWMWA_BORDER_COLOR, dark ? DARK_BORDER : LIGHT_BORDER);
            set(hwnd, DWMWA_TEXT_COLOR, dark ? DARK_TEXT : LIGHT_TEXT);
        } catch (Throwable ignored) {
            // 保持原生标题栏，不影响应用运行
        }
    }

    /** 按标题与当前进程查找窗口句柄，避免多实例时改到别的窗口。 */
    private static WinDef.HWND findWindow(String title) {
        final WinDef.HWND[] found = new WinDef.HWND[1];
        final int pid = Kernel32.INSTANCE.GetCurrentProcessId();
        User32.INSTANCE.EnumWindows((hwnd, data) -> {
            IntByReference windowPid = new IntByReference();
            User32.INSTANCE.GetWindowThreadProcessId(hwnd, windowPid);
            if (windowPid.getValue() != pid) {
                return true;
            }
            char[] buffer = new char[512];
            User32.INSTANCE.GetWindowText(hwnd, buffer, buffer.length);
            if (title.equals(Native.toString(buffer))) {
                found[0] = hwnd;
                return false;
            }
            return true;
        }, Pointer.NULL);
        return found[0];
    }

    private static void set(WinDef.HWND hwnd, int attribute, int value) {
        try {
            Dwmapi.INSTANCE.DwmSetWindowAttribute(hwnd, attribute, new IntByReference(value), 4);
        } catch (Throwable ignored) {
            // 旧版 Windows 不支持该属性时忽略
        }
    }

    private interface Dwmapi extends Library {
        Dwmapi INSTANCE = Native.load("dwmapi", Dwmapi.class);

        int DwmSetWindowAttribute(WinDef.HWND hwnd, int attribute, IntByReference value, int size);
    }
}
