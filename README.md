# ReadTrack

[![Android CI](https://github.com/suzukibelltree/ReadTrack/actions/workflows/android-ci.yml/badge.svg)](https://github.com/suzukibelltree/ReadTrack/actions/workflows/android-ci.yml)
[![Android Test](https://github.com/suzukibelltree/ReadTrack/actions/workflows/android-test.yml/badge.svg)](https://github.com/suzukibelltree/ReadTrack/actions/workflows/android-test.yml)
![Kotlin](https://img.shields.io/badge/Kotlin-2.0.0-7F52FF?logo=kotlin&logoColor=white)
![minSdk](https://img.shields.io/badge/minSdk-26-brightgreen)

Version: 1.0.27

Last updated: 2026-11-03

## 目次

- [概要](#概要)
- [デモ](#デモ)
- [機能、画面の説明](#機能画面の説明)
- [アーキテクチャ図](#アーキテクチャ図)
- [技術スタック](#技術スタック)
- [設計方針](#設計方針)
- [CI/CD](#cicd)
- [テスト](#テスト)
- [Claude Code ハーネス](#claude-code-ハーネス)
- [ポイント](#ポイント)
- [パフォーマンス改善](#パフォーマンス改善)
- [今後の改良点](#今後の改良点)
- [リンク](#リンク)

## 概要

ReadTrackは読書の記録を管理するためのアプリです。
読みたい本や気になっている本探しから、積読または読み始めたが途中で止まっている本などの把握、感想の記入まで、読書の流れを一元管理できるようにしたいと考え、このアプリケーションを制作しました。  
ユーザーはタイトルまたは書籍背面にあるバーコードを用いて書籍を検索し、気になっている本、購入した本などを登録します。  
なお、登録された本は初めは「未読」状態となっています。  
登録された本はそれぞれ状態を「読書中」「読了」に変更したり、読了ページ数を記録したり、感想を記入したりすることができます。  
また、登録された本は3つの状態ごとに分けて表示されるため、買ってみたがまだ読み始めていない本や読み始めたが途中でやめてしまった本などをいつでも確認することができます。  
また、ホーム画面では最後に更新した本と新しく登録された本を表示しており、現在読み進めていると思われる本や新しく購入したと思われる本にはすぐにアクセスすることができます。  
それに加え、ホーム画面では月別の読み進めたページ数をグラフとして表示しており、最近の読書の頻度を可視化しています。

## デモ

<video src="https://github.com/user-attachments/assets/ba53c7dc-af3d-48ee-9e7a-0d5e5a72a9cb" controls width="600"></video>

## 機能、画面の説明


| 画像                                                                                                     | 機能・説明 |
| -------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| ![ホーム画面](https://github.com/user-attachments/assets/d5d29927-4393-46b8-9042-7717ff19ae85)           | ホーム画面では、最後に更新した書籍と新しく登録された書籍を参照したり、最近の読書記録をグラフでチェックしたりすることができます。ログイン日数に応じたメッセージ(連続ログイン・久しぶりのログイン)も表示されます。                                                                                                                                                                                                                                                                                                                                                                                   |
| ![ライブラリ画面](https://github.com/user-attachments/assets/6457bb1d-420f-497a-9cd1-22e226e26c46)       | ライブラリ画面では、登録した書籍の一覧を表示しています。それぞれの本は読書状態(未読、読書中、読了)で分けられています。それぞれの書籍について、最後に情報を更新した日付(表示切替時は登録日)と、読み進めたページの割合(ページ数が設定されている本のみ)が表示されます。                                                                                                                                                                                                                                                                                         |
| ![書籍登録方法選択画面](https://github.com/user-attachments/assets/f75c2f6b-2927-471e-b7b9-70b1cfe65c8c) | FABをクリックすると遷移します。書籍の登録方法を選択する画面で、タイトルによる検索と書籍背面のバーコードを読み込んでの検索、書籍情報を手動で入力しての登録から選択することができます。                                                                                                                                                                                                                                                                                                                  |
| ![書籍検索画面](https://github.com/user-attachments/assets/de7f6858-c132-49a1-9922-64e3556756db)         | 書籍登録方法選択画面で「タイトルを検索して登録」をクリックすると遷移します。書籍をタイトルから検索する画面です。ボタンをクリックするとそのワードをタイトルに含む書籍をGoogle books APIを用いて検索し、一覧を表示します。                                                                                                                                                                                                                                                                               |
| ![書籍情報手動入力画面](https://github.com/user-attachments/assets/388cf9e3-b449-4b72-9251-08d4921dda24) | 書籍登録方法選択画面で「書籍情報を手動で入力」をクリックすると遷移します。書籍情報を手動で入力して登録する画面です。登録したい書籍の情報をGoogle Books APIが持っていなかった時などはこちらで登録を行うことをお勧めします。書籍のタイトルは入力必須、書籍のページ数については入力推奨となっています。                                                                                                                                                                                                   |
| ![書籍情報詳細画面](https://github.com/user-attachments/assets/ba8b90a0-523d-45c2-a2e7-58472f9a581b)     | 書籍検索画面で表示された書籍情報のカードをクリックすると遷移します。この画面ではその書籍の出版日、出版社、著者、あらすじ、ページ数などの書籍に関する情報を確認することができます。「ライブラリに追加」ボタンをクリックするとライブラリにその書籍の情報が保存され、その本の読書状態を管理できるようになります。なお、すでにライブラリに追加してある本の場合は「ライブラリに追加」ボタンは表示されず、代わりに「ライブラリで確認」ボタンが表示され、クリックするとその本の書籍情報編集画面に遷移します。 |
| ![書籍情報編集画面](https://github.com/user-attachments/assets/52ee6827-e1be-44fc-b1a3-8c29a24a670b)     | ライブラリに登録した書籍をクリックすると遷移します。読書状態の変更、読了ページ数の変更、メモの記入などを行うことができます。また、それぞれの書籍について、過去の読了ページ数の更新履歴を確認できます。「変更を保存」ボタンを押すと変更した情報でローカルのデータベースが更新され、「ライブラリから削除する」ボタンをクリックするとライブラリからその書籍の情報が削除されます。                                                                                                                         |
| ![設定画面](https://github.com/user-attachments/assets/7787e106-cc67-454e-87d9-67d307e54987)             | 設定画面では、アプリのテーマカラーの設定、通知(1週間更新がない場合のリマインド)の有効/無効の切り替え、アプリの使い方の参照を行うことができます。変更は「この設定を保存する」ボタンで保存されます。ユーザー情報はDataStoreによってローカルに保存され、アプリを再び開いたときにも反映されます。                                                                                                                                                                                                                                                                                                                        |


## アーキテクチャ図
<img width="1441" height="651" alt="readtrack_architecture" src="https://github.com/user-attachments/assets/3e34be5d-bad7-4ef6-aa40-4e63fba22d76" />


## 技術スタック

- 言語: Kotlin
- UI: Jetpack Compose
- データベース: Room
- 設定情報の保存: DataStore
- ネットワーク通信: Retrofit
- 画像読み込み: Coil
- 画面遷移: Navigation Compose(kotlin serializationによるtype-safe routes)
- ウィジェット: Glance
- 依存関係注入: Hilt
- バーコード読み込み：ML Kit, CameraX
- グラフ表示: Vico
- 通知： WorkManager
- CI/CD: GitHub Actions
- その他: Google Books API

## 設計方針
- UIとロジックの責務を分離するためMVVMを採用
- State管理を明確にするためUiStateを定義
- RepositoryパターンでLocal/Remoteを抽象化
- Flowを用いてDB変更をリアクティブにUIへ反映
- テスト容易性を意識してHiltで依存関係を注入

## CI/CD
GitHub Actionsを利用して以下を自動化しています。

- PR作成時
  - Unit Test実行
  - Buildチェック
  - Linterによるコード品質チェック

- mainブランチpush時
  - APKビルド
  - Google Play Consoleへのリリース更新申請

## テスト

- CIではPR作成時に`./gradlew test`でユニットテストを自動実行しています。VRT（Roborazzi）は`./gradlew :app:verifyRoborazziDebug --tests "com.belltree.readtrack.screenshot.*"`で検証できます。

## Claude Code ハーネス

Claude Code に、Issue 番号や一行の指示から draft PR までを人の確認なしで進めさせる仕組み(ハーネス)を `.claude/` に整備しています。

- `/implement-task`: 要件の読み取り → 計画 → 実装 → 検証(ビルド・Lint・ユニットテスト・VRT) → 別の Claude による self-review → draft PR
- 規約は `.claude/rules/` に置き、該当するファイルを触ったときに自動で読み込む
- 取り返しのつかない git 操作や秘密情報の混入は、hook(`.claude/hooks/guard-git-safety.py`)で実行前に止める
- 過去の PR をやり直させる評価モードで、出来を確かめながら改善している

構成と設計の理由は [ハーネスの解説ページ](https://claude.ai/artifact/DfeBndnQe4SpzShvaGMsDq) にまとめています。

## ポイント

- 書影の表示に利用するライブラリとしてはシンプルかつキャッシュ保存の可能なCoilを選択した。
- 読書記録のグラフ表示にはjetpack composeに対応したVicoを選択した。
- APIから取得した情報やアプリ内で変更できる情報を持ったBookDataクラスのインスタンスをRoomのローカルデータベースに保存することでこれらの情報を管理できるようにした。
- 書籍の検索画面では取得した本の情報についてLazyColumnで表示し、それぞれの本についてユーザーにタイトルや著者の情報が確認できるようにした。また、検索結果として帰ってくるデータのサイズが大きくなることも想定し、Paging3によるページングを導入した。
- ライブラリ画面では詳細な情報を表示するよりも直感的な見やすさが重要であると考え、書影と読書の進捗状況を表すバーをLazyVerticalGridで表示するような設計とした。また、それぞれの書籍についてどれだけ放置しているかをすぐに把握できるように書影の下に最終更新日を表示するようにした。
- 書籍の情報(読了ページ数)を最後に更新してから1週間が経過したら通知を送るようにすることでユーザーの読書習慣定着を促すようにした。通知は設定画面でオフにできる。
- 読了時にはX(旧Twitter)へ読了報告を投稿できるようにした。
- Glanceによるホーム画面ウィジェットを用意し、最後に更新した本の詳細画面へすぐにアクセスできるようにした。
- ユーザーが初めてアプリを起動したかどうかをDatastoreを用いて判断し、初回起動であった場合は設定画面で見られるアプリの使い方に関するダイアログを起動時に表示することで初めてアプリを使う人でもアプリの仕組みが理解しやすいようにした。

## パフォーマンス改善

アプリ起動時間の短縮に取り組みました。詳細は [Qiita記事](https://qiita.com/suzukibelltree/items/53880453c0900fbee200) にまとめています。

- MacroBenchmarkで計測したところ、`Application.onCreate()` 実行前にWorkManagerのContentProvider自動初期化(Roomデータベース構築)が約50ms消費していることをProfilerで特定
- AndroidManifest.xmlから `WorkManagerInitializer` を削除し、`Configuration.Provider` を実装してWorkManagerを初回利用時にバックグラウンドスレッドで遅延初期化するよう変更
- 結果、冷起動が722.6ms→603.9ms(約16.4%高速化)、通常起動が657.9ms→555.5ms(約15.6%高速化)を達成

## 今後の改良点

- 本の感想を他のユーザーと共有できる機能の実装
- 本のタグ付け機能の実装

## リンク

[![Google Playで手に入れよう](https://play.google.com/intl/en_us/badges/static/images/badges/ja_badge_web_generic.png)](https://play.google.com/store/apps/details?id=com.belltree.readtrack)
