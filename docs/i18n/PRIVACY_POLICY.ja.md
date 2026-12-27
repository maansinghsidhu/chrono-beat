# プライバシーポリシー — ChronoBeat

**発効日:** 2026年12月27日  
**開発者:** Northfield Software LTD (`maanindersinghsidhu@gmail.com`)  
**所在地:** 89 Queens Head Road, Birmingham, United Kingdom

## 1. ローカルファースト音響処理
ChronoBeat（`com.northfield.chronobeat`）は、オンデバイスの48 kHz DSPパイプライン（2〜14 kHzバンドパスフィルター、適応型ノイズゲート、BPHオートコリレーション、日差、片振れ、リフト角振幅計算）を使用して、マイク音声をメモリ内で排他的に処理します。生オーディオバッファがディスクに記録、保存、または外部サーバーに送信されることは**一切ありません**。

## 2. ローカルストレージ
ウォッチ・ヴォルトのエントリ、6姿勢COSCタイミングセッション、キャリバープリセット、ノイズゲート閾値、および設定は、Android RoomとDataStoreを使用してデバイス上にローカル保存されます。Androidシステムのファイルピッカーを使用して、いつでもJSONバックアップやCSV/PDFレポートのエクスポート・インポートを行うことができます。

## 3. オプショナルなGoogleサインイン & クラウド同期
Googleサインイン（Android Credential Manager + Firebase Authテナント `chrono-beat-q1slc`）およびFirestoreベンチ同期（名前付きデータベース `chrono-beat`）は厳密にオプションです。サインインして同期を選択した場合、構造化されたウォッチ・ヴォルトのプロファイルとタイミングセッションのサマリーのみが、テナント分離されたユーザーレコードの下に保存されます。

## 4. オプショナルなAIキャリバー検索（Gemini 2.5 Flash）
「キャリバーを分析」を明示的に実行した場合、入力されたリファレンスクエリおよびAndroid Photo Pickerで選択した文字盤・裏蓋の写真が、キャリバー仕様の特定と調整トリアージを目的としてFirebase AI Logic（`gemini-2.5-flash`）に送信されます。バックグラウンドで常時キャプチャが行われることはありません。

## 5. Google Play課金
アプリ内サブスクリプションおよび買い切りアップグレード（`chronobeat_pro_monthly`、`chronobeat_pro_yearly`、`chronobeat_pro_lifetime`）は、Google Play Billingを通じて安全に処理されます。Northfield Software LTDが決済カード番号を収集または保存することはありません。

## 6. データ削除 & お問い合わせ
ChronoBeat内で直接時計やタイミングセッションの削除、Android設定でのローカルアプリデータのクリアを行うことができます。また、オプショナルなクラウドデータの削除依頼は **maanindersinghsidhu@gmail.com** までメールでお問い合わせください。
