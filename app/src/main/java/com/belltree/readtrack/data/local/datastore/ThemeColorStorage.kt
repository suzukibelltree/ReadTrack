package com.belltree.readtrack.data.local.datastore

import android.content.Context
import com.belltree.readtrack.domain.model.ThemeColor
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private const val THEME_COLOR_KEY = "theme_color"

/**
 * 保存されたテーマカラーを監視する。未設定・不明な値は [ThemeColor.DEFAULT] になる
 */
fun getThemeColor(context: Context): Flow<ThemeColor> =
    getValue(context, THEME_COLOR_KEY).map(::parseThemeColor)

suspend fun saveThemeColor(context: Context, themeColor: ThemeColor) {
    saveValue(context, THEME_COLOR_KEY, themeColor.toStoredValue())
}

/**
 * DataStore の文字列をテーマカラーに変換する。
 * 以前は画面の表示名(赤/青/緑、Red/Blue/Green)をそのまま保存していたため、それらも受け付ける
 */
internal fun parseThemeColor(value: String): ThemeColor = when (value) {
    "red", "赤", "Red" -> ThemeColor.RED
    "blue", "青", "Blue" -> ThemeColor.BLUE
    "green", "緑", "Green" -> ThemeColor.GREEN
    else -> ThemeColor.DEFAULT
}

internal fun ThemeColor.toStoredValue(): String = when (this) {
    ThemeColor.RED -> "red"
    ThemeColor.BLUE -> "blue"
    ThemeColor.GREEN -> "green"
}
