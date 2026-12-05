package com.belltree.readtrack.ui.setting

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.belltree.readtrack.data.repository.SettingRepository
import com.belltree.readtrack.domain.model.ThemeColor
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingViewModel @Inject constructor(
    private val settingRepository: SettingRepository
) : ViewModel() {

    val enableNotification = settingRepository.notificationEnabled.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(),
        false
    )

    // 画面で選んだが、まだ保存していないテーマカラー
    private val pendingThemeColor = MutableStateFlow<ThemeColor?>(null)

    /** ラジオボタンで選択中のテーマカラー。未保存の選択がなければ保存済みの値 */
    val selectedThemeColor: StateFlow<ThemeColor> = combine(
        settingRepository.themeColor,
        pendingThemeColor
    ) { saved, pending -> pending ?: saved }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            ThemeColor.DEFAULT
        )

    private val _scheduleEvent = MutableSharedFlow<Boolean>()
    val scheduleEvent: SharedFlow<Boolean> = _scheduleEvent

    fun setNotificationEnabled(enable: Boolean) {
        viewModelScope.launch {
            settingRepository.setNotificationEnabled(enable)
            _scheduleEvent.emit(enable)
        }
    }

    fun selectThemeColor(themeColor: ThemeColor) {
        pendingThemeColor.value = themeColor
    }

    fun applySettings() {
        viewModelScope.launch {
            val pending = pendingThemeColor.value
            if (pending != null) {
                settingRepository.setThemeColor(pending)
                // 保存中に別の色が選ばれていたら、その選択は残す
                pendingThemeColor.compareAndSet(pending, null)
            }
            _scheduleEvent.emit(enableNotification.value)
        }
    }
}
