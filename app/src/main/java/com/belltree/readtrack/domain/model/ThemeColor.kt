package com.belltree.readtrack.domain.model

/**
 * アプリのテーマカラー(アプリバー、グラフに使用)
 */
enum class ThemeColor {
    RED,
    BLUE,
    GREEN;

    companion object {
        /** 未設定・不明な値のときに使うテーマカラー */
        val DEFAULT = BLUE
    }
}
