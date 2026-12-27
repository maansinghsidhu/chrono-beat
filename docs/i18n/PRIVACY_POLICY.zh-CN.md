# 隐私政策 — ChronoBeat

**生效日期：** 2026 年 12 月 27 日  
**开发者：** Northfield Software LTD (`maanindersinghsidhu@gmail.com`)  
**地址：** 89 Queens Head Road, Birmingham, United Kingdom

## 1. 本地优先的声学处理
ChronoBeat（`com.northfield.chronobeat`）使用端侧 48 kHz DSP 流水线（2–14 kHz 带通滤波器、自适应噪声门限、BPH 自相关、日差、偏振及升角摆幅计算）在内存中独占处理麦克风音频。原始音频缓冲区**绝不会被记录到磁盘、存储或传输**至任何服务器。

## 2. 本地存储
您的表库条目、六方位 COSC 校表会话、机芯预设、噪声门限阈值和偏好设置均通过 Android Room 和 DataStore 本地存储在您的设备上。您可以随时使用 Android 系统文件选择器导出或导入 JSON 备份以及 CSV/PDF 报告。

## 3. 可选的 Google 登录与云同步
Google 登录（Android Credential Manager + Firebase Auth 租户 `chrono-beat-q1slc`）以及 Firestore 工作台同步（命名数据库 `chrono-beat`）完全是可选的。当您选择登录并同步时，只有您的结构化表库档案和校表会话摘要才会存储在您的租户隔离用户记录下。

## 4. 可选的 AI 机芯查询（Gemini 2.5 Flash）
当您明确调用**分析机芯**时，您输入的参考查询以及通过 Android Photo Picker 选择的任何表盘/底盖照片都会发送至 Firebase AI Logic（`gemini-2.5-flash`），仅用于识别可能的机芯规格和调校建议。不会发生任何持续的后台抓取。

## 5. Google Play 计费
应用内订阅和永久升级（`chronobeat_pro_monthly`、`chronobeat_pro_yearly`、`chronobeat_pro_lifetime`）通过 Google Play 计费安全处理。Northfield Software LTD 绝不收集或存储支付卡号。

## 6. 数据删除与联系方式
您可以在 ChronoBeat 内直接删除手表或校表会话、在 Android 设置中清除本地应用数据，或通过发送邮件至 **maanindersinghsidhu@gmail.com** 请求删除可选的云端记录。
