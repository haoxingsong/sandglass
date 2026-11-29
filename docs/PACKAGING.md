# Sandglass 打包指南

本文说明如何把 Sandglass 构建为 Windows 可分发程序。应用基于 Java 17 + JavaFX 17（非模块化），推荐使用 JDK 自带的 `jpackage` 生成绿色版目录或安装包。

## 前置条件

- JDK 17 或更高版本（需包含 `jpackage`，Temurin / Oracle JDK 均可）
- Maven 3.9+
- Windows 10 / 11
- 可选：[WiX Toolset 3.x](https://wixtoolset.org/)（仅生成 `.msi` / `.exe` 安装包时需要）

检查环境：

```powershell
java -version
jpackage --version
mvn -version
```

## 1. 构建运行目录

```powershell
mvn clean package
```

产物：

- `target/app/sandglass.jar`：应用主 jar（`Main-Class` 为 `Launcher`）
- `target/app/lib/`：JavaFX、Jackson 等运行时依赖

> `Launcher` 是一个不继承 `javafx.application.Application` 的入口类，用于规避以 classpath 方式启动时出现的
> “JavaFX runtime components are missing” 错误。

## 2. 生成绿色版目录（app-image）

```powershell
jpackage --type app-image `
  --name Sandglass `
  --app-version 1.1.4 `
  --input target\app `
  --main-jar sandglass.jar `
  --main-class io.github.haoxingsong.sandglass.Launcher `
  --dest target\dist `
  --icon src\main\resources\io\github\haoxingsong\sandglass\images\app.ico `
  --add-modules java.base,java.desktop,java.logging,java.xml,java.prefs,jdk.unsupported,java.net.http `
  --java-options "-Dfile.encoding=UTF-8"
```

产物结构：

```
target/dist/Sandglass/
├── Sandglass.exe      # 双击启动
├── app/               # sandglass.jar 与 lib/
└── runtime/           # 精简后的 Java 运行时
```

把整个 `Sandglass` 目录复制到任意位置即可运行，无需系统预装 Java。

### 关于 `--add-modules`

`jdk.unsupported` **必须包含**。JavaFX 的 Marlin 渲染器会访问 `sun.misc.Unsafe`，缺少该模块时应用启动后会在渲染阶段抛出：

```
java.lang.NoClassDefFoundError: sun/misc/Unsafe
```

其余模块用于 AWT 系统托盘（`java.desktop`）、日志（`java.logging`）、XML（`java.xml`）和
检查更新（`java.net.http`）。`java.net.http` 缺失时，启动阶段创建更新服务会抛
`NoClassDefFoundError`，jpackage 启动器只显示一个 “Failed to launch JVM” 对话框。

## 3. 生成安装包（需要 WiX）

### 3.1 准备 WiX Toolset 3.x

jpackage（JDK 17）只支持 WiX Toolset 3.x，不支持 WiX 4/5。可用便携版，无需管理员安装：

```powershell
$dest = "$env:TEMP\wix314"
Invoke-WebRequest `
  -Uri "https://github.com/wixtoolset/wix3/releases/download/wix3141rtm/wix314-binaries.zip" `
  -OutFile "$env:TEMP\wix314-binaries.zip" -UseBasicParsing
Expand-Archive "$env:TEMP\wix314-binaries.zip" -DestinationPath $dest -Force
# 便携包里 candle.exe / light.exe 位于解压根目录
$env:PATH = "$dest;$env:PATH"
```

`candle.exe -?` 能输出版本信息即安装就绪。

### 3.2 生成 MSI

```powershell
jpackage --type msi `
  --name Sandglass `
  --app-version 1.1.4 `
  --vendor "haoxingsong" `
  --description "Sandglass 时之砂 - 现代 JavaFX 桌面倒计时应用" `
  --input target\app `
  --main-jar sandglass.jar `
  --main-class io.github.haoxingsong.sandglass.Launcher `
  --dest target\installer `
  --icon src\main\resources\io\github\haoxingsong\sandglass\images\app.ico `
  --add-modules java.base,java.desktop,java.logging,java.xml,java.prefs,jdk.unsupported,java.net.http `
  --java-options "-Dfile.encoding=UTF-8" `
  --win-dir-chooser `
  --win-shortcut `
  --win-menu `
  --win-menu-group Sandglass
```

> **已验证**：本机构建产出 `target/installer/Sandglass-1.1.4.msi`（约 39 MB），
> 通过 Windows Installer 读取到 `ProductName = Sandglass`、`ProductVersion = 1.1.4`。
> 安装包未做代码签名，Windows SmartScreen 可能提示“未知发布者”。
> 绿色版 `target/dist/Sandglass/Sandglass.exe` 同样已验证可启动、加载持久化数据并显示托盘图标。

## 提示音格式

内置提示音为 WAV。用户导入支持 `mp3`、`wav`、`m4a`、`aac`、`aiff`、`aif`，由 JavaFX Media 解码。
若某个文件无法解码，应用会给出中文错误提示且不会崩溃。

## 数据目录

打包版与开发版共用同一数据目录：

```
%APPDATA%\Sandglass\
├── data.json   # 设置、倒计时、提示音索引
└── sounds\     # 用户导入的音频文件
```

卸载或迁移时复制该目录即可保留全部倒计时与设置。

## 常见问题

| 现象 | 原因与处理 |
| --- | --- |
| 启动报 `JavaFX runtime components are missing` | 确保 `--main-class` 使用 `Launcher`，且 `app/lib` 中包含 JavaFX 依赖 |
| 启动报 `NoClassDefFoundError: sun/misc/Unsafe` | `--add-modules` 中补上 `jdk.unsupported` |
| 双击 exe 只弹出 “Failed to launch JVM” | 运行时缺少应用用到的 JDK 模块（如更新功能需要 `java.net.http`），在 `--add-modules` 中补齐后重新打包 |
| `jpackage` 报 WiX 相关错误 | 安装 WiX Toolset **3.x**（jpackage 17 不支持 WiX 4/5），并确保 `candle.exe` / `light.exe` 所在目录在 `PATH` 中 |
| 系统托盘气泡不显示 | Windows“专注助手 / 请勿打扰”会拦截通知，关闭后即可看到 |
| 关闭窗口后程序仍在运行 | 默认行为是最小化到系统托盘；可在“设置 → 关闭窗口时”改为“直接退出应用” |
