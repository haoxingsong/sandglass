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
- 深色 / 浅色主题即时切换并记忆
- 紫禁砂色调的圆角卡片界面，等宽数字、环形进度

## 截图

> 运行截图将在 M7 文档完善阶段补充到 `docs/screenshots/`。

## 构建与运行

环境要求：JDK 17、Maven 3.9+、Windows 10/11。

```bash
# 运行
mvn javafx:run

# 单元测试
mvn test

# 打包可执行目录（jpackage）
mvn package
jpackage --type app-image --name Sandglass --input target/app --main-jar sandglass.jar ^
         --main-class io.github.haoxingsong.sandglass.Launcher --dest target/dist
```

详细打包说明将在 M7 文档完善阶段补充到 `docs/PACKAGING.md`。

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
- [ ] M7 jpackage 打包 + 文档完善

## 许可证

[MIT](LICENSE)
