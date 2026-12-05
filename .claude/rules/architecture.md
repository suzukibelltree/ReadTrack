---
paths:
  - "app/src/main/java/**/*.kt"
---

# アーキテクチャ規約

依存方向は UI → Domain → Data。Domain層(`domain/`)はAndroid依存を持たない。

## 実装ルール

### BindingModel / Converter パターン(必須)

新規画面の実装・既存画面の改修では、ドメインモデルを直接 Composable に渡さない。

- 画面ごとに UI 専用のデータモデル **`XxxBindingModel`** を `ui/<screen>/` に定義する
- 変換ロジックは **`XxxBindingModelConverter`**(`object`)に集約する
- ViewModel が UseCase から受け取ったドメインモデルを Converter で BindingModel に変換し、UiState に格納して公開する

既存例: `ui/home/HomeBindingModel.kt` + `HomeBindingModelConverter.kt`

### UseCase 規約

- 単一責任の原則を徹底する: 1 UseCase = 1 ユースケース。複数の関心事を持たせない
- 呼び出しインターフェースは **`operator fun invoke(...)`** 1つのみとする(公開メソッドはこれ1つのみ)
  - 一度だけ値を返す・処理を行う UseCase は **`suspend operator fun invoke(...)`** にする
  - 値の変化を流し続ける UseCase は **`operator fun invoke(...): Flow<T>`** にし、suspend にしない。Flow は collect されるまで動かないため作成に suspend は不要で、suspend にすると ViewModel のプロパティを `stateIn` で初期化できなくなる(例: `GetAllBooksUseCase`)
- 命名は「動詞 + 対象 + UseCase」(例: `UpdateBookUseCase`、`GetHomeStaticsUseCase`)
- 配置は `domain/usecase/`。Repository には interface(`domain/repository/`)経由でのみ依存する

### レイヤー間のルール

- ViewModel は Repository を直接触らない。必ず UseCase を経由する
- Repository はデータ取得/保存の抽象化に限定する。ビジネスロジックを持たせない
- DI は Hilt。ViewModel には `@HiltViewModel`、依存は constructor injection

### Paging(`data/remote/` の PagingSource)

- PagingSource のキーは、API の**取得開始位置(オフセット。Google Books API の `startIndex`)**にする。「ページ番号 × `loadSize`」で開始位置を計算しない
  - Paging 3 は初回だけ `loadSize` が `pageSize × 3`(既定の `initialLoadSize`)になる。ページ番号から計算すると、2ページ目の開始位置が初回の範囲と重なり、同じ項目が重複して届く。重複した id を `LazyColumn` のキーにしていると、`Key was already used` でクラッシュする(#88)
- `nextKey` は「開始位置 + 実際に取得した件数」。取得件数が0なら `null`(終端)
- 境界のテストの期待値は、「31件目から10件取る」のように要件の言葉で書き、実装と同じ式で作らない

## レビュー観点

- ViewModel にビジネスロジックを書きすぎていないか
- 依存方向が UI → Domain → Data になっているか。具象クラスに依存していないか
- 将来的な機能追加・条件分岐の増加で破綻しない構造か

問題がある場合は「問題点・なぜ問題か・改善案」をセットで提示する。
