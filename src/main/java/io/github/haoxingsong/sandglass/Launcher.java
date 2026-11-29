package io.github.haoxingsong.sandglass;

/**
 * 非 JavaFX 启动入口。
 *
 * <p>以普通类作为 main-class 启动，避免 JDK 启动器在 classpath 模式下
 * 检查 JavaFX 模块而抛出 “JavaFX runtime components are missing”。</p>
 */
public final class Launcher {

    private Launcher() {
    }

    public static void main(String[] args) {
        SandglassApp.main(args);
    }
}
