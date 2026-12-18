# PetPal

给小家伙的宠物小伙伴 —— 一款以「龙」与「凤凰」为主角的宠物养成 Android 游戏。

从一颗蛋开始，孵化、喂养、陪伴它一路成长为传说中的神兽；如果照顾不周，它会饿死并化作新的蛋重新开始——凤凰称之为**涅槃**，龙称之为**重生**。

## 截图

| 选蛋 | 小龙 | 食物篮 |
|:---:|:---:|:---:|
| <img src="docs/screenshots/01-onboarding.png" width="240"> | <img src="docs/screenshots/02-dragon.png" width="240"> | <img src="docs/screenshots/03-food-sheet.png" width="240"> |

| 凤凰 | 龙·重生 | 凤凰·涅槃 |
|:---:|:---:|:---:|
| <img src="docs/screenshots/05-phoenix.png" width="240"> | <img src="docs/screenshots/04-rebirth.png" width="240"> | <img src="docs/screenshots/06-nirvana.png" width="240"> |

| 传说期 · 龙 | 传说期 · 凤凰 |
|:---:|:---:|
| <img src="docs/screenshots/07-legend-dragon.png" width="240"> | <img src="docs/screenshots/08-legend-phoenix.png" width="240"> |

| 成长档案 · 图鉴 | 互动反馈 · 粒子 |
|:---:|:---:|
| <img src="docs/screenshots/09-archive.png" width="240"> | <img src="docs/screenshots/10-action-feedback.png" width="240"> |

## 玩法特色

- **从蛋开始**：选择龙蛋或凤蛋，点击「暖蛋」或轻敲蛋壳加速孵化（也会随真实时间自然孵化），进度满 100% 破壳。
- **四维养成**：饱食度、心情、清洁、生命四项属性会随真实时间衰减；喂食恢复饱食，抚摸/玩耍/洗澡提升心情与清洁。
- **持续喂食**：饱食度归零后生命会持续流失，最终饿死；离线期间同样按真实时间结算（回到 App 自动补算）。
- **成长阶段**：幼年期(1级) → 少年期(4级) → 成年期(8级) → 传说期(12级)，不同阶段外形与体型都会变化。
- **轮回机制**：生命归零后——
  - 凤凰：**涅槃**，于烈焰中化作新的凤蛋；
  - 龙：**重生**，龙魂重聚为一枚新的龙蛋；
  - 每次轮回初始属性 +5（最多 +20），经验获取 +10%（最多 +50%）。
- **食物与金币**：每个种族有 3 种食物（小食 / 正餐 / 盛宴），通过「探索」赚取金币购买。
- **成长档案**：顶栏 📖 入口，记录相伴时间、累计喂食、最高等级与轮回次数；形态图鉴展示已解锁的成长阶段，轮回后永久保留。
- **互动反馈**：喂食、抚摸、玩耍、洗澡、探索、暖蛋时宠物会弹跳回应，伴随 emoji 粒子飞散与浮动数值、震动反馈。
- **手绘宠物**：使用 Jetpack Compose Canvas 纯代码绘制蛋、龙、凤凰，带有呼吸、扇翅、摆尾、眨眼、光环与粒子动画，无任何图片资源依赖。

## 技术栈

- Kotlin 2.2 + Jetpack Compose (Material 3)
- 单 Activity + ViewModel + StateFlow
- SharedPreferences + JSON 持久化
- 纯函数游戏引擎（`GameEngine`），与 Android 框架解耦，带 JUnit 单元测试

## 项目结构

```
app/src/main/java/com/tcyangpeng/petpal/
├── MainActivity.kt           # 入口 + 前后台生命周期补算
├── game/
│   ├── Models.kt             # 种族、阶段、食物、状态与数值配置
│   ├── GameEngine.kt         # 核心玩法：时间推进、喂食、成长、死亡、涅槃/重生
│   └── PetRepository.kt      # 本地持久化
└── ui/
    ├── PetViewModel.kt       # 状态、事件、冷却
    ├── PetCanvas.kt          # Canvas 绘制蛋 / 龙 / 凤凰
    ├── HomeScreen.kt         # 主界面、食物篮、涅槃/重生覆盖层等
    ├── OnboardingScreen.kt   # 选蛋与起名
    └── PetTheme.kt           # 主题与配色
```

## 构建

要求：JDK 17+、Android SDK（compileSdk 36）。

```bash
# 构建 Debug APK
./gradlew :app:assembleDebug
# 产物：app/build/outputs/apk/debug/app-debug.apk

# 运行单元测试
./gradlew :app:testDebugUnitTest
```

`local.properties` 中配置本机 SDK 路径（`sdk.dir=...`），该文件不纳入版本控制。
