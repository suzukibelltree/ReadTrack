---
name: implement-task
description: Issue 番号か文章で渡されたタスクを、着手の判定 → 計画 → 実装 → 検証 → self-review → draft PR まで、人の確認を待たずに進める。人が `/implement-task 123` や `/implement-task "やりたいこと"` と打ったときだけ動く。
disable-model-invocation: true
argument-hint: <Issue番号 | "やりたいこと"> [--replay <commit>]
allowed-tools: Read, Edit, Write, Glob, Grep, Agent, AskUserQuestion, Bash(git *), Bash(sh ./gradlew *), Bash(./gradlew *), Bash(sh .claude/worktrees/*/repo/gradlew *), Bash(gh issue view *), Bash(gh pr view *), Bash(gh pr diff *), Bash(gh pr create *), Bash(mkdir *), Bash(grep *), Bash(date *)
---

# implement-task

タスクを1つ受け取り、draft PR を出すところまで止まらずに進める。

## 基本方針

- **止まらない。** 決めたことは要件ファイルと PR の「前提と判断」に書いて進む。人は PR を見て方向を直せる
- **質問は Step 1 で1回だけ。** 条件は Step 1 の「質問する条件」に限る。答えを受けたら、以降は聞かない
- **止まってよいのは次の場合だけ。** 止まるときは、理由と、そこまでに作ったものを最終報告に書く
  1. Issue を取得できない
  2. 着手の判定で「何を変えるか」が特定できず、質問しても埋まらない
  3. 検証ゲートが、各段2回直しても通らない(`reference/verify.md`)
  4. hook が鍵らしい値で commit を止め、誤検知だと判断した(自分で回避せず、人に任せる)
  5. push が拒否された
  6. 作業ブランチを作れない(既存の未 commit の変更が develop 側の変更と同じファイルで衝突し、`git switch` が失敗した)
- **commit・push・draft PR の作成は、この skill の実行中に限り Claude が行う**(`.claude/rules/general.md` の例外)。PR のマージは常に人が行う

## Bash の書き方(許可の確認と hook で止まらないために)

- 1回の呼び出しで1コマンド。`&&` / `;` / パイプでつながない
- `cd` しない。別の場所は `git -C <パス>`、`sh ./gradlew -p <パス>` で指す。パスは絶対パスではなく、リポジトリのルートからの相対パスで書く(許可のパターンに一致させるため)
- `$(...)`、ヒアドキュメント、`>` へのリダイレクトを使わない。commit メッセージは Write でファイルに書いて `git commit -F <ファイル>`、差分は `git diff --output=<ファイル>` で書き出す
- シェルの変数は呼び出しをまたいで残らない。`RUN_ID` などの値は会話の中に控えて、毎回そのまま書く
- 秘密情報のファイル(`local.properties`、keystore など)は読まない。hook と deny でも止まる
- 進捗は各 Step の開始時に `[Step N/9] <やること>` の1行で示す

## 実行の準備

引数から次を決めて、会話に控える。

| 値 | 決め方 |
| --- | --- |
| 入力 | 数字か `#数字` なら Issue 番号。それ以外は文章の指示 |
| モード | `--replay <commit>` があれば**評価モード**、なければ**通常モード** |
| `RUN_ID` | `task-<Issue番号 か 英小文字のslug>-<YYYYMMDD-HHMM>`(`date +%Y%m%d-%H%M` で取る) |
| 作業ファイルの置き場 | `.claude/worktrees/<RUN_ID>/`(gitignore 済み)。要件、Plan、差分、レビュー結果、PR 本文、commit メッセージをここに置く |

評価モードは、答え(実際にマージされた PR)がある過去のタスクをやり直させ、ハーネスの出来を測るためのもの。push と PR の作成はしない。

## Step 1: 要件を読み、着手を判定する

1. 入力を読む
   - Issue: `gh issue view <番号> --comments`。本文とコメントが食い違ったら、新しいコメントを採る
   - 文章: そのまま要件の元にする
2. **着手の判定**。必須の条件は1つだけ
   - **何を変えるか**: 対象の画面・機能と、変更後にどうなるかが特定できる
   - 完了の判定、デザインの値、エラー時の挙動などは確かめない。自分で決め、出典を「推測」として残す
3. **質問する条件**(どれかに当たったら、`AskUserQuestion` で1回だけ聞く。最大4問、推奨の選択肢を先頭に付ける)
   - 「何を変えるか」が特定できない
   - 解釈が複数あり、どれを選ぶかで実装の規模や層が変わる(例: 並べ替えが UI だけか、並び順を保存するか)
   - 推測が、リリース後に戻しにくい場所に及ぶ: Room のスキーマ、DataStore のキーや保存形式、通知・WorkManager の挙動、Google Books API の呼び出し量、AndroidManifest の権限
   - 評価モードでは聞かない。推奨の選択肢を選び、出典を「推測(評価モード)」として残す
4. `.claude/worktrees/<RUN_ID>/requirements.md` に書き出す。最後まで使う受け入れ条件になる

```markdown
# <タスクの題>
入力: Issue #<番号> | 指示文
## 要件
- [ ] R1: <要件> 〔出典: Issue | 指示 | 回答 | 既存実装 | 推測〕
## 完了条件
- [ ] <確かめ方が分かる形で>
## スコープ外
- <やらないこと>
```

「何を変えるか」にあたる中心の要件の出典が「推測」なら、判定を満たしていないとみなし、質問の条件に当てはめる。

## Step 2: 作業場所を用意する

| | 通常モード | 評価モード |
| --- | --- | --- |
| 作業ディレクトリ(`WT`) | 今の checkout | `.claude/worktrees/<RUN_ID>/repo` |
| 用意のしかた | `git fetch origin develop` → `git switch --no-track -c <type>/<slug> origin/develop` | `git worktree add --detach <WT> <commit>` → `git -C <WT> switch -c replay/<RUN_ID>` |
| Gradle の呼び方 | `sh ./gradlew <タスク>` | `sh ./gradlew -p <WT> <タスク>`(今の checkout の wrapper で worktree をビルドする) |
| 差分の起点(`BASE`) | `origin/develop` | `<commit>` |
| git の呼び方(Step 5 以降) | `git <サブコマンド>` | **すべて** `git -C <WT> <サブコマンド>`(status / add / commit / diff / log) |
| git に渡す作業ファイルのパス | `.claude/worktrees/<RUN_ID>/<ファイル>` | `../<ファイル>`(`-C <WT>` で作業ディレクトリが `<RUN_ID>/repo` に移るため、作業ファイルは1つ上にある) |

- 以降の手順の git コマンドは通常モードの形で書いてある。評価モードでは必ず `git -C <WT>` を付ける。付け忘れると、今の checkout(人の作業中のブランチ)を調べたり commit したりしてしまう
- ブランチ名の `<type>` は既存の運用に合わせる: `feature/` `fix/` `chore/` `refactor/` `perf/` `test/`
- 作業ツリーに既存の未 commit の変更があっても止まらない。`git status --porcelain` の結果を控え、それらのファイルには触らず、commit にも含めない
- `git switch` が既存の変更との衝突で失敗したら、止まる(止まってよい条件の6)。変更を退避・破棄して進めることはしない(人の作業を消す恐れがあるため。hook でも止まる)。最終報告に、衝突したファイルと「退避してから再実行するか、評価モードと同じく worktree で走らせるか」を書く
- 評価モードでは、`<WT>/gradle/wrapper/gradle-wrapper.properties` と今の checkout の同じファイルの `distributionUrl` を比べる。違うときだけ、worktree の wrapper を相対パスで使う: `sh <WT>/gradlew -p <WT> <タスク>`
- 評価モードの worktree には `local.properties` が無い。API キーは空のままビルドされる(実行時の通信だけが失敗し、ビルドと検証には影響しない)。SDK の場所は `ANDROID_HOME` で渡す(各自の `.claude/settings.local.json`)

## Step 3: 既存実装を調べる

- `CLAUDE.md` と、変更しそうな場所に当たる `.claude/rules/*.md` を読む。評価モードでは、worktree 側ではなく**今の checkout 側**の rules を読む(worktree は過去の時点なので、rules が古いか、まだ無い)
- いちばん近い既存の機能を探し、その書き方に合わせる(画面なら `ui/<screen>/` の Screen / Content / ViewModel / BindingModel / Converter 一式)
- 既存のテスト(`app/src/test/`)とスクショテスト(`app/src/testDebug/.../screenshot/`)で、変更する機能に当たるものを控える

## Step 4: Plan を出す(承認は待たない)

`.claude/worktrees/<RUN_ID>/plan.md` に書き、同じ内容を会話にも表示して、そのまま Step 5 へ進む。

- 要件と完了条件(Step 1 から)
- 前提と判断: 出典が「推測」の項目と、そう決めた理由
- 参考にする既存実装
- 変更予定のファイルと、commit の単位(1単位 = ビルドが通る意味のある塊)
- **テストに起こす判定と境界の値**: 実装を書く前に、要件ファイルから列挙する。実装を見てから期待値を決めると、実装の誤りごとテストに写すため。期待値は要件の言葉で書く(例: 「31件目から10件取る」)。実装の式(`startIndex + loadSize` など)で書くと、テストが実装の写しになる
- **スクショで確かめる画面**: 追加・変更する `XxxScreenContent` と、撮る状態(Loading / Success / Error など)
- 人が目視で確かめる項目: スクショで確かめられないもの(アニメーション、実機での通知、外部 API の応答など)

## Step 5〜7: 実装 → 検証 → commit を単位ごとに繰り返す

**Step 5 実装**
- 触るファイルに当たる rules が自動で読み込まれる。書き始める前に、Step 3 で読んだ rules と照らす
- 書いている途中のコンパイルエラーは、回数を数えずに直す(`reference/verify.md` の「実装中の確認」)
- Plan の「テストに起こす判定」は、その判定を書く単位でテストにする

**Step 6 検証ゲート**: `reference/verify.md` の G1・G2 を通す。各段で「直して再実行」は2回まで

**Step 7 commit**
- `git status --porcelain` で、Step 2 で控えた既存の変更が混ざっていないことを確かめる
- ファイルを1つずつ `git add <パス>` する
- メッセージを Write で `.claude/worktrees/<RUN_ID>/commit-msg.txt` に書き、`git commit -F .claude/worktrees/<RUN_ID>/commit-msg.txt` する。評価モードでは `git -C <WT> commit -F ../commit-msg.txt`(Step 2 の表)
  - 1行目: 日本語で、何をしたか(既存の履歴に合わせ、`feat:` などの接頭辞は付けない。例: 「お気に入りの並び順を保存できるようにした」)
  - 本文: なぜそうしたか。推測で決めたことがあれば、その旨
  - 末尾に Claude Code の帰属表記(`Co-Authored-By:` の行)
- hook に止められたら、返された理由に従って直して続ける。鍵らしい値で止まり、誤検知だと判断した場合だけ止まる

## Step 8: self-review と最終ゲート

1. `git diff <BASE>...HEAD --output=.claude/worktrees/<RUN_ID>/diff-<周>.patch` で差分を書き出す。評価モードでは `git -C <WT> diff <BASE>...HEAD --output=../diff-<周>.patch`
2. `harness-code-reviewer` agent を起動し、次のパスを渡す: 差分のファイル、`requirements.md`、`plan.md`、作業ディレクトリ(`WT`)、rules のディレクトリ(今の checkout 側の `.claude/rules/`)。2周目は、1周目の結果のファイルも渡す
3. 返ってきた結果を `.claude/worktrees/<RUN_ID>/review-<周>.md` に保存し、指摘を扱う
   - 🔴(要件未達、クラッシュや誤表示、rules 違反): 直して、Step 6・7 を通し、2周目に回す
   - 🟡(直した方がよいが壊れない): 直さずに PR 本文へ残し、人の判断に任せる
   - **最大2周**。1周目に 🔴 が無ければ2周目は回さない。2周目でも残った 🔴 は、止まらずに PR 本文に明記する
4. `reference/verify.md` の G3〜G5 と、スクショでの自己確認を通す
5. 4で変更したファイル(記録し直した基準画像、自己確認のために足したスクショテストとその画像、Lint やテストの修正)を、Step 7 の手順で commit する。最後に `git status --porcelain` を見て、Step 2 で控えた既存の変更のほかに、未 commit のファイルが残っていないことを確かめてから Step 9 へ進む

## Step 9: PR と最終報告

1. `.claude/worktrees/<RUN_ID>/pr-body.md` に PR 本文を書く(下の形)
2. 通常モード: `git push -u origin <ブランチ>` → `gh pr create --draft --base develop --title "<題>" --body-file <pr-body.md>`。評価モードでは push も PR の作成もしない
3. 最終報告を出す: PR の URL(評価モードでは `pr-body.md` のパス)、要件ごとの充足、self-review の結果、推測で決めたこと、**実行しなかったことと理由**

```markdown
## 概要
<何を・なぜ。Issue があれば Closes #番号>

## 変更内容
- <ファイル・層ごとに>

## 要件と充足
- [x] R1: <要件> 〔出典〕
- [ ] R2: <満たせなかった要件と理由>

## 前提と判断
- <出典が「推測」の項目と、そう決めた理由>

## 確認
- 検証ゲート: G1〜G5 の結果(実行しなかった段は、その理由)
- 追加したテストと、それで確かめた要件
- スクショ: <確かめた画面と状態>

## 人が目視で確かめる項目
- [ ] <スクショやテストで確かめられないもの>

## self-review で残った指摘
- 🟡 <指摘と、直さなかった理由>

## ハーネスへの追加候補
- <rules に無くて自分で調べたこと、許可の確認や hook で止まった操作、検証で繰り返し落ちた原因など。無ければ「なし」>

🤖 Generated with [Claude Code](https://claude.com/claude-code)
```

「ハーネスへの追加候補」は、人がレビューして rules やこの skill に取り込む。Claude が自分でハーネスを書き換えることはしない。
