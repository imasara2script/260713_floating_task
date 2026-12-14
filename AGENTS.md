## ビルド・テストのルール
- HTML、CSS、JavaScript（例: `app/src/main/assets/` 配下のWeb系ファイル）の更新のみを行う場合は、Gradleビルドやビルドテストを実行しないでください。
- これらのファイルの不備はGradleビルドでは検出できないため、ビルドや動作確認はユーザー側で行います。

## WebView / JavaScript ルール
- HTML / CSS / JavaScript を追加・修正する際は、標準ブラウザだけでなく Android WebView 上での挙動差を考慮すること。
- WebView / JS 関連の実装や修正を行う前に `docs/webview-pitfalls.md` を確認し、同様の失敗パターンを踏まないこと。
- ブラウザと WebView の挙動差による不具合を解決した場合は、`docs/webview-pitfalls.md` に事例を追記すること。

## ロック・アンロック機能追加時のルール
- 新しい機能や設定グループに対してロック、永久アンロック、または一時緩和（セッション解禁）の機能を実装・修正する場合は、必ず事前に `docs/lock-unlock-guidelines.md` を読み、デザイン、状態管理（永久 vs 一時）、モーダル操作性、リワード画面との連動ルールを遵守すること。
