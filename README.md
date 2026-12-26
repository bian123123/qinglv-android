# 轻律 · QingLv

> **每天，好一点。**  
> 一款温和、极简、治愈系视觉风格的安卓日常健康记录 App（Kotlin + Jetpack Compose + Material 3）。

## ✨ 核心功能

- **今日总览（Today）**
  - 7 天横向日历条，一键切换查看任意日期的健康记录
  - 深暮紫主视觉卡片 + 青柠绿高亮行动按钮，实时展示当前体重、今日摄入热量与运动分钟数
  - 三栏轻量化数据卡片：今日运动次数、今日饮水（点击直接 +1 杯）、累计打卡天数
  - 今日记录明细列表，支持一键删除与快速添加
- **运动与计时（Workout）**
  - 内置 **实时运动计时器**，完成后自动换算消耗热量并写入当日记录
  - 精选推荐训练动作（腰背舒缓拉伸、户外慢跑、核心稳定、饭后快走、全身瑜伽等），支持一键跟练或直接打卡
  - 支持自定义运动项目、分类、时长与消耗
- **饮食与饮水（Diet）**
  - 今日热量进度条与剩余可摄入额度
  - 蛋白质 / 碳水化合物 / 脂肪三项营养素汇总
  - 每日饮水追踪（每杯 250 ml，支持 +/- 快速调整）
  - 早餐 / 午餐 / 晚餐 / 加餐轻食预设，一键快速记录或自定义输入
- **体重与趋势（Trends）**
  - 最新体重、BMI 指数及体型状态评估、目标体重差距提示
  - 原生 Compose Canvas 绘制的平滑体重变化曲线图
  - 累计打卡天数、运动分钟数与总消耗统计，以及历史体重列表
- **个性化目标设置**
  - 点击首页右上角徽章或卡片设置按钮，可自定义身高、目标体重、每日热量/运动/饮水目标与主页徽章文字

## 🎨 设计语言

- **柔和浅薰衣草白底色** (`#F7F7FB`) + **纯白大圆角卡片** (`#FFFFFF`)
- **深暮紫渐变主卡片** (`#2D2742` → `#4A3F6D`) 配同心圆微光装饰
- **青柠亮绿行动按钮** (`#C8EE6D`) 与 **柔紫色交互高亮** (`#7461F2`)

## 🛠️ 技术栈

- **语言**：Kotlin 2.0
- **UI 框架**：Jetpack Compose + Material 3
- **架构**：MVVM (`AndroidViewModel` + `StateFlow`)
- **本地存储**：Android SQLite (`HealthDatabaseHelper`)，完全离线可用、数据保存在本地
- **构建环境**：Android Gradle Plugin 8.5 / Gradle 8.8 / `minSdk 26` / `targetSdk 35`

## 🚀 本地构建

```bash
git clone https://github.com/bian123123/qinglv-android.git
cd qinglv-android
./gradlew assembleDebug
```

编译生成的 APK 位于：
`app/build/outputs/apk/debug/app-debug.apk`

也可以在 GitHub 仓库的 **Actions** 页面直接下载最新 CI 自动构建的 `qinglv-debug-apk`。
