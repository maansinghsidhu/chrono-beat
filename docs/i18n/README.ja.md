# ChronoBeat (`com.northfield.chronobeat`)

プロフェッショナル向け音響式タイムグラファーおよび機械式時計日差・姿勢差アナライザー（Android版）。Kotlin、Jetpack Compose、Material 3、および高性能48 kHz DSPオーディオエンジンにより構築されています。

## 概要
ChronoBeatは、高価な据え置き型電子タイムグラファーとモバイルの利便性の架け橋となります。2〜14 kHzの可変バンドパスフィルターと適応型ノイズゲートを通じてライブのガンギ車・アンクルのチック音処理を行い、日差（秒/日）、片振れ（ミリ秒）、リフト角補正済みの振角を6つの異なる姿勢で計算します。

## 主要アーキテクチャ & 特徴
- **真鍮＆サファイア・コンソール**: ライブオシロスコープと、サーマルペーパー方式のローリング・ドットマトリックス・トレースキャンバスの分割ビュー。
- **48 kHz DSP オーディオパイプライン**: ゼロレイテンシーのFFT検査とオートコリレーションによるBPH自動検出（18000〜36000 BPH）を備えたリングバッファキャプチャ。
- **ネイティブAndroidスーパーパワー**:
  - 6姿勢 COSC ワークフロー クイック設定タイル。
  - アクティブな機械式時計の精度サマリーを表示するGlanceウィジェット。
  - ピエゾ / USB-C ゲインプロファイルの切り替え。
- **2段階収益化モデル**:
  - *フリー版*: 100%オフライン無制限の音響タイムグラファートレース、一般的なキャリバープリセット、単一セッションのCSVエクスポート。
  - *Pro版*: Firebase AI Logic（`gemini-2.5-flash`）による写真キャリバー検索、Firebase Auth & Firestoreによるクラウド同期、およびブランド付きPDF 6姿勢タイミング証明書。

## ビルド & 検証コマンド
```powershell
# FOSSデバッグバリアントのビルド
.\gradlew :app:assembleFossDebug

# 完全なQA検証の実行
.\scripts\verify-app.ps1 -AppSlug chrono-beat
```

## ライセンス
Apache License 2.0 - Copyright 2026 Northfield Software LTD.
