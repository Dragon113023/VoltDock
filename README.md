# ⚡ VoltDock

> **Open-Source Liquid-Glass Charging StandBy & Desk Clock for Android & iOS**  
> 纯净、零广告、高颜值的开源智能充电副屏时钟。  
> **Android**：Kotlin + Jetpack Compose + Material 3 + AGSL `RuntimeShader`  
> **iOS**：SwiftUI + Metal Shaders + CoreMotion + AppIntents（支持 GitHub Actions 免 Mac 云端自动打包 `.ipa`）

---

## ✨ Highlights

* **14 款精选自绘与光学着色器表盘（Android & iOS 双端同步，支持滑动切换）**
  * **Atelier 光学系列（8 款）**：`Solstice`（晶棱色散）、`Corona`（24 小时日食日冕）、`Obelisk`（建筑光缝电量碑）、`Meridian`（日光水池焦散）、`Chroma`（二向色薄膜玻璃）、`Pendulum`（光学反色钟摆）、`Solari`（3D 滚筒机械盘）、`Silk`（3D 声学丝绸）。
  * **Dala 星座系列（3 款）**：`Dala Constellation`、`Dala Orbital`、`Dala Monolith`（纯黑宇宙 3D 线框棱锥星云）。
  * **经典系列（3 款）**：`Neon Pop`、`Retro Flip`（3D 翻页）、`Nothing Matrix`（点阵工业风）。
* **实时猎户座流光星云 & 纯晶液态玻璃 UI**
  * 全屏实时旋度流（Curl-Flow）猎户座星云动态背景，卡片、滑动条、底部 Tab 栏与选中胶囊均采用相位锁定的实时折光色散着色器（Android AGSL / iOS Metal）。
  * **重力海浪液态电量卡**：结合设备加速度/重力传感器实时计算液面倾角、晃动波浪与上升泡沫。
* **科学 OLED 护屏与夜间护眼**
  * **OLED 像素微移（Pixel Shift）**：每分钟轻微偏移，防止烧屏。
  * **GPU 夜间红光护眼模式**：一键/自动切换深红低蓝光显示，支持距离感应遮挡自动熄黑。
* **充电自动唤醒**
  * **Android**：原生 `DreamService` + 轻量充电横屏稳态监听服务 + 下拉快捷磁贴。
  * **iOS**：内置 `AppIntent`（`Launch VoltDock StandBy`），配合系统「快捷指令 → 充电器已连接」自动化实现插电启动与拔电自动退出。

---

## 🏗 Project Structure

```text
VoltDock/
├── app/                     # Android 应用入口、StandbyActivity、DreamService、TileService
├── core/
│   ├── model/               # 共享领域模型与 14 款表盘枚举
│   ├── ui/                  # AGSL 液态玻璃材质、AMOLED 主题、OLED 像素微移与夜间红光
│   ├── sensor/              # 横屏稳态滤波、环境光迟滞滤波、距离感应
│   └── data/                # DataStore 偏好、BatteryManager 遥测、时钟流
├── feature/
│   ├── clocks/              # Android 14 款自绘 Compose / AGSL 表盘
│   ├── standby/             # Android 沉浸式副屏容器
│   └── settings/            # Android Home / Themes / Settings 界面与液态组件
├── ios/                     # iOS 原生工程（SwiftUI + Metal + XcodeGen）
│   ├── project.yml          # XcodeGen 工程描述文件
│   ├── README.md            # 免 Mac 云打包、Sideloadly/SideStore 安装与快捷指令指南
│   └── VoltDock/            # SwiftUI 源码、VoltDockShaders.metal 与资源
├── docs/                    # 交互式表盘与液态玻璃调参演示稿
└── .github/workflows/
    └── ios-build.yml        # GitHub Actions macos-15 免 Mac 自动编译 .ipa
```

---

## 🚀 Build & Run

### Android
1. 使用 **Android Studio** 打开根目录，确保 JDK 为 21+，Android 设备 API 26+（Android 13+ 享完整 AGSL 液态玻璃效果）。
2. 编译 Debug APK：
   ```bash
   ./gradlew :app:assembleDebug
   ```

### iOS（无需 Mac）
详见 [ios/README.md](ios/README.md)：
1. 进入 GitHub 仓库 → **Actions** → 运行 **Build iOS IPA (Unsigned)**。
2. 等待约 2–4 分钟，在 **Artifacts** 下载 `VoltDock-iOS-unsigned.ipa`。
3. 在 Windows 使用 **Sideloadly** 或手机端 **SideStore** 安装到 iPhone（iOS 17.0+）。

---

## 📄 License

MIT License © 2026 **Broccoli ([Dragon113023](https://github.com/Dragon113023))**
