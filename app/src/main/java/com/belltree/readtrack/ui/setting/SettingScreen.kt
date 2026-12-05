package com.belltree.readtrack.ui.setting

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.work.WorkManager
import com.belltree.readtrack.R
import com.belltree.readtrack.core.notification.scheduleBookUpdateCheck
import com.belltree.readtrack.domain.model.ThemeColor
import com.belltree.readtrack.themecolor.labelResId
import com.belltree.readtrack.ui.components.expandToggle

@Composable
fun SettingScreen(
    navController: NavController,
    viewmodel: SettingViewModel = hiltViewModel()
) {
    var showExplainDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val enableNotifications by viewmodel.enableNotification.collectAsStateWithLifecycle()
    val selectedThemeColor by viewmodel.selectedThemeColor.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) {
        viewmodel.scheduleEvent.collect { shouldEnable ->
            if (shouldEnable) {
                scheduleBookUpdateCheck(context)
            } else {
                WorkManager.getInstance(context)
                    .cancelUniqueWork("book_update_check")
            }
        }
    }
    Column(
        modifier = Modifier.Companion.fillMaxSize(),
        horizontalAlignment = Alignment.Companion.CenterHorizontally,
    ) {
        Column {
            var themeMenuExpand by remember { mutableStateOf(false) }
            Text(
                text = stringResource(R.string.setting_theme_color),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.Companion
                    .fillMaxWidth()
                    .expandToggle(
                        expanded = themeMenuExpand,
                        onToggle = { themeMenuExpand = !themeMenuExpand },
                    )
                    .padding(16.dp)
            )
            AnimatedVisibility(themeMenuExpand) {
                Row(
                    modifier = Modifier.Companion
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.Companion.CenterVertically
                ) {
                    ThemeColor.entries.forEach { themeColor ->
                        Row(
                            Modifier.Companion
                                .selectable(
                                    selected = (themeColor == selectedThemeColor),
                                    onClick = { viewmodel.selectThemeColor(themeColor) },
                                    role = Role.Companion.RadioButton
                                )
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.Companion.CenterVertically
                        ) {
                            RadioButton(
                                selected = (themeColor == selectedThemeColor),
                                onClick = null
                            )
                            Text(
                                text = stringResource(themeColor.labelResId),
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.Companion.padding(start = 16.dp)
                            )
                        }
                    }

                }
            }
        }
        HorizontalDivider()
        Text(
            text = stringResource(id = R.string.setting_how_to_use),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.Companion
                .fillMaxWidth()
                .clickable(role = Role.Button) {
                    showExplainDialog = true
                }
                .padding(16.dp)
        )
        HorizontalDivider()
        Column {
            var notificationMenuExpand by remember { mutableStateOf(false) }
            Text(
                text = stringResource(R.string.setting_notification),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.Companion
                    .fillMaxWidth()
                    .expandToggle(
                        expanded = notificationMenuExpand,
                        onToggle = { notificationMenuExpand = !notificationMenuExpand },
                    )
                    .padding(16.dp)
            )
            AnimatedVisibility(notificationMenuExpand) {
                Row {
                    Text(
                        text = stringResource(R.string.setting_notification_enable),
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.Companion
                            .weight(1f)
                            .padding(16.dp)
                    )
                    Switch(
                        checked = enableNotifications,
                        onCheckedChange = {
                            viewmodel.setNotificationEnabled(it)
                        },
                        modifier = Modifier.Companion.padding(end = 16.dp)
                    )
                }
            }
        }
        HorizontalDivider()
        Spacer(modifier = Modifier.Companion.weight(1f))
        Button(
            onClick = {
                viewmodel.applySettings()
                Toast.makeText(context, R.string.setting_save_complete, Toast.LENGTH_SHORT).show()
            }
        ) {
            Text(text = stringResource(id = R.string.setting_save))
        }
        Spacer(modifier = Modifier.Companion.weight(1f))
    }
    if (showExplainDialog) {
        HowToUseDialog { showExplainDialog = false }
    }
}
