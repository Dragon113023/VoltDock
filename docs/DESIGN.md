# 安卓开源智能充电副屏 — 产品需求与技术架构设计文档

> **项目定位**：面向 Android 生态的纯净、高颜值、模块化开源 **StandBy（待机副屏）** 工具。  
> **核心目标**：解决闭源竞品广告泛滥、付费割裂、国产 ROM 触发不稳的痛点；在 GitHub 打造高 Star 开源项目，同时沉淀一套可直接用于**校招/社招 Android 客户端研发岗**的高含金量工程作品。

---

## 1. 项目命名候选（待敲定）

好的开源项目名需要**简短、易搜、一眼看出定位**：

| 候选名称 | 寓意 | 风格定位 |
| :--- | :--- | :--- |
| **VoltDock**（推荐） | Volt（电流/充电）+ Dock（桌面底座） | 硬核极客、桌搭感强，中英文皆易读 |
| **LumeStand** | Lume（微光/夜光）+ Stand（支架/待机） | 偏设计美学、床头护眼氛围 |
| **ChronoDock** | Chrono（时间）+ Dock（底座） | 强调精密时钟与仪表感 |
| **StandByX** | 直接承接 iOS StandBy 搜索流量 | SEO 友好，但品牌辨识度略弱 |

*(本文档以下暂用 `VoltDock` 作为项目代号，包名示例 `io.github.<username>.voltdock`。)*

---

## 2. 产品定位与核心差异化

### 2.1 目标人群与场景
1. **主力机夜间床头充电**：手机横置插电/放无线充支架，自动进入暗红微光护眼时钟，免受强光刺激，防 OLED 烧屏。
2. **闲置旧安卓机/平板桌搭副屏（隐藏高频刚需）**：把吃灰的安卓手机架在显示器下方，变身桌面状态看板（大时钟 + 音乐封面歌词 + 番茄钟 + GitHub 绿点墙 + 充电/温度仪表盘）。
3. **开源纯净党与 Android 开发者**：反感闭源 App 的开屏广告与内购订阅，愿意贡献主题、提 PR、转发推荐。

### 2.2 与闭源头部竞品（如 StandBy Mode Pro）的差异化
* **100% 开源、零广告、零联网追踪**：核心功能完全免费，隐私权限最小化且透明可审计。
* **深度适配国内安卓生态**：内置国产主流 ROM（HyperOS / ColorOS / OriginOS / HarmonyOS）权限与保活体检向导，解决“插电没反应”的最大痛点；原生适配网易云、QQ音乐等国内主流播放器媒体状态。
* **极客专属桌搭组件**：除常规时钟外，提供实时充电功率/电池温度曲线、番茄钟、GitHub Contributions 热力图等强传播性卡片。

---

## 3. 分阶段迭代路线图（Roadmap）

### Phase 1：`v0.1` MVP 破冰版（目标：2 周上线 GitHub）
目标：跑通端到端核心体验，视觉惊艳到能直接拍真机桌搭图和录屏 GIF 发布。
* **核心触发引擎**：支持「连接电源 + 横屏」自动拉起全屏沉浸时钟；支持原生 `DreamService`（屏保入口）+ 下拉快捷磁贴（`TileService`）一键手动进入。
* **3 款高颜值主题表盘**（全 Compose + Canvas 自绘）：
  1. **Neon Pop（霓虹大数字）**：对标 iOS StandBy 经典大字撞色排版，极高辨识度。
  2. **Retro Flip（拟物机械翻页）**：3D 翻页动画 + 细腻高光阴影质感。
  3. **Chrono Analog（极简精密表盘）**：Canvas 手绘刻度、流畅扫描秒针、星期/电量指针子盘。
* **OLED 护屏与夜间模式**：
  * 定时像素微移（每分钟随机微偏移，防静止烧屏）。
  * 环境光传感器自动/手动切换**夜间暗红模式（Night Red Tint）**与极低亮度调节。
* **基础交互**：左右滑动切换表盘、双击退出/长按呼出设置浮层、防误触提示。

### Phase 2：`v0.5` 差异化破圈版（发酷安 / V2EX / Reddit 拉 Star）
目标：打造真正超越系统原生 AOD 的“双栏模块化副屏”。
* **Duo 双栏模块引擎**：屏幕分左右两栏，每栏支持上下滑动切换不同 Widget（类似 iOS StandBy 叠放组件）。
* **核心小组件矩阵**：
  * **音乐媒体卡片**：基于 `NotificationListenerService` + `MediaSessionManager` 实时读取专辑封面、动态取色（Palette）、歌名、播放进度及切歌/暂停控制。
  * **充电仪表盘**：实时读取电池电压/电流/温度，绘制实时充电功率波形曲线（桌搭极客大爱）。
  * **专注番茄钟**：点击直接启停，支持白噪音/极简进度环。
  * **时光相框**：纯本地相册轮播（低亮度平滑淡入淡出）。
  * **GitHub 贡献热力图卡片**：输入用户名即可在副屏展示自己的年度 Commit 绿点墙（极易在开发者圈层引发转发）。
* **国产 ROM 权限体检中心**：可视化检测悬浮窗、锁屏显示、自启动/电池优化白名单状态，一键跳转对应系统设置页。

### Phase 3：`v1.0` 工程化与求职王牌版
目标：把项目打磨到可以和面试官聊 30 分钟架构、性能优化和开源工程体系。
* **主题开放协议**：支持 JSON 描述主题配色/排版并导入导出，接受社区 PR 贡献主题。
* **性能与功耗专项治理**：
  * 接入 **Macrobenchmark** 与 **Baseline Profile** 优化冷启动速度。
  * 使用 Layout Inspector / Compose Compiler Metrics 治理秒级刷新时的无效重组（Recomposition）。
  * 输出真机纯黑 OLED 整夜挂机耗电与帧率实测报告，放进 README 和简历。
* **完善开源基建**：GitHub Actions 自动构建签名 APK + Release、中英文双语 README、Unit Test + Compose UI Test、F-Droid 上架准备。

---

## 4. 系统架构与多模块设计

采用 Google 官方推荐的 **Clean Architecture + MVI（单向数据流）+ 多模块分层**，避免把所有代码堆在 `app` 单模块里。

### 4.1 推荐技术栈（2026 主流标准）
* **语言与并发**：Kotlin 2.2+、Coroutines、StateFlow / SharedFlow
* **UI 框架**：Jetpack Compose（BOM `2026.11.01`+）、Material 3、Compose Animation & Canvas
* **依赖注入**：Hilt
* **持久化**：Proto DataStore（强类型设置存储）、Room（充电记录/自定义配置缓存）
* **系统能力**：`DreamService`、`TileService`、`SensorManager`、`BatteryManager`、`NotificationListenerService`、`MediaSessionManager`
* **SDK 选型**：`minSdk = 26`（Android 8.0+，告别旧版兼容包袱），`compileSdk / targetSdk = 36/37`
* **构建管理**：Gradle Kotlin DSL (`*.gradle.kts`) + Version Catalog (`libs.versions.toml`)

### 4.2 多模块依赖架构

```mermaid
flowchart TD
    app[":app (应用壳/导航/DreamService入口)"]
    
    subgraph Features ["业务特性层 (Features)"]
        f_standby[":feature:standby\n(副屏主容器/手势/双栏引擎)"]
        f_clocks[":feature:clocks\n(多款表盘/Canvas自绘/翻页动效)"]
        f_widgets[":feature:widgets\n(音乐/番茄钟/功率曲线/GitHub卡片)"]
        f_settings[":feature:settings\n(主题配置/国产ROM权限体检向导)"]
    end

    subgraph Core ["核心基础设施层 (Core)"]
        c_model[":core:model\n(纯Kotlin领域模型/Widget接口协议)"]
        c_ui[":core:ui\n(主题/OLED护屏修饰符/通用组件)"]
        c_sensor[":core:sensor\n(姿态/光线/距离传感器融合引擎)"]
        c_trigger[":core:trigger\n(充电监听/保活调度/状态机)"]
        c_data[":core:data\n(DataStore/MediaSession/Battery数据源)"]
    end

    app --> f_standby
    app --> f_settings
    app --> c_trigger

    f_standby --> f_clocks
    f_standby --> f_widgets
    f_standby --> c_ui
    f_standby --> c_sensor
    f_standby --> c_data

    f_clocks --> c_model
    f_clocks --> c_ui
    f_widgets --> c_model
    f_widgets --> c_ui
    f_widgets --> c_data
    f_settings --> c_data
    f_settings --> c_trigger

    c_trigger --> c_sensor
    c_trigger --> c_model
    c_data --> c_model
```

### 4.3 MVI 单向数据流（以副屏容器为例）
* **`StandbyUiState`（不可变状态）**：聚合当前模式（单表盘/双栏）、主题配置、夜间红光激活态、像素偏移坐标 `(offsetX, offsetY)`、当前电量/充电状态、激活的左右 Widget ID。
* **`StandbyIntent`（用户与系统意图）**：`OnSwipeClock`、`OnDoubleTapExit`、`OnAmbientLightChanged`、`OnOrientationChanged`、`OnPowerDisconnected`。
* **`StandbyEffect`（一次性副作用）**：调节屏幕亮度（`WindowManager.LayoutParams.screenBrightness`）、退出 Activity、震动反馈。

---

## 5. 五大核心技术难点与面试亮点拆解

这部分既是产品体验成败的关键，也是你以后在面试中可以深入展开的“硬核亮点”。

### 难点 1：双引擎触发 & 横屏姿态防抖状态机
* **问题**：国产 ROM 普遍阉割了原生 `DreamService` 入口；若只靠监听充电广播，用户边充电边横屏打游戏/看视频时会被误触发，非常恼人。
* **解决方案**：
  1. **原生优先**：实现标准 `DreamService`，在 Pixel / 三星 / 类原生 / 平板上零额外开销直接由系统调度。
  2. **兼容引擎（面向国产 ROM）**：轻量前台服务（仅在插入电源时运行，拔电立即 `stopSelf()`，极度省电）监听：
     * **电源条件**：`ACTION_POWER_CONNECTED` / `BatteryManager` 确认充电中；
     * **锁屏/静置条件**：仅当屏幕熄灭或处于锁屏态（`KeyguardManager.isKeyguardLocked`）时才允许接管，彻底避免打游戏/看剧误触发；
     * **横屏稳定判定**：通过加速度传感器低通滤波，要求设备处于横屏且**静止持续 1.5 秒以上**，才触发 `StandbyActivity`（配置 `setShowWhenLocked(true)` + `setTurnScreenOn(true)`）。

### 难点 2：科学 OLED 防烧屏 & 环境光迟滞滤波
* **像素微移（Pixel Shifting）**：每 60 秒按安全边界计算随机微偏移 `(dx, dy)`，通过 Compose 的 **`Modifier.graphicsLayer { translationX = ...; translationY = ... }`** 在 RenderThread / 绘制阶段直接位移，**触发 0 次布局与组合阶段重组**。
* **夜间红光自动切换（迟滞滤波 Hysteresis）**：
  * 痛点：环境光传感器在阈值附近轻微抖动时，屏幕会频繁在正常模式与红光模式间闪烁。
  * 方案：采用**双阈值迟滞算法**（例如照度 `< 5 lux` 持续 3 秒进入夜间红光，照度 `> 15 lux` 持续 3 秒才退出夜间模式），彻底消除临界闪烁。
* **夜间红光渲染实现**：无需为每个表盘重写红色套图，在根容器使用 `ColorFilter.colorMatrix`（保留亮度通道映射到深红通道）+ 暗化系数，一套渲染管线让所有表盘和第三方组件一键拥有 iOS 同款夜间红光护眼效果。

### 难点 3：高频时间渲染的 Compose 性能优化
* **痛点**：时钟每秒刷新一次（甚至指针表盘 60fps 扫秒），若把 `currentTime` 放在顶层 `UiState` 中，会导致整个副屏树每秒全量重组，白白耗电发热。
* **优化方案**：
  1. **状态读下沉（Defer Reads）**：时间流单独隔离，仅在最末端的数字/指针 Composable 内读取，或直接传入 Lambda `() -> Long` 在 `Canvas` 绘制阶段读取，做到**仅重绘（Draw）不重组（Recompose）**。
  2. **静态图层缓存**：表盘刻度、外框等静止元素使用 `Modifier.drawWithCache` 预先构建 `Path` / `Brush` 缓存，避免每帧重复创建对象引发 GC 抖动。
  3. **自适应帧率**：当表盘不显示秒针或处于夜间模式时，自动降频为**分钟级精准定时刷新**（对齐整分时刻触发），CPU 几乎 100% 休眠。

### 难点 4：可扩展的 `StandbyWidget` 插件化协议
* 定义统一接口 `StandbyWidgetPlugin`（包含唯一 `id`、`title`、`minSpan`、配置 Schema、以及 `@Composable fun Content(modifier: Modifier, isNightMode: Boolean)`）。
* 通过 Hilt 的 `@IntoSet`（Multibinding）自动注册所有小组件，新增一个卡片只需实现接口并注册，主容器零修改——**开闭原则（OCP）的绝佳工程实践**，也方便开源社区提 PR 贡献新卡片。

### 难点 5：跨 App 媒体控制与动态取色
* 利用 `NotificationListenerService` + `MediaSessionManager.getActiveSessions()` 获取当前活跃媒体会话（兼容网易云、QQ音乐、Apple Music、Spotify）。
* 监听 `MediaController.Callback` 实时响应切歌、封面变更与播放进度；异步提取封面主色调生成柔和暗色背景光晕，并做好大尺寸 `Bitmap` 采样缩放与回收，防止长时间挂机 OOM。

---

## 6. 开源拿 Star 与求职简历规划

### 6.1 GitHub 拿 Star 运营打法
* **视觉第一**：`v0.1` 发布时，一定要在暗光环境下用手机支架**实拍 2~3 张真机桌搭照片** + **15 秒丝滑切换动图**放在 README 最顶部（比文字介绍有效 10 倍）。
* **分发渠道**：
  * 国内：酷安（“安卓开源充电时钟”话题极易上热门）、V2EX（分享创造节点）、小红书（桌搭/旧手机改造标签）。
  * 海外：Reddit (`r/androidapps`, `r/fossdroid`, `r/Minimal_Setups`)、提交到 `awesome-android-kotlin-apps` 与 F-Droid。
* **规范的开源工程味**：写好 `CONTRIBUTING.md`、Issue 模板、Semantic Versioning 标签、GitHub Actions 自动打包 Release APK，让面试官点进你的仓库第一眼就觉得专业。

### 6.2 未来可写进简历的 STAR 亮点（示例）
> **VoltDock — 开源 Android 智能充电副屏应用（独立作者，GitHub XXX+ Stars）**
> * **架构设计**：基于 Kotlin + Jetpack Compose + Clean Architecture + MVI 搭建多模块工程，通过 Hilt Multibinding 设计可扩展的模块化 Widget 引擎，支持双栏卡片热插拔与低耦合迭代。
> * **系统触发与兼容性攻坚**：针对国产 ROM 阉割原生 `DreamService` 问题，设计“原生屏保 + 锁屏静置电源监听 + 加速度传感器横屏防抖状态机”双引擎触发方案，规避横屏游戏/观影误唤醒，并提供多厂商权限体检引导。
> * **Compose 渲染与低功耗优化**：通过状态读下沉、`drawWithCache` 静态图层缓存、`graphicsLayer` 零重组像素位移防烧屏及环境光迟滞滤波算法，消除高频时钟刷新引发的无效重组；结合 Baseline Profile 优化冷启动耗时，实现极低功耗整夜稳定运行。
