# 検証ゲート

`implement-task` の Step 6(単位ごと)と Step 8(最後に1回)で使う。どのコマンドで何を確かめるかは CLAUDE.md の Build & Test Commands が正本で、ここには**落ちたときの動き方**を書く。

コマンドは通常モードの形(`sh ./gradlew …`)で書く。評価モードでは `sh ./gradlew -p <WT> …` に読み替え(wrapper が違うときは `SKILL.md` の Step 2)、レポートのパスも `<WT>/app/build/…` に読み替える。

## 実装中の確認と、検証ゲートの違い

| | 実装中の確認 | 検証ゲート |
| --- | --- | --- |
| いつ | コードを書いている途中 | commit の単位を書き終えたとき(G1・G2)と、self-review の後(G3〜G5) |
| コマンド | `sh ./gradlew :app:compileDebugKotlin` | 下の表 |
| 回数の上限 | なし | 各段で「直して再実行」は2回まで |

書いている途中のコンパイルエラーは普通に起きるので、上限に数えない。上限は書き終えた後の関門にだけ掛ける。

## 段の一覧

速い順に並べ、前の段が落ちたら後ろの段は走らせない(同じ原因のエラーが出るだけ)。所要時間は 2026-11-28 にこのリポジトリで測った値(`--rerun` で再実行させたとき)。

| 段 | タイミング | コマンド | 時間 | 合否 |
| --- | --- | --- | --- | --- |
| G1 コンパイル | 単位ごと | `sh ./gradlew :app:compileDebugKotlin` | 約6秒 | 終了コード |
| G2 ビルド | 単位ごと | `sh ./gradlew :app:assembleDebug` | コンパイル済みなら数秒 | 終了コード。KSP(Room)・kapt(Hilt)・リソースのエラーはここで出る |
| G3 Android Lint | 最後に1回 | `sh ./gradlew :app:lintDebug` | 約14秒 | **終了コードでは判定できない**(下記) |
| G4 ユニットテスト + G5 スクショの比較 | 最後に1回 | `sh ./gradlew test -Proborazzi.test.verify=true` | 約15秒 | 終了コード。CI(android-test.yml)と同じコマンド |
| スクショでの自己確認 | 最後に1回(UI を変えたとき) | 下記 | | 合否ではなく、ずれていたら直す |

### G3 Lint の判定

`app/build.gradle.kts` が `abortOnError = false` なので、Error があっても終了コードは0になる。`app/build/reports/lint-results-debug.txt` を読んで判定する。

- 既存で **Error 1件**(`BarcodeScannerScreen.kt` の `UnsafeOptInUsageError`)と **Warning 約150件**がある。これらは直さない(タスクの範囲外の変更が混ざるため)
- **自分が変更・追加したファイルの行だけ**を `grep` で絞って見る: `grep -n "<変更したファイルのパス>" app/build/reports/lint-results-debug.txt`
- 変更したファイルに **Error** があれば直す(上限に数える)
- 変更したファイルの **Warning** は、自分が書いた行に出ているものだけ直す。直さなかったものは PR の「確認」に書く
- 末尾の `N errors, M warnings` の Error 数が、既存の1件より増えていないことも確かめる

### G4 + G5 テストとスクショの比較

- `test` は debug と release の両方のユニットテストを走らせる。スクショテストは `testDebug` にだけあるので、debug 側でだけ比較される
- ユニットテストが落ちたら `app/build/reports/tests/testDebugUnitTest/index.html` か、`app/build/test-results/testDebugUnitTest/*.xml` の `<failure>` を読む
- **スクショの比較が落ちたとき**は、`app/build/outputs/roborazzi/<名前>_compare.png`(基準・今回・差分を並べた画像)を Read で見て、次のどちらかを判断する
  - **要件どおりの見た目の変更**: 基準の画像を記録し直す(`sh ./gradlew :app:recordRoborazziDebug --tests "com.belltree.readtrack.screenshot.<クラス名>"`)。更新した `app/src/test/snapshots/images/*.png` も commit し、PR の「確認」に「意図した見た目の変更として基準を更新した画面」を書く
  - **意図しない変更**(触っていない画面が変わった、要件に無い崩れ): コードを直す(上限に数える)
- 記録し直すと、比較は必ず通るようになる。要件と照らさずに記録し直すことはしない

## スクショでの自己確認(UI を変えたとき)

Plan の「スクショで確かめる画面」ごとに行う。これまで人の目視に回していた「作った画面が要件どおりか」を、Claude が画像で確かめる。

1. その画面のスクショテストを、`app/src/testDebug/java/com/belltree/readtrack/screenshot/<画面名>ScreenshotTest.kt` に追加または更新する。書き方は `.claude/rules/testing.md` と既存の `HomeScreenshotTest.kt` に合わせる(`XxxScreenContent` を対象にする、`thumbnail = null`、`ReadTrackTheme(dynamicColor = false)`、`roborazziOptions = screenshotRoborazziOptions`)。撮る状態は Plan に書いたもの(Loading / Success / Error、空のとき、長い文言のときなど)
2. `sh ./gradlew :app:recordRoborazziDebug --tests "com.belltree.readtrack.screenshot.<クラス名>"` で記録する
3. `app/src/test/snapshots/images/<名前>.png` を Read で見て、要件ファイルと照らす
   - 文言(`strings.xml` の値どおりか)、要素の有無と並び順
   - 状態ごとの出し分け(Loading / Error / 空のとき)
   - 文字の切れ・はみ出し・重なり
   - 既存の画面と比べて、余白・色・文字の大きさが揃っているか(テーマの値を使っているか)
4. ずれていたら直して、2〜3をやり直す。やり直しは2回まで。それでも残るずれは、PR の「人が目視で確かめる項目」に書く
5. 記録した画像は commit する。GitHub の PR の差分で画像として表示されるので、レビュアーは見た目をそのまま確かめられる

`.claude/rules/testing.md` は「スクショテストは新規画面で一律必須ではない」としている。自己確認のために足したテストを残すかどうかは、PR の「確認」に「自己確認のために追加したスクショテスト」として挙げ、人の判断に任せる。

## 落ちたときに見る場所

| 症状 | 見る場所 | よくある原因 |
| --- | --- | --- |
| G1 で `Unresolved reference` | エラーの出たファイルと行 | import 漏れ、名前の誤り、層をまたいだ参照(ui から data を直接見ている、など) |
| G2 で `[ksp]` / Room のエラー | エラー文の Entity / Dao | Entity の変更に対し、Dao のクエリやスキーマのバージョンが追いついていない |
| G2 で `[kapt]` / Hilt のエラー(`MissingBinding` など) | `di/` のモジュール | 新しい UseCase・Repository の `@Inject constructor` や `@Binds` の漏れ |
| G2 でリソースのエラー | `res/values/strings.xml` など | 文字列のキーの重複、`%s` などの書式の誤り |
| G4 で ViewModel のテストが落ちる | テストの期待値と、要件ファイル | 期待値が要件ではなく古い実装から取られていた。どちらが正しいかは要件で決める |

## 上限と、上限に数えないもの

- 各段で「直して再実行」は2回まで。3回目も落ちたら止まり、最後のエラーと試したことを最終報告に書く
- 次はコードの問題ではないので、上限に数えない
  - Gradle の daemon が落ちた(`Daemon disappeared`、`OutOfMemoryError: Metaspace` など): `sh ./gradlew --stop` の後にやり直す
  - 初回のダウンロードの失敗(ネットワーク): 1回だけやり直す

## 報告に書くこと

- 各段の結果。**実行しなかった段は、その理由も書く**(書かないと「全部やった」と読まれる)
- Lint で、変更したファイルに残した Warning
- 追加したテストと、それで確かめた要件(要件の番号で)
- スクショで確かめた画面と状態、基準を更新した画面
