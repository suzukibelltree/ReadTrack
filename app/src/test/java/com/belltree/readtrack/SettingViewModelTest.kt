package com.belltree.readtrack

import app.cash.turbine.test
import com.belltree.readtrack.data.repository.SettingRepository
import com.belltree.readtrack.domain.model.ThemeColor
import com.belltree.readtrack.ui.setting.SettingViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class SettingViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val savedThemeColor = MutableStateFlow(ThemeColor.GREEN)
    private val settingRepository: SettingRepository = mockk {
        every { notificationEnabled } returns flowOf(false)
        every { themeColor } returns savedThemeColor
        coEvery { setThemeColor(any()) } coAnswers { savedThemeColor.value = firstArg() }
    }

    @Test
    fun `selected theme color starts from the saved value`() = runTest {
        val viewModel = SettingViewModel(settingRepository)

        viewModel.selectedThemeColor.test {
            assertEquals(ThemeColor.DEFAULT, awaitItem())
            assertEquals(ThemeColor.GREEN, awaitItem())
        }
    }

    @Test
    fun `selecting a theme color changes the selection without saving`() = runTest {
        val viewModel = SettingViewModel(settingRepository)

        viewModel.selectedThemeColor.test {
            skipItems(2) // DEFAULT → 保存済みの GREEN
            viewModel.selectThemeColor(ThemeColor.RED)
            assertEquals(ThemeColor.RED, awaitItem())
        }
        coVerify(exactly = 0) { settingRepository.setThemeColor(any()) }
    }

    @Test
    fun `applySettings saves the selected theme color`() = runTest {
        val viewModel = SettingViewModel(settingRepository)

        viewModel.selectedThemeColor.test {
            skipItems(2)
            viewModel.selectThemeColor(ThemeColor.RED)
            assertEquals(ThemeColor.RED, awaitItem())

            viewModel.applySettings()
            advanceUntilIdle()

            coVerify(exactly = 1) { settingRepository.setThemeColor(ThemeColor.RED) }
            assertEquals(ThemeColor.RED, savedThemeColor.value)
            expectNoEvents()
        }
    }

    @Test
    fun `applySettings without a new selection does not save the theme color`() = runTest {
        val viewModel = SettingViewModel(settingRepository)

        viewModel.applySettings()
        advanceUntilIdle()

        coVerify(exactly = 0) { settingRepository.setThemeColor(any()) }
    }

    @Test
    fun `selection made while saving is kept`() = runTest {
        val saveStarted = CompletableDeferred<Unit>()
        val finishSave = CompletableDeferred<Unit>()
        coEvery { settingRepository.setThemeColor(any()) } coAnswers {
            saveStarted.complete(Unit)
            finishSave.await()
            savedThemeColor.value = firstArg()
        }
        val viewModel = SettingViewModel(settingRepository)

        viewModel.selectedThemeColor.test {
            skipItems(2)
            viewModel.selectThemeColor(ThemeColor.RED)
            assertEquals(ThemeColor.RED, awaitItem())

            viewModel.applySettings()
            saveStarted.await()
            // 保存が終わる前に別の色を選ぶ
            viewModel.selectThemeColor(ThemeColor.BLUE)
            assertEquals(ThemeColor.BLUE, awaitItem())

            finishSave.complete(Unit)
            advanceUntilIdle()

            assertEquals(ThemeColor.RED, savedThemeColor.value)
            expectNoEvents() // 選択は BLUE のまま
            assertEquals(ThemeColor.BLUE, viewModel.selectedThemeColor.value)
        }
    }
}
