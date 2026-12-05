package com.belltree.readtrack.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemColors
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.belltree.readtrack.R
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Composable
fun BottomBar(
    navController: NavHostController,
    containerColor: Color
) {
    val items = listOf(
        BottomNavItem(Route.Home, Icons.Default.Home, stringResource(R.string.bottomBar_home)),
        BottomNavItem(Route.Library, Icons.Default.MenuBook, stringResource(R.string.bottomBar_library)),
        BottomNavItem(Route.Setting, Icons.Default.Settings, stringResource(R.string.bottomBar_setting))
    )
    val currentBackStackEntry = navController.currentBackStackEntryAsState().value
    val currentRouteString = currentBackStackEntry?.destination?.route
    val itemColors = bottomBarItemColors(containerColor)
    NavigationBar(
        containerColor = containerColor
    ) {

        items.forEach { item ->
            val itemRouteString = item.route::class.qualifiedName
            val selected = currentRouteString == itemRouteString
            NavigationBarItem(
                selected = selected,
                onClick = {
                    if (currentRouteString != itemRouteString) {
                        navController.navigate(item.route) {
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                },
                icon = {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.label
                    )
                },
                label = {
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelSmall,
                        // 色だけに頼らず、太さでも選択中であることを示す
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                    )
                },
                alwaysShowLabel = true,
                colors = itemColors
            )
        }
    }
}

/**
 * ボトムバーの項目の色。バーの色はテーマカラー(明るい色/暗い色)で変わるため、バーの明るさから決める
 *
 * - 明るいバー: 黒の文字。選択中でない項目は少し薄くし、選択中はアイコンの後ろに白いインジケーターを置く
 * - 暗いバー: 白の文字。DarkRed は白文字でもコントラスト比が 5:1 程度しかなく、薄くすると読みにくくなるため
 *   選択中でない項目も薄くしない。選択中はアイコンを白いインジケーターの中でバーの色に抜いて示す
 */
@Composable
private fun bottomBarItemColors(containerColor: Color): NavigationBarItemColors {
    // 黒と白のうち、バーの色とのコントラスト比が高くなる方を使う境目(相対輝度 ≒ 0.18)
    val isLightBar = containerColor.luminance() > 0.179f
    return if (isLightBar) {
        NavigationBarItemDefaults.colors(
            selectedIconColor = Color.Black,
            selectedTextColor = Color.Black,
            indicatorColor = Color.White.copy(alpha = 0.7f),
            unselectedIconColor = Color.Black.copy(alpha = 0.7f),
            unselectedTextColor = Color.Black.copy(alpha = 0.7f)
        )
    } else {
        NavigationBarItemDefaults.colors(
            selectedIconColor = containerColor,
            selectedTextColor = Color.White,
            indicatorColor = Color.White,
            unselectedIconColor = Color.White,
            unselectedTextColor = Color.White
        )
    }
}

data class BottomNavItem(
    val route: Route,
    val icon: ImageVector,
    val label: String
)

fun NavHostController.navigate(route: Route) {
    val routeString = Json.encodeToString(route)
    this.navigate(routeString)
}
