# VoltDock · 57 款动态充电表盘设计规范（ScreenBench Studio 57 风格转译）

> **在线/本地可交互原型**：直接双击或在本地服务器打开 [index.html](file:///f:/AI_projects/安卓-充电时钟/docs/clockfaces/index.html)（内置 57 款完整可运行横屏 20:9 表盘 + 全屏交互调试台 + 电量/功率/温度/环境光/倾斜/音乐/时段实时模拟器）。

---

## 1. 整体视觉方向与设计原则

全套 57 款表盘在忠实保留 ScreenBench Studio 57 套风格各自的**色板（Primary / Secondary / Neutral / Accent）、材质隐喻（暗房银盐、热敏小票、菱格小牛皮、阳极氧化钛灰、宣纸印章、铝壳磁带机、有机农艺面板等）与产品语境**的基础上，统一收束在三大核心设计语言下：

1. **Premium Minimalism（克制奢华极简）**：每块表盘确立**唯一视觉焦点**（超大时间排版或精密机械/光学主盘），杜绝平权模块堆叠与冗余装饰图标。
2. **Swiss Design（瑞士网格与等宽精度）**：严格基于 `20:9` 横屏容器比例（`cqw` / `cqh`），以发丝线、非对称栅格、精细字重梯度与对齐轴线建立工业级精度。
3. **Editorial Design（杂志刊物节奏）**：通过大留白、衬线/无衬线混排、斜切海报、锯齿票根、折叠双栏与非均匀 Bento 模块打破模板化白卡片感。

---

## 2. 手机状态驱动（Dynamic State Matrix）与点击交互规范

所有表盘共享统一的状态快照协议（详见 [runtime.js](file:///f:/AI_projects/安卓-充电时钟/docs/clockfaces/runtime.js)），直接对应 VoltDock Android 端现有的数据流（`BatteryManager`、`SensorManager`、`MediaSessionManager`、`SystemClock`）：

| 手机状态 | 协议字段 | 视觉/动效映射策略 |
| :--- | :--- | :--- |
| **电量水平** | `bat` / `batPct` / `lowBat` / `full` | 液位/填充条、弧形仪表、色块高度、进度点阵、桑基带宽、低电告警变红 |
| **充电状态与功率** | `charging` / `watts` / `etaMin` | 呼吸脉冲、电流粒子/虚线流速、黑胶/磁带转速、波形振幅、拔电切换静默态 |
| **电池温度** | `temp` | 常温中性色 → 36°C+ 琥珀提示 → 40°C+ 警示红与热损耗比例放大 |
| **环境光 / 夜间护眼** | `light` / `night` (`< 0.2`) | 自动切入低蓝光/暗红护眼滤镜，衔接 VoltDock GPU `ColorMatrix` 夜间模式 |
| **媒体播放** | `music` / `track` | 声波律动、唱臂落针、卡带卷轴旋转、实时曲目微标 |
| **重力倾斜 / 陀螺仪** | `tilt` | 浮雕投影偏移、保险箱旋钮/水平仪/光晕视差位移 |
| **昼夜时段** | `dayFrac` | 背景色温、光线倾角、日程/农艺时间轴游标随日照进程漂移 |
| **点按交互（每款 ≥ 2 处）** | `ctx.tap` + `ctx.store` | 点按时间（12/24h、秒针/显秒）、点按电量区（`%` / `W` / `预计满电`）、点按专属机关（印章盖章、暗箱加密、小票重打、番茄倒计时、冰箱门/票根切换等），状态自动持久化 |

---

## 3. 57 款表盘完整目录

> 风格数据来源：`https://screenbench.dev/studio/`（48 套移动 APP 风格 + 4 套手表超小屏 + 2 套折叠屏 Duo + 1 套动效官网 + 2 套 SaaS 后台，共 57 套完整风格）。

| # | 风格 ID | 来源平台 | 分类 | VoltDock 表盘名称 | 主色板（Swatches） | 源码批次 |
| :-: | :--- | :--- | :--- | :--- | :--- | :--- |
| 01 | `qingke` | 移动 APP | 健康 | **轻课排课 · 今日课表** | `#F7F7F8` `#A8D5BE` `#F2DF8A` `#1C1E22` | [batch-1.js](file:///f:/AI_projects/安卓-充电时钟/docs/clockfaces/faces/batch-1.js) |
| 02 | `calm` | 移动 APP | 材质 | **柔光治愈 · 睡前声景** | `#9fe6d0` `#bfe8f8` `#18211e` | [batch-1.js](file:///f:/AI_projects/安卓-充电时钟/docs/clockfaces/faces/batch-1.js) |
| 03 | `orbit` | 移动 APP | 效率 | **夜轨助手 · 暮色表盘** | `#040506` `#263386` `#C8CBE6` `#EFEFF3` | [batch-1.js](file:///f:/AI_projects/安卓-充电时钟/docs/clockfaces/faces/batch-1.js) |
| 04 | `waylight` | 移动 APP | 材质 | **雾蓝寻光 · 行程纵轴** | `#b6c0ce` `#dbe3ee` `#536ca3` | [batch-1.js](file:///f:/AI_projects/安卓-充电时钟/docs/clockfaces/faces/batch-1.js) |
| 05 | `hera` | 移动 APP | 极简 | **纯净画廊 · 器物陈列** | `#ffffff` `#121212` `#f5e6e4` | [batch-1.js](file:///f:/AI_projects/安卓-充电时钟/docs/clockfaces/faces/batch-1.js) |
| 06 | `bento` | 移动 APP | 潮流 | **彩色便当盒 · 色块拼盘** | `#b4a7f8` `#f0be63` `#a8ccf8` `#121214` | [batch-1.js](file:///f:/AI_projects/安卓-充电时钟/docs/clockfaces/faces/batch-1.js) |
| 07 | `studio` | 移动 APP | 极简 | **极简工作室 · 排期条形** | `#f5f5f7` `#ffffff` `#111113` | [batch-1.js](file:///f:/AI_projects/安卓-充电时钟/docs/clockfaces/faces/batch-1.js) |
| 08 | `receipt` | 移动 APP | 极简 | **工业先锋 · 充电小票** | `#ececec` `#ffffff` `#000000` | [batch-2.js](file:///f:/AI_projects/安卓-充电时钟/docs/clockfaces/faces/batch-2.js) |
| 09 | `setlist` | 移动 APP | 健康 | **极简举铁 · 组间计时** | `#F3F2EE` `#141413` `#EAB32B` `#FFFFFF` | [batch-2.js](file:///f:/AI_projects/安卓-充电时钟/docs/clockfaces/faces/batch-2.js) |
| 10 | `editorial` | 移动 APP | 材质 | **暗黑刊物 · 客房封面** | `#14120f` `#efe8dc` `#d9b98c` | [batch-2.js](file:///f:/AI_projects/安卓-充电时钟/docs/clockfaces/faces/batch-2.js) |
| 11 | `soft` | 移动 APP | 材质 | **暖调生活 · 面包出炉** | `#f7f3ee` `#ffffff` `#ff6a3d` | [batch-2.js](file:///f:/AI_projects/安卓-充电时钟/docs/clockfaces/faces/batch-2.js) |
| 12 | `matcha` | 移动 APP | 材质 | **自然森系 · 茶席圆盘** | `#f4f6f4` `#ffffff` `#1b4d3e` | [batch-2.js](file:///f:/AI_projects/安卓-充电时钟/docs/clockfaces/faces/batch-2.js) |
| 13 | `paper` | 移动 APP | 材质 | **磨砂收纳 · 扇形插袋** | `#ffffff` `#e9ecf2` `#f7d478` | [batch-2.js](file:///f:/AI_projects/安卓-充电时钟/docs/clockfaces/faces/batch-2.js) |
| 14 | `bluepage` | 移动 APP | 商业 | **蓝页听记 · 实时转写** | `#327AB8` `#0875D8` `#EBF3FA` `#212D39` | [batch-2.js](file:///f:/AI_projects/安卓-充电时钟/docs/clockfaces/faces/batch-2.js) |
| 15 | `aurora` | 移动 APP | 材质 | **弥散冰玻 · 套娃光环** | `#0d1424` `#4d74e8` `#eef3fa` | [batch-3.js](file:///f:/AI_projects/安卓-充电时钟/docs/clockfaces/faces/batch-3.js) |
| 16 | `stillbill` | 移动 APP | 商业 | **暗夜票据 · 撕孔账单** | `#121211` `#d4ec7a` `#e5e3dc` `#262624` | [batch-3.js](file:///f:/AI_projects/安卓-充电时钟/docs/clockfaces/faces/batch-3.js) |
| 17 | `optics` | 移动 APP | 极简 | **光学毛玻璃 · 光球切面** | `#ffffff` `#ff6b1a` `#141414` | [batch-3.js](file:///f:/AI_projects/安卓-充电时钟/docs/clockfaces/faces/batch-3.js) |
| 18 | `grain` | 移动 APP | 商业 | **银盐画册 · 印相盘** | `#f1f1ef` `#181817` `#ffffff` `#8a8a86` | [batch-3.js](file:///f:/AI_projects/安卓-充电时钟/docs/clockfaces/faces/batch-3.js) |
| 19 | `porcelain` | 移动 APP | 潮流 | **柔雾浮雕 · 破框圆** | `#f8ebe3` `#ffffff` `#111111` | [batch-3.js](file:///f:/AI_projects/安卓-充电时钟/docs/clockfaces/faces/batch-3.js) |
| 20 | `keepwell` | 移动 APP | 商业 | **物养日记 · 养护格** | `#eeedeb` `#e07a47` `#fafaf9` `#363634` | [batch-3.js](file:///f:/AI_projects/安卓-充电时钟/docs/clockfaces/faces/batch-3.js) |
| 21 | `doodle` | 移动 APP | 潮流 | **萌趣插画 · 电量萌宠** | `#f8f7f1` `#45a659` `#1e1f1e` | [batch-3.js](file:///f:/AI_projects/安卓-充电时钟/docs/clockfaces/faces/batch-3.js) |
| 22 | `chengtu` | 移动 APP | 商业 | **橙途打车 · 行程进度条** | `#faf9f7` `#ec5a13` `#fff0e5` `#1e2227` | [batch-4.js](file:///f:/AI_projects/安卓-充电时钟/docs/clockfaces/faces/batch-4.js) |
| 23 | `fintech` | 移动 APP | 极简 | **冰青数据 · 走势看板** | `#d6f4f8` `#172026` `#22b8cf` | [batch-4.js](file:///f:/AI_projects/安卓-充电时钟/docs/clockfaces/faces/batch-4.js) |
| 24 | `daozher` | 移动 APP | 商业 | **到这儿 · 接驾雷达** | `#f8f6f1` `#dbee4c` `#101e2a` `#f0f6bf` | [batch-4.js](file:///f:/AI_projects/安卓-充电时钟/docs/clockfaces/faces/batch-4.js) |
| 25 | `pastelblock` | 移动 APP | 潮流 | **马卡龙撞色 · 时分色卡** | `#ffffff` `#d8f3ea` `#ebe3fa` | [batch-4.js](file:///f:/AI_projects/安卓-充电时钟/docs/clockfaces/faces/batch-4.js) |
| 26 | `sugarnotes` | 移动 APP | 商业 | **糖记墨绘 · 竖排手账** | `#fed5d6` `#edf6d6` `#fde9d1` `#171715` | [batch-4.js](file:///f:/AI_projects/安卓-充电时钟/docs/clockfaces/faces/batch-4.js) |
| 27 | `volt` | 移动 APP | 潮流 | **暗黑电光 · 秒数条形** | `#0a0b0a` `#181a18` `#dff61c` | [batch-4.js](file:///f:/AI_projects/安卓-充电时钟/docs/clockfaces/faces/batch-4.js) |
| 28 | `wentang` | 移动 APP | 商业 | **稳糖日记 · 日内曲线** | `#f2efeb` `#f39d64` `#dfe4d1` `#252525` | [batch-4.js](file:///f:/AI_projects/安卓-充电时钟/docs/clockfaces/faces/batch-4.js) |
| 29 | `pureai` | 移动 APP | 极简 | **纯净轻灰 · 思考流** | `#f6f6f5` `#ffffff` `#141414` | [batch-5.js](file:///f:/AI_projects/安卓-充电时钟/docs/clockfaces/faces/batch-5.js) |
| 30 | `doorline` | 移动 APP | 商业 | **光门夜演 · 入场券** | `#86d4f2` `#283fc0` `#07090d` `#fafafa` | [batch-5.js](file:///f:/AI_projects/安卓-充电时钟/docs/clockfaces/faces/batch-5.js) |
| 31 | `crystal` | 移动 APP | 材质 | **晶蓝会员 · 晶钻卡** | `#dff0ff` `#2b6eff` `#6878ff` `#f6f7fb` | [batch-5.js](file:///f:/AI_projects/安卓-充电时钟/docs/clockfaces/faces/batch-5.js) |
| 32 | `stillwave` | 移动 APP | 商业 | **静波声记 · 铝壳录音机** | `#e4e5e5` `#d7d9d9` `#4f5252` `#202222` | [batch-5.js](file:///f:/AI_projects/安卓-充电时钟/docs/clockfaces/faces/batch-5.js) |
| 33 | `sunny` | 移动 APP | 潮流 | **柠黄市集 · 秒杀海报** | `#ffe436` `#ff6a26` `#ffffff` `#1e1b18` | [batch-5.js](file:///f:/AI_projects/安卓-充电时钟/docs/clockfaces/faces/batch-5.js) |
| 34 | `chenglan` | 移动 APP | 健康 | **澄蓝健康 · 体征环** | `#B9DFF7` `#1355F7` `#101C35` `#F8FCFF` | [batch-5.js](file:///f:/AI_projects/安卓-充电时钟/docs/clockfaces/faces/batch-5.js) |
| 35 | `limeclub` | 移动 APP | 潮流 | **酸柠露营社 · 挂绳通行证** | `#c8f36b` `#181a16` `#ff6b2c` `#f5f7f2` | [batch-5.js](file:///f:/AI_projects/安卓-充电时钟/docs/clockfaces/faces/batch-5.js) |
| 36 | `shelfdrop` | 移动 APP | 商业 | **潮玩藏柜 · 限量展示柜** | `#151918` `#a8ed33` `#d6f1e0` `#f4f5f2` | [batch-6.js](file:///f:/AI_projects/安卓-充电时钟/docs/clockfaces/faces/batch-6.js) |
| 37 | `neumorph` | 移动 APP | 材质 | **新拟物 · 中控旋钮盘** | `#e5e7eb` `#ffffff` `#aeb6c2` | [batch-6.js](file:///f:/AI_projects/安卓-充电时钟/docs/clockfaces/faces/batch-6.js) |
| 38 | `sproutswap` | 移动 APP | 商业 | **绿芽交换 · 插穗生长钟** | `#59c1e7` `#eaf6b0` `#fbf8f0` `#12273a` | [batch-6.js](file:///f:/AI_projects/安卓-充电时钟/docs/clockfaces/faces/batch-6.js) |
| 39 | `wulan` | 移动 APP | 商业 | **午篮拼饭 · 取餐小票带** | `#ff6e40` `#ffe799` `#fffbf4` `#261a14` | [batch-6.js](file:///f:/AI_projects/安卓-充电时钟/docs/clockfaces/faces/batch-6.js) |
| 40 | `zhuaban` | 移动 APP | 商业 | **爪伴宠护 · 粉色档案夹** | `#f68fb9` `#d3f6ee` `#fff3dd` `#fcfafb` | [batch-6.js](file:///f:/AI_projects/安卓-充电时钟/docs/clockfaces/faces/batch-6.js) |
| 41 | `bingjian` | 移动 APP | 商业 | **并肩开黑 · 像素阶梯匹配** | `#c9fc2b` `#181a17` `#f67b21` `#f3f6f7` | [batch-6.js](file:///f:/AI_projects/安卓-充电时钟/docs/clockfaces/faces/batch-6.js) |
| 42 | `dieda` | 移动 APP | 商业 | **叠搭衣橱 · 撕纸拼贴Lookbook** | `#d6fe29` `#4142f4` `#f6f4f2` `#171716` | [batch-6.js](file:///f:/AI_projects/安卓-充电时钟/docs/clockfaces/faces/batch-6.js) |
| 43 | `jieyouji` | 移动 APP | 商业 | **街游记 · 邮戳路线** | `#f7f1e7` `#d37517` `#361e15` `#e4e39c` | [batch-7.js](file:///f:/AI_projects/安卓-充电时钟/docs/clockfaces/faces/batch-7.js) |
| 44 | `fanchang` | 移动 APP | 商业 | **返场现场 · 演出票根** | `#dfff4c` `#2728f8` `#e8defe` `#f4f5f2` | [batch-7.js](file:///f:/AI_projects/安卓-充电时钟/docs/clockfaces/faces/batch-7.js) |
| 45 | `youxi` | 移动 APP | 商业 | **有戏派对 · 血条对局** | `#333427` `#d7ff4f` `#cdacfc` `#f7eedb` | [batch-7.js](file:///f:/AI_projects/安卓-充电时钟/docs/clockfaces/faces/batch-7.js) |
| 46 | `chuzou` | 移动 APP | 商业 | **出走户外 · 斜切海报** | `#dfff00` `#ffc700` `#11120f` `#e7e8ea` | [batch-7.js](file:///f:/AI_projects/安卓-充电时钟/docs/clockfaces/faces/batch-7.js) |
| 47 | `pawday` | 移动 APP | 商业 | **手账印章 · 印章表盘** | `#f8f5ee` `#c4934e` `#3b2922` `#eee6da` | [batch-7.js](file:///f:/AI_projects/安卓-充电时钟/docs/clockfaces/faces/batch-7.js) |
| 48 | `slatevault` | 移动 APP | 商业 | **钛灰密匣 · 保险旋钮** | `#111111` `#303031` `#8f8f90` `#f2f2f2` | [batch-7.js](file:///f:/AI_projects/安卓-充电时钟/docs/clockfaces/faces/batch-7.js) |
| 49 | `watch-pulse` | 手表 | 商业 | **脉息表盘 · 体征圆环** | `#081512` `#22E5B8` `#D9F970` `#0E2924` | [batch-7.js](file:///f:/AI_projects/安卓-充电时钟/docs/clockfaces/faces/batch-7.js) |
| 50 | `watch-transit` | 手表 | 商业 | **腕上通勤 · 登机牌表盘** | `#1C2E5C` `#F4B942` `#D9EDF7` `#231B12` | [batch-8.js](file:///f:/AI_projects/安卓-充电时钟/docs/clockfaces/faces/batch-8.js) |
| 51 | `watch-focus` | 手表 | 极简 | **轻刻番茄 · 专注环** | `#F7EFE4` `#E86C2C` `#16171A` `#8B5CF6` | [batch-8.js](file:///f:/AI_projects/安卓-充电时钟/docs/clockfaces/faces/batch-8.js) |
| 52 | `watch-summit` | 手表 | 材质 | **峰度仪 · 海拔时刻** | `#F3F4F6` `#F96B14` `#15171A` `#A45349` | [batch-8.js](file:///f:/AI_projects/安卓-充电时钟/docs/clockfaces/faces/batch-8.js) |
| 53 | `fold-fridge-duo` | 折叠屏 | 潮流 | **复古冰箱 · 双屏冰门** | `#ECEAE3` `#6D7B3B` `#3B3E31` `#F8F7F3` | [batch-8.js](file:///f:/AI_projects/安卓-充电时钟/docs/clockfaces/faces/batch-8.js) |
| 54 | `fold-kaxia-duo` | 折叠屏 | 材质 | **卡匣 · 菱格卡包** | `#191512` `#F5EFE4` `#C8A874` `#425A55` | [batch-8.js](file:///f:/AI_projects/安卓-充电时钟/docs/clockfaces/faces/batch-8.js) |
| 55 | `web-krono` | 动效官网 | 动效官网 | **声学黑胶 · KRONO 唱盘** | `#0E0E10` `#DFB958` `#F4F1EA` `#141515` | [batch-8.js](file:///f:/AI_projects/安卓-充电时钟/docs/clockfaces/faces/batch-8.js) |
| 56 | `saas-meridian` | SaaS | 数据 | **温室农艺台 · Meridian 面板** | `#E9E6DD` `#2F3426` `#E4F222` `#F7F5EF` | [batch-8.js](file:///f:/AI_projects/安卓-充电时钟/docs/clockfaces/faces/batch-8.js) |
| 57 | `saas-relay` | SaaS | 效率 | **循环材料分析 · RELAY 流向** | `#DDE6E3` `#1E5F58` `#DFEE58` `#343135` | [batch-8.js](file:///f:/AI_projects/安卓-充电时钟/docs/clockfaces/faces/batch-8.js) |

---

## 4. Android（Jetpack Compose）工程落地建议

原型中的每一款表盘均已按 VoltDock 现有架构解耦，后续向 `feature:clocks` 移植时可直接复用：

1. **状态契约映射**：将 `runtime.js` 的 `snapshot` 字段对接到 `core:model` 中的 `ClockTelemetryState`（已有电量/功率/温度/环境光 + 扩展 `MediaSession` 媒体状态与加速度计 `tilt`）。
2. **布局与缩放**：原型的 `cqw` / `cqh` 相对容器比例可直接对应 Compose `BoxWithConstraints`（`maxWidth` / `maxHeight`）与 `Canvas` `drawWithCache` 静态刻度缓存。
3. **OLED 防烧屏与夜间红光**：表盘外层统一套用 `core:ui` 已有的 `Modifier.graphicsLayer` 像素微移与 `ColorFilter.colorMatrix` 夜间暗红滤镜，避免在 57 款表盘中重复实现。
4. **分批移植优先级**：建议优先精选 8~12 款最具代表性的高频表盘（如 `editorial` 暗黑刊物、`receipt` 充电小票、`stillwave` 铝壳录音机、`slatevault` 保险旋钮、`fold-fridge-duo` 双屏冰门、`web-krono` 黑胶唱盘、`saas-relay` 能量桑基图、`watch-pulse` 体征圆环）进入下一个版本，再以可插拔主题包形式逐步合入其余表盘。
