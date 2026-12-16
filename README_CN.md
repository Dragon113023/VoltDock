# VoltDock

<p align="center">
  <img src="docs/images/logo.svg" alt="VoltDock 图标" width="150">
</p>

<h3 align="center">把充电中的手机，变成桌面的光学艺术时计。永久免费，开源无广告。</h3>

<p align="center">
  <a href="README.md">English</a> · <b>简体中文</b>
</p>

<p align="center">
  <a href="https://github.com/Dragon113023/VoltDock/releases/latest"><img src="https://img.shields.io/badge/下载-Android%20APK-2a78d6?style=flat-square&logo=android&logoColor=white" alt="下载 Android 版" height="34"></a>
  <a href="https://github.com/Dragon113023/VoltDock/releases/latest"><img src="https://img.shields.io/badge/下载-iOS%20(.ipa)-2a78d6?style=flat-square&logo=apple&logoColor=white" alt="下载 iOS 版" height="34"></a>
  <a href="ios/README.md"><img src="https://img.shields.io/badge/免%20Mac-iOS%20安装指南-8052ff?style=flat-square&logo=githubactions&logoColor=white" alt="免 Mac iOS 安装指南" height="34"></a>
</p>

<p align="center">
  <a href="https://github.com/Dragon113023/VoltDock/releases"><img src="docs/images/hero-showcase.svg" alt="VoltDock 光学表盘与猎户座星云液态玻璃主界面" width="920"></a>
</p>

<p align="center">
  <img src="docs/images/platforms.svg" alt="原生支持 Android 8–16 (AGSL) 与 iOS 17+ (SwiftUI Metal)，OLED 防烧屏，零广告 MIT 开源" width="820">
</p>

<p align="center">
  <a href="https://github.com/Dragon113023/VoltDock/stargazers"><img src="https://img.shields.io/github/stars/Dragon113023/VoltDock?style=social&label=Star%20VoltDock" alt="在 GitHub 上 Star VoltDock" height="28"></a><br>
  <sub>⭐ <b>喜欢这个项目？点一颗 Star 吧。</b> VoltDock 没有广告也没有推广预算，你的 Star 就是更多人发现它的方式。</sub>
</p>

<p align="center">
  Android 8.0–16（Android 13+ 享完整 AGSL 纯晶折射）· iOS 17+ &amp; iPadOS（原生 SwiftUI + Metal）<br>
  14 款精选光学表盘 · OLED 像素微移与夜间红光 · 无广告、无订阅、无需登录
</p>

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/images/stats-dark.svg">
    <img src="docs/images/stats-light.svg" alt="14 款 GPU 光学表盘、144 FPS AGSL 与 Metal 渲染、100% 永久免费 MIT 开源、Android 与 iOS 双端原生" width="880">
  </picture><br>
  <sub><b>14 款表盘：</b>实时 GPU 光学时计 · <b>144 FPS：</b>纯 AGSL &amp; Metal 着色器 · <b>100% 免费：</b>永久无内购无会员 · <b>双端原生：</b>Jetpack Compose &amp; SwiftUI</sub>
</p>

<p align="center">
  <a href="https://github.com/Dragon113023/VoltDock/actions/workflows/ios-build.yml"><img src="https://img.shields.io/github/actions/workflow/status/Dragon113023/VoltDock/ios-build.yml?logo=apple&label=iOS%20build" alt="iOS 云端构建状态"></a>
  <a href="https://github.com/Dragon113023/VoltDock/stargazers"><img src="https://img.shields.io/github/stars/Dragon113023/VoltDock?logo=github" alt="GitHub stars"></a>
  <a href="https://github.com/Dragon113023/VoltDock/issues"><img src="https://img.shields.io/github/issues/Dragon113023/VoltDock?logo=github" alt="GitHub issues"></a>
  <a href="LICENSE"><img src="https://img.shields.io/github/license/Dragon113023/VoltDock" alt="MIT 开源协议"></a>
</p>

<p align="center">
  <a href="https://github.com/Dragon113023/VoltDock/raw/main/docs/media/voltdock-demo.mp4"><img src="docs/images/demo-thumb.webp" alt="VoltDock 真机演示视频，时长 1 分 02 秒，点击观看" width="920"></a><br>
  <sub>🎬 <b>真机实录演示（1:02）：</b>点击封面观看或下载完整高清演示视频 <a href="docs/media/voltdock-demo.mp4"><code>voltdock-demo.mp4</code></a>。</sub>
</p>

| 🚀 [下载安装](#下载安装) | ⚡ [为什么选择 VoltDock](#为什么选择-voltdock) | 🖼️ [实机截图](#实机截图) | ✨ [14 款表盘](#14-款精选表盘) | 🛠️ [开发者构建](#开发者构建) |
| --- | --- | --- | --- | --- |

---

## 为什么选择 VoltDock？

**把手机放上充电支架，桌面立刻多出一块 GPU 实时渲染的光学时计——而且永久免费。**

市面上的充电时钟 App 要么只支持单一系统，要么藏着高价周订阅与开屏广告，要么用静态大字把 OLED 屏幕直接烧出残影。VoltDock 从零打造 **Android 与 iOS 双端原生渲染引擎**，将真实的晶棱色散、流体物理与科学 OLED 防烧屏放进一个纯粹的开源应用里。

| | VoltDock | iOS 系统自带 StandBy | 常见商店时钟 App |
| --- | --- | --- | --- |
| 支持平台 | **Android + iOS 双端原生** | 仅 iOS 17+ | 多数单平台 |
| GPU 光学着色器表盘 | **14 款精选表盘**（棱镜、日食、焦散、丝绸…） | 极简小组件样式 | 静态字体或 GIF 循环 |
| 液态玻璃主界面 | **真 AGSL & Metal 纯晶实时折射** | 系统卡片 | 普通平铺或带广告 |
| 重力海浪液态电量卡 | **真实 2D 重力倾角流体 + 泡沫** | 静态圆环 | 静态图标 |
| 国产安卓 ROM 自动唤醒 | **双引擎**（原生屏保 + 1.5s 锁屏横屏防误触） | 不适用 | 常被杀后台或打游戏误弹 |
| OLED 护屏与夜间护眼 | **零重组像素微移 + GPU 夜间红光** | 仅夜间红光 | 多数缺失 |
| 价格 | **永久免费** | 随系统附带 | 常见 18–68 元/月订阅 |
| 广告、追踪、强制登录 | **无** | 无 | 频繁广告与埋点 |
| 开源协议 | **MIT 开源** | 闭源 | 闭源 |

---

## 下载安装

<p align="center">
  <a href="https://github.com/Dragon113023/VoltDock/releases/latest"><img src="https://img.shields.io/badge/下载-Android%20APK-2a78d6?style=flat-square&logo=android&logoColor=white" alt="下载 Android 版" height="34"></a>
  <a href="https://github.com/Dragon113023/VoltDock/releases/latest"><img src="https://img.shields.io/badge/下载-iOS%20(.ipa)-2a78d6?style=flat-square&logo=apple&logoColor=white" alt="下载 iOS 版" height="34"></a>
</p>

### Android 版

支持 **Android 8.0 (API 26) 及以上**，在 **Android 13+ (API 33+)** 上开启完整硬件加速 **AGSL 液态玻璃与光学着色器**，低版本自动切换为清爽无边框玻璃降级样式。

| 获取方式 | 适用场景 |
| --- | --- |
| **`VoltDock-android.apk`**（[Releases](https://github.com/Dragon113023/VoltDock/releases)） | **不确定选哪个？直接装这个。** 通用安卓安装包，适配所有手机与平板。 |
| **源码编译**（`./gradlew :app:assembleDebug`） | 想在 Android Studio 或命令行体验 `main` 分支最新提交。 |

- **类原生/三星/Pixel 屏保模式**：在「系统设置 → 显示 → 屏幕保护程序 → VoltDock（充电时）」直接开启。
- **国产 ROM 双引擎自动唤醒**：针对 HyperOS / MIUI、ColorOS、OriginOS、HarmonyOS 等隐藏系统屏保的机型，仅在插电时启动轻量监听服务，结合**锁屏状态检查 + 1.5 秒稳定横屏防抖**自动弹出副屏，打游戏、看剧绝不误触，拔电即停零闲置耗电。
- **下拉快捷磁贴**：可添加到系统控制中心，随时一键切入副屏。

### iOS 版（无需 Mac）

iOS 版为纯原生 **SwiftUI + Metal** 工程（支持 iOS 17.0+ iPhone & iPad），通过仓库内置的 GitHub Actions `macos-15` 流水线免费云端编译，**没有 Mac 也能直接获取 `.ipa` 安装**。

| 获取方式 | 适用场景 |
| --- | --- |
| **`VoltDock-iOS-unsigned.ipa`**（[Actions](https://github.com/Dragon113023/VoltDock/actions/workflows/ios-build.yml) / [Releases](https://github.com/Dragon113023/VoltDock/releases)） | **没有 Mac？选这个。** 在 Windows 使用 [Sideloadly](https://sideloadly.io/) 或在 iPhone 上用 [SideStore](https://sidestore.io/) 即可用免费 Apple ID 装入手机。 |
| **Xcode + XcodeGen**（`cd ios && xcodegen generate`） | 有 Mac 的开发者可直接生成工程并在 Xcode 真机运行。 |

- **插电自动启动 StandBy**：工程已内置原生 `AppIntent`（`Launch VoltDock StandBy`）。在 iPhone 自带「快捷指令 → 自动化 → + → 充电器（已连接）→ 立即运行 → Launch VoltDock StandBy」配置一次，插上充电器即自动进入横屏副屏，拔电自动退出。完整图文见 [ios/README.md](ios/README.md)。

---

## 实机截图

以下画面全部截取自真机运行实录（点击查看完整 [1 分 02 秒高清演示视频](docs/media/voltdock-demo.mp4)）：

<table>
  <tr>
    <td width="50%" align="center"><img src="docs/images/shot-solstice.webp" alt="Solstice 水晶棱镜色散副屏表盘实机画面"><br><sub><b>01 · Solstice 副屏：</b>实时切面水晶棱镜 RGB 色散折射与极简音乐控制。</sub></td>
    <td width="50%" align="center"><img src="docs/images/shot-corona.webp" alt="Corona 体积日食副屏表盘实机画面"><br><sub><b>05 · Corona 副屏：</b>24 小时体积日冕大气光晕与钻石环耀斑。</sub></td>
  </tr>
  <tr>
    <td width="50%" align="center"><img src="docs/images/shot-meridian.webp" alt="Meridian 水波色散副屏表盘实机画面"><br><sub><b>07 · Meridian 副屏：</b>实时水波折射色散焦散与副屏亮度手势调节。</sub></td>
    <td width="50%" align="center"><img src="docs/images/shot-orbital.webp" alt="Dala Orbital 3D 线框棱锥轨道副屏表盘实机画面"><br><sub><b>Dala Orbital 副屏：</b>60 枚旋转 3D 棱锥轨道与实时充电功率/电池温度遥测。</sub></td>
  </tr>
  <tr>
    <td width="50%" align="center"><img src="docs/images/shot-home.webp" alt="VoltDock 纯晶液态玻璃主页与海浪电量卡" width="320"><br><sub><b>液态玻璃主页：</b>猎户座流光星云纯晶折射、重力海浪电量卡与滑动启动副屏。</sub></td>
    <td width="50%" align="center"><img src="docs/images/shot-themes.webp" alt="VoltDock 表盘主题叠层预览" width="320"><br><sub><b>表盘主题抽屉：</b>14 款实时渲染表盘卡片纵滑切换与一键启用。</sub></td>
  </tr>
</table>

---

## 14 款精选表盘

所有表盘均由 GPU 实时数学绘制——无预录视频、无模糊贴图、无意义不明的冗余文案，副屏内左右滑动即可丝滑切换。

### Atelier 光学系列（8 款旗舰表盘）

| 表盘 | 视觉亮点 |
| --- | --- |
| **01 · Solstice（至日棱镜）** | 切面水晶棱镜实时将扫光折射为 RGB 色散光扇，配合极细高奢字重与音乐律动脉冲。 |
| **05 · Corona（日食日冕）** | 体积感日全食光晕随一天 24 小时冷暖色温渐变，边缘伴随缓慢巡航的钻石环耀斑。 |
| **06 · Obelisk（光缝方尖碑）** | 建筑体块浮雕数字，中轴嵌入一道随电量实时升降的发光垂直光缝。 |
| **07 · Meridian（晴空水波）** | 阳光泳池焦散光影实时流动，映衬优雅衬线数字。 |
| **09 · Chroma（二向色棱镜）** | 三片悬浮二向色光学玻璃，随时间推移呈现薄膜干涉光谱幻彩。 |
| **10 · Pendulum（光学钟摆）** | 1Hz 物理钟摆圆盘掠过超大号黑白数字，圆盘内部实时呈现反色光学透视。 |
| **11 · Solari（机械滚筒）** | 3D 圆柱机械翻字滚筒搭配持续匀速滚动的秒数圆轮。 |
| **14 · Silk（声学丝绸）** | 3D 起伏的各向异性高光丝绸幕布，随音乐播放微微荡漾。 |

### Dala 星座与经典系列（6 款）

| 表盘 | 视觉亮点 |
| --- | --- |
| **Dala Constellation** | `#000000` 纯黑深空，漂浮电光紫（`#8052FF`）与藏红花金（`#FFB829`）3D 线框棱锥星云。 |
| **Dala Orbital** | 60 枚旋转 3D 线框棱锥构成秒级轨道环。 |
| **Dala Monolith** | 错落雕塑感大字由一条流动的 3D 棱锥光河贯穿连接。 |
| **Neon Pop** | 高对比撞色大数字，远距离一眼看清时间。 |
| **Retro Flip** | 拟物 3D 机械翻页钟，带金属中轴与数字翻转质感。 |
| **Nothing Matrix** | 工业风 5×7 圆形点阵双列数字，配脉冲红点冒号与点阵电量进度条。 |

---

## 核心特性

**纯 GPU 实时光学与流体**

- **相位锁定猎户座流光星云**：主界面采用双相位无散度旋度流（Curl-Flow）实时驱动哈勃猎户座星云与双层闪烁星尘，无缝循环、零视频体积。
- **纯晶液态玻璃组件**：每一张卡片（`38dp` 大圆角、`16dp` 倒角、`2.0×` 边缘折光、`25%` 色散、`1.22×` 鲜活度、零生硬白描边）、滑动条轨道、底部 Tab 槽与选中水滴胶囊均实时采样背后的流动星云像素。
- **重力海浪液态电量卡**：接入设备重力传感器，实时计算任意倾角下的等面积液面、晃动阻尼波浪、FBM 海洋泡沫与上升气泡。

**为真实桌面与床头打造**

- **零重组 OLED 像素微移**：在 GPU 渲染层每分钟微偏移画面，保护 OLED 屏幕不烧屏，零布局重排开销。
- **环境光迟滞 + GPU 夜间红光**：双阈值防闪烁判断，一套 GPU 红光矩阵让全部 14 款表盘一键/自动切入护眼深红模式。
- **距离感应黑屏省电**：手机正面朝下或手掌遮挡瞬间纯黑息屏。
- **实时充电遥测**：实时显示电量、充电状态；安卓端同时呈现估算功率 (W)、电池温度 (°C) 与下一次系统闹钟。

**纯粹开源，零打扰**

- **100% 本地离线**：无广告、无数据上报、无会员锁、无需账号。

---

## 开发者构建

<details>
<summary><b>从源码编译（Android &amp; iOS）</b></summary>

### Android
需要 **JDK 21+** 与 Android SDK 35：

```bash
./gradlew :core:sensor:testDebugUnitTest :app:assembleDebug
```

产物位于 `app/build/outputs/apk/debug/app-debug.apk`。

### iOS
需要 **macOS + Xcode 16+** 与 [XcodeGen](https://github.com/yonaskolb/XcodeGen)（无 Mac 可直接在 GitHub Actions 运行 `.github/workflows/ios-build.yml` 云端出包）：

```bash
cd ios
brew install xcodegen
xcodegen generate --spec project.yml
open VoltDock.xcodeproj
```

</details>

<details>
<summary><b>架构与模块说明</b></summary>

| 路径 | 说明 |
| --- | --- |
| [`app/`](app) | Android 入口、`MainActivity`、`StandbyActivity`、`DreamService`、充电监听与磁贴服务 |
| [`core/model/`](core/model) | 领域模型与 14 款表盘枚举契约 |
| [`core/ui/`](core/ui) | AGSL 纯晶液态玻璃着色器、OLED 像素微移、GPU 夜间红光滤镜 |
| [`core/sensor/`](core/sensor) | 横屏稳态滤波、环境光迟滞滤波、距离感应与单元测试 |
| [`core/data/`](core/data) | DataStore 设置存储、电池遥测、系统闹钟监听与整秒对齐时钟流 |
| [`feature/clocks/`](feature/clocks) | Android 端全部 14 款 Compose / Canvas / AGSL 表盘 |
| [`feature/standby/`](feature/standby) | 沉浸式副屏容器、左右切盘与自动隐藏 HUD |
| [`feature/settings/`](feature/settings) | 流光星云背景、重力海浪电量卡、Home/Themes/Settings 页面与国产 ROM 权限指引 |
| [`ios/`](ios) | iOS 17+ 原生 SwiftUI + Metal 工程（`VoltDockShaders.metal`、`project.yml`、快捷指令意图与 14 款表盘） |
| [`.github/workflows/ios-build.yml`](.github/workflows/ios-build.yml) | GitHub Actions `macos-15` 免 Mac 自动编译 `.ipa` 流水线 |
| [`docs/`](docs) | 交互式表盘预览与液态玻璃调参演示稿 |

</details>

---

## 参与贡献

欢迎通过 [Issues](https://github.com/Dragon113023/VoltDock/issues) 反馈机型适配问题或提交新表盘创意，也欢迎直接提 PR 一起完善双端体验。

---

## Star History

如果 VoltDock 让你的桌面或床头变得更酷，欢迎点一颗 [Star](https://github.com/Dragon113023/VoltDock/stargazers) 支持开源！

<a href="https://star-history.com/#Dragon113023/VoltDock&Date">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="https://api.star-history.com/svg?repos=Dragon113023/VoltDock&type=Date&theme=dark">
    <img src="https://api.star-history.com/svg?repos=Dragon113023/VoltDock&type=Date" alt="VoltDock Star 趋势图" width="600">
  </picture>
</a>

---

## 开源协议与致谢

Copyright © 2026 **Broccoli ([Dragon113023](https://github.com/Dragon113023))**，基于 [MIT License](LICENSE) 开源。

使用 [Kotlin](https://kotlinlang.org/)、[Jetpack Compose](https://developer.android.com/compose)、[Android AGSL](https://developer.android.com/develop/ui/views/graphics/agsl)、[SwiftUI](https://developer.apple.com/xcode/swiftui/)、[Apple Metal](https://developer.apple.com/metal/) 与 [XcodeGen](https://github.com/yonaskolb/XcodeGen) 构建。猎户座星云背景素材改编自 NASA / ESA 哈勃太空望远镜公有领域天文影像。
