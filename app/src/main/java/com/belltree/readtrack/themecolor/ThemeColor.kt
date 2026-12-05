package com.belltree.readtrack.themecolor

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import com.belltree.readtrack.R
import com.belltree.readtrack.domain.model.ThemeColor
import com.belltree.readtrack.ui.theme.DarkBlue
import com.belltree.readtrack.ui.theme.DarkGreen
import com.belltree.readtrack.ui.theme.DarkRed
import com.belltree.readtrack.ui.theme.LightBlue
import com.belltree.readtrack.ui.theme.LightGreen
import com.belltree.readtrack.ui.theme.LightRed


// テーマカラー(アプリバー、グラフに使用)を返す関数
fun getPrimaryColor(isDark: Boolean, theme: ThemeColor): Color {
    return if (isDark) {
        when (theme) {
            ThemeColor.RED -> DarkRed
            ThemeColor.BLUE -> DarkBlue
            ThemeColor.GREEN -> DarkGreen
        }
    } else {
        when (theme) {
            ThemeColor.RED -> LightRed
            ThemeColor.BLUE -> LightBlue
            ThemeColor.GREEN -> LightGreen
        }
    }
}

// 設定画面に表示するテーマカラーの名前
@get:StringRes
val ThemeColor.labelResId: Int
    get() = when (this) {
        ThemeColor.RED -> R.string.setting_theme_color_red
        ThemeColor.BLUE -> R.string.setting_theme_color_blue
        ThemeColor.GREEN -> R.string.setting_theme_color_green
    }
