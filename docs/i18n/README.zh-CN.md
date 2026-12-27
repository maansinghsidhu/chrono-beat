# ChronoBeat (`com.northfield.chronobeat`)

专业声学式校表仪与机械表日差、方位差分析仪（Android 版），基于 Kotlin、Jetpack Compose、Material 3 以及高性能 48 kHz DSP 音频引擎构建。

## 概述
ChronoBeat 弥补了昂贵台式电子校表仪与移动便利性之间的差距。通过 2-14 kHz 可调带通滤波器和自适应噪声门限处理实时擒纵机构击打声，ChronoBeat 可计算六个不同手表方位下的瞬时日差（秒/天）、偏振（毫秒）以及经升角修正的摆幅。

## 核心架构与特点
- **黄铜与蓝宝石控制台**：实时示波器与热敏纸式滚动点阵轨迹画布的分屏视图。
- **48 kHz DSP 音频流水线**：带零延迟 FFT 检查及自相关 BPH 自动检测（18000–36000 BPH）的环形缓冲区采集。
- **原生 Android 超能力**：
  - 六方位 COSC 工作流快捷设置磁贴。
  - 显示当前佩戴机械表精度摘要的 Glance 小部件。
  - 压电 / USB-C 增益配置文件切换。
- **双层变现模式**：
  - *免费版*：100% 离线无限次声学校表轨迹、常用机芯预设以及单会话 CSV 导出。
  - *Pro 版*：基于 Firebase AI Logic（`gemini-2.5-flash`）的照片机芯查询、通过 Firebase Auth & Firestore 进行的云同步，以及带有品牌徽标的 PDF 六方位校表证书。

## 构建与验证命令
```powershell
# 构建 FOSS 调试变体
.\gradlew :app:assembleFossDebug

# 运行完整 QA 验证
.\scripts\verify-app.ps1 -AppSlug chrono-beat
```

## 许可证
Apache License 2.0 - Copyright 2026 Northfield Software LTD.
