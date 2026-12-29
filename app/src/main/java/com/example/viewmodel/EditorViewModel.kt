package com.example.viewmodel

import android.app.Application
import android.content.Context
import android.net.Uri
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiBackgroundNotice
import com.example.data.AppPage
import com.example.data.AppReleaseInfo
import com.example.data.AppUpdateInstallPhase
import com.example.data.AppUpdateManager
import com.example.data.AppUpdateState
import com.example.data.ChatAttachment
import com.example.data.ChatMessage
import com.example.data.ChatRole
import com.example.data.ClipKeyframe
import com.example.data.GeminiByokClient
import com.example.data.GeminiConnectionStatus
import com.example.data.GlobalAiConfig
import com.example.data.LaneMeta
import com.example.data.LocalMediaHelper
import com.example.data.ProjectAiOverride
import com.example.data.ProjectMediaItem
import com.example.data.ProjectSort
import com.example.data.ScriptNote
import com.example.data.StudioRuntime
import com.example.data.TimelineClip
import com.example.data.TrackType
import com.example.data.VideoProject
import com.example.data.WebAndMediaTools
import com.example.ui.screens.interpolateClipKeyframes
import java.io.File
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONArray
import java.util.UUID
import kotlin.math.abs
import kotlin.math.roundToLong

class EditorViewModel(application: Application) : AndroidViewModel(application) {
    init {
        StudioRuntime.ensureInitialized(application)
    }

    val isOnline: StateFlow<Boolean> = StudioRuntime.networkMonitor.isOnline

    val projects: StateFlow<List<VideoProject>> = StudioRuntime.projects
    val folders: StateFlow<List<String>> = StudioRuntime.folders
    val isLightTheme: StateFlow<Boolean> = StudioRuntime.isLightTheme
    val filterFolder: StateFlow<String> = StudioRuntime.filterFolder
    val sortMode: StateFlow<ProjectSort> = StudioRuntime.sortMode

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _isSearchOpen = MutableStateFlow(false)
    val isSearchOpen: StateFlow<Boolean> = _isSearchOpen.asStateFlow()

    private val _recentExpanded = MutableStateFlow(false)
    val recentExpanded: StateFlow<Boolean> = _recentExpanded.asStateFlow()

    private val _activePage = MutableStateFlow(AppPage.HOME)
    val activePage: StateFlow<AppPage> = _activePage.asStateFlow()

    val globalAiConfig: StateFlow<GlobalAiConfig> = StudioRuntime.globalAiConfig
    val generatingProjectIds: StateFlow<Set<String>> = StudioRuntime.generatingProjectIds
    val projectAiStatus: StateFlow<Map<String, String>> = StudioRuntime.projectAiStatus
    val aiNotices: StateFlow<List<AiBackgroundNotice>> = StudioRuntime.aiNotices
    val openProjectEvent: StateFlow<String?> = StudioRuntime.openProjectEvent

    private val _geminiStatus = MutableStateFlow<GeminiConnectionStatus>(GeminiConnectionStatus.Idle)
    val geminiStatus: StateFlow<GeminiConnectionStatus> = _geminiStatus.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _currentProject = MutableStateFlow(
        StudioRuntime.projects.value.firstOrNull { !it.trashed } ?: emptyFallbackProject(),
    )
    val currentProject: StateFlow<VideoProject> = _currentProject.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _playheadPositionMs = MutableStateFlow(0L)
    val playheadPositionMs: StateFlow<Long> = _playheadPositionMs.asStateFlow()

    private val _selectedClipId = MutableStateFlow<String?>(null)
    val selectedClipId: StateFlow<String?> = _selectedClipId.asStateFlow()

    private val _activeLane = MutableStateFlow(TrackType.VIDEO)
    val activeLane: StateFlow<TrackType> = _activeLane.asStateFlow()

    private val _activeLaneId = MutableStateFlow("V1")
    val activeLaneId: StateFlow<String> = _activeLaneId.asStateFlow()

    private val _uploadTargetTrack = MutableStateFlow("V1")
    val uploadTargetTrack: StateFlow<String> = _uploadTargetTrack.asStateFlow()

    private val _zoomPercent = MutableStateFlow(100)
    val zoomPercent: StateFlow<Int> = _zoomPercent.asStateFlow()

    private val _safeAreaEnabled = MutableStateFlow(false)
    val safeAreaEnabled: StateFlow<Boolean> = _safeAreaEnabled.asStateFlow()

    private val _snapEnabled = MutableStateFlow(true)
    val snapEnabled: StateFlow<Boolean> = _snapEnabled.asStateFlow()

    private val _magneticEnabled = MutableStateFlow(false)
    val magneticEnabled: StateFlow<Boolean> = _magneticEnabled.asStateFlow()

    private val _linkageEnabled = MutableStateFlow(true)
    val linkageEnabled: StateFlow<Boolean> = _linkageEnabled.asStateFlow()

    private val _clipboardClip = MutableStateFlow<TimelineClip?>(null)
    val clipboardClip: StateFlow<TimelineClip?> = _clipboardClip.asStateFlow()

    // Preview quality: 0 = Full, 1 = Half, 2 = Quarter (Concat-inspired monitor tier)
    private val _previewQuality = MutableStateFlow(0)
    val previewQuality: StateFlow<Int> = _previewQuality.asStateFlow()

    // Source preview mode: shows a media library item directly on the monitor before adding
    private val _previewSource = MutableStateFlow<ProjectMediaItem?>(null)
    val previewSource: StateFlow<ProjectMediaItem?> = _previewSource.asStateFlow()

    private val _previewLibraryItem = MutableStateFlow<ProjectMediaItem?>(null)
    val previewLibraryItem: StateFlow<ProjectMediaItem?> = _previewLibraryItem.asStateFlow()

    private val _isChatGenerating = MutableStateFlow(false)
    val isChatGenerating: StateFlow<Boolean> = _isChatGenerating.asStateFlow()

    private val _isGeneratingCaptions = MutableStateFlow(false)
    val isGeneratingCaptions: StateFlow<Boolean> = _isGeneratingCaptions.asStateFlow()

    private val _openExportRequested = MutableStateFlow(false)
    val openExportRequested: StateFlow<Boolean> = _openExportRequested.asStateFlow()

    fun requestOpenExport() {
        _openExportRequested.value = true
    }

    fun clearOpenExportRequest() {
        _openExportRequested.value = false
    }

    private data class EditorSnapshot(
        val clips: List<TimelineClip>,
        val extraVideoTracks: List<String>,
        val laneMeta: Map<String, LaneMeta>,
        val selectedClipId: String?,
    )

    private val undoStack = mutableListOf<EditorSnapshot>()
    private val redoStack = mutableListOf<EditorSnapshot>()
    private val _canUndo = MutableStateFlow(false)
    val canUndo: StateFlow<Boolean> = _canUndo.asStateFlow()
    private val _canRedo = MutableStateFlow(false)
    val canRedo: StateFlow<Boolean> = _canRedo.asStateFlow()

    private val _updateState = MutableStateFlow(AppUpdateManager.loadInitialState(application))
    val updateState: StateFlow<AppUpdateState> = _updateState.asStateFlow()

    private var statusJob: Job? = null
    private var playJob: Job? = null
    private var updateJob: Job? = null
    private var apkDownloadJob: Job? = null

    init {
        StudioRuntime.activeEditorProjectId.value = _currentProject.value.id

        viewModelScope.launch {
            AppUpdateManager.installEvents.collect { evt ->
                when (evt) {
                    is com.example.data.AppInstallEvent.PendingUserAction -> {
                        _updateState.update {
                            it.copy(
                                installPhase = AppUpdateInstallPhase.INSTALLING,
                                installStatusMessage = evt.statusMessage,
                                installError = null,
                            )
                        }
                    }
                    is com.example.data.AppInstallEvent.Success -> {
                        _updateState.update {
                            it.copy(
                                installPhase = AppUpdateInstallPhase.INSTALLED,
                                installStatusMessage = evt.statusMessage,
                                hasUpdate = false,
                                installError = null,
                            )
                        }
                        showToast("Update installed!")
                    }
                    is com.example.data.AppInstallEvent.Failure -> {
                        _updateState.update {
                            it.copy(
                                installPhase = AppUpdateInstallPhase.FAILED,
                                signatureMismatch = it.signatureMismatch || evt.isSignatureConflict,
                                installError = evt.message,
                                installStatusMessage = "",
                            )
                        }
                        showToast(if (evt.isSignatureConflict) "Signature mismatch — uninstall old copy once" else evt.message)
                    }
                }
            }
        }

        viewModelScope.launch {
            StudioRuntime.projects.collect { list ->
                val curId = _currentProject.value.id
                val match = list.firstOrNull { it.id == curId }
                if (match != null && match != _currentProject.value) {
                    _currentProject.value = match
                }
            }
        }
        viewModelScope.launch {
            combine(StudioRuntime.generatingProjectIds, _currentProject) { ids, cur ->
                cur.id in ids
            }.collect { active ->
                _isChatGenerating.value = active
            }
        }
        viewModelScope.launch {
            _selectedClipId.collect { id ->
                StudioRuntime.selectedClipIdHint.value = id
            }
        }
        viewModelScope.launch {
            _playheadPositionMs.collect { ms ->
                StudioRuntime.playheadMsHint.value = ms
            }
        }
        viewModelScope.launch {
            StudioRuntime.openExportProjectEvent.collect { targetId ->
                if (targetId != null && targetId == _currentProject.value.id) {
                    _openExportRequested.value = true
                    StudioRuntime.clearExportProjectEvent()
                }
            }
        }

        val initAi = StudioRuntime.globalAiConfig.value
        if (StudioRuntime.networkMonitor.checkCurrentlyOnline()) {
            checkGeminiStatus(
                apiKey = initAi.apiKey,
                modelId = initAi.model,
            )
            if (_updateState.value.autoCheckEnabled) {
                checkForUpdates(manual = false)
            }
        } else {
            _geminiStatus.value = GeminiConnectionStatus.Error("Offline mode — local projects & editing remain available.")
        }
    }

    fun checkForUpdates(manual: Boolean) {
        if (!StudioRuntime.networkMonitor.checkCurrentlyOnline()) {
            if (manual) {
                _updateState.update { it.copy(isChecking = false, errorMessage = "Offline — connect to internet to check GitHub releases.") }
                showToast("Offline — cannot check updates right now")
            }
            return
        }
        updateJob?.cancel()
        updateJob = viewModelScope.launch {
            _updateState.update { it.copy(isChecking = true, errorMessage = null) }
            val result = AppUpdateManager.checkLatestRelease(
                context = getApplication(),
                notifyIfNew = true,
                forceNotification = manual,
            )
            result.onSuccess { release ->
                val installed = _updateState.value.installedVersion
                val installedCode = _updateState.value.installedVersionCode
                val installedCert = _updateState.value.installedCertSha256
                val hasNew = release != null && AppUpdateManager.isReleaseNewer(release, installed, installedCode)
                val sigMismatch = AppUpdateManager.isSignatureMismatch(installedCert, release?.certSha256)
                _updateState.update {
                    it.copy(
                        isChecking = false,
                        hasChecked = true,
                        hasUpdate = hasNew,
                        signatureMismatch = sigMismatch,
                        bannerDismissed = if (hasNew) false else it.bannerDismissed,
                        latestRelease = release,
                        lastCheckedAt = System.currentTimeMillis(),
                        errorMessage = if (release == null) "No published GitHub releases yet." else null,
                    )
                }
                if (manual) {
                    if (hasNew && release != null) {
                        showToast("Update available: ${release.versionTag}")
                    } else if (release != null) {
                        showToast("You're on the latest version ($installed)")
                    } else {
                        showToast("No published releases found")
                    }
                }
            }.onFailure { err ->
                val msg = err.message ?: "Failed to check releases"
                _updateState.update {
                    it.copy(
                        isChecking = false,
                        hasChecked = true,
                        errorMessage = msg,
                    )
                }
                if (manual) showToast("Update check failed: $msg")
            }
        }
    }

    fun setAutoUpdateCheck(enabled: Boolean) {
        AppUpdateManager.setAutoCheck(getApplication(), enabled)
        _updateState.update { it.copy(autoCheckEnabled = enabled) }
    }

    fun setUpdateNotificationsEnabled(enabled: Boolean) {
        AppUpdateManager.setNotificationsEnabled(getApplication(), enabled)
        _updateState.update { it.copy(notificationsEnabled = enabled) }
        if (enabled && _updateState.value.hasUpdate) {
            _updateState.value.latestRelease?.let { rel ->
                AppUpdateManager.postUpdateNotification(getApplication(), rel)
            }
        }
    }

    fun dismissUpdateBanner() {
        val tag = _updateState.value.latestRelease?.versionTag.orEmpty()
        if (tag.isNotBlank()) {
            AppUpdateManager.dismissBannerForVersion(getApplication(), tag)
        }
        _updateState.update { it.copy(bannerDismissed = true) }
    }

    fun openReleaseUpdate() {
        val ok = AppUpdateManager.openReleaseInBrowser(getApplication(), _updateState.value.latestRelease)
        if (!ok) showToast("Unable to open browser")
    }

    fun startInAppUpdateInstall(showModal: Boolean = true) {
        val release = _updateState.value.latestRelease
        if (release == null) {
            showToast("Check for an update first")
            return
        }
        val apkUrl = release.apkDownloadUrl?.takeIf { it.isNotBlank() }
        if (apkUrl == null) {
            _updateState.update {
                it.copy(
                    showInstallModal = showModal,
                    installPhase = AppUpdateInstallPhase.FAILED,
                    installError = "No APK asset is attached to ${release.versionTag}.",
                    downloadProgress = 0f,
                )
            }
            return
        }
        if (!StudioRuntime.networkMonitor.checkCurrentlyOnline()) {
            _updateState.update {
                it.copy(
                    showInstallModal = showModal,
                    installPhase = AppUpdateInstallPhase.FAILED,
                    installError = "Offline — connect to the internet to download ${release.versionTag}.",
                    downloadProgress = 0f,
                )
            }
            return
        }

        // Reuse already-downloaded APK for this version if still present on disk
        val existingPath = _updateState.value.downloadedApkPath
        val existingFile = existingPath?.let(::File)?.takeIf { it.exists() && it.length() > 64_000L }
        if (existingFile != null && existingFile.name.contains(release.versionTag.replace(Regex("[^a-zA-Z0-9._-]+"), "_"))) {
            verifyAndProceedWithApk(existingFile, showModal = showModal)
            return
        }

        apkDownloadJob?.cancel()
        _updateState.update {
            it.copy(
                showInstallModal = showModal,
                installPhase = AppUpdateInstallPhase.DOWNLOADING,
                downloadProgress = 0f,
                downloadedBytes = 0L,
                totalBytes = release.apkSizeBytes.coerceAtLeast(0L),
                downloadedApkPath = null,
                downloadedCertSha256 = "",
                downloadedVersionName = "",
                downloadedVersionCode = 0,
                installStatusMessage = "Downloading ${release.versionTag} directly in-app…",
                installError = null,
                autoPromptedUnknownSources = false,
            )
        }

        apkDownloadJob = viewModelScope.launch {
            val dlResult = AppUpdateManager.downloadApkInApp(
                context = getApplication(),
                apkUrl = apkUrl,
                versionTag = release.versionTag,
                expectedSizeBytes = release.apkSizeBytes,
            ) { frac, downloaded, total ->
                _updateState.update { cur ->
                    cur.copy(
                        downloadProgress = frac,
                        downloadedBytes = downloaded,
                        totalBytes = total,
                    )
                }
            }
            dlResult.onSuccess { file ->
                verifyAndProceedWithApk(file, showModal = showModal)
            }.onFailure { err ->
                _updateState.update { cur ->
                    cur.copy(
                        installPhase = AppUpdateInstallPhase.FAILED,
                        installError = err.message ?: "Failed to download APK",
                        installStatusMessage = "",
                    )
                }
            }
        }
    }

    private fun verifyAndProceedWithApk(file: File, showModal: Boolean) {
        _updateState.update { cur ->
            cur.copy(
                showInstallModal = showModal || cur.showInstallModal,
                installPhase = AppUpdateInstallPhase.VERIFYING,
                downloadProgress = 1f,
                downloadedBytes = file.length(),
                totalBytes = file.length(),
                downloadedApkPath = file.absolutePath,
                installStatusMessage = "Verifying package & signing certificate…",
                installError = null,
            )
        }
        viewModelScope.launch {
            val apkInfo = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                AppUpdateManager.inspectDownloadedApk(getApplication(), file)
            }
            val installedCert = _updateState.value.installedCertSha256
            val sigMismatch = apkInfo != null && AppUpdateManager.isSignatureMismatch(installedCert, apkInfo.certSha256)
            val pkgMismatch = apkInfo != null && apkInfo.packageName.isNotBlank() &&
                apkInfo.packageName != getApplication<Application>().packageName
            val canInstall = AppUpdateManager.canRequestPackageInstalls(getApplication())

            if (pkgMismatch) {
                _updateState.update { cur ->
                    cur.copy(
                        installPhase = AppUpdateInstallPhase.FAILED,
                        downloadedCertSha256 = apkInfo?.certSha256.orEmpty(),
                        installError = "Package ID mismatch (${apkInfo?.packageName}). Refusing unsafe install.",
                        installStatusMessage = "",
                    )
                }
                return@launch
            }

            if (sigMismatch) {
                _updateState.update { cur ->
                    cur.copy(
                        installPhase = AppUpdateInstallPhase.FAILED,
                        signatureMismatch = true,
                        downloadedCertSha256 = apkInfo?.certSha256.orEmpty(),
                        downloadedVersionName = apkInfo?.versionName.orEmpty(),
                        downloadedVersionCode = apkInfo?.versionCode ?: 0,
                        installError = "Signing key mismatch: installed ${AppUpdateManager.shortFingerprint(installedCert)} vs update ${AppUpdateManager.shortFingerprint(apkInfo?.certSha256)}. Android requires uninstalling the old copy once before installing this key.",
                        installStatusMessage = "",
                    )
                }
                return@launch
            }

            _updateState.update { cur ->
                cur.copy(
                    signatureMismatch = false,
                    downloadedCertSha256 = apkInfo?.certSha256.orEmpty(),
                    downloadedVersionName = apkInfo?.versionName.orEmpty(),
                    downloadedVersionCode = apkInfo?.versionCode ?: 0,
                    installPhase = if (canInstall) {
                        AppUpdateInstallPhase.READY_TO_INSTALL
                    } else {
                        AppUpdateInstallPhase.NEEDS_UNKNOWN_SOURCES_PERMISSION
                    },
                    installStatusMessage = if (canInstall) {
                        "Verified signature match (${AppUpdateManager.shortFingerprint(apkInfo?.certSha256 ?: installedCert)}) — starting installer…"
                    } else {
                        "Allow installs from this source to finish updating in-app."
                    },
                )
            }
            if (canInstall) {
                launchDownloadedApkInstaller()
            }
        }
    }

    fun markUnknownSourcesPrompted() {
        _updateState.update { it.copy(autoPromptedUnknownSources = true) }
    }

    fun onReturnFromUnknownSourcesSettings() {
        val state = _updateState.value
        if (state.installPhase != AppUpdateInstallPhase.NEEDS_UNKNOWN_SOURCES_PERMISSION) return
        if (AppUpdateManager.canRequestPackageInstalls(getApplication())) {
            _updateState.update { it.copy(installPhase = AppUpdateInstallPhase.READY_TO_INSTALL) }
            launchDownloadedApkInstaller()
        }
    }

    fun launchDownloadedApkInstaller() {
        val path = _updateState.value.downloadedApkPath ?: return
        val file = File(path)
        if (!file.exists()) {
            _updateState.update {
                it.copy(
                    installPhase = AppUpdateInstallPhase.FAILED,
                    installError = "Cached update file was removed — tap Retry.",
                    downloadedApkPath = null,
                )
            }
            return
        }
        if (!AppUpdateManager.canRequestPackageInstalls(getApplication())) {
            _updateState.update {
                it.copy(installPhase = AppUpdateInstallPhase.NEEDS_UNKNOWN_SOURCES_PERMISSION)
            }
            return
        }
        _updateState.update {
            it.copy(
                installPhase = AppUpdateInstallPhase.INSTALLING,
                installStatusMessage = "Staging package in Android installer…",
                installError = null,
            )
        }
        viewModelScope.launch {
            val sessionRes = AppUpdateManager.installApkWithSession(getApplication(), file)
            sessionRes.onFailure {
                // Fallback to standard FileProvider ACTION_VIEW installer if Session API fails
                AppUpdateManager.launchPackageInstaller(getApplication(), file).onFailure { err ->
                    _updateState.update { cur ->
                        cur.copy(
                            installPhase = AppUpdateInstallPhase.FAILED,
                            installError = err.message ?: "Unable to launch package installer",
                            installStatusMessage = "",
                        )
                    }
                }
            }
        }
    }

    fun dismissInstallModal() {
        apkDownloadJob?.cancel()
        apkDownloadJob = null
        if (_updateState.value.installPhase == AppUpdateInstallPhase.DOWNLOADING) {
            AppUpdateManager.clearCachedApks(getApplication())
        }
        _updateState.update {
            it.copy(
                showInstallModal = false,
                installPhase = AppUpdateInstallPhase.IDLE,
                downloadProgress = 0f,
                downloadedBytes = 0L,
                totalBytes = 0L,
                installStatusMessage = "",
                installError = null,
                autoPromptedUnknownSources = false,
            )
        }
    }

    fun simulateTestUpdate() {
        val mockRelease = com.example.data.AppReleaseInfo(
            versionTag = "v1.1.0",
            title = "Video-Editor-AI v1.1.0 (Test Release)",
            changelog = "• Added Advanced Keyframe Animation editor\n• Improved background AI rendering performance\n• Enhanced stability & bug fixes\n• Test release simulating OTA update flow.",
            publishedAt = "2026-12-24T12:00:00Z",
            htmlUrl = AppUpdateManager.REPO_RELEASES_PAGE,
            apkName = "Video-Editor-AI-v1.1.0-release.apk",
            apkDownloadUrl = "https://github.com/brainiac-goat-dev49/Video-Editor-AI-/releases/download/v1.1.0/Video-Editor-AI-v1.1.0-release.apk",
            apkSizeBytes = 25100000L
        )
        _updateState.update {
            it.copy(
                hasChecked = true,
                hasUpdate = true,
                latestRelease = mockRelease,
                bannerDismissed = false,
                errorMessage = null,
                lastCheckedAt = System.currentTimeMillis()
            )
        }
        showToast("Simulated update available: v1.1.0")
    }

    override fun onCleared() {
        super.onCleared()
    }

    private fun emptyFallbackProject() = VideoProject(
        id = "empty",
        title = "Untitled",
        folder = "General",
        durationMs = 5000L,
        aspectRatio = "16:9",
    )

    private fun persist() {
        StudioRuntime.persist()
    }

    private fun updateCurrentProjectAndList(transform: (VideoProject) -> VideoProject) {
        val updated = transform(_currentProject.value).copy(updatedAt = System.currentTimeMillis())
        _currentProject.value = updated
        StudioRuntime.insertOrReplaceProject(updated)
    }

    fun setViewedChatProject(projectId: String?) {
        StudioRuntime.viewedChatProjectId.value = projectId
        if (!projectId.isNullOrBlank()) {
            StudioRuntime.clearAiNoticesForProject(projectId)
        }
    }

    fun dismissAiNotice(noticeId: String) {
        StudioRuntime.dismissAiNotice(noticeId)
    }

    fun clearOpenProjectEvent() {
        StudioRuntime.clearOpenProjectEvent()
    }

    fun openProjectById(projectId: String): Boolean {
        val target = StudioRuntime.getProject(projectId) ?: return false
        selectProject(target)
        StudioRuntime.clearAiNoticesForProject(projectId)
        return true
    }

    private fun currentSnapshot(): EditorSnapshot {
        val p = _currentProject.value
        return EditorSnapshot(p.clips, p.extraVideoTracks, p.laneMeta, _selectedClipId.value)
    }

    private fun pushUndoSnapshot() {
        undoStack.add(currentSnapshot())
        if (undoStack.size > 50) undoStack.removeAt(0)
        redoStack.clear()
        _canUndo.value = undoStack.isNotEmpty()
        _canRedo.value = false
    }

    fun isLaneLocked(laneId: String): Boolean = _currentProject.value.laneMeta[laneId]?.locked == true
    fun isLaneMuted(laneId: String): Boolean = _currentProject.value.laneMeta[laneId]?.muted == true
    fun isLaneHidden(laneId: String): Boolean = _currentProject.value.laneMeta[laneId]?.hidden == true

    fun videoTrackIds(proj: VideoProject = _currentProject.value): List<String> {
        val out = mutableListOf("V1")
        proj.extraVideoTracks.forEach { if (it.startsWith("V") && it != "V1" && it !in out) out.add(it) }
        proj.clips.forEach { c ->
            if (c.trackType == TrackType.VIDEO && c.trackId.matches(Regex("^V\\d+$")) && c.trackId !in out) {
                out.add(c.trackId)
            }
        }
        return out
    }

    fun trackTypeForLaneId(laneId: String): TrackType = when (laneId) {
        "OV" -> TrackType.OVERLAY
        "A1" -> TrackType.AUDIO
        "T1" -> TrackType.TEXT
        "FX" -> TrackType.EFFECT
        "ADJ" -> TrackType.FILTER
        else -> TrackType.VIDEO
    }

    fun laneDisplayName(proj: VideoProject, laneId: String): String {
        val custom = proj.laneMeta[laneId]?.label?.trim().orEmpty()
        if (custom.isNotEmpty()) return custom
        return when {
            laneId == "V1" -> "Cover"
            laneId == "OV" -> "Overlay"
            laneId == "A1" -> "Audio"
            laneId == "T1" -> "Text"
            laneId == "FX" -> "Effects"
            laneId == "ADJ" -> "Filter"
            laneId.matches(Regex("^V\\d+$")) -> "Video ${laneId.drop(1)}"
            else -> laneId
        }
    }

    fun showToast(message: String) {
        _toastMessage.value = message
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun toggleTheme() {
        StudioRuntime.setLightTheme(!isLightTheme.value)
    }

    fun toggleSearch() {
        val next = !_isSearchOpen.value
        _isSearchOpen.value = next
        if (!next) _searchQuery.value = ""
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setFilter(folder: String) {
        StudioRuntime.setFilterFolder(folder)
    }

    fun toggleFolderFilter(folder: String) {
        StudioRuntime.setFilterFolder(if (filterFolder.value == folder) "" else folder)
    }

    fun applyFilterAndSort(folder: String, sort: ProjectSort) {
        StudioRuntime.setFilterFolder(folder)
        StudioRuntime.setSortMode(sort)
    }

    fun toggleRecentExpanded() {
        _recentExpanded.value = !_recentExpanded.value
    }

    fun openPage(page: AppPage) {
        _activePage.value = page
    }

    fun addFolder(name: String): Boolean {
        val clean = name.trim()
        if (clean.isEmpty()) return false
        if (folders.value.none { it.equals(clean, ignoreCase = true) }) {
            StudioRuntime.updateFolders { it + clean }
        }
        return true
    }

    fun nextUntitledProjectName(): String {
        val activeCount = projects.value.count { !it.trashed }
        return "Untitled video ${activeCount + 1}"
    }

    fun selectProject(project: VideoProject) {
        stopPlayback()
        val latest = StudioRuntime.getProject(project.id) ?: project
        _currentProject.value = latest
        StudioRuntime.activeEditorProjectId.value = latest.id
        _playheadPositionMs.value = 0L
        _selectedClipId.value = null
        undoStack.clear()
        redoStack.clear()
        _canUndo.value = false
        _canRedo.value = false
        StudioRuntime.clearAiNoticesForProject(latest.id)
    }

    fun createNewProject(
        title: String,
        folder: String = "General",
        aspectRatio: String = "16:9",
        initialDurationMs: Long = 5000L,
        seedClips: List<TimelineClip> = emptyList(),
        initialMessages: Int = 0,
    ): VideoProject {
        stopPlayback()
        val cleanFolder = folder.trim().ifEmpty { "General" }
        if (folders.value.none { it == cleanFolder }) {
            StudioRuntime.updateFolders { it + cleanFolder }
        }
        val now = System.currentTimeMillis()
        val newProj = VideoProject(
            id = UUID.randomUUID().toString(),
            title = title.trim().ifEmpty { "Untitled" },
            folder = cleanFolder,
            durationMs = initialDurationMs,
            aspectRatio = aspectRatio,
            mediaCount = seedClips.size,
            messageCount = initialMessages,
            trashed = false,
            clips = seedClips,
            createdAt = now,
            updatedAt = now,
        )
        StudioRuntime.insertOrReplaceProject(newProj)
        _currentProject.value = newProj
        StudioRuntime.activeEditorProjectId.value = newProj.id
        _playheadPositionMs.value = 0L
        _selectedClipId.value = null
        undoStack.clear()
        redoStack.clear()
        _canUndo.value = false
        _canRedo.value = false
        return newProj
    }

    fun buildClipperVideoProject(
        prompt: String,
        stylePreset: String,
        aspectRatio: String,
        directorNote: String,
        sources: List<com.example.data.ClipperSource>,
        clips: List<com.example.data.ClipperClip>,
        music: com.example.data.ClipperMusicTrack?,
        includeCaptions: Boolean = false,
    ): VideoProject {
        val pTitle = if (prompt.isNotBlank()) {
            "AI Clip: ${prompt.trim().take(32)}"
        } else {
            "AI Clipper · ${stylePreset.replace('_', ' ').replaceFirstChar { it.uppercase() }}"
        }
        val sourceMap = sources.associateBy { it.id }
        var cursorMs = 0L
        val timelineClips = mutableListOf<TimelineClip>()
        clips.forEachIndexed { idx, cc ->
            val src = sourceMap[cc.sourceId] ?: sources.firstOrNull()
            val durMs = (cc.effectiveDurationSec * 1000f).toLong().coerceAtLeast(400L)
            val normAnim = when (cc.transition) {
                "zoomIn" -> "zoom_in"
                "slideLeft" -> "slide_left"
                "fade" -> "fade_in"
                "glitch" -> "glitch_in"
                "blur" -> "blur_in"
                else -> cc.transition
            }
            timelineClips.add(
                TimelineClip(
                    id = "cl_${System.currentTimeMillis()}_$idx",
                    trackType = TrackType.VIDEO,
                    trackId = "V1",
                    name = cc.title.ifBlank { src?.name ?: "Clip ${idx + 1}" },
                    startTimeMs = cursorMs,
                    durationMs = durMs,
                    colorHex = if (src?.kind == "video") "#2563eb" else "#4f46e5",
                    speed = cc.speed,
                    scale = cc.scale.toFloat(),
                    opacity = cc.opacity.coerceIn(0.05f, 1f),
                    blendMode = cc.blendMode,
                    fx = cc.fx,
                    maskShape = cc.mask,
                    animation = normAnim,
                    mediaUri = src?.uri ?: src?.thumbUri,
                    mediaKind = src?.kind.orEmpty(),
                    thumbUri = src?.thumbUri?.takeIf { it.isNotBlank() },
                ),
            )
            if (includeCaptions) {
                val capTxt = cc.reason.ifBlank { cc.title }.take(46)
                if (capTxt.isNotBlank()) {
                    timelineClips.add(
                        TimelineClip(
                            id = "cl_cap_${System.currentTimeMillis()}_$idx",
                            trackType = TrackType.TEXT,
                            trackId = "T1",
                            name = capTxt.take(18),
                            startTimeMs = cursorMs,
                            durationMs = durMs,
                            colorHex = "#9333ea",
                            textContent = capTxt,
                            textColor = "#ffffff",
                            textBg = "rgba(2,6,23,.78)",
                            fontSize = 24,
                            y = 82f,
                        ),
                    )
                }
            }
            cursorMs += durMs
        }
        if (music != null) {
            timelineClips.add(
                TimelineClip(
                    id = "cl_music_${System.currentTimeMillis()}",
                    trackType = TrackType.AUDIO,
                    trackId = "A1",
                    name = music.name.take(28),
                    startTimeMs = 0L,
                    durationMs = cursorMs.coerceAtLeast(5000L),
                    colorHex = "#0f766e",
                    volume = 0.85f,
                    mediaUri = music.uri,
                    mediaKind = "audio",
                ),
            )
        }
        val totalDur = cursorMs.coerceAtLeast(5000L)
        return VideoProject(
            id = "clipper_preview_${System.currentTimeMillis()}",
            title = pTitle,
            folder = filterFolder.value.ifBlank { "General" },
            aspectRatio = aspectRatio,
            durationMs = totalDur,
            clips = timelineClips,
            mediaCount = timelineClips.size,
        )
    }

    fun saveClipperSequenceToTimeline(
        prompt: String,
        stylePreset: String,
        aspectRatio: String,
        directorNote: String,
        sources: List<com.example.data.ClipperSource>,
        clips: List<com.example.data.ClipperClip>,
        music: com.example.data.ClipperMusicTrack?,
        includeCaptions: Boolean = false,
    ): VideoProject {
        val draft = buildClipperVideoProject(
            prompt = prompt,
            stylePreset = stylePreset,
            aspectRatio = aspectRatio,
            directorNote = directorNote,
            sources = sources,
            clips = clips,
            music = music,
            includeCaptions = includeCaptions,
        )
        val noteMsg = if (directorNote.isNotBlank()) {
            ChatMessage(
                id = "ai_clip_${System.currentTimeMillis()}",
                role = ChatRole.AI,
                text = "AI Clipper Sequence Imported\n\n$directorNote\n\n• Clips: ${clips.size}\n• Total Duration: ${com.example.data.formatClipperMmSs(draft.durationMs / 1000f)}\n• Aspect Ratio: $aspectRatio",
            )
        } else {
            null
        }
        val proj = createNewProject(
            title = draft.title,
            folder = draft.folder,
            aspectRatio = draft.aspectRatio,
            initialDurationMs = draft.durationMs,
            seedClips = draft.clips,
            initialMessages = if (noteMsg != null) 1 else 0,
        )
        if (noteMsg != null) {
            updateCurrentProjectAndList { p -> p.copy(messages = listOf(noteMsg), messageCount = 1) }
        }
        draft.clips.firstOrNull()?.let { _selectedClipId.value = it.id }
        showToast("Saved ${clips.size} clips to Workspace Timeline!")
        return proj
    }

    fun renameProject(projectId: String, newName: String) {
        val clean = newName.trim()
        if (clean.isEmpty()) return
        StudioRuntime.updateProjectById(projectId) { it.copy(title = clean) }
    }

    fun duplicateProject(projectId: String) {
        val original = StudioRuntime.getProject(projectId) ?: return
        val now = System.currentTimeMillis()
        val copy = original.copy(
            id = UUID.randomUUID().toString(),
            title = "${original.title} copy",
            createdAt = now,
            updatedAt = now,
        )
        StudioRuntime.updateProjects { listOf(copy) + it }
        showToast("Duplicated \"${original.title}\"")
    }

    fun moveProjectToFolder(projectId: String, folder: String) {
        StudioRuntime.updateProjectById(projectId) { it.copy(folder = folder) }
        showToast("Moved to $folder")
    }

    fun trashProject(projectId: String) {
        StudioRuntime.stopAiForProject(projectId)
        StudioRuntime.clearAiNoticesForProject(projectId)
        StudioRuntime.updateProjectById(projectId) { it.copy(trashed = true) }
        showToast("Moved to Trash")
    }

    fun restoreProject(projectId: String) {
        StudioRuntime.updateProjectById(projectId) { it.copy(trashed = false) }
        showToast("Restored project")
    }

    fun deleteProjectForever(projectId: String) {
        StudioRuntime.stopAiForProject(projectId)
        StudioRuntime.clearAiNoticesForProject(projectId)
        StudioRuntime.updateProjects { list -> list.filterNot { it.id == projectId } }
        showToast("Deleted forever")
    }

    fun emptyTrash() {
        projects.value.filter { it.trashed }.forEach { StudioRuntime.stopAiForProject(it.id) }
        StudioRuntime.updateProjects { list -> list.filterNot { it.trashed } }
        showToast("Trash emptied")
    }

    fun updateGlobalAiConfig(config: GlobalAiConfig, showToast: Boolean = true) {
        StudioRuntime.setGlobalAiConfig(config)
        if (showToast) showToast("AI defaults saved")
    }

    fun resetGlobalAiConfig() {
        val keepKey = globalAiConfig.value.apiKey
        val reset = GlobalAiConfig(apiKey = keepKey)
        StudioRuntime.setGlobalAiConfig(reset)
        checkGeminiStatus(reset.apiKey, reset.model)
        showToast("Reset to defaults")
    }

    fun effectiveAiConfigForCurrentProject(): GlobalAiConfig =
        StudioRuntime.effectiveAiConfigForProject(_currentProject.value)

    fun saveProjectAiOverride(override: ProjectAiOverride?) {
        updateCurrentProjectAndList { p -> p.copy(aiOverride = override) }
        val eff = effectiveAiConfigForCurrentProject()
        checkGeminiStatus(eff.apiKey, eff.model)
        showToast(if (override == null) "Reset chat settings to global defaults" else "Chat settings saved")
    }

    fun checkGeminiStatus(apiKey: String, modelId: String) {
        statusJob?.cancel()
        statusJob = viewModelScope.launch {
            _geminiStatus.value = GeminiConnectionStatus.Checking(modelId)
            _geminiStatus.value = GeminiByokClient.checkModelStatus(apiKey, modelId)
        }
    }

    fun toggleProjectWebSearch() {
        updateCurrentProjectAndList { p -> p.copy(webSearch = !p.webSearch) }
    }

    fun toggleProjectConfirmManual() {
        val currentEff = effectiveAiConfigForCurrentProject()
        val next = !currentEff.confirmManual
        val existingOv = _currentProject.value.aiOverride ?: ProjectAiOverride()
        updateCurrentProjectAndList { p -> p.copy(aiOverride = existingOv.copy(confirmManual = next)) }
    }

    fun sendChatMessage(rawText: String) {
        val clean = rawText.trim()
        val projId = _currentProject.value.id
        if (clean.isEmpty() || StudioRuntime.isProjectGenerating(projId)) return

        val userMsg = ChatMessage(
            id = "u_${System.currentTimeMillis()}",
            role = ChatRole.USER,
            text = clean,
        )
        StudioRuntime.updateProjectById(projId) { p ->
            val updated = p.messages.filterNot { it.isStreaming } + userMsg
            p.copy(messages = updated, messageCount = updated.size)
        }
        StudioRuntime.startAiConversation(projId)
    }

    fun submitMultiPollAnswers(
        messageId: String,
        updatedQuestions: List<com.example.data.ChatPollQuestion>,
        summaryText: String,
    ) {
        val projId = _currentProject.value.id
        if (StudioRuntime.isProjectGenerating(projId)) return
        val answerSummary = summaryText.trim().ifEmpty { "You decide the best options and proceed." }
        val userMsg = ChatMessage(
            id = "u_${System.currentTimeMillis()}",
            role = ChatRole.USER,
            text = answerSummary,
        )
        val firstQ = updatedQuestions.firstOrNull()
        StudioRuntime.updateProjectById(projId) { p ->
            val updated = p.messages.filterNot { it.isStreaming }.map { m ->
                if (m.id == messageId && m.poll != null) {
                    m.copy(
                        poll = m.poll.copy(
                            submitted = true,
                            selectedLabels = firstQ?.selectedLabels ?: emptyList(),
                            customAnswer = firstQ?.customAnswer.orEmpty(),
                            questions = updatedQuestions,
                        ),
                    )
                } else {
                    m
                }
            } + userMsg
            p.copy(messages = updated, messageCount = updated.size)
        }
        StudioRuntime.startAiConversation(projId)
    }

    fun submitPollAnswer(messageId: String, selectedLabels: List<String>, customText: String) {
        val poll = _currentProject.value.messages.firstOrNull { it.id == messageId }?.poll
        val cleanCustom = customText.trim()
        val qs = poll?.effectiveQuestions().orEmpty().mapIndexed { idx, q ->
            if (idx == 0) q.copy(selectedLabels = selectedLabels, customAnswer = cleanCustom) else q
        }
        val combined = buildList {
            addAll(selectedLabels.map { it.trim() }.filter { it.isNotEmpty() })
            if (cleanCustom.isNotEmpty()) add(cleanCustom)
        }
        val answerSummary = if (combined.isEmpty()) {
            "You decide the best option and proceed."
        } else {
            combined.joinToString(", ")
        }
        submitMultiPollAnswers(messageId, qs, answerSummary)
    }

    fun regenerateLastAiMessage() {
        val proj = _currentProject.value
        val projId = proj.id
        if (StudioRuntime.isProjectGenerating(projId)) return
        val msgs = proj.messages.filterNot { it.isStreaming }
        val lastUser = msgs.lastOrNull { it.role == ChatRole.USER } ?: return
        val trimmed = if (msgs.lastOrNull()?.role == ChatRole.AI) msgs.dropLast(1) else msgs
        StudioRuntime.updateProjectById(projId) { p ->
            p.copy(messages = trimmed, messageCount = trimmed.size)
        }
        if (!isOnline.value) {
            showToast("Reconnect to regenerate response")
            return
        }
        if (lastUser.text.isBlank()) showToast("Regenerated")
        StudioRuntime.startAiConversation(projId)
    }

    fun continueAiMessage(messageId: String) {
        val projId = _currentProject.value.id
        if (StudioRuntime.isProjectGenerating(projId)) return
        if (!isOnline.value) {
            showToast("Reconnect to continue AI task")
            return
        }
        StudioRuntime.continueAiConversation(projId, messageId)
    }

    fun addScrapedContextToChat(title: String, url: String, content: String) {
        val projId = _currentProject.value.id
        val excerpt = content.trim().take(6000)
        val kind = if (url.contains("youtube.com", true) || url.contains("youtu.be", true)) "youtube" else "link"
        val body = buildString {
            appendLine("[${if (kind == "youtube") "YouTube Analysis Context" else "Web Context"}] $title")
            appendLine("Source: $url")
            if (excerpt.isNotBlank()) {
                appendLine()
                append(excerpt)
            }
            if (kind == "youtube") {
                appendLine()
                appendLine("Analyze this video's structure, hook, pacing, key topics, and give concrete editing/scripting suggestions for my project.")
            }
        }.trim()
        val msg = ChatMessage(
            id = "web_${System.currentTimeMillis()}",
            role = ChatRole.USER,
            text = body,
            attachments = listOf(ChatAttachment(name = title.take(44), kind = kind, uri = url)),
            sources = listOf(com.example.data.GroundingSource(title = title.take(40), url = url)),
        )
        StudioRuntime.updateProjectById(projId) { p ->
            val next = p.messages.filterNot { it.isStreaming } + msg
            p.copy(messages = next, messageCount = next.size)
        }
        if (kind == "youtube" && isOnline.value && effectiveAiConfigForCurrentProject().apiKey.isNotBlank() && !StudioRuntime.isProjectGenerating(projId)) {
            showToast("YouTube context attached — analyzing with AI…")
            StudioRuntime.startAiConversation(projId)
        } else {
            showToast("Attached web context to chat")
        }
    }

    fun cacheAndAddLocalClip(
        trackType: TrackType,
        name: String,
        durationMs: Long,
        colorHex: String,
        sourceUri: String,
        targetTrackId: String? = null,
    ) {
        viewModelScope.launch {
            val cachedUri = WebAndMediaTools.copyUriToOfflineCache(getApplication(), sourceUri, name)
            val fallbackKind = when (trackType) {
                TrackType.AUDIO -> "audio"
                else -> "image"
            }
            val info = LocalMediaHelper.inspectAndThumbnail(
                context = getApplication(),
                uriString = cachedUri,
                fallbackName = name,
                fallbackKind = fallbackKind,
                fallbackDurationMs = durationMs,
            )
            val resolvedType = when {
                info.kind == "audio" -> TrackType.AUDIO
                trackType == TrackType.OVERLAY || targetTrackId == "OV" -> TrackType.OVERLAY
                else -> TrackType.VIDEO
            }
            val resolvedLane = when {
                resolvedType == TrackType.AUDIO -> "A1"
                resolvedType == TrackType.OVERLAY -> "OV"
                !targetTrackId.isNullOrBlank() && targetTrackId.matches(Regex("^V\\d+$")) -> targetTrackId
                else -> "V1"
            }
            val resolvedColor = when {
                resolvedType == TrackType.AUDIO -> "#0f766e"
                info.kind == "video" -> "#2563eb"
                else -> colorHex
            }
            val startAt = freeSpotOnLane(_currentProject.value.clips, resolvedLane, _playheadPositionMs.value, info.durationMs)
            addClipToCurrentProject(
                trackType = resolvedType,
                name = info.displayName,
                durationMs = info.durationMs,
                colorHex = resolvedColor,
                mediaUri = cachedUri,
                mediaKind = info.kind,
                thumbUri = info.thumbUri,
                targetTrackId = resolvedLane,
            )
            _playheadPositionMs.value = startAt
            val kindLbl = when (info.kind) {
                "video" -> "Video"
                "audio" -> "Audio"
                else -> "Image"
            }
            showToast("$kindLbl saved offline & added to ${laneDisplayName(_currentProject.value, resolvedLane)}")
        }
    }

    fun addImportedWebMediaClip(
        name: String,
        kind: String,
        localUri: String,
        durationMs: Long,
    ) {
        viewModelScope.launch {
            val info = LocalMediaHelper.inspectAndThumbnail(
                context = getApplication(),
                uriString = localUri,
                fallbackName = name.take(28),
                fallbackKind = kind,
                fallbackDurationMs = durationMs,
            )
            val (type, color, target) = when (info.kind) {
                "audio" -> Triple(TrackType.AUDIO, "#0f766e", "A1")
                "video" -> Triple(TrackType.VIDEO, "#2563eb", _uploadTargetTrack.value.ifBlank { "V1" })
                else -> Triple(TrackType.VIDEO, "#4f46e5", _uploadTargetTrack.value.ifBlank { "V1" })
            }
            addClipToCurrentProject(
                trackType = type,
                name = info.displayName,
                durationMs = info.durationMs,
                colorHex = color,
                mediaUri = localUri,
                mediaKind = info.kind,
                thumbUri = info.thumbUri,
                targetTrackId = target,
            )
        }
    }

    fun stopChatGeneration() {
        StudioRuntime.stopAiForProject(_currentProject.value.id)
        showToast("Stopped")
    }

    fun clearCurrentChat() {
        val projId = _currentProject.value.id
        StudioRuntime.stopAiForProject(projId)
        StudioRuntime.updateProjectById(projId) { p -> p.copy(messages = emptyList(), messageCount = 0) }
        showToast("Chat cleared")
    }

    fun addOrUpdateScript(title: String, kind: String, body: String, existingId: String? = null): String {
        val cleanTitle = title.trim().ifEmpty { "Untitled note" }.take(120)
        val cleanBody = body
        val now = System.currentTimeMillis()
        val resolvedId = if (existingId != null && _currentProject.value.scripts.any { it.id == existingId }) {
            existingId
        } else {
            "sc_$now"
        }
        updateCurrentProjectAndList { p ->
            val updatedScripts = if (existingId != null && p.scripts.any { it.id == existingId }) {
                p.scripts.map {
                    if (it.id == existingId) it.copy(title = cleanTitle, kind = kind, body = cleanBody, updatedAt = now) else it
                }
            } else {
                listOf(
                    ScriptNote(
                        id = resolvedId,
                        title = cleanTitle,
                        kind = kind,
                        body = cleanBody,
                        updatedAt = now,
                    ),
                ) + p.scripts
            }
            p.copy(scripts = updatedScripts)
        }
        showToast("Script saved")
        return resolvedId
    }

    fun deleteScript(scriptId: String) {
        updateCurrentProjectAndList { p ->
            p.copy(scripts = p.scripts.filterNot { it.id == scriptId })
        }
        showToast("Script deleted")
    }

    fun importCaptionsFromScriptBody(body: String): Int {
        val clips = com.example.data.CaptionTimecodeParser.parseToTimelineClips(body, fps = 30, maxClips = 25_000)
        if (clips.isEmpty()) {
            showToast("No caption lines found")
            return 0
        }
        pushUndoSnapshot()
        updateCurrentProjectAndList { p ->
            val all = p.clips + clips
            val maxDur = all.maxOf { it.startTimeMs + it.durationMs }.coerceAtLeast(5000L)
            p.copy(clips = all, durationMs = maxDur, mediaCount = all.size)
        }
        _selectedClipId.value = clips.last().id
        _activeLane.value = TrackType.TEXT
        _activeLaneId.value = "T1"
        showToast("${clips.size} caption(s) on timeline")
        return clips.size
    }

    // ==================== Timeline / Editor Controls ====================

    private fun effectiveTimelineDurationMs(project: VideoProject = _currentProject.value): Long =
        maxOf(
            9000L,
            project.durationMs,
            project.clips.maxOfOrNull { it.startTimeMs + it.durationMs } ?: 0L,
        )

    fun togglePlayPause() {
        if (_isPlaying.value) {
            stopPlayback()
        } else {
            val total = effectiveTimelineDurationMs()
            if (_playheadPositionMs.value >= total) _playheadPositionMs.value = 0L
            _isPlaying.value = true
            playJob?.cancel()
            playJob = viewModelScope.launch {
                val anchorWallMs = SystemClock.elapsedRealtime()
                val anchorPlayheadMs = _playheadPositionMs.value
                while (_isPlaying.value) {
                    delay(33L)
                    val elapsed = (SystemClock.elapsedRealtime() - anchorWallMs).coerceAtLeast(0L)
                    val next = anchorPlayheadMs + elapsed
                    val dur = effectiveTimelineDurationMs()
                    if (next >= dur) {
                        _playheadPositionMs.value = dur
                        _isPlaying.value = false
                        break
                    } else {
                        _playheadPositionMs.value = next
                    }
                }
            }
        }
    }

    private fun stopPlayback() {
        _isPlaying.value = false
        playJob?.cancel()
        playJob = null
    }

    fun seekTo(positionMs: Long) {
        val max = effectiveTimelineDurationMs()
        _playheadPositionMs.value = positionMs.coerceIn(0L, max)
    }

    fun stepFrames(deltaFrames: Int, fps: Int = 30) {
        stopPlayback()
        val frameMs = (1000.0 / fps.coerceIn(12, 60)).toLong().coerceAtLeast(16L)
        seekTo(_playheadPositionMs.value + deltaFrames * frameMs)
    }

    fun seekToStart() {
        stopPlayback()
        seekTo(0L)
    }

    fun seekToEnd() {
        stopPlayback()
        seekTo(effectiveTimelineDurationMs())
    }

    fun selectClip(clipId: String?) {
        _selectedClipId.value = clipId
        if (clipId != null) {
            _currentProject.value.clips.firstOrNull { it.id == clipId }?.let {
                _activeLane.value = it.trackType
                _activeLaneId.value = it.trackId
            }
        }
    }

    fun ensureSelectedClip(): TimelineClip? {
        val p = _currentProject.value
        val cur = _selectedClipId.value?.let { id -> p.clips.firstOrNull { it.id == id } }
        if (cur != null) return cur
        val ph = _playheadPositionMs.value
        val atPlay = p.clips.lastOrNull { ph >= it.startTimeMs && ph <= it.startTimeMs + it.durationMs }
            ?: p.clips.firstOrNull()
        if (atPlay != null) {
            _selectedClipId.value = atPlay.id
            _activeLane.value = atPlay.trackType
            _activeLaneId.value = atPlay.trackId
        }
        return atPlay
    }

    fun selectLane(trackType: TrackType) {
        _activeLane.value = trackType
        _activeLaneId.value = trackType.laneId
    }

    fun selectLaneById(laneId: String) {
        _activeLaneId.value = laneId
        _activeLane.value = trackTypeForLaneId(laneId)
        if (laneId.matches(Regex("^V\\d+$")) || laneId == "OV") {
            _uploadTargetTrack.value = laneId
        }
    }

    fun setUploadTargetTrack(trackId: String) {
        _uploadTargetTrack.value = trackId
        selectLaneById(trackId)
    }

    private fun updateLaneMeta(laneId: String, transform: (LaneMeta) -> LaneMeta) {
        pushUndoSnapshot()
        updateCurrentProjectAndList { p ->
            val prev = p.laneMeta[laneId] ?: LaneMeta()
            p.copy(laneMeta = p.laneMeta + (laneId to transform(prev)))
        }
    }

    fun renameLane(laneId: String, newLabel: String) {
        val clean = newLabel.trim()
        if (clean.isEmpty()) return
        updateLaneMeta(laneId) { it.copy(label = clean) }
        showToast("Renamed layer")
    }

    fun toggleLaneMuted(laneId: String) {
        val next = !isLaneMuted(laneId)
        updateLaneMeta(laneId) { it.copy(muted = next) }
        showToast(if (next) "Audio muted" else "Audio unmuted")
    }

    fun toggleLaneHidden(laneId: String) {
        val next = !isLaneHidden(laneId)
        updateLaneMeta(laneId) { it.copy(hidden = next) }
        showToast(if (next) "Layer hidden" else "Layer visible")
    }

    fun toggleLaneLocked(laneId: String) {
        val next = !isLaneLocked(laneId)
        updateLaneMeta(laneId) { it.copy(locked = next) }
        showToast(if (next) "Layer locked" else "Layer unlocked")
    }

    fun addVideoTrack(atTop: Boolean = false): String {
        val existing = videoTrackIds()
        var n = 2
        while ("V$n" in existing) n++
        val nid = "V$n"
        pushUndoSnapshot()
        updateCurrentProjectAndList { p ->
            val nextExtras = if (atTop) listOf(nid) + p.extraVideoTracks else p.extraVideoTracks + nid
            p.copy(extraVideoTracks = nextExtras)
        }
        _activeLaneId.value = nid
        _activeLane.value = TrackType.VIDEO
        _uploadTargetTrack.value = nid
        showToast(if (atTop) "Added Video $n layer on top" else "Created Video $n layer")
        return nid
    }

    fun toggleSnap() {
        _snapEnabled.value = !_snapEnabled.value
        showToast(if (_snapEnabled.value) "Snap on" else "Snap off")
    }

    fun toggleMagnetic() {
        _magneticEnabled.value = !_magneticEnabled.value
        showToast(if (_magneticEnabled.value) "Magnetic ripple on" else "Magnetic ripple off")
    }

    fun toggleLinkage() {
        _linkageEnabled.value = !_linkageEnabled.value
        showToast(if (_linkageEnabled.value) "Linkage on" else "Linkage off")
    }

    fun copySelectedClip() {
        val clip = ensureSelectedClip() ?: run {
            showToast("Select a clip to copy")
            return
        }
        _clipboardClip.value = clip.copy()
        showToast("Copied \"${clip.name}\"")
    }

    fun pasteClipAtPlayhead() {
        val src = _clipboardClip.value ?: run {
            showToast("Clipboard is empty — copy a clip first")
            return
        }
        val proj = _currentProject.value
        val targetLane = if (isLaneLocked(src.trackId)) "V1" else src.trackId
        if (isLaneLocked(targetLane)) {
            showToast("Target layer is locked")
            return
        }
        pushUndoSnapshot()
        val safeStart = freeSpotOnLane(proj.clips, targetLane, _playheadPositionMs.value, src.durationMs)
        val pasted = src.copy(
            id = "clip_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(4)}",
            trackId = targetLane,
            name = "${src.name} copy",
            startTimeMs = safeStart,
        )
        val all = proj.clips + pasted
        val maxDur = all.maxOf { it.startTimeMs + it.durationMs }.coerceAtLeast(5000L)
        updateCurrentProjectAndList { it.copy(clips = all, durationMs = maxDur, mediaCount = all.size) }
        _selectedClipId.value = pasted.id
        _activeLane.value = pasted.trackType
        _activeLaneId.value = pasted.trackId
        showToast("Pasted \"${src.name}\"")
    }

    fun moveClipLayerOrder(clipId: String, moveUp: Boolean) {
        val p = _currentProject.value
        val clip = p.clips.firstOrNull { it.id == clipId } ?: return
        val isVisual = clip.trackType == TrackType.VIDEO || clip.trackType == TrackType.OVERLAY
        if (!isVisual) {
            reorderClip(clipId, moveUp)
            return
        }
        val stack = (listOf("V1") + p.extraVideoTracks + listOf("OV")).distinct()
        val curIdx = stack.indexOf(clip.trackId).coerceAtLeast(0)
        val targetIdx = if (moveUp) curIdx + 1 else curIdx - 1
        if (targetIdx !in stack.indices) {
            reorderClip(clipId, moveUp)
            return
        }
        moveClipToLane(clipId, stack[targetIdx], desiredStartMs = clip.startTimeMs, pushUndo = true)
    }

    fun duplicateLane(laneId: String) {
        val p = _currentProject.value
        val laneClips = p.clips.filter { it.trackId == laneId }
        val isVideo = laneId.matches(Regex("^V\\d+$"))
        if (isVideo) {
            val nid = addVideoTrack()
            val label = laneDisplayName(p, laneId)
            updateCurrentProjectAndList { cur ->
                val copies = laneClips.map { c ->
                    c.copy(
                        id = "clip_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(4)}",
                        trackType = TrackType.VIDEO,
                        trackId = nid,
                        name = "${c.name} copy",
                    )
                }
                val newClips = cur.clips + copies
                cur.copy(
                    clips = newClips,
                    laneMeta = cur.laneMeta + (nid to LaneMeta(label = "$label Copy")),
                    mediaCount = newClips.size,
                )
            }
            showToast("Duplicated into $label Copy")
            return
        }
        if (laneClips.isEmpty()) {
            showToast("No clips on ${laneDisplayName(p, laneId)} to duplicate")
            return
        }
        pushUndoSnapshot()
        val maxEnd = laneClips.maxOf { it.startTimeMs + it.durationMs }
        val minStart = laneClips.minOf { it.startTimeMs }
        val copies = laneClips.map { c ->
            c.copy(
                id = "clip_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(4)}",
                startTimeMs = maxEnd + (c.startTimeMs - minStart),
                name = "${c.name} copy",
            )
        }
        val all = p.clips + copies
        val maxDur = all.maxOf { it.startTimeMs + it.durationMs }.coerceAtLeast(5000L)
        updateCurrentProjectAndList { it.copy(clips = all, durationMs = maxDur, mediaCount = all.size) }
        showToast("Duplicated ${copies.size} clip(s)")
    }

    fun clearOrDeleteLane(laneId: String) {
        if (isLaneLocked(laneId)) {
            showToast("Unlock this layer before deleting")
            return
        }
        val isExtraVideo = laneId.matches(Regex("^V\\d+$")) && laneId != "V1"
        pushUndoSnapshot()
        updateCurrentProjectAndList { p ->
            val rem = p.clips.filterNot { it.trackId == laneId }
            val maxDur = rem.maxOfOrNull { it.startTimeMs + it.durationMs }?.coerceAtLeast(5000L) ?: 5000L
            p.copy(
                clips = rem,
                durationMs = maxDur,
                mediaCount = rem.size,
                extraVideoTracks = if (isExtraVideo) p.extraVideoTracks.filterNot { it == laneId } else p.extraVideoTracks,
                laneMeta = if (isExtraVideo) p.laneMeta - laneId else p.laneMeta,
            )
        }
        if (_selectedClipId.value != null && _currentProject.value.clips.none { it.id == _selectedClipId.value }) {
            _selectedClipId.value = null
        }
        if (isExtraVideo && _activeLaneId.value == laneId) {
            _activeLaneId.value = "V1"
            _uploadTargetTrack.value = "V1"
        }
        showToast(if (isExtraVideo) "Removed layer $laneId" else "Cleared ${laneDisplayName(_currentProject.value, laneId)}")
    }

    fun zoomIn() {
        _zoomPercent.update { (it + 25).coerceAtMost(400) }
    }

    fun zoomOut() {
        _zoomPercent.update { (it - 25).coerceAtLeast(30) }
    }

    fun setZoomPercent(pct: Int) {
        _zoomPercent.value = pct.coerceIn(30, 400)
    }

    fun resetZoom() {
        _zoomPercent.value = 100
    }

    fun toggleSafeArea() {
        _safeAreaEnabled.value = !_safeAreaEnabled.value
    }

    fun setAspectRatio(aspect: String) {
        updateCurrentProjectAndList { p -> p.copy(aspectRatio = aspect) }
        showToast("Canvas $aspect")
    }

    fun cyclePreviewQuality() {
        val next = (_previewQuality.value + 1) % 3
        _previewQuality.value = next
        val label = when (next) {
            1 -> "Half"
            2 -> "Quarter"
            else -> "Full"
        }
        showToast("Preview quality: $label")
    }

    fun openSourcePreview(item: ProjectMediaItem) {
        stopPlayback()
        _previewSource.value = item
    }

    fun closeSourcePreview() {
        _previewSource.value = null
    }

    fun openLibraryItemPreview(item: ProjectMediaItem) {
        _previewLibraryItem.value = item
    }

    fun closeLibraryItemPreview() {
        _previewLibraryItem.value = null
    }

    fun setCanvasBackdrop(mode: String, colorHex: String, blur: Float) {
        val safeMode = if (mode in listOf("none", "checker", "blur", "color")) mode else "none"
        val safeBlur = blur.coerceIn(0f, 1f)
        updateCurrentProjectAndList { p ->
            p.copy(canvasMode = safeMode, canvasColorHex = colorHex.ifBlank { "#000000" }, canvasBlur = safeBlur)
        }
    }

    fun setClipFitMode(clipId: String, fitMode: String) {
        val mode = if (fitMode == "fill") "fill" else "fit"
        updateClipById(clipId, pushUndo = true) { it.copy(fitMode = mode) }
    }

    /**
     * Keyframe-aware transform edit (fixes Concat #228 snap-back bug):
     * When a clip has keyframes, writes x/y/scale/rotation directly into the keyframe at the
     * playhead (updating an existing keyframe within 120ms or inserting a new one). Otherwise
     * updates the clip's static fields directly.
     */
    fun updateClipTransformAtPlayhead(
        clipId: String,
        x: Float? = null,
        y: Float? = null,
        scale: Float? = null,
        rotation: Float? = null,
    ) {
        val clip = _currentProject.value.clips.firstOrNull { it.id == clipId } ?: return
        if (isLaneLocked(clip.trackId)) return
        val ph = _playheadPositionMs.value
        if (clip.keyframes.isEmpty()) {
            updateClipById(clipId, pushUndo = false) { c ->
                c.copy(
                    x = x ?: c.x,
                    y = y ?: c.y,
                    scale = scale ?: c.scale,
                    rotation = rotation ?: c.rotation,
                )
            }
        } else {
            val rel = (ph - clip.startTimeMs).coerceIn(0L, clip.durationMs)
            val pose = interpolateClipKeyframes(clip, ph)
            val nx = x ?: pose.x
            val ny = y ?: pose.y
            val ns = scale ?: pose.scale
            val nr = rotation ?: pose.rotation
            updateClipById(clipId, pushUndo = false) { c ->
                val nearIdx = c.keyframes.indexOfFirst { abs(it.timeOffsetMs - rel) <= 120L }
                val updatedKfs = if (nearIdx >= 0) {
                    c.keyframes.mapIndexed { idx, kf ->
                        if (idx == nearIdx) kf.copy(x = nx, y = ny, scale = ns, rotation = nr) else kf
                    }
                } else {
                    (c.keyframes + ClipKeyframe(
                        id = "kf_${System.currentTimeMillis()}_${c.keyframes.size}",
                        timeOffsetMs = rel,
                        x = nx,
                        y = ny,
                        scale = ns,
                        rotation = nr,
                        opacity = pose.opacity,
                        volume = pose.volume,
                    )).sortedBy { it.timeOffsetMs }
                }
                c.copy(keyframes = updatedKfs)
            }
        }
    }

    fun saveCurrentFrameSnapshot(context: Context) {
        stopPlayback()
        val project = _currentProject.value
        val ph = _playheadPositionMs.value
        viewModelScope.launch {
            showToast("Saving frame snapshot…")
            val result = com.example.data.FrameSnapshotHelper.saveFrameSnapshotToGallery(context, project, ph)
            showToast(result.message)
        }
    }

    private fun freeSpotOnLane(
        clips: List<TimelineClip>,
        laneId: String,
        desiredMs: Long,
        durMs: Long,
        skipClipId: String? = null,
    ): Long {
        val same = clips
            .filter { it.trackId == laneId && it.id != skipClipId }
            .sortedBy { it.startTimeMs }
        var t = desiredMs.coerceAtLeast(0L)
        for (c in same) {
            val end = c.startTimeMs + c.durationMs
            if (t + durMs <= c.startTimeMs + 50L) break
            if (t < end && t + durMs > c.startTimeMs) {
                t = end
            }
        }
        return t
    }

    /**
     * Exact HTML port of cross-lane drag/drop (index.html:7974-7991).
     * Supports moving visual clips across V1, V2..Vn, OV, or "NEW_VID" (creates a new V(n+1) track).
     */
    fun moveClipToLane(
        clipId: String,
        targetLaneId: String,
        desiredStartMs: Long? = null,
        pushUndo: Boolean = true,
    ): Boolean {
        val p = _currentProject.value
        val clip = p.clips.firstOrNull { it.id == clipId } ?: return false
        val isVisual = clip.trackType == TrackType.VIDEO || clip.trackType == TrackType.OVERLAY
        if (!isVisual) {
            showToast("Only video, image, and overlay clips can change lanes")
            return false
        }
        if (isLaneLocked(clip.trackId)) {
            showToast("Layer is locked")
            return false
        }
        val destLane = if (targetLaneId == "NEW_VID") {
            val existing = videoTrackIds(p)
            var n = 2
            while ("V$n" in existing) n++
            "V$n"
        } else {
            targetLaneId
        }
        if (destLane != "OV" && !destLane.matches(Regex("^V\\d+$"))) return false
        if (isLaneLocked(destLane)) {
            showToast("Destination layer is locked")
            return false
        }
        if (destLane == clip.trackId && desiredStartMs == null) {
            settleClipOverlapOnLane(clipId)
            return false
        }
        if (pushUndo) pushUndoSnapshot()
        val rawStart = (desiredStartMs ?: clip.startTimeMs).coerceAtLeast(0L)
        val freeStart = freeSpotOnLane(p.clips, destLane, rawStart, clip.durationMs, skipClipId = clipId)
        val slidForward = freeStart > rawStart + 40L
        val nextTrackType = if (destLane == "OV") TrackType.OVERLAY else TrackType.VIDEO
        val addedExtra = targetLaneId == "NEW_VID"
        updateCurrentProjectAndList { cur ->
            val updatedClips = cur.clips.map {
                if (it.id == clipId) {
                    it.copy(
                        trackId = destLane,
                        trackType = nextTrackType,
                        startTimeMs = freeStart,
                    )
                } else {
                    it
                }
            }
            val maxDur = updatedClips.maxOfOrNull { it.startTimeMs + it.durationMs }?.coerceAtLeast(5000L) ?: 5000L
            cur.copy(
                clips = updatedClips,
                durationMs = maxDur,
                extraVideoTracks = if (addedExtra && destLane !in cur.extraVideoTracks) {
                    cur.extraVideoTracks + destLane
                } else {
                    cur.extraVideoTracks
                },
            )
        }
        _selectedClipId.value = clipId
        _activeLaneId.value = destLane
        _activeLane.value = nextTrackType
        _uploadTargetTrack.value = destLane
        val label = laneDisplayName(_currentProject.value, destLane)
        showToast(
            when {
                addedExtra -> "Created $label & moved clip"
                slidForward -> "Moved to $label (slid past overlap)"
                else -> "Moved to $label"
            },
        )
        return true
    }

    /**
     * Exact HTML freeSpotOnLane settle step after finishing a clip move drag.
     */
    fun settleClipOverlapOnLane(clipId: String) {
        val p = _currentProject.value
        val clip = p.clips.firstOrNull { it.id == clipId } ?: return
        val freeStart = freeSpotOnLane(p.clips, clip.trackId, clip.startTimeMs, clip.durationMs, skipClipId = clipId)
        if (freeStart > clip.startTimeMs + 40L) {
            updateCurrentProjectAndList { cur ->
                val updated = cur.clips.map {
                    if (it.id == clipId) it.copy(startTimeMs = freeStart) else it
                }
                val maxDur = updated.maxOfOrNull { it.startTimeMs + it.durationMs }?.coerceAtLeast(5000L) ?: 5000L
                cur.copy(clips = updated, durationMs = maxDur)
            }
            showToast("Slid forward past overlapping clip")
        }
    }

    fun addClipToCurrentProject(
        trackType: TrackType,
        name: String,
        durationMs: Long,
        colorHex: String,
        mediaUri: String? = null,
        mediaKind: String = "",
        thumbUri: String? = null,
        textContent: String? = null,
        targetTrackId: String? = null,
        gradientEndHex: String? = null,
        fx: String = "none",
        textBg: String = "",
        fontSize: Int = 28,
        yPos: Float = 50f,
    ) {
        val laneId = targetTrackId ?: trackType.laneId
        if (isLaneLocked(laneId)) {
            showToast("Unlock this layer first")
            return
        }
        val proj = _currentProject.value
        pushUndoSnapshot()
        val resolvedKind = mediaKind.ifBlank {
            when (trackType) {
                TrackType.AUDIO -> "audio"
                TrackType.VIDEO, TrackType.OVERLAY -> if (mediaUri != null) "image" else ""
                else -> ""
            }
        }
        val startMs = freeSpotOnLane(proj.clips, laneId, _playheadPositionMs.value, durationMs)
        val newClip = TimelineClip(
            id = "clip_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(4)}",
            trackType = trackType,
            trackId = laneId,
            name = name,
            startTimeMs = startMs,
            durationMs = durationMs.coerceAtLeast(500L),
            colorHex = colorHex,
            gradientEndHex = gradientEndHex,
            fx = fx,
            textBg = textBg,
            fontSize = fontSize,
            y = yPos,
            mediaUri = mediaUri,
            mediaKind = resolvedKind,
            thumbUri = thumbUri,
            textContent = textContent,
        )
        val updatedClips = proj.clips + newClip
        val maxDur = updatedClips.maxOf { it.startTimeMs + it.durationMs }.coerceAtLeast(5000L)
        val newMediaLib = if (mediaUri != null && proj.mediaLibrary.none { it.uri == mediaUri }) {
            listOf(
                ProjectMediaItem(
                    id = "med_${System.currentTimeMillis()}",
                    name = name,
                    kind = resolvedKind.ifBlank { if (trackType == TrackType.AUDIO) "audio" else "image" },
                    uri = mediaUri,
                    thumbUri = thumbUri,
                    durationMs = durationMs,
                ),
            ) + proj.mediaLibrary
        } else {
            proj.mediaLibrary
        }
        updateCurrentProjectAndList { p ->
            p.copy(
                clips = updatedClips,
                durationMs = maxDur,
                mediaCount = updatedClips.size,
                mediaLibrary = newMediaLib,
            )
        }
        _selectedClipId.value = newClip.id
        _activeLane.value = trackType
        _activeLaneId.value = laneId
    }

    fun addGradientLibraryPreset(name: String, startHex: String, endHex: String) {
        val target = _uploadTargetTrack.value
        val type = if (target == "OV") TrackType.OVERLAY else TrackType.VIDEO
        val laneId = if (target == "OV" || target.matches(Regex("^V\\d+$"))) target else "V1"
        val item = ProjectMediaItem(
            id = "med_${System.currentTimeMillis()}",
            name = "lib-${name.lowercase()}.png",
            kind = "image",
            gradientStartHex = startHex,
            gradientEndHex = endHex,
            durationMs = 4000L,
        )
        updateCurrentProjectAndList { p -> p.copy(mediaLibrary = listOf(item) + p.mediaLibrary) }
        addClipToCurrentProject(
            trackType = type,
            name = name,
            durationMs = 4000L,
            colorHex = startHex,
            gradientEndHex = endHex,
            targetTrackId = laneId,
        )
        showToast("$name added to ${laneDisplayName(_currentProject.value, laneId)}")
    }

    fun addClipFromLibraryItem(item: ProjectMediaItem, targetLaneId: String? = null) {
        val target = targetLaneId ?: _uploadTargetTrack.value
        val type = when {
            item.kind == "audio" -> TrackType.AUDIO
            target == "OV" -> TrackType.OVERLAY
            else -> TrackType.VIDEO
        }
        val laneId = when (type) {
            TrackType.AUDIO -> "A1"
            TrackType.OVERLAY -> "OV"
            else -> if (target.matches(Regex("^V\\d+$"))) target else "V1"
        }
        addClipToCurrentProject(
            trackType = type,
            name = item.name,
            durationMs = item.durationMs.coerceAtLeast(1000L),
            colorHex = item.gradientStartHex ?: if (type == TrackType.OVERLAY) "#7c3aed" else if (item.kind == "video") "#2563eb" else "#4f46e5",
            gradientEndHex = item.gradientEndHex,
            mediaUri = item.uri,
            mediaKind = item.kind,
            thumbUri = item.thumbUri,
            targetTrackId = laneId,
        )
        showToast("Layer added to ${laneDisplayName(_currentProject.value, laneId)}")
    }

    fun deleteMediaItem(mediaId: String) {
        val proj = _currentProject.value
        val target = proj.mediaLibrary.firstOrNull { it.id == mediaId } ?: return
        val updatedLibrary = proj.mediaLibrary.filterNot { it.id == mediaId }
        val targetUri = target.uri
        val updatedClips = if (!targetUri.isNullOrBlank()) {
            proj.clips.filterNot { it.mediaUri == targetUri }
        } else {
            proj.clips
        }
        val maxDur = updatedClips.maxOfOrNull { it.startTimeMs + it.durationMs }?.coerceAtLeast(5000L) ?: 5000L
        updateCurrentProjectAndList { p ->
            p.copy(
                mediaLibrary = updatedLibrary,
                clips = updatedClips,
                durationMs = maxDur,
                mediaCount = updatedClips.size,
            )
        }
        if (_selectedClipId.value != null && updatedClips.none { it.id == _selectedClipId.value }) {
            _selectedClipId.value = null
        }
        val appCtx = getApplication<Application>()
        val extRootPath = runCatching { com.example.data.StudioDirectories.appExtRoot(appCtx).canonicalPath }.getOrNull()
        if (!targetUri.isNullOrBlank()) {
            runCatching {
                val parsed = Uri.parse(targetUri)
                val path = parsed.path
                if (parsed.scheme == "file" && !path.isNullOrBlank()) {
                    val file = File(path)
                    val cp = file.canonicalPath
                    val owned = cp.startsWith(appCtx.filesDir.canonicalPath) || (extRootPath != null && cp.startsWith(extRootPath))
                    if (owned && file.exists()) {
                        file.delete()
                    }
                }
            }
        }
        target.thumbUri?.let { tUri ->
            runCatching {
                val parsed = Uri.parse(tUri)
                val path = parsed.path
                if (parsed.scheme == "file" && !path.isNullOrBlank()) {
                    val file = File(path)
                    val cp = file.canonicalPath
                    val owned = cp.startsWith(appCtx.filesDir.canonicalPath) || (extRootPath != null && cp.startsWith(extRootPath))
                    if (owned && file.exists()) {
                        file.delete()
                    }
                }
            }
        }
        showToast("Deleted ${target.name}")
    }

    fun quickAddText(text: String = "New caption") {
        addClipToCurrentProject(
            trackType = TrackType.TEXT,
            name = "caption",
            durationMs = 3000L,
            colorHex = "#7c3aed",
            textContent = text,
            fontSize = 30,
            yPos = 78f,
        )
        showToast("Text added")
    }

    fun addFxClip(isFilter: Boolean, fxKey: String, name: String) {
        addClipToCurrentProject(
            trackType = if (isFilter) TrackType.FILTER else TrackType.EFFECT,
            name = name,
            durationMs = 3000L,
            colorHex = if (isFilter) "#ec4899" else "#a855f7",
            fx = fxKey,
        )
        showToast("$name added")
    }

    fun replaceSelectedClipMedia(uri: String, name: String = "Replaced media") {
        val target = ensureSelectedClip() ?: run {
            showToast("Select a clip first")
            return
        }
        if (isLaneLocked(target.trackId)) {
            showToast("Layer is locked")
            return
        }
        viewModelScope.launch {
            val cachedUri = WebAndMediaTools.copyUriToOfflineCache(getApplication(), uri, name)
            val info = LocalMediaHelper.inspectAndThumbnail(
                context = getApplication(),
                uriString = cachedUri,
                fallbackName = name,
                fallbackKind = target.mediaKind.ifBlank { if (target.trackType == TrackType.AUDIO) "audio" else "image" },
                fallbackDurationMs = target.durationMs,
            )
            pushUndoSnapshot()
            updateCurrentProjectAndList { p ->
                val updatedClips = p.clips.map {
                    if (it.id == target.id) {
                        it.copy(
                            mediaUri = cachedUri,
                            mediaKind = info.kind,
                            thumbUri = info.thumbUri,
                            name = info.displayName,
                            durationMs = if (info.kind == "video" || info.kind == "audio") info.durationMs else it.durationMs,
                            gradientEndHex = null,
                        )
                    } else it
                }
                val maxDur = updatedClips.maxOfOrNull { it.startTimeMs + it.durationMs }?.coerceAtLeast(5000L) ?: 5000L
                p.copy(clips = updatedClips, durationMs = maxDur)
            }
            showToast("Clip media replaced")
        }
    }

    fun splitAtPlayhead() {
        val proj = _currentProject.value
        val ph = _playheadPositionMs.value
        val target = proj.clips.firstOrNull {
            it.id == _selectedClipId.value && !isLaneLocked(it.trackId) && ph > it.startTimeMs + 150L && ph < it.startTimeMs + it.durationMs - 150L
        } ?: proj.clips.lastOrNull {
            it.trackId == _activeLaneId.value && !isLaneLocked(it.trackId) && ph > it.startTimeMs + 150L && ph < it.startTimeMs + it.durationMs - 150L
        } ?: proj.clips.lastOrNull {
            !isLaneLocked(it.trackId) && ph > it.startTimeMs + 150L && ph < it.startTimeMs + it.durationMs - 150L
        }
        if (target == null) {
            showToast("Move the playhead inside an unlocked clip to split")
            return
        }
        pushUndoSnapshot()
        val firstDur = ph - target.startTimeMs
        val secondDur = target.durationMs - firstDur
        val firstHalf = target.copy(durationMs = firstDur)
        val secondHalf = target.copy(
            id = "clip_${System.currentTimeMillis()}_s",
            name = "${target.name} (2)",
            startTimeMs = ph,
            durationMs = secondDur,
        )
        val updated = proj.clips.flatMap { if (it.id == target.id) listOf(firstHalf, secondHalf) else listOf(it) }
        updateCurrentProjectAndList { p -> p.copy(clips = updated, mediaCount = updated.size) }
        _selectedClipId.value = secondHalf.id
        showToast("Clip split")
    }

    fun duplicateSelectedClip() {
        val clip = ensureSelectedClip() ?: run {
            showToast("Select a layer on timeline first")
            return
        }
        duplicateClipById(clip.id)
    }

    fun duplicateClipById(clipId: String) {
        val proj = _currentProject.value
        val clip = proj.clips.firstOrNull { it.id == clipId } ?: return
        if (isLaneLocked(clip.trackId)) {
            showToast("Layer is locked")
            return
        }
        pushUndoSnapshot()
        val desiredStart = clip.startTimeMs + clip.durationMs
        val magnetic = _magneticEnabled.value
        val copy = clip.copy(
            id = "clip_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(4)}",
            name = "${clip.name} copy",
            startTimeMs = if (magnetic) desiredStart else freeSpotOnLane(proj.clips, clip.trackId, desiredStart, clip.durationMs),
        )
        val all = if (magnetic) {
            proj.clips.flatMap { c ->
                when {
                    c.id == clip.id -> listOf(c, copy)
                    c.trackId == clip.trackId && c.startTimeMs >= desiredStart - 20L ->
                        listOf(c.copy(startTimeMs = c.startTimeMs + clip.durationMs))
                    else -> listOf(c)
                }
            }
        } else {
            proj.clips + copy
        }
        val maxDur = all.maxOf { it.startTimeMs + it.durationMs }.coerceAtLeast(5000L)
        updateCurrentProjectAndList { it.copy(clips = all, durationMs = maxDur, mediaCount = all.size) }
        _selectedClipId.value = copy.id
        _activeLane.value = copy.trackType
        _activeLaneId.value = copy.trackId
        showToast("Duplicated right after source")
    }

    fun deleteSelectedClip() {
        val clipId = _selectedClipId.value ?: run {
            showToast("Select a layer on timeline first")
            return
        }
        deleteClipById(clipId)
    }

    fun deleteClipById(clipId: String) {
        val proj = _currentProject.value
        val clip = proj.clips.firstOrNull { it.id == clipId } ?: return
        if (isLaneLocked(clip.trackId)) {
            showToast("Layer is locked")
            return
        }
        pushUndoSnapshot()
        val remaining = proj.clips.filterNot { it.id == clipId }
        val maxDur = remaining.maxOfOrNull { it.startTimeMs + it.durationMs }?.coerceAtLeast(5000L) ?: 5000L
        updateCurrentProjectAndList { p ->
            p.copy(clips = remaining, durationMs = maxDur, mediaCount = remaining.size)
        }
        if (_selectedClipId.value == clipId) {
            _selectedClipId.value = null
        }
        showToast("Deleted")
    }

    fun reorderClip(clipId: String, moveUp: Boolean) {
        val list = _currentProject.value.clips.toMutableList()
        val idx = list.indexOfFirst { it.id == clipId }
        if (idx < 0) return
        val item = list[idx]
        if (isLaneLocked(item.trackId)) {
            showToast("Layer is locked")
            return
        }
        // Swap with the nearest neighbor in the same lane so stage z-order visibly updates!
        val sameLaneIndices = list.indices.filter { list[it].trackId == item.trackId }
        val posInLane = sameLaneIndices.indexOf(idx)
        val neighborPos = if (moveUp) posInLane + 1 else posInLane - 1
        if (neighborPos !in sameLaneIndices.indices) return
        val targetIdx = sameLaneIndices[neighborPos]
        pushUndoSnapshot()
        val other = list[targetIdx]
        list[idx] = other
        list[targetIdx] = item
        updateCurrentProjectAndList { it.copy(clips = list) }
    }

    fun toggleMuteSelectedClip() {
        val clip = ensureSelectedClip() ?: run {
            showToast("Select a clip on the timeline first")
            return
        }
        if (isLaneLocked(clip.trackId)) {
            showToast("Layer is locked")
            return
        }
        pushUndoSnapshot()
        val nextVol = if (clip.volume > 0.01f) 0f else 1f
        updateClipById(clip.id) { it.copy(volume = nextVol) }
        showToast(if (nextVol == 0f) "Clip muted" else "Clip unmuted")
    }

    fun extractAudioFromSelectedClip() {
        val proj = _currentProject.value
        val clip = ensureSelectedClip()?.takeIf { it.trackType == TrackType.VIDEO || it.trackType == TrackType.OVERLAY }
            ?: proj.clips.lastOrNull {
                (it.trackType == TrackType.VIDEO || it.trackType == TrackType.OVERLAY) &&
                    _playheadPositionMs.value >= it.startTimeMs &&
                    _playheadPositionMs.value <= it.startTimeMs + it.durationMs
            }
            ?: run {
                showToast("Select a video clip to extract audio")
                return
            }
        if (isLaneLocked(clip.trackId) || isLaneLocked("A1")) {
            showToast("Unlock video and audio layers first")
            return
        }
        pushUndoSnapshot()
        val audioId = "clip_${System.currentTimeMillis()}_aud"
        val startMs = freeSpotOnLane(proj.clips, "A1", clip.startTimeMs, clip.durationMs)
        val extracted = TimelineClip(
            id = audioId,
            trackType = TrackType.AUDIO,
            trackId = "A1",
            name = "Extracted audio",
            startTimeMs = startMs,
            durationMs = clip.durationMs,
            colorHex = "#0891b2",
            gradientEndHex = "#14b8a6",
            volume = clip.volume.coerceAtLeast(0.8f),
            speed = clip.speed,
            fadeIn = clip.fadeIn,
            fadeOut = clip.fadeOut,
            mediaUri = clip.mediaUri,
            mediaKind = "audio",
            linkedGroupId = clip.linkedGroupId ?: "lnk_${System.currentTimeMillis()}",
        )
        val updated = proj.clips.map {
            if (it.id == clip.id) it.copy(volume = 0f, linkedGroupId = extracted.linkedGroupId) else it
        } + extracted
        val maxDur = updated.maxOf { it.startTimeMs + it.durationMs }.coerceAtLeast(5000L)
        updateCurrentProjectAndList { it.copy(clips = updated, durationMs = maxDur, mediaCount = updated.size) }
        _selectedClipId.value = extracted.id
        _activeLane.value = TrackType.AUDIO
        _activeLaneId.value = "A1"
        showToast("Audio extracted to A1")
    }

    fun insertFreezeFrameAtPlayhead() {
        val proj = _currentProject.value
        val ph = _playheadPositionMs.value
        val clip = ensureSelectedClip()?.takeIf { it.trackType == TrackType.VIDEO || it.trackType == TrackType.OVERLAY }
            ?: run {
                showToast("Select a video or image clip first")
                return
            }
        if (isLaneLocked(clip.trackId)) {
            showToast("Layer is locked")
            return
        }
        pushUndoSnapshot()
        val freezeDur = 2000L
        val insertAt = ph.coerceIn(clip.startTimeMs, clip.startTimeMs + clip.durationMs)
        val freezeClip = clip.copy(
            id = "clip_${System.currentTimeMillis()}_frz",
            name = "${clip.name} (Freeze)",
            startTimeMs = insertAt,
            durationMs = freezeDur,
            frozen = true,
            speed = 1f,
            volume = 0f,
        )
        val updated = if (insertAt > clip.startTimeMs + 150L && insertAt < clip.startTimeMs + clip.durationMs - 150L) {
            val left = clip.copy(durationMs = insertAt - clip.startTimeMs)
            val right = clip.copy(
                id = "clip_${System.currentTimeMillis()}_r",
                name = "${clip.name} (2)",
                startTimeMs = insertAt + freezeDur,
                durationMs = (clip.startTimeMs + clip.durationMs) - insertAt,
            )
            proj.clips.flatMap { c ->
                when {
                    c.id == clip.id -> listOf(left, freezeClip, right)
                    c.trackId == clip.trackId && c.startTimeMs >= insertAt -> listOf(c.copy(startTimeMs = c.startTimeMs + freezeDur))
                    else -> listOf(c)
                }
            }
        } else {
            val endAt = freeSpotOnLane(proj.clips, clip.trackId, clip.startTimeMs + clip.durationMs, freezeDur)
            proj.clips + freezeClip.copy(startTimeMs = endAt)
        }
        val maxDur = updated.maxOf { it.startTimeMs + it.durationMs }.coerceAtLeast(5000L)
        updateCurrentProjectAndList { it.copy(clips = updated, durationMs = maxDur, mediaCount = updated.size) }
        _selectedClipId.value = freezeClip.id
        showToast("2.0s freeze frame inserted")
    }

    fun rotateSelectedClip90() {
        val clip = ensureSelectedClip() ?: return
        if (isLaneLocked(clip.trackId)) {
            showToast("Layer is locked")
            return
        }
        updateSelectedClip(pushUndo = true) { c ->
            val next = ((c.rotation + 90f) + 540f) % 360f - 180f
            c.copy(rotation = next)
        }
    }

    fun deleteSideAtPlayhead(keepRight: Boolean) {
        val proj = _currentProject.value
        val ph = _playheadPositionMs.value
        val clip = ensureSelectedClip() ?: run {
            showToast("Select a clip first")
            return
        }
        if (isLaneLocked(clip.trackId)) {
            showToast("Layer is locked")
            return
        }
        if (ph <= clip.startTimeMs + 150L || ph >= clip.startTimeMs + clip.durationMs - 150L) {
            showToast("Move the playhead inside the clip first")
            return
        }
        pushUndoSnapshot()
        val magnetic = _magneticEnabled.value
        val oldStart = clip.startTimeMs
        val oldEnd = clip.startTimeMs + clip.durationMs
        val cutDur = if (keepRight) ph - oldStart else oldEnd - ph
        val trimmed = if (keepRight) {
            val newDur = oldEnd - ph
            clip.copy(startTimeMs = if (magnetic) oldStart else ph, durationMs = newDur)
        } else {
            clip.copy(durationMs = ph - oldStart)
        }
        val updated = proj.clips.map { c ->
            when {
                c.id == clip.id -> trimmed
                magnetic && c.trackId == clip.trackId && c.startTimeMs >= oldEnd - 20L ->
                    c.copy(startTimeMs = (c.startTimeMs - cutDur).coerceAtLeast(0L))
                else -> c
            }
        }
        updateCurrentProjectAndList { it.copy(clips = updated) }
        showToast(if (keepRight) "Deleted left of playhead" else "Deleted right of playhead")
    }

    fun applyFxOrFilterToAll(fxKey: String, fxRange: Float, fxSpeed: Float) {
        val proj = _currentProject.value
        val targets = proj.clips.filter { (it.trackType == TrackType.VIDEO || it.trackType == TrackType.OVERLAY) && !isLaneLocked(it.trackId) }
        if (targets.isEmpty()) {
            showToast("No unlocked video clips to update")
            return
        }
        pushUndoSnapshot()
        val updated = proj.clips.map { c ->
            if ((c.trackType == TrackType.VIDEO || c.trackType == TrackType.OVERLAY) && !isLaneLocked(c.trackId)) {
                c.copy(fx = fxKey, filterName = fxKey, fxRange = fxRange, fxSpeed = fxSpeed)
            } else {
                c
            }
        }
        updateCurrentProjectAndList { it.copy(clips = updated) }
        showToast("Applied to ${targets.size} clip(s)")
    }

    fun toggleClipVisibility(clipId: String) {
        pushUndoSnapshot()
        updateCurrentProjectAndList { p ->
            p.copy(clips = p.clips.map { if (it.id == clipId) it.copy(visible = !it.visible) else it })
        }
    }

    fun undo() {
        if (undoStack.isEmpty()) return
        val prev = undoStack.removeAt(undoStack.lastIndex)
        redoStack.add(currentSnapshot())
        _canUndo.value = undoStack.isNotEmpty()
        _canRedo.value = redoStack.isNotEmpty()
        val maxDur = prev.clips.maxOfOrNull { it.startTimeMs + it.durationMs }?.coerceAtLeast(5000L) ?: 5000L
        updateCurrentProjectAndList { p ->
            p.copy(
                clips = prev.clips,
                extraVideoTracks = prev.extraVideoTracks,
                laneMeta = prev.laneMeta,
                durationMs = maxDur,
                mediaCount = prev.clips.size,
            )
        }
        _selectedClipId.value = prev.selectedClipId
        showToast("Undo")
    }

    fun redo() {
        if (redoStack.isEmpty()) return
        val next = redoStack.removeAt(redoStack.lastIndex)
        undoStack.add(currentSnapshot())
        _canUndo.value = undoStack.isNotEmpty()
        _canRedo.value = redoStack.isNotEmpty()
        val maxDur = next.clips.maxOfOrNull { it.startTimeMs + it.durationMs }?.coerceAtLeast(5000L) ?: 5000L
        updateCurrentProjectAndList { p ->
            p.copy(
                clips = next.clips,
                extraVideoTracks = next.extraVideoTracks,
                laneMeta = next.laneMeta,
                durationMs = maxDur,
                mediaCount = next.clips.size,
            )
        }
        _selectedClipId.value = next.selectedClipId
        showToast("Redo")
    }

    fun updateSelectedClip(pushUndo: Boolean = false, transform: (TimelineClip) -> TimelineClip) {
        val clipId = _selectedClipId.value ?: return
        updateClipById(clipId, pushUndo, transform)
    }

    fun updateClipById(clipId: String, pushUndo: Boolean = false, transform: (TimelineClip) -> TimelineClip) {
        if (pushUndo) pushUndoSnapshot()
        updateCurrentProjectAndList { p ->
            val updated = p.clips.map { if (it.id == clipId) transform(it) else it }
            val maxDur = updated.maxOfOrNull { it.startTimeMs + it.durationMs }?.coerceAtLeast(5000L) ?: 5000L
            p.copy(clips = updated, durationMs = maxDur)
        }
    }

    fun commitUndoSnapshot() {
        pushUndoSnapshot()
    }

    fun toggleKeyframeAtPlayhead() {
        val clip = ensureSelectedClip() ?: run {
            showToast("Select a clip first")
            return
        }
        val ph = _playheadPositionMs.value
        val rel = (ph - clip.startTimeMs).coerceIn(0L, clip.durationMs)
        val existing = clip.keyframes.firstOrNull { abs(it.timeOffsetMs - rel) <= 80L }
        if (existing != null) {
            removeKeyframeById(existing.id)
        } else {
            addOrUpdateKeyframeAtPlayhead()
        }
    }

    fun addOrUpdateKeyframeAtPlayhead() {
        val clip = ensureSelectedClip() ?: run {
            showToast("Select a clip first")
            return
        }
        val ph = _playheadPositionMs.value
        val rel = (ph - clip.startTimeMs).coerceIn(0L, clip.durationMs)
        val pose = interpolateClipKeyframes(clip, ph)
        addOrUpdateKeyframeOnClip(
            clipId = clip.id,
            timeOffsetMs = rel,
            x = pose.x,
            y = pose.y,
            scale = pose.scale,
            rotation = pose.rotation,
            opacity = pose.opacity,
            volume = pose.volume,
        )
        showToast("Keyframe set @ ${"%.2f".format(java.util.Locale.US, rel / 1000f)}s")
    }

    fun addOrUpdateKeyframeOnClip(
        clipId: String,
        timeOffsetMs: Long,
        x: Float? = null,
        y: Float? = null,
        scale: Float? = null,
        rotation: Float? = null,
        opacity: Float? = null,
        volume: Float? = null,
    ) {
        updateClipById(clipId, pushUndo = true) { c ->
            val clampedOff = timeOffsetMs.coerceIn(0L, c.durationMs.coerceAtLeast(1L))
            val curPose = interpolateClipKeyframes(c, c.startTimeMs + clampedOff)
            val existing = c.keyframes.firstOrNull { abs(it.timeOffsetMs - clampedOff) <= 80L }
            val nextKf = ClipKeyframe(
                id = existing?.id ?: "kf_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(4)}",
                timeOffsetMs = clampedOff,
                x = (x ?: curPose.x).coerceIn(0f, 100f),
                y = (y ?: curPose.y).coerceIn(0f, 100f),
                scale = (scale ?: curPose.scale).coerceIn(25f, 300f),
                rotation = rotation ?: curPose.rotation,
                opacity = (opacity ?: curPose.opacity).coerceIn(0f, 1f),
                volume = (volume ?: curPose.volume).coerceIn(0f, 2f),
            )
            val merged = (c.keyframes.filterNot { it.id == nextKf.id } + nextKf).sortedBy { it.timeOffsetMs }
            c.copy(keyframes = merged)
        }
    }

    fun removeKeyframeById(kfId: String) {
        val clipId = _selectedClipId.value ?: return
        updateClipById(clipId, pushUndo = true) { c ->
            c.copy(keyframes = c.keyframes.filterNot { it.id == kfId })
        }
        showToast("Keyframe removed")
    }

    fun removeKeyframeNearOffset(clipId: String, timeOffsetMs: Long): Boolean {
        val clip = _currentProject.value.clips.firstOrNull { it.id == clipId } ?: return false
        val target = clip.keyframes.minByOrNull { abs(it.timeOffsetMs - timeOffsetMs) }
            ?.takeIf { abs(it.timeOffsetMs - timeOffsetMs) <= 250L } ?: return false
        updateClipById(clipId, pushUndo = true) { c ->
            c.copy(keyframes = c.keyframes.filterNot { it.id == target.id })
        }
        return true
    }

    fun jumpToKeyframe(next: Boolean) {
        val clip = ensureSelectedClip() ?: return
        if (clip.keyframes.isEmpty()) return
        val rel = (_playheadPositionMs.value - clip.startTimeMs).coerceIn(0L, clip.durationMs)
        val sorted = clip.keyframes.sortedBy { it.timeOffsetMs }
        val target = if (next) {
            sorted.firstOrNull { it.timeOffsetMs > rel + 80L } ?: sorted.first()
        } else {
            sorted.lastOrNull { it.timeOffsetMs < rel - 80L } ?: sorted.last()
        }
        seekTo(clip.startTimeMs + target.timeOffsetMs)
    }

    fun clearKeyframesOnSelected() {
        val clip = ensureSelectedClip() ?: return
        if (clip.keyframes.isEmpty()) return
        updateClipById(clip.id, pushUndo = true) { it.copy(keyframes = emptyList()) }
        showToast("Cleared all keyframes")
    }

    fun updateClipTiming(
        clipId: String,
        newStartMs: Long,
        newDurationMs: Long,
        pushUndo: Boolean = false,
    ) {
        if (pushUndo) pushUndoSnapshot()
        val safeStart = newStartMs.coerceAtLeast(0L)
        val safeDur = newDurationMs.coerceAtLeast(200L)
        updateCurrentProjectAndList { p ->
            val updated = p.clips.map { c ->
                if (c.id == clipId) c.copy(startTimeMs = safeStart, durationMs = safeDur) else c
            }
            val maxDur = updated.maxOfOrNull { it.startTimeMs + it.durationMs }?.coerceAtLeast(5000L) ?: 5000L
            p.copy(clips = updated, durationMs = maxDur)
        }
    }

    fun changeSelectedClipSpeedWithRipple(newSpeed: Float, srcDurationMs: Long) {
        val clipId = _selectedClipId.value ?: return
        val clamped = newSpeed.coerceIn(0.1f, 100f)
        val p = _currentProject.value
        val cur = p.clips.firstOrNull { it.id == clipId } ?: return
        val oldEnd = cur.startTimeMs + cur.durationMs
        val newDur = (srcDurationMs / clamped).roundToLong().coerceAtLeast(200L)
        val delta = newDur - cur.durationMs
        pushUndoSnapshot()
        val updated = p.clips.map { c ->
            when {
                c.id == clipId -> c.copy(speed = clamped, durationMs = newDur)
                c.trackId == cur.trackId && abs(delta) >= 10L && c.startTimeMs >= oldEnd - 10L ->
                    c.copy(startTimeMs = (c.startTimeMs + delta).coerceAtLeast(0L))
                else -> c
            }
        }
        val maxDur = updated.maxOfOrNull { it.startTimeMs + it.durationMs }?.coerceAtLeast(5000L) ?: 5000L
        updateCurrentProjectAndList { it.copy(clips = updated, durationMs = maxDur) }
    }

    fun resetSelectedAdjustments(includeFx: Boolean = false) {
        val clipId = _selectedClipId.value ?: return
        pushUndoSnapshot()
        updateCurrentProjectAndList { p ->
            p.copy(
                clips = p.clips.map { c ->
                    if (c.id != clipId) c
                    else c.copy(
                        brightness = 100,
                        contrast = 100,
                        saturate = 100,
                        brilliance = 0,
                        sharpen = 0,
                        clarity = 0,
                        graphs = 0,
                        highlights = 0,
                        shadows = 0,
                        whites = 0,
                        blacks = 0,
                        temp = 0,
                        hueAdj = 0,
                        fadeAdj = 0,
                        vignette = 0,
                        grainAdj = 0,
                        hslH = 0,
                        hslS = 0,
                        hslL = 0,
                        fx = if (includeFx) "none" else c.fx,
                    )
                },
            )
        }
        showToast("Adjustments reset")
    }

    fun applySmartAdjustToSelected() {
        updateSelectedClip(pushUndo = true) { c ->
            c.copy(
                brightness = 106,
                contrast = 112,
                saturate = 114,
                brilliance = 18,
                sharpen = 22,
                clarity = 16,
                highlights = 8,
                shadows = 20,
                whites = 6,
                blacks = 4,
                temp = 4,
                graphs = 10,
            )
        }
        showToast("Smart look applied")
    }

    fun applyAdjustmentsToAll() {
        val src = _selectedClipId.value?.let { id -> _currentProject.value.clips.firstOrNull { it.id == id } } ?: return
        pushUndoSnapshot()
        var count = 0
        updateCurrentProjectAndList { p ->
            p.copy(
                clips = p.clips.map { x ->
                    if (x.id == src.id || x.trackType == TrackType.AUDIO) x
                    else {
                        count++
                        x.copy(
                            brightness = src.brightness,
                            contrast = src.contrast,
                            saturate = src.saturate,
                            brilliance = src.brilliance,
                            sharpen = src.sharpen,
                            clarity = src.clarity,
                            graphs = src.graphs,
                            highlights = src.highlights,
                            shadows = src.shadows,
                            whites = src.whites,
                            blacks = src.blacks,
                            temp = src.temp,
                            hueAdj = src.hueAdj,
                            fadeAdj = src.fadeAdj,
                            vignette = src.vignette,
                            grainAdj = src.grainAdj,
                            hslH = src.hslH,
                            hslS = src.hslS,
                            hslL = src.hslL,
                        )
                    }
                },
            )
        }
        showToast("Applied adjustments to $count clip${if (count == 1) "" else "s"}")
    }

    fun toggleLinkSelectedClip() {
        val cur = ensureSelectedClip() ?: return
        val nextGroup = if (cur.linkedGroupId == null) "grp_${System.currentTimeMillis()}" else null
        updateSelectedClip(pushUndo = true) { it.copy(linkedGroupId = nextGroup) }
        showToast(if (nextGroup != null) "Clip linked" else "Clip unlinked")
    }

    fun generateAiCaptions(topic: String, language: String) {
        if (_isGeneratingCaptions.value) return
        val eff = effectiveAiConfigForCurrentProject()
        if (eff.apiKey.isBlank()) {
            showToast("Add your Gemini API key in AI Settings first")
            return
        }
        val cleanTopic = topic.trim().ifEmpty { _currentProject.value.title }
        val totalSec = (_currentProject.value.durationMs.coerceAtLeast(8000L) / 1000.0)
        _isGeneratingCaptions.value = true
        viewModelScope.launch {
            val prompt = buildString {
                append("Write 4 short punchy video caption segments for \"$cleanTopic\" spanning 0 to ${"%.1f".format(totalSec)}s")
                if (language.isNotBlank() && !language.startsWith("Original")) append(" in $language")
                append(". Reply ONLY with a raw JSON array: [{\"start\":0,\"dur\":2.5,\"text\":\"...\"}]")
            }
            val msg = listOf(ChatMessage(id = "cap_req", role = ChatRole.USER, text = prompt))
            val result = GeminiByokClient.generateChatReply(
                apiKey = eff.apiKey,
                selectedModelId = eff.model,
                systemInstruction = "Return strictly valid JSON array of caption segments with start, dur, and text.",
                history = msg,
                webSearch = false,
                maxTokens = 1024,
                temperature = 0.6f,
            )
            _isGeneratingCaptions.value = false
            if (!result.ok) {
                showToast(result.text.take(80))
                return@launch
            }
            val jsonMatch = Regex("\\[[\\s\\S]*\\]").find(result.text)?.value ?: result.text
            try {
                val arr = JSONArray(jsonMatch)
                if (arr.length() == 0) {
                    showToast("No captions returned")
                    return@launch
                }
                pushUndoSnapshot()
                val newClips = buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val startMs = ((obj.optDouble("start", i * 2.5)) * 1000.0).toLong().coerceAtLeast(0L)
                        val durMs = ((obj.optDouble("dur", 2.5)) * 1000.0).toLong().coerceAtLeast(800L)
                        val txt = obj.optString("text", "").trim()
                        if (txt.isEmpty()) continue
                        add(
                            TimelineClip(
                                id = "clip_cap_${System.currentTimeMillis()}_$i",
                                trackType = TrackType.TEXT,
                                trackId = "T1",
                                name = "caption",
                                startTimeMs = startMs,
                                durationMs = durMs,
                                colorHex = "#9333ea",
                                textContent = txt,
                                fontSize = 28,
                                textColor = "#ffffff",
                                textBg = "rgba(2,6,23,.72)",
                                y = 82f,
                            ),
                        )
                    }
                }
                if (newClips.isEmpty()) {
                    showToast("Could not parse captions")
                    return@launch
                }
                updateCurrentProjectAndList { p ->
                    val all = p.clips + newClips
                    val maxDur = all.maxOf { it.startTimeMs + it.durationMs }.coerceAtLeast(5000L)
                    p.copy(clips = all, durationMs = maxDur, mediaCount = all.size)
                }
                _selectedClipId.value = newClips.last().id
                _activeLane.value = TrackType.TEXT
                _activeLaneId.value = "T1"
                showToast("Added ${newClips.size} AI captions")
            } catch (_: Exception) {
                showToast("AI returned non-JSON captions — try again")
            }
        }
    }

    fun openPosterInWorkspace(title: String, localUri: String, aspectRatio: String) {
        val clip = TimelineClip(
            id = "poster_${System.currentTimeMillis()}",
            trackType = TrackType.VIDEO,
            trackId = "V1",
            name = title.ifBlank { "AI Poster" }.take(28),
            startTimeMs = 0L,
            durationMs = 5000L,
            colorHex = "#6366f1",
            mediaUri = localUri,
        )
        createNewProject(
            title = title.ifBlank { "AI Poster" },
            folder = filterFolder.value.ifBlank { "General" },
            aspectRatio = aspectRatio,
            initialDurationMs = 5000L,
            seedClips = listOf(clip),
        )
        _selectedClipId.value = clip.id
        showToast("Poster opened in Workspace")
    }

    fun openCaptionsInWorkspace(
        title: String,
        mediaUri: String?,
        lines: List<GeminiByokClient.StudioCaptionLine>,
        textColorHex: String,
        textBg: String,
        fontSize: Int,
        yPos: Float,
    ) {
        val clips = mutableListOf<TimelineClip>()
        val totalMs = ((lines.maxOfOrNull { it.endSec } ?: 10f) * 1000f).toLong().coerceAtLeast(5000L)
        if (!mediaUri.isNullOrBlank()) {
            val lowUri = mediaUri.lowercase()
            val isAudioOnly = lowUri.endsWith(".mp3") || lowUri.endsWith(".m4a") || lowUri.endsWith(".wav") || lowUri.endsWith(".ogg") || lowUri.endsWith(".opus")
            val isImageOnly = lowUri.endsWith(".jpg") || lowUri.endsWith(".jpeg") || lowUri.endsWith(".png") || lowUri.endsWith(".webp")
            val kind = when {
                isAudioOnly -> "audio"
                isImageOnly -> "image"
                else -> "video"
            }
            clips.add(
                TimelineClip(
                    id = "cap_bg_${System.currentTimeMillis()}",
                    trackType = if (isAudioOnly) TrackType.AUDIO else TrackType.VIDEO,
                    trackId = if (isAudioOnly) "A1" else "V1",
                    name = if (isAudioOnly) "Caption Audio" else "Video / Cover",
                    startTimeMs = 0L,
                    durationMs = totalMs,
                    colorHex = if (isAudioOnly) "#0891b2" else "#334155",
                    mediaUri = mediaUri,
                    mediaKind = kind,
                ),
            )
        }
        lines.forEachIndexed { idx, l ->
            val sMs = (l.startSec * 1000f).toLong().coerceAtLeast(0L)
            val dMs = ((l.endSec - l.startSec) * 1000f).toLong().coerceAtLeast(600L)
            clips.add(
                TimelineClip(
                    id = "cap_t_${System.currentTimeMillis()}_$idx",
                    trackType = TrackType.TEXT,
                    trackId = "T1",
                    name = l.text.take(20),
                    startTimeMs = sMs,
                    durationMs = dMs,
                    colorHex = "#9333ea",
                    textContent = l.text,
                    textColor = textColorHex,
                    textBg = textBg,
                    fontSize = fontSize.coerceIn(14, 48),
                    y = yPos.coerceIn(15f, 92f),
                ),
            )
        }
        createNewProject(
            title = title,
            folder = filterFolder.value.ifBlank { "General" },
            aspectRatio = "9:16",
            initialDurationMs = totalMs,
            seedClips = clips,
        )
        showToast("Imported ${lines.size} captions to T1")
    }

    fun createVideoFromBrief(
        title: String,
        prompt: String,
        aspect: String,
        durationPref: String,
        onReady: () -> Unit,
    ) {
        val eff = effectiveAiConfigForCurrentProject()
        showToast("Building storyboard...")
        viewModelScope.launch {
            val sb = GeminiByokClient.generateVideoStoryboard(
                apiKey = eff.apiKey,
                selectedModelId = eff.model,
                title = title,
                prompt = prompt,
                aspect = aspect,
                durationPref = durationPref,
            )
            val maxDur = sb.scenes.maxOfOrNull { it.startTimeMs + it.durationMs }?.coerceAtLeast(5000L) ?: 15_000L
            val noteMsg = ChatMessage(
                id = "sb_ai_${System.currentTimeMillis()}",
                role = ChatRole.AI,
                text = buildString {
                    appendLine(if (sb.usedAi) "AI Director Storyboard Ready" else "Starter Storyboard Ready")
                    appendLine()
                    appendLine(sb.directorSummary)
                    if (sb.script.isNotBlank()) {
                        appendLine()
                        appendLine("Script:")
                        append(sb.script)
                    }
                }.trim(),
            )
            createNewProject(
                title = sb.title,
                folder = filterFolder.value.ifBlank { "General" },
                aspectRatio = aspect,
                initialDurationMs = maxDur,
                seedClips = sb.scenes,
                initialMessages = 1,
            )
            updateCurrentProjectAndList { p ->
                p.copy(
                    messages = listOf(noteMsg),
                    messageCount = 1,
                    scripts = if (sb.script.isNotBlank()) {
                        listOf(ScriptNote("sc_sb_${System.currentTimeMillis()}", "${sb.title} Script", "script", sb.script))
                    } else {
                        p.scripts
                    },
                )
            }
            sb.scenes.firstOrNull()?.let { _selectedClipId.value = it.id }
            showToast(if (sb.usedAi) "AI storyboard ready!" else "Starter storyboard created")
            onReady()
        }
    }
}
