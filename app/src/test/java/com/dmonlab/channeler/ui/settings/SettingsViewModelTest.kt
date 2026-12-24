package com.dmonlab.channeler.ui.settings

import com.dmonlab.channeler.R
import com.dmonlab.channeler.data.auth.PassAuthState
import com.dmonlab.channeler.data.auth.PassLoginResult
import com.dmonlab.channeler.data.fake.FakeBoardRepository
import com.dmonlab.channeler.data.settings.AppSettings
import com.dmonlab.channeler.data.settings.InMemorySettingsKeyValueStore
import com.dmonlab.channeler.data.settings.CardLayout
import com.dmonlab.channeler.data.settings.NsfwStartupMode
import com.dmonlab.channeler.data.settings.ReplyLayout
import com.dmonlab.channeler.data.settings.SharedPreferencesAppSettingsRepository
import com.dmonlab.channeler.data.settings.StartupScreen
import com.dmonlab.channeler.data.settings.ThemeMode
import com.dmonlab.channeler.data.settings.ThemePalette
import com.dmonlab.channeler.data.settings.ThumbnailAspectMode
import com.dmonlab.channeler.ui.archives.FakeArchiveRepository
import com.dmonlab.channeler.ui.archives.FakeArchiveSyncPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private class FakePassAccountController : PassAccountController {
        private val _authState = MutableStateFlow<PassAuthState>(PassAuthState.SignedOut)
        override val authState: StateFlow<PassAuthState> = _authState
        val loginCalls = mutableListOf<Pair<String, String>>()
        var logoutCalls = 0
        var loginResult: PassLoginResult = PassLoginResult.InvalidCredentials

        override suspend fun login(token: String, pin: String): PassLoginResult {
            loginCalls += token to pin
            val result = loginResult
            if (result is PassLoginResult.Success) {
                _authState.value = PassAuthState.Active(result.expiresAt)
            }
            return result
        }

        override suspend fun logout() {
            logoutCalls++
            _authState.value = PassAuthState.SignedOut
        }
    }

    private class Harness {
        val store = InMemorySettingsKeyValueStore()
        val settingsRepository = SharedPreferencesAppSettingsRepository(store)
        val archivePreferences = FakeArchiveSyncPreferences()
        val archiveRepository = FakeArchiveRepository()
        val boardRepository = FakeBoardRepository()
        val passAccount = FakePassAccountController()
        var archivePreferenceChanges = 0
        val viewModel = SettingsViewModel(
            settingsRepository = settingsRepository,
            archiveSyncPreferences = archivePreferences,
            archiveRepository = archiveRepository,
            boardRepository = boardRepository,
            passAccount = passAccount,
            onArchivePreferencesChanged = { archivePreferenceChanges++ },
        )
    }

    @Test
    fun observesSettingsBoardsAndArchivePreferences() = runTest {
        val harness = Harness()

        val state = harness.viewModel.uiState.value
        assertEquals(AppSettings(), state.settings)
        assertTrue(state.boards.isNotEmpty())
        assertTrue(state.backgroundSyncEnabled)
        assertFalse(state.wifiOnly)
        assertEquals(30, state.syncIntervalMinutes)
        assertEquals(100, state.maxArchivedThreads)
        assertTrue(state.saveAttachmentMedia)
        assertTrue(state.visibleBoardCount > 0)
    }

    @Test
    fun forwardsStartupScreenSelection() = runTest {
        val harness = Harness()
        assertEquals(StartupScreen.PINNED, harness.viewModel.uiState.value.settings.startupScreen)

        harness.viewModel.setStartupScreen(StartupScreen.LAST_PAGE)
        assertEquals(StartupScreen.LAST_PAGE, harness.viewModel.uiState.value.settings.startupScreen)

        harness.viewModel.setStartupScreen(StartupScreen.BOARDS)
        assertEquals(StartupScreen.BOARDS, harness.viewModel.uiState.value.settings.startupScreen)
    }

    @Test
    fun forwardsAppearanceAndMediaSettings() = runTest {
        val harness = Harness()

        harness.viewModel.setThemeMode(ThemeMode.DARK)
        harness.viewModel.setThemePalette(ThemePalette.DYNAMIC)
        harness.viewModel.setUiScale(1.1f)
        harness.viewModel.setCardLayout(CardLayout.LIST)
        harness.viewModel.setReplyLayout(ReplyLayout.FLAT)
        harness.viewModel.setBoardCardLayout("G", CardLayout.GALLERY)
        harness.viewModel.setBoardReplyLayout("g", ReplyLayout.MINIMAL)
        harness.viewModel.setThumbnailAspectMode(ThumbnailAspectMode.FULL_ASPECT)
        harness.viewModel.setFontScale(1.2f)
        harness.viewModel.setAnimationsEnabled(false)
        harness.viewModel.setAnimationSpeed(1.5f)
        harness.viewModel.setVideoMutedByDefault(false)
        harness.viewModel.setHighQualityImagePreviews(true)
        harness.viewModel.setSyncThreadWithMediaViewer(false)

        val settings = harness.viewModel.uiState.value.settings
        assertEquals(ThemeMode.DARK, settings.themeMode)
        assertEquals(ThemePalette.DYNAMIC, settings.themePalette)
        assertEquals(1.1f, settings.uiScale, 0.0001f)
        assertEquals(CardLayout.LIST, settings.cardLayout)
        assertEquals(ReplyLayout.FLAT, settings.replyLayout)
        assertEquals(CardLayout.GALLERY, settings.cardLayoutFor("g"))
        assertEquals(ReplyLayout.MINIMAL, settings.replyLayoutFor("g"))
        assertEquals(ThumbnailAspectMode.FULL_ASPECT, settings.thumbnailAspectMode)
        assertEquals(1.2f, settings.fontSizeScale, 0.0001f)
        assertFalse(settings.animationsEnabled)
        assertEquals(1.5f, settings.animationSpeed, 0.0001f)
        assertFalse(settings.videoMutedByDefault)
        assertTrue(settings.highQualityImagePreviews)
        assertFalse(settings.syncThreadWithMediaViewer)
    }

    @Test
    fun boardVisibilityAndNsfwControlsUpdateSettings() = runTest {
        val harness = Harness()

        harness.viewModel.setShowNsfwToggleOnHome(false)
        harness.viewModel.setShowNsfwBoards(false)
        harness.viewModel.setNsfwStartupMode(NsfwStartupMode.ON)
        harness.viewModel.setBlurNsfwMediaPreviews(false)
        harness.viewModel.setBoardVisible("g", false)

        val settings = harness.viewModel.uiState.value.settings
        assertFalse(settings.showNsfwToggleOnHome)
        assertFalse(settings.showNsfwBoards)
        assertEquals(NsfwStartupMode.ON, settings.nsfwStartupMode)
        assertFalse(settings.blurNsfwMediaPreviews)
        assertEquals(setOf("g"), settings.hiddenBoardCodes)

        harness.viewModel.showAllBoards()
        assertTrue(harness.viewModel.uiState.value.settings.hiddenBoardCodes.isEmpty())
    }

    @Test
    fun boardCategoriesCanBeToggledEditedAndReset() = runTest {
        val harness = Harness()

        harness.viewModel.setBoardCategoriesEnabled(false)
        assertFalse(harness.viewModel.uiState.value.settings.boardCategoriesEnabled)

        harness.viewModel.addBoardCategory("Favorites")
        val added = harness.viewModel.uiState.value.effectiveBoardCategories
        assertTrue(added.any { it.name == "Favorites" })

        harness.viewModel.toggleBoardInCategory("Favorites", "g")
        assertTrue(
            harness.viewModel.uiState.value.effectiveBoardCategories
                .first { it.name == "Favorites" }
                .boardCodes
                .contains("g"),
        )

        harness.viewModel.removeBoardCategory("Favorites")
        assertFalse(
            harness.viewModel.uiState.value.effectiveBoardCategories
                .any { it.name == "Favorites" },
        )

        harness.viewModel.resetBoardCategories()
        assertNull(harness.viewModel.uiState.value.settings.customBoardCategories)
        assertTrue(
            harness.viewModel.uiState.value.effectiveBoardCategories
                .any { it.name == "Creative" },
        )
    }

    @Test
    fun downloadFolderSettingsForwardAndPersist() = runTest {
        val harness = Harness()

        harness.viewModel.setDownloadSubfolder("Channeler")
        harness.viewModel.setDownloadTreeUri("content://tree/42")

        assertEquals("Channeler", harness.store.getString("download_subfolder"))
        assertEquals("content://tree/42", harness.store.getString("download_tree_uri"))
        assertTrue(harness.viewModel.uiState.value.settings.hasCustomDownloadFolder)

        harness.viewModel.setDownloadTreeUri(null)
        assertNull(harness.viewModel.uiState.value.settings.downloadTreeUri)
    }

    @Test
    fun archiveControlsForwardSchedulePruneAndMediaMode() = runTest {
        val harness = Harness()

        harness.viewModel.setBackgroundSyncEnabled(false)
        harness.viewModel.setWifiOnly(true)
        harness.viewModel.setSyncInterval(10)
        harness.viewModel.setSaveAttachmentMedia(false)

        assertEquals(3, harness.archivePreferenceChanges)
        assertFalse(harness.archivePreferences.backgroundSyncEnabled.value)
        assertTrue(harness.archivePreferences.wifiOnly.value)
        assertEquals(15, harness.archivePreferences.syncIntervalMinutes.value)
        assertFalse(harness.archivePreferences.saveAttachmentMedia.value)

        harness.archiveRepository.pruneRemoved = 2
        harness.viewModel.setMaxArchivedThreads(50)
        assertEquals(4, harness.archivePreferenceChanges)
        assertEquals(50, harness.archivePreferences.maxArchivedThreads.value)
        assertEquals(listOf(50), harness.archiveRepository.pruneLimitCalls)
        val message = harness.viewModel.uiState.value.message
        assertEquals(R.string.settings_archive_pruned, message?.messageRes)
        assertEquals(listOf(2), message?.formatArgs)

        harness.viewModel.onMessageShown()
        assertNull(harness.viewModel.uiState.value.message)
    }

    @Test
    fun pruneWithoutLimitShowsNothingToPrune() = runTest {
        val harness = Harness()
        harness.archivePreferences.setMaxArchivedThreads(0)

        harness.viewModel.pruneArchivedThreads()

        assertEquals(
            R.string.settings_archive_no_prune,
            harness.viewModel.uiState.value.message?.messageRes,
        )
        assertTrue(harness.archiveRepository.pruneLimitCalls.isEmpty())
    }

    @Test
    fun passSignInSurfacesValidationAndServerErrors() = runTest {
        val harness = Harness()

        harness.viewModel.signInPass("", "")
        assertEquals(
            R.string.settings_pass_error_missing,
            harness.viewModel.uiState.value.passError?.messageRes,
        )
        assertTrue(harness.passAccount.loginCalls.isEmpty())

        harness.passAccount.loginResult = PassLoginResult.InvalidCredentials
        harness.viewModel.signInPass(" token ", "1234")
        assertEquals(listOf("token" to "1234"), harness.passAccount.loginCalls)
        assertEquals(
            R.string.settings_pass_error_invalid,
            harness.viewModel.uiState.value.passError?.messageRes,
        )
        assertFalse(harness.viewModel.uiState.value.isPassBusy)

        harness.passAccount.loginResult = PassLoginResult.RateLimited(retryAfterSeconds = 42L)
        harness.viewModel.signInPass("token", "1234")
        val rateLimited = harness.viewModel.uiState.value.passError
        assertEquals(R.string.settings_pass_error_rate_limited_seconds, rateLimited?.messageRes)
        assertEquals(listOf(42L), rateLimited?.formatArgs)

        harness.passAccount.loginResult = PassLoginResult.NetworkError("offline")
        harness.viewModel.signInPass("token", "1234")
        val networkError = harness.viewModel.uiState.value.passError
        assertEquals(R.string.settings_pass_error_network, networkError?.messageRes)
        assertEquals(listOf("offline"), networkError?.formatArgs)
    }

    @Test
    fun passSignInAndSignOutUpdateObservedSessionState() = runTest {
        val harness = Harness()
        val expiresAt = 1_800_000_000_000L
        harness.passAccount.loginResult = PassLoginResult.Success(
            cookieHeader = "pass_id=secret",
            expiresAt = expiresAt,
        )

        harness.viewModel.signInPass("token", "1234")

        assertTrue(harness.viewModel.uiState.value.passAuthState is PassAuthState.Active)
        assertEquals(
            expiresAt,
            (harness.viewModel.uiState.value.passAuthState as PassAuthState.Active).expiresAt,
        )
        assertNull(harness.viewModel.uiState.value.passError)
        assertFalse(harness.viewModel.uiState.value.isPassBusy)

        harness.viewModel.signOutPass()

        assertEquals(1, harness.passAccount.logoutCalls)
        assertEquals(PassAuthState.SignedOut, harness.viewModel.uiState.value.passAuthState)
        assertFalse(harness.viewModel.uiState.value.isPassBusy)
    }
}
