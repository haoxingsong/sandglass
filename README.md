# Sandglass · 时之砂

> 一款现代、克制、养眼的 JavaFX 桌面倒计时应用。为泡面、番茄钟、专注与等待而生。

![Java](https://img.shields.io/badge/Java-17-orange)
![JavaFX](https://img.shields.io/badge/JavaFX-17-blue)
![License](https://img.shields.io/badge/License-MIT-green)

## 功能

- 多个倒计时并行运行，各自独立开始 / 暂停 / 继续 / 重置
- 倒计时模板本地持久化，重启后恢复（运行中的倒计时恢复为暂停并保留剩余时间）
- 内置提示音 + 导入自定义音频（MP3 / WAV / M4A / AAC / AIFF），可试听
- 归零时系统托盘气泡通知 + 卡片高亮闪烁，支持“停止响铃”
- 系统托盘常驻，关窗默认最小化到托盘，后台继续计时
- 深色 / 浅色主题即时切换并记忆，Windows 原生标题栏同步换色
- 紫禁砂色调的圆角卡片界面，等宽数字、环形进度
- 点击卡片进入沙漏专注页：大号沙漏动画随剩余时间流转，一侧漏空自动翻转，直到倒计时结束
- 启动时自动检查新版本，发现更新可直接在应用内下载并安装

## 截图

| 浅色主题 | 深色主题 |
| --- | --- |
| ![浅色主题](docs/screenshots/main-light.png) | ![深色主题](docs/screenshots/main-dark.png) |

| 设置面板 | 新建 / 编辑倒计时 |
| --- | --- |
| ![设置面板](docs/screenshots/settings-light.png) | ![编辑倒计时](docs/screenshots/timer-editor.png) |

| 沙漏专注页（点击卡片进入） |
| --- |
| ![沙漏专注页](docs/screenshots/focus-light.png) |

## 使用

1. 点击右上角“新建倒计时”，填写名称与时长，可即时试听提示音。
2. 卡片上的按钮可开始 / 暂停 / 继续 / 重置，铅笔图标编辑，垃圾桶图标删除。
3. 点击卡片空白处进入沙漏专注页，大号沙漏动画与剩余时间同步流转，可继续暂停 / 重置 / 编辑，点“返回列表”回到卡片网格。
3. 关闭窗口默认最小化到系统托盘，计时继续；双击托盘图标或使用托盘菜单恢复窗口。
4. “设置”中可切换深浅主题、修改关闭窗口行为，以及导入 / 试听 / 删除提示音。
5. 启动时若检测到新版本会自动提示，可直接下载并安装；也可在「设置 → 关于 → 检查更新」手动检查。

## 构建与运行

环境要求：JDK 17、Maven 3.9+、Windows 10/11。

```bash
# 运行
mvn javafx:run

# 单元测试
mvn test

# 完整校验（编译 + 测试）
mvn verify

# 打包可执行目录
mvn package
```

打包为 Windows 绿色版或 `.msi` 安装包的完整步骤（WiX 准备、jpackage 参数）见
[打包指南](docs/PACKAGING.md)。

## 数据存储

所有数据保存在 `%APPDATA%\Sandglass\`：

- `data.json`：倒计时模板与设置
- `sounds\`：用户导入的提示音

## 路线图

- [x] M1 工程骨架 + 主窗口空壳可运行
- [x] M2 倒计时核心（创建 / 计时 / 暂停 / 重置 / 多实例并行）
- [x] M3 持久化 + 模板管理
- [x] M4 提示音（内置 + 导入 + 试听）与结束通知
- [x] M5 系统托盘 + 设置
- [x] M6 深浅主题 + 视觉打磨
- [x] M7 jpackage 打包 + 文档完善

## 许可证

[MIT](LICENSE)
