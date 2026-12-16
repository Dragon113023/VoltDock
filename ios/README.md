# VoltDock for iOS (SwiftUI + Metal · Zero-Mac Build)

原生 iOS 充电副屏时钟工程，基于 **iOS 17+ · SwiftUI · Metal Shaders · CoreMotion · AppIntents** 构建，与安卓端保持完全一致的 **14 款精品表盘**、**猎户座流光星云背景**、**重力海浪液态电量卡**与**纯晶液态玻璃折射材质**。

---

## 🚀 无需 Mac：通过 GitHub Actions 免费云端打包 `.ipa`

公开开源仓库在 GitHub Actions 上可免费使用 `macos-15` 运行器：

1. 将整个仓库推送到你的 GitHub 仓库（确保包含 `ios/` 和 `.github/workflows/ios-build.yml`）。
2. 打开 GitHub 仓库页面 → 点击顶部 **Actions** → 选择 **Build iOS IPA (Unsigned)**。
3. 每次推送到 `main`/`master` 或手动点击 **Run workflow**，约 2–4 分钟后即可在页面底部的 **Artifacts** 下载 `VoltDock-iOS-unsigned.ipa`。
4. 发布 GitHub Release 时，流水线还会自动把 `.ipa` 附到 Release 附件中，供开源用户直接下载。

---

## 📱 如何在 Windows 上安装到 iPhone

### 方式 1：Sideloadly（最简单，免费普通 Apple ID）
1. 在 Windows 上安装 [Sideloadly](https://sideloadly.io/) 和 iTunes（非微软商店版）。
2. 数据线连接 iPhone，把下载好的 `VoltDock-iOS-unsigned.ipa` 拖进 Sideloadly，输入你的 Apple ID 点击 **Start**。
3. 在 iPhone「设置 → 通用 → VPN 与设备管理」中信任你的开发者证书即可打开。

### 方式 2：SideStore（支持 iPhone 脱离电脑 Wi-Fi 续签）
通过 [SideStore](https://sidestore.io/) 导入 `VoltDock-iOS-unsigned.ipa`，后续可直接在手机端自动续签。

---

## ⚡ 配置「插电自动启动 StandBy」（iOS 快捷指令）

由于 iOS 系统不允许第三方 App 后台自启，本工程已内置原生 `AppIntent`（`Launch VoltDock StandBy`）：

1. 打开 iPhone 系统自带的 **快捷指令（Shortcuts）** → 底部 **自动化** → 右上角 **+**。
2. 选择 **充电器** → 勾选 **已连接** + **立即运行** → 下一步。
3. 搜索并选择 **Launch VoltDock StandBy** → 完成。
4. 之后每次给 iPhone 插上充电器，就会自动进入 VoltDock 横屏全屏充电副屏（拔电自动退出）。
