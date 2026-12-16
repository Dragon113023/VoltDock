# Windows Android 开发环境搭建避坑指南（本机定制版）

本指南基于你当前的 Windows 环境实测情况编写，重点解决两个常见大坑：
1. **JDK 版本冲突**：你的系统默认安装的是 **JDK 26 (`26.0.1`)**，直接用于 Android Gradle 构建会报错（AGP 需要 JDK 17 或 JDK 21）。我们通过**直接使用 Android Studio 内置 JBR 21** 来彻底规避，不需要卸载你原来的 JDK 26。
2. **C 盘爆满问题**：Android Studio + SDK + 模拟器 + Gradle 缓存动辄占用 **20~35 GB**。下方步骤会将所有大体积目录统一规划到 **非 C 盘（如 `E:\`）**。

---

## 0. 当前环境检测结果

| 工具 | 当前状态 | 说明 |
| :--- | :--- | :--- |
| **Git** | 已安装 (`v2.54.0`，位于 `E:\software\Git`) | 无需重装 |
| **JDK** | 已安装 JDK 26 (`26.0.1`) | 版本过高，Android 构建将单独指向 Studio 内置 JBR 21 |
| **Android Studio** | 未安装 | 需要安装 |
| **Android SDK** | 未安装 | 安装 Studio 时一并配置到非 C 盘 |

---

## 第一步：规划非 C 盘目录（强烈建议）

建议在 `E:\`（或你空间充裕的盘符）预先建立清晰的目录结构，例如：

```text
E:\Android\
├── AndroidStudio\     # Android Studio 本体安装目录
├── Sdk\               # Android SDK（平台工具、编译工具、系统镜像）
├── .android\          # AVD 虚拟设备镜像缓存（单个模拟器 5~10GB）
└── .gradle\           # Gradle 依赖与构建缓存（项目多了会占 5~10GB）
```

> **提示**：路径中**绝对不要包含中文或空格**（例如不要放进 `E:\安卓开发\`），否则部分 NDK/Gradle 脚本会出现莫名其妙的报错。

---

## 第二步：配置环境变量（在装 SDK 之前设置）

在 Windows 搜索栏打开 **“编辑系统环境变量” -> “环境变量”**，在 **用户变量** 中新建以下变量（假设你用 `E:\Android`）：

| 变量名 | 变量值 | 作用 |
| :--- | :--- | :--- |
| `ANDROID_HOME` | `E:\Android\Sdk` | 让命令行和 Gradle 识别 Android SDK 位置 |
| `ANDROID_USER_HOME` | `E:\Android\.android` | 将 AVD 模拟器镜像移出 C 盘 |
| `GRADLE_USER_HOME` | `E:\Android\.gradle` | 将 Gradle 缓存移出 C 盘 |

同时，编辑用户变量中的 **`Path`**，新增两条：
* `%ANDROID_HOME%\platform-tools`（用于运行 `adb` 真机调试命令）
* `%ANDROID_HOME%\emulator`（用于命令行启动模拟器）

---

## 第三步：下载并安装 Android Studio

1. **官方下载地址**：
   * 国际官网：https://developer.android.com/studio
   * 国内镜像（直连更快）：https://developer.android.google.cn/studio
2. 下载最新的 Windows `.exe` 安装包（64-bit）。
3. 安装向导要点：
   * **安装路径**改为 `E:\Android\AndroidStudio`。
   * 勾选 **Android Virtual Device**（后续若无真机可作为辅助预览）。
4. **首次启动配置（Setup Wizard）**：
   * Install Type 选择 **Custom（自定义）**（关键！不要选 Standard，否则 SDK 会默认装进 C 盘）。
   * **Android SDK Location** 改为 `E:\Android\Sdk`。
   * 勾选最新稳定版 Android SDK Platform（API 36 / 37）与 Android SDK Platform-Tools。
   * 点击 Finish 等待下载完成。

---

## 第四步：锁定 Gradle JDK 为内置 JBR 21（避开 JDK 26 冲突）

安装完成后，打开 Android Studio：
1. 进入 **Settings (`Ctrl + Alt + S`) -> Build, Execution, Deployment -> Build Tools -> Gradle**。
2. 将 **Gradle JDK** 设置为 **`jbr-21 (JetBrains Runtime 21)`**（位于 `E:\Android\AndroidStudio\jbr`）。
3. **如果你后续要在 PowerShell / 终端中手动运行 `.\gradlew` 命令**：
   不要修改系统全局 JDK 26，只需在当前终端临时指定，或在项目里使用 Android Studio 内置终端（会自动使用 JBR 21）。如果需要命令行随时跑，也可以在 PowerShell 执行：
   ```powershell
   $env:JAVA_HOME = "E:\Android\AndroidStudio\jbr"
   .\gradlew assembleDebug
   ```

---

## 第五步：准备真机调试（本项目强烈推荐！）

因为本项目高度依赖 **真实充电状态、横屏重力感应、环境光传感器（夜间红光）、OLED 实拍效果、以及国产 ROM 锁屏权限行为**，**强烈建议用一台安卓真机调试**（主力机或闲置旧安卓机都可以，Android 8.0 以上即可）：

1. 在手机 **设置 -> 关于手机** 中，连续点击 **版本号 / 系统版本** 7 次，开启“开发者模式”。
2. 进入 **设置 -> 开发者选项**：
   * 开启 **USB 调试**。
   * （小米/红米手机额外开启：**USB 调试（安全设置）** 和 **USB 安装**）。
3. 用数据线连上电脑，手机弹出“允许 USB 调试吗？”时勾选“一律允许”并确认。
4. （进阶便利）Android 11+ 支持 **无线调试**：拔掉线也能直接在 Android Studio 里部署代码，调试“插拔充电器自动触发”时极其方便！

---

## 第六步：国内网络环境说明

首次拉取 Gradle 依赖（Google Maven / Maven Central）时：
* 如果你有全局代理工具，在 Android Studio 的 **Settings -> Appearance & Behavior -> System Settings -> HTTP Proxy** 中勾选 `Auto-detect proxy settings` 或配置本地代理端口，构建会非常丝滑。
* 如果没有代理，我们会在后续初始化项目 `settings.gradle.kts` 时为你预留阿里云镜像源注释开关，按需开启即可。

---

## 环境验收清单

装好 Android Studio 与 SDK 并重启终端后，在 PowerShell 运行以下命令（或直接发给我让我帮你跑）：

```powershell
# 1. 验证 SDK 路径与 adb
echo $env:ANDROID_HOME
adb version

# 2. 验证真机连接（连上手机并开启 USB 调试后应看到 device）
adb devices

# 3. 验证 Studio 内置 JBR 21
& "E:\Android\AndroidStudio\jbr\bin\java.exe" -version
```

当以上三项全部正常输出时，环境就彻底准备就绪了！接下来告诉我一声，我直接为你生成完整的多模块 Kotlin + Jetpack Compose 工程骨架并跑通 `v0.1` 的第一版充电时钟。
