# 作業メモ（再開地点）

- 2026-11-29 09:12 着手。仕様は親タスク確定分（ハイブリッド方式）。
- 依存確認: Shizuku API 13.1.5 が Maven Central 最新（公式repo確認）。AGP 8.7.3 / Gradle 8.9 / SDK 35 を採用。
- ソース作成済み（Javaのみ、依存はShizukuのみ）。
- 2026-11-29 GitHub MCPの create_repository が 403「Resource not accessible by integration」で失敗。新規リポジトリ作成はMuse GitHub Appの権限外。既存35リポジトリに流用できる空リポジトリはなし。
- 止まっている地点: リポジトリ作成。親側でブラウザから https://github.com/new で m0a2t0u7/latte-screenshot-hide を作成し、Muse GitHub Appの対象リポジトリにも追加してもらう必要がある。
- 作成後の手順: このフォルダ一式を push_files で main へ push → Actions（Build APK）確認 → 成功したら Release latest の固定リンク確認 → APKをダウンロードして Drive の自作アプリ用フォルダへ保存 → 報告。
- push対象ファイル一覧は push-manifest.txt（NUL区切り生成前のテキスト版メモ）に残した。
- 未確認（実機なし）: Shizuku実動作、他アプリの自動復帰、POCO X7 Pro実機表示、ダーク端末で初回ライト開始の実機確認。
- 2026-11-29 リポジトリはブラウザで作成済み（https://github.com/m0a2t0u7/latte-screenshot-hide、Public、作成時刻 2026-11-29T00:20:58Z）。Muse GitHubコネクタで検索・読み取りはでき、コミット一覧は「409 Git Repository is empty」で完全に空であることを確認。
- 2026-11-29 push_files で21ファイル一式を main へ push 試行 → 初期化段階で `403 Resource not accessible by integration`（README作成のPUTで失敗）。リポジトリは再確認でも空のまま、部分的なpushやコミットは無し。同期記録（.muse-github-snapshot-sync.json）も未作成。
- 止まっている地点: Muse GitHub App の対象リポジトリに latte-screenshot-hide が含まれていないため書き込み不可。ユーザーが GitHub の Muse GitHub App 設定（インストール設定）で対象リポジトリに latte-screenshot-hide を追加する必要がある。追加先の入口: https://github.com/apps/meta-muse-ai/installations/new
- 再開手順（App追加後）: 空であることを再確認 → ~/workspace/latte-screenshot-hide-paths.bin（NUL区切り21ファイル）を使い push_files で main へ push → Actions「Build APK」確認（軽微なビルドエラーは仕様を変えず修正）→ Release latest 固定リンク確認 → APKをダウンロードして Drive 自作アプリ用フォルダへ保存 → 本WORKLOGを更新して再push。
- ビルド未実施のため、Actions成否・Release・Drive保存はいずれも未完了。成功とは言わない。
- 2026-11-29（App新規インストール完了後）再開: push直前に list_commits「409 Git Repository is empty」＋ブランチ一覧 [] で空を再確認。paths.bin は manifest の21ファイルと一致（NUL終端・全ファイルUTF-8・シンボリックリンクなし）を確認して push_files 実行 → 初期化は進みプロバイダ生成の「Initial commit」（SHA 3f6b5bad4eb0cb60e3cc32717cb116b510a83162、2026-11-29T00:47:04Z、中身は空のREADME.mdのみ）が main にできたが、ツリー作成で `403 Resource not accessible by integration`（POST /git/trees）となりスナップショットは失敗。既存リポジトリ手順で照合（head=同SHA、生成READMEは空ファイルで差し替え前提、その他20ファイルはリモート不在）して再試行 → 同じ403で失敗。同期記録は未作成（成功未確定のため作らない）。
- 現在の実状態: コミットは Initial commit 1件のみ。ソース21ファイルは未push。Actions「Build APK」はワークフロー自体が未pushのため未実行。Release なし。Drive保存 未実施。本WORKLOGへのこの追記も未push（ローカルのみ）。
- 止まっている地点: Muse GitHub App の書き込み権限がこのリポジトリで依然として効いていない（読み取りは可、書き込みは git/trees で403）。再開条件: Appインストールの対象・権限が実際に書き込み可能になっていることの確認（インストール反映待ちの可能性を含む）。その後の手順は従来どおり（既存リポジトリ手順で照合 → push_files → Actions → Release → Drive → WORKLOG再push）。
