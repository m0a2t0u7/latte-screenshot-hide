# スクショ前に隠す (Latte Screenshot Hide)

スクリーンショットを撮るとき、画面に重なっている浮いたボタンやバーが写り込んで邪魔なので、撮影前に一時的に全部隠し、時間が来たら自動で戻すための新規Androidアプリ。

- パッケージ: `jp.shinyalatte.screenshothide`
- バージョン: 1.0.0（画面内に BuildConfig 連動で表示）
- APK: デバッグ署名（v1）

## 使い方

1. 隠す対象のアプリにチェックを入れる（「他のアプリの上に表示」ができるアプリを一覧表示）
2. 隠す時間を選ぶ：プリセット 30秒／1分／3分／5分／10分、または数字＋秒／分の自由入力
3. 画面下部の「隠すを開始」を押す（または浮いたトリガーボタン「隠す」をタップ）
   - 自分自身のトリガーボタンは真っ先に消える
   - カウントダウンはフォアグラウンドサービスの通知（通知シェード内）だけに表示し、画面に写る表示は出さない
   - 時間が来たら自動で戻る。「今すぐ戻す」は通知とアプリ内にある
4. 隠し中の状態・対象・元の状態・終了時刻は端末内に保存され、再起動後に期限切れなら復帰処理が走る

## ハイブリッド方式

- Shizukuあり：対象アプリの `SYSTEM_ALERT_WINDOW` appops を Shizuku UserService 経由で一時的に `ignore` にし、終了時に記録しておいた元の値（allow／ignore／default）へ自動復帰させる
- Shizukuなし：自分のボタンは自動で消える。他アプリ分はAndroidの制限で自動では消せないため、対象アプリの設定画面へ案内する手動モードになり、終了時刻に復帰を促す通知を出す
- Shizuku未接続・権限なしのときは自動で手動モードに落ちる

## 表示

- 初回はライトモード（端末がダークでもライトで開始）。ライト／ダーク選択を保存
- 白基調・濃色文字・太字控えめ。よく押す開始ボタンは画面下部

## 技術メモ（2026-11-29確認）

- AGP 8.7.3 / Gradle 8.9 / JDK 17 / compileSdk・targetSdk 35 / minSdk 29
- Shizuku API `dev.rikka.shizuku:api:13.1.5` + `provider:13.1.5`
  - Maven Centralで公開されている最新のAPI成果物が13.1.5（公式: https://github.com/RikkaApps/Shizuku-API ／ Maven Central: dev.rikka.shizuku:api）。Shizuku本体の最新リリース v13.6.0 がこのAPI系統を使う
- ビルドは GitHub Actions。秘密値・署名鍵はリポジトリに含めない

## 固定ダウンロードリンク

https://github.com/m0a2t0u7/latte-screenshot-hide/releases/download/latest/ScreenshotHide.apk
