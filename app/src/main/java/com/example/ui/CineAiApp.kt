package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.data.AppPage
import com.example.ui.components.NewProjectModal
import com.example.ui.components.StudioIcons
import com.example.ui.components.VideoGeneratorModal
import com.example.ui.screens.AboutPage
import com.example.ui.screens.AiClipperScreen
import com.example.ui.screens.AiPosterScreen
import com.example.ui.screens.AiSettingsPage
import com.example.ui.screens.AutoCaptionsScreen
import com.example.ui.screens.DocsPage
import com.example.ui.screens.EditorScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProfilePage
import com.example.ui.screens.TrashPage
import com.example.ui.screens.UpdatesPage
import com.example.ui.theme.AccentGradient
import com.example.ui.theme.CineAiStudioTheme
import com.example.ui.theme.LocalStudioPalette
import com.example.viewmodel.EditorViewModel
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CineAiApp(
    editorViewModel: EditorViewModel = viewModel(),
) {
    val isLightTheme by editorViewModel.isLightTheme.collectAsStateWithLifecycle()

    CineAiStudioTheme(isLight = isLightTheme) {
        val navController = rememberNavController()
        val palette = LocalStudioPalette.current
        val activePage by editorViewModel.activePage.collectAsStateWithLifecycle()
        val folders by editorViewModel.folders.collectAsStateWithLifecycle()
        val toastMessage by editorViewModel.toastMessage.collectAsStateWithLifecycle()
        val updateState by editorViewModel.updateState.collectAsStateWithLifecycle()
        val openProjectEvent by editorViewModel.openProjectEvent.collectAsStateWithLifecycle()
        val imeVisible = WindowInsets.isImeVisible

        var showNewProjectModal by remember { mutableStateOf(false) }
        var showDocsVideoGenModal by remember { mutableStateOf(false) }
        var newProjectInitialFolder by remember { mutableStateOf("General") }

        LaunchedEffect(openProjectEvent) {
            val targetId = openProjectEvent
            if (!targetId.isNullOrBlank()) {
                if (editorViewModel.openProjectById(targetId)) {
                    editorViewModel.openPage(AppPage.HOME)
                    if (navController.currentDestination?.route != "editor") {
                        navController.navigate("editor")
                    }
                }
                editorViewModel.clearOpenProjectEvent()
            }
        }

        LaunchedEffect(toastMessage) {
            if (toastMessage != null) {
                delay(2400L)
                editorViewModel.clearToast()
            }
        }

        Box(modifier = Modifier.fillMaxSize()) {
        NavHost(navController = navController, startDestination = "shell") {
            composable("shell") {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val isWideScreen = maxWidth >= 840.dp
                    val inClipper = activePage == AppPage.CLIPPER

                    Row(modifier = Modifier.fillMaxSize()) {
                        // Wide-screen left rail (#sideBarEl) — hidden in full-bleed AI Clipper
                        if (isWideScreen && !inClipper) {
                            StudioSideBar(
                                activePage = activePage,
                                onSelectPage = { editorViewModel.openPage(it) },
                                onNewProject = {
                                    newProjectInitialFolder = editorViewModel.filterFolder.value.ifBlank { "General" }
                                    showNewProjectModal = true
                                },
                            )
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        ) {
                            when (activePage) {
                                AppPage.HOME -> HomeScreen(
                                    viewModel = editorViewModel,
                                    isWideScreen = isWideScreen,
                                    onOpenNewProjectModal = { folder ->
                                        newProjectInitialFolder = folder.ifBlank { "General" }
                                        showNewProjectModal = true
                                    },
                                    onNavigateToEditor = { navController.navigate("editor") },
                                    onOpenPage = { editorViewModel.openPage(it) },
                                )
                                AppPage.TRASH -> TrashPage(
                                    viewModel = editorViewModel,
                                    isWideScreen = isWideScreen,
                                    onBack = { editorViewModel.openPage(AppPage.HOME) },
                                )
                                AppPage.AI -> AiSettingsPage(
                                    viewModel = editorViewModel,
                                    isWideScreen = isWideScreen,
                                    onBack = { editorViewModel.openPage(AppPage.HOME) },
                                    onOpenProfile = { editorViewModel.openPage(AppPage.PROFILE) },
                                )
                                AppPage.DOCS -> DocsPage(
                                    isWideScreen = isWideScreen,
                                    onBack = { editorViewModel.openPage(AppPage.HOME) },
                                    onOpenPage = { editorViewModel.openPage(it) },
                                    onOpenVideoGenerator = { showDocsVideoGenModal = true },
                                )
                                AppPage.ABOUT -> AboutPage(
                                    isWideScreen = isWideScreen,
                                    updateState = updateState,
                                    onCheckUpdates = { editorViewModel.checkForUpdates(manual = true) },
                                    onOpenUpdatesPage = { editorViewModel.openPage(AppPage.UPDATES) },
                                    onInstallUpdate = { editorViewModel.openReleaseUpdate() },
                                    onBack = { editorViewModel.openPage(AppPage.HOME) },
                                    onOpenDocs = { editorViewModel.openPage(AppPage.DOCS) },
                                )
                                AppPage.UPDATES -> UpdatesPage(
                                    viewModel = editorViewModel,
                                    isWideScreen = isWideScreen,
                                    onBack = { editorViewModel.openPage(AppPage.ABOUT) },
                                )
                                AppPage.PROFILE -> ProfilePage(
                                    viewModel = editorViewModel,
                                    isWideScreen = isWideScreen,
                                    onBack = { editorViewModel.openPage(AppPage.HOME) },
                                )
                                AppPage.POSTER -> AiPosterScreen(
                                    viewModel = editorViewModel,
                                    isWideScreen = isWideScreen,
                                    onBack = { editorViewModel.openPage(AppPage.HOME) },
                                    onOpenInWorkspace = {
                                        editorViewModel.openPage(AppPage.HOME)
                                        navController.navigate("editor")
                                    },
                                )
                                AppPage.CAPTIONS -> AutoCaptionsScreen(
                                    viewModel = editorViewModel,
                                    isWideScreen = isWideScreen,
                                    onBack = { editorViewModel.openPage(AppPage.HOME) },
                                    onOpenInWorkspace = {
                                        editorViewModel.openPage(AppPage.HOME)
                                        navController.navigate("editor")
                                    },
                                )
                                AppPage.CLIPPER -> AiClipperScreen(
                                    viewModel = editorViewModel,
                                    onBackToHome = { editorViewModel.openPage(AppPage.HOME) },
                                    onSavedToWorkspace = {
                                        editorViewModel.openPage(AppPage.HOME)
                                        navController.navigate("editor")
                                    },
                                )
                            }

                            // Compact bottom navigation bar (#mobileTabsEl) — hidden in full-bleed AI Clipper or while IME keyboard is open
                            if (!isWideScreen && !inClipper && !imeVisible) {
                                StudioBottomTabs(
                                    activePage = activePage,
                                    onSelectPage = { editorViewModel.openPage(it) },
                                    onNewProject = {
                                        newProjectInitialFolder = editorViewModel.filterFolder.value.ifBlank { "General" }
                                        showNewProjectModal = true
                                    },
                                    modifier = Modifier.align(Alignment.BottomCenter),
                                )
                            }

                        }
                    }
                }
            }

            composable("editor") {
                EditorScreen(
                    viewModel = editorViewModel,
                    onBack = { navController.popBackStack() },
                )
            }
        }

            // Global floating toast (#toastEl) visible across Home, Settings, and Editor
            androidx.compose.animation.AnimatedVisibility(
                visible = toastMessage != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .imePadding()
                    .padding(bottom = if (imeVisible) 18.dp else 86.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(13.dp),
                    color = palette.toastBg,
                    border = BorderStroke(1.dp, palette.line2),
                    shadowElevation = 6.dp,
                ) {
                    Text(
                        text = toastMessage.orEmpty(),
                        color = palette.txt,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 15.dp, vertical = 10.dp),
                    )
                }
            }
        }

        if (showNewProjectModal) {
            NewProjectModal(
                defaultName = editorViewModel.nextUntitledProjectName(),
                folders = folders,
                initialFolder = newProjectInitialFolder,
                onAddFolder = { editorViewModel.addFolder(it) },
                onCreate = { name, folder ->
                    showNewProjectModal = false
                    editorViewModel.createNewProject(name, folder = folder)
                    editorViewModel.openPage(AppPage.HOME)
                    navController.navigate("editor")
                },
                onDismiss = { showNewProjectModal = false },
            )
        }

        if (showDocsVideoGenModal) {
            VideoGeneratorModal(
                onGenerate = { title, prompt, aspect, duration ->
                    showDocsVideoGenModal = false
                    editorViewModel.createVideoFromBrief(
                        title = title,
                        prompt = prompt,
                        aspect = aspect,
                        durationPref = duration,
                        onReady = {
                            editorViewModel.openPage(AppPage.HOME)
                            navController.navigate("editor")
                        },
                    )
                },
                onDismiss = { showDocsVideoGenModal = false },
            )
        }
    }
}

@Composable
private fun StudioBottomTabs(
    activePage: AppPage,
    onSelectPage: (AppPage) -> Unit,
    onNewProject: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalStudioPalette.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (palette.isLight) 10.dp else 16.dp,
                ambientColor = Color.Black.copy(alpha = if (palette.isLight) 0.08f else 0.45f),
                spotColor = Color.Black.copy(alpha = if (palette.isLight) 0.08f else 0.45f),
            )
            .background(palette.navBg),
    ) {
        HorizontalDivider(thickness = 1.dp, color = palette.navBorder)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            MobileTabItem(
                label = "Home",
                icon = StudioIcons.Home,
                active = activePage == AppPage.HOME ||
                    activePage == AppPage.POSTER ||
                    activePage == AppPage.CAPTIONS ||
                    activePage == AppPage.CLIPPER,
                onClick = { onSelectPage(AppPage.HOME) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("m_home_btn"),
            )
            // Exact #mNewBtn highlighted pill button (gradient in dark, #111827 in light)
            val newBgMod = if (palette.newBtnSolid != null) {
                Modifier.background(palette.newBtnSolid)
            } else {
                Modifier.background(Brush.linearGradient(AccentGradient))
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(18.dp))
                    .then(newBgMod)
                    .clickable(onClick = onNewProject)
                    .padding(horizontal = 4.dp, vertical = 8.dp)
                    .testTag("m_new_btn"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Icon(StudioIcons.Plus, contentDescription = "New", tint = Color.White, modifier = Modifier.size(18.dp))
                Text("NEW", fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.4.sp, color = Color.White, maxLines = 1)
            }
            MobileTabItem(
                label = "Docs",
                icon = StudioIcons.File,
                active = activePage == AppPage.DOCS,
                onClick = { onSelectPage(AppPage.DOCS) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("m_docs_btn"),
            )
            MobileTabItem(
                label = "AI",
                icon = StudioIcons.Sliders,
                active = activePage == AppPage.AI,
                onClick = { onSelectPage(AppPage.AI) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("m_settings_btn"),
            )
            MobileTabItem(
                label = "Trash",
                icon = StudioIcons.Trash,
                active = activePage == AppPage.TRASH,
                onClick = { onSelectPage(AppPage.TRASH) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("m_trash_btn"),
            )
            MobileTabItem(
                label = "About",
                icon = StudioIcons.Info,
                active = activePage == AppPage.ABOUT || activePage == AppPage.UPDATES,
                onClick = { onSelectPage(AppPage.ABOUT) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("m_about_btn"),
            )
        }
    }
}

@Composable
private fun MobileTabItem(
    label: String,
    icon: ImageVector,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalStudioPalette.current
    val tint = if (active) palette.navActiveTxt else palette.navInactiveTxt
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (active) palette.navActiveBg else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(18.dp))
        Text(
            text = label.uppercase(),
            fontSize = 9.5.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.4.sp,
            color = tint,
            maxLines = 1,
        )
    }
}

@Composable
private fun StudioSideBar(
    activePage: AppPage,
    onSelectPage: (AppPage) -> Unit,
    onNewProject: () -> Unit,
) {
    val palette = LocalStudioPalette.current
    Row(modifier = Modifier.fillMaxHeight()) {
        Column(
            modifier = Modifier
                .width(76.dp)
                .fillMaxHeight()
                .background(palette.sideBg)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            SideBarItem("Home", StudioIcons.Home, activePage == AppPage.HOME) { onSelectPage(AppPage.HOME) }
            SideBarItem("New", StudioIcons.Plus, false, onNewProject)
            Spacer(modifier = Modifier.weight(1f))
            SideBarItem("AI", StudioIcons.Sliders, activePage == AppPage.AI) { onSelectPage(AppPage.AI) }
            SideBarItem("Docs", StudioIcons.File, activePage == AppPage.DOCS) { onSelectPage(AppPage.DOCS) }
            SideBarItem("Trash", StudioIcons.Trash, activePage == AppPage.TRASH) { onSelectPage(AppPage.TRASH) }
            SideBarItem("About", StudioIcons.Info, activePage == AppPage.ABOUT || activePage == AppPage.UPDATES) { onSelectPage(AppPage.ABOUT) }
        }
        Box(
            modifier = Modifier
                .width(1.dp)
                .fillMaxHeight()
                .background(palette.line),
        )
    }
}

@Composable
private fun SideBarItem(
    label: String,
    icon: ImageVector,
    active: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalStudioPalette.current
    val bgMod = if (active) {
        Modifier.background(Brush.linearGradient(AccentGradient))
    } else {
        Modifier
    }
    val tint = if (active) Color.White else palette.navInactiveTxt
    Column(
        modifier = Modifier
            .width(58.dp)
            .clip(RoundedCornerShape(16.dp))
            .then(bgMod)
            .clickable(onClick = onClick)
            .padding(top = 9.dp, bottom = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(18.dp))
        Text(label.uppercase(), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp, color = tint)
    }
}
