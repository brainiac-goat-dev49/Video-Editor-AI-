package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppPage
import com.example.data.AppPermissionsHelper
import com.example.data.ProjectSort
import com.example.data.VideoProject
import com.example.ui.components.FilterModal
import com.example.ui.components.PermissionsConsentModal
import com.example.ui.components.RenameProjectModal
import com.example.ui.components.StudioIcons
import com.example.ui.components.VideoGeneratorModal
import com.example.ui.theme.FolderPlaceholderGradients
import com.example.ui.theme.LocalStudioPalette
import com.example.ui.theme.RowPlaceholderGradients
import com.example.viewmodel.EditorViewModel
import java.text.DateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    viewModel: EditorViewModel,
    isWideScreen: Boolean,
    onOpenNewProjectModal: (initialFolder: String) -> Unit,
    onNavigateToEditor: () -> Unit,
    onOpenPage: (AppPage) -> Unit,
) {
    val palette = LocalStudioPalette.current
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val isLightTheme by viewModel.isLightTheme.collectAsStateWithLifecycle()
    val isSearchOpen by viewModel.isSearchOpen.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val filterFolder by viewModel.filterFolder.collectAsStateWithLifecycle()
    val sortMode by viewModel.sortMode.collectAsStateWithLifecycle()
    val recentExpanded by viewModel.recentExpanded.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()
    val generatingProjectIds by viewModel.generatingProjectIds.collectAsStateWithLifecycle()
    val projectAiStatus by viewModel.projectAiStatus.collectAsStateWithLifecycle()
    val aiNotices by viewModel.aiNotices.collectAsStateWithLifecycle()

    val context = LocalContext.current
    var permTick by remember { mutableIntStateOf(0) }
    val permStatus = remember(permTick) { AppPermissionsHelper.getStatus(context) }

    var showBellMenu by remember { mutableStateOf(false) }
    var showMoreToolsMenu by remember { mutableStateOf(false) }
    var showFilterModal by remember { mutableStateOf(false) }
    var showVideoGenModal by remember { mutableStateOf(false) }
    var showPermissionsModal by remember {
        mutableStateOf(!permStatus.hasReviewedConsent && permStatus.pendingRuntimeCount > 0)
    }
    var renamingProject by remember { mutableStateOf<VideoProject?>(null) }

    val activeProjects = remember(projects) { projects.filter { !it.trashed } }
    val trashedCount = remember(projects) { projects.count { it.trashed } }
    val recentUpdated = remember(activeProjects) {
        val dayAgo = System.currentTimeMillis() - 86_400_000L
        activeProjects.filter { it.updatedAt >= dayAgo }.sortedByDescending { it.updatedAt }.take(8)
    }

    val filteredProjects = remember(activeProjects, filterFolder, searchQuery, sortMode) {
        val q = searchQuery.trim().lowercase()
        var list = activeProjects
        if (filterFolder.isNotEmpty()) {
            list = list.filter { it.folder == filterFolder }
        }
        if (q.isNotEmpty()) {
            list = list.filter { it.title.lowercase().contains(q) }
        }
        when (sortMode) {
            ProjectSort.RECENT -> list.sortedByDescending { it.updatedAt }
            ProjectSort.NAME -> list.sortedBy { it.title.lowercase() }
            ProjectSort.MESSAGES -> list.sortedByDescending { it.messageCount }
        }
    }

    val visibleProjects = remember(filteredProjects, recentExpanded) {
        if (recentExpanded) filteredProjects else filteredProjects.take(5)
    }

    val pageBackground = if (palette.isLight) {
        Modifier.background(
            Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to palette.hmGradTop,
                    0.35f to palette.hmGradMid,
                    1.0f to palette.hmBg,
                ),
            ),
        )
    } else {
        Modifier.background(palette.hmBg)
    }

    val imeVisible = WindowInsets.isImeVisible
    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(pageBackground)
            .then(
                if (imeVisible) {
                    Modifier.windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars))
                } else {
                    Modifier
                },
            ),
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 1040.dp)
                .align(Alignment.TopCenter)
                .statusBarsPadding(),
            contentPadding = PaddingValues(
                start = if (isWideScreen) 24.dp else 16.dp,
                end = if (isWideScreen) 24.dp else 16.dp,
                top = 14.dp,
                bottom = if (isWideScreen || imeVisible) 24.dp else 110.dp,
            ),
        ) {
            // 1. .hmHead (Welcome Back! + 4 circular icon buttons)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 2.dp, end = 2.dp, bottom = 14.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 4.dp),
                    ) {
                        Text(
                            text = "Welcome Back!",
                            fontSize = 19.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.4).sp,
                            color = palette.txt,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = buildString {
                                if (activeProjects.isEmpty()) {
                                    append("Create your first video below")
                                } else {
                                    val word = if (activeProjects.size > 1) "projects" else "project"
                                    append("${activeProjects.size} $word saved on device")
                                }
                                if (!isOnline) {
                                    append(" · Offline")
                                }
                            },
                            fontSize = 12.sp,
                            color = if (!isOnline) Color(0xFFF59E0B) else palette.mut,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(0.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        HmCircleIconButton(
                            icon = StudioIcons.Search,
                            contentDescription = "Search",
                            onClick = { viewModel.toggleSearch() },
                            modifier = Modifier.testTag("hm_search_btn"),
                        )
                        HmCircleIconButton(
                            icon = if (isLightTheme) StudioIcons.Moon else StudioIcons.Sun,
                            contentDescription = "Theme",
                            onClick = { viewModel.toggleTheme() },
                            modifier = Modifier.testTag("hm_theme_btn"),
                        )
                        Box {
                            HmCircleIconButton(
                                icon = StudioIcons.Bell,
                                contentDescription = "Updates",
                                onClick = { showBellMenu = true },
                                badgeCount = recentUpdated.size + aiNotices.size + generatingProjectIds.size + if (updateState.hasUpdate) 1 else 0,
                                modifier = Modifier.testTag("hm_bell_btn"),
                            )
                            DropdownMenu(
                                expanded = showBellMenu,
                                onDismissRequest = { showBellMenu = false },
                                modifier = Modifier
                                    .width(238.dp)
                                    .background(palette.menuBg),
                            ) {
                                Text(
                                    text = "UPDATES",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.7.sp,
                                    color = palette.mut,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = if (updateState.hasUpdate) {
                                                "App Update Available (${updateState.latestRelease?.versionTag.orEmpty()})"
                                            } else {
                                                "Check for App Updates (v${updateState.installedVersion})"
                                            },
                                            fontSize = 13.sp,
                                            fontWeight = if (updateState.hasUpdate) FontWeight.Bold else FontWeight.Normal,
                                            color = if (updateState.hasUpdate) Color(0xFF10B981) else palette.txt,
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            StudioIcons.Download,
                                            null,
                                            tint = if (updateState.hasUpdate) Color(0xFF10B981) else palette.acc,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    },
                                    onClick = {
                                        showBellMenu = false
                                        onOpenPage(AppPage.UPDATES)
                                    },
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = if (permStatus.allRuntimeGranted) {
                                                "Permissions & Privacy (Granted)"
                                            } else {
                                                "Permissions & Data Access (${permStatus.pendingRuntimeCount} needed)"
                                            },
                                            fontSize = 13.sp,
                                            color = if (permStatus.allRuntimeGranted) palette.txt else Color(0xFFF59E0B),
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            StudioIcons.Lock,
                                            null,
                                            tint = if (permStatus.allRuntimeGranted) palette.acc else Color(0xFFF59E0B),
                                            modifier = Modifier.size(16.dp),
                                        )
                                    },
                                    onClick = {
                                        showBellMenu = false
                                        showPermissionsModal = true
                                    },
                                )
                                HorizontalDivider(color = palette.line, modifier = Modifier.padding(vertical = 4.dp))
                                if (generatingProjectIds.isNotEmpty() || aiNotices.isNotEmpty()) {
                                    Text(
                                        text = "AI BACKGROUND TASKS",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.7.sp,
                                        color = palette.mut,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                    )
                                    generatingProjectIds.forEach { gid ->
                                        val proj = projects.firstOrNull { it.id == gid }
                                        if (proj != null) {
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        text = "Working: ${proj.title.take(22)}",
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color(0xFFF59E0B),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                },
                                                leadingIcon = {
                                                    Icon(StudioIcons.Spark, null, tint = Color(0xFFF59E0B), modifier = Modifier.size(16.dp))
                                                },
                                                onClick = {
                                                    showBellMenu = false
                                                    viewModel.selectProject(proj)
                                                    onNavigateToEditor()
                                                },
                                            )
                                        }
                                    }
                                    aiNotices.forEach { notice ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = if (notice.needsAction) {
                                                        "Action needed: ${notice.projectTitle.take(20)}"
                                                    } else {
                                                        "Done: ${notice.projectTitle.take(24)}"
                                                    },
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (notice.needsAction) Color(0xFFF59E0B) else Color(0xFF10B981),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    StudioIcons.Spark,
                                                    null,
                                                    tint = if (notice.needsAction) Color(0xFFF59E0B) else Color(0xFF10B981),
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            },
                                            onClick = {
                                                showBellMenu = false
                                                if (viewModel.openProjectById(notice.projectId)) {
                                                    onNavigateToEditor()
                                                }
                                            },
                                        )
                                    }
                                    HorizontalDivider(color = palette.line, modifier = Modifier.padding(vertical = 4.dp))
                                }
                                if (recentUpdated.isEmpty()) {
                                    DropdownMenuItem(
                                        text = { Text("Nothing new today", fontSize = 13.sp, color = palette.txt) },
                                        leadingIcon = {
                                            Icon(StudioIcons.Check, null, tint = palette.txt, modifier = Modifier.size(16.dp))
                                        },
                                        onClick = { showBellMenu = false },
                                    )
                                } else {
                                    recentUpdated.forEach { proj ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    proj.title.take(28),
                                                    fontSize = 13.sp,
                                                    color = palette.txt,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(StudioIcons.Chat, null, tint = palette.txt, modifier = Modifier.size(16.dp))
                                            },
                                            onClick = {
                                                showBellMenu = false
                                                viewModel.selectProject(proj)
                                                onNavigateToEditor()
                                            },
                                        )
                                    }
                                }
                                if (trashedCount > 0) {
                                    HorizontalDivider(color = palette.line, modifier = Modifier.padding(vertical = 4.dp))
                                    DropdownMenuItem(
                                        text = { Text("Trash ($trashedCount)", fontSize = 13.sp, color = palette.txt) },
                                        leadingIcon = {
                                            Icon(StudioIcons.Trash, null, tint = palette.txt, modifier = Modifier.size(16.dp))
                                        },
                                        onClick = {
                                            showBellMenu = false
                                            onOpenPage(AppPage.TRASH)
                                        },
                                    )
                                }
                            }
                        }
                        HmCircleIconButton(
                            icon = StudioIcons.User,
                            contentDescription = "Profile & sign-in",
                            onClick = { onOpenPage(AppPage.PROFILE) },
                            showAmberDot = true,
                            modifier = Modifier.testTag("hm_profile_btn"),
                        )
                    }
                }
            }

            // 1a. Live Background AI Status / Completion & Action Notices
            if (aiNotices.isNotEmpty() || generatingProjectIds.isNotEmpty()) {
                val topNotice = aiNotices.firstOrNull()
                item {
                    if (topNotice != null) {
                        val accent = if (topNotice.needsAction) Color(0xFFF59E0B) else Color(0xFF10B981)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 2.dp, end = 2.dp, bottom = 12.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(accent.copy(alpha = 0.12f))
                                .border(1.dp, accent.copy(alpha = 0.42f), RoundedCornerShape(16.dp))
                                .clickable {
                                    if (viewModel.openProjectById(topNotice.projectId)) {
                                        onNavigateToEditor()
                                    }
                                }
                                .padding(start = 14.dp, end = 6.dp, top = 11.dp, bottom = 11.dp)
                                .testTag("hm_ai_notice_card"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(accent),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(StudioIcons.Spark, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = if (topNotice.needsAction) {
                                        "Action Needed · ${topNotice.projectTitle}"
                                    } else {
                                        "AI Completed · ${topNotice.projectTitle}"
                                    },
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.txt,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = topNotice.summary,
                                    fontSize = 11.5.sp,
                                    color = palette.mut,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            IconButton(
                                onClick = { viewModel.dismissAiNotice(topNotice.id) },
                                modifier = Modifier.testTag("hm_ai_notice_dismiss_btn"),
                            ) {
                                Icon(StudioIcons.X, contentDescription = "Dismiss notification", tint = palette.mut, modifier = Modifier.size(16.dp))
                            }
                        }
                    } else if (generatingProjectIds.isNotEmpty()) {
                        val firstId = generatingProjectIds.first()
                        val activeProj = projects.firstOrNull { it.id == firstId }
                        val statusText = projectAiStatus[firstId].orEmpty().ifBlank { "Thinking…" }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 2.dp, end = 2.dp, bottom = 12.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(palette.acc.copy(alpha = 0.12f))
                                .border(1.dp, palette.acc.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                                .clickable {
                                    if (activeProj != null) {
                                        viewModel.selectProject(activeProj)
                                        onNavigateToEditor()
                                    }
                                }
                                .padding(horizontal = 14.dp, vertical = 11.dp)
                                .testTag("hm_ai_running_card"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(palette.acc),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(StudioIcons.Spark, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = if (generatingProjectIds.size == 1) {
                                        "AI Working · ${activeProj?.title.orEmpty()}"
                                    } else {
                                        "AI Working on ${generatingProjectIds.size} projects"
                                    },
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.txt,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "$statusText — tap to view chat",
                                    fontSize = 11.5.sp,
                                    color = palette.mut,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            // 1b. In-App Update Notification Card (when a new GitHub release arrives)
            if (updateState.hasUpdate && !updateState.bannerDismissed && updateState.latestRelease != null) {
                val rel = updateState.latestRelease!!
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 2.dp, end = 2.dp, bottom = 12.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0x1A10B981))
                            .border(1.dp, Color(0x5510B981), RoundedCornerShape(16.dp))
                            .clickable { onOpenPage(AppPage.UPDATES) }
                            .padding(start = 14.dp, end = 8.dp, top = 12.dp, bottom = 12.dp)
                            .testTag("hm_update_card"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(Color(0xFF10B981)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(StudioIcons.Download, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                "New Version Available · ${rel.versionTag}",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.txt,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                "Tap to open Updates & install v${rel.versionTag.removePrefix("v")}",
                                fontSize = 12.sp,
                                color = palette.mut,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFF10B981),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable { viewModel.startInAppUpdateInstall() }
                                .testTag("hm_update_install_btn"),
                        ) {
                            Text(
                                "Install",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable { viewModel.dismissUpdateBanner() }
                                .testTag("hm_update_dismiss_btn"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(StudioIcons.X, contentDescription = "Dismiss update", tint = palette.mut, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            // 2. Expandable #hmSearchRow
            item {
                AnimatedVisibility(
                    visible = isSearchOpen,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 2.dp, end = 2.dp, bottom = 12.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.card)
                            .border(1.dp, palette.line, RoundedCornerShape(14.dp))
                            .padding(horizontal = 13.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = StudioIcons.Search,
                            contentDescription = null,
                            tint = palette.mut,
                            modifier = Modifier.size(18.dp),
                        )
                        Box(modifier = Modifier.weight(1f)) {
                            if (searchQuery.isEmpty()) {
                                Text("Search projects...", color = palette.mut, fontSize = 14.sp)
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { viewModel.setSearchQuery(it) },
                                singleLine = true,
                                textStyle = TextStyle(color = palette.txt, fontSize = 14.sp),
                                cursorBrush = SolidColor(palette.acc),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("hm_search_input"),
                            )
                        }
                        if (searchQuery.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable { viewModel.setSearchQuery("") },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = StudioIcons.X,
                                    contentDescription = "Clear search",
                                    tint = palette.mut,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
            }

            // 3. #hmCreateBtn (.hmCreate — full width Create New Project hero button)
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(palette.hmDeep)
                        .clickable { onOpenNewProjectModal(filterFolder) }
                        .padding(horizontal = 16.dp, vertical = 26.dp)
                        .testTag("hm_create_btn"),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "+",
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Light,
                            lineHeight = 28.sp,
                            color = palette.txt,
                        )
                        Text(
                            text = "Create New Project",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.txt,
                        )
                    }
                }
            }

            // 4. .hmTools (4-column quick tools strip)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 2.dp, end = 2.dp, top = 14.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    HmToolTile(
                        label = "Video Generator",
                        icon = StudioIcons.Film,
                        onClick = { showVideoGenModal = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hm_tool_video"),
                    )
                    HmToolTile(
                        label = "AI Poster",
                        icon = StudioIcons.Image,
                        onClick = { onOpenPage(AppPage.POSTER) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hm_tool_poster"),
                    )
                    HmToolTile(
                        label = "Auto Captions",
                        icon = StudioIcons.Type,
                        onClick = { onOpenPage(AppPage.CAPTIONS) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hm_tool_captions"),
                    )
                    Box(modifier = Modifier.weight(1f)) {
                        HmToolTile(
                            label = "More",
                            icon = StudioIcons.Dots,
                            onClick = { showMoreToolsMenu = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("hm_tool_more"),
                        )
                        DropdownMenu(
                            expanded = showMoreToolsMenu,
                            onDismissRequest = { showMoreToolsMenu = false },
                            modifier = Modifier
                                .width(200.dp)
                                .background(palette.menuBg),
                        ) {
                            Text(
                                text = "TOOLS",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.7.sp,
                                color = palette.mut,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            )
                            DropdownMenuItem(
                                text = { Text("AI Clipper", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = palette.txt) },
                                leadingIcon = {
                                    Icon(StudioIcons.Split, null, tint = palette.txt, modifier = Modifier.size(16.dp))
                                },
                                onClick = {
                                    showMoreToolsMenu = false
                                    onOpenPage(AppPage.CLIPPER)
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Social Downloader", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = palette.txt) },
                                leadingIcon = {
                                    Icon(StudioIcons.Download, null, tint = Color(0xFF2DD4BF), modifier = Modifier.size(16.dp))
                                },
                                onClick = {
                                    showMoreToolsMenu = false
                                    onOpenPage(AppPage.DOWNLOADER)
                                },
                            )
                        }
                    }
                }
            }

            // 5. Folder section header (.hmSecHead)
            item {
                HmSectionHeader(
                    title = "Folder",
                    actionLabel = "See More",
                    onAction = { showFilterModal = true },
                    actionTestTag = "hm_folder_more",
                )
            }

            // 6. #hmFolders responsive grid (.hmFolderRow)
            item {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val cols = when {
                        maxWidth >= 900.dp -> 4
                        maxWidth >= 620.dp -> 3
                        else -> 2
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        folders.chunked(cols).forEach { rowFolders ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                rowFolders.forEach { folder ->
                                    val count = activeProjects.count { it.folder == folder }
                                    HmFolderCard(
                                        name = folder,
                                        itemCount = count,
                                        isSelected = filterFolder == folder,
                                        onClick = { viewModel.toggleFolderFilter(folder) },
                                        onNewProjectHere = {
                                            viewModel.setFilter(folder)
                                            onOpenNewProjectModal(folder)
                                        },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                repeat(cols - rowFolders.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }

            // 7. Recent Projects section header (.hmSecHead)
            item {
                HmSectionHeader(
                    title = "Recent Projects",
                    actionLabel = if (filteredProjects.size > 5) {
                        if (recentExpanded) "See Less" else "See More"
                    } else {
                        null
                    },
                    onAction = { viewModel.toggleRecentExpanded() },
                    actionTestTag = "hm_recent_more",
                )
            }

            // 8. #homeEmptyEl OR #homeGridEl (.hmRecent rows)
            if (visibleProjects.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(palette.card)
                            .padding(0.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        // Dashed border matching 1.5px dashed var(--line2)
                        val dashColor = palette.line2
                        Canvas(modifier = Modifier.matchParentSize()) {
                            drawRoundRect(
                                color = dashColor,
                                cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
                                style = Stroke(
                                    width = 1.5.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f),
                                ),
                            )
                        }
                        Text(
                            text = buildAnnotatedString {
                                append("No projects yet — tap ")
                                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = palette.txt)) {
                                    append("Create New Project")
                                }
                                append(" to start your first video.")
                            },
                            fontSize = 13.sp,
                            color = palette.mut,
                            textAlign = TextAlign.Center,
                            lineHeight = 19.sp,
                            modifier = Modifier.padding(26.dp),
                        )
                    }
                }
            } else {
                items(visibleProjects, key = { it.id }) { project ->
                    val isAiWorking = project.id in generatingProjectIds
                    val notice = aiNotices.firstOrNull { it.projectId == project.id }
                    HmRecentProjectRow(
                        project = project,
                        folders = folders,
                        aiWorking = isAiWorking,
                        aiActionNeeded = notice?.needsAction == true,
                        aiDoneNotice = notice != null && !notice.needsAction,
                        onOpen = {
                            viewModel.selectProject(project)
                            onNavigateToEditor()
                        },
                        onRename = { renamingProject = project },
                        onDuplicate = { viewModel.duplicateProject(project.id) },
                        onMoveToFolder = { target -> viewModel.moveProjectToFolder(project.id, target) },
                        onMoveToTrash = { viewModel.trashProject(project.id) },
                        modifier = Modifier.padding(bottom = 10.dp),
                    )
                }
            }
        }
    }

    if (showFilterModal) {
        FilterModal(
            folders = folders,
            projects = projects,
            currentFilter = filterFolder,
            currentSort = sortMode,
            onReset = { viewModel.applyFilterAndSort("", ProjectSort.RECENT) },
            onApply = { f, s -> viewModel.applyFilterAndSort(f, s) },
            onDismiss = { showFilterModal = false },
        )
    }

    if (showVideoGenModal) {
        VideoGeneratorModal(
            onGenerate = { title, prompt, aspect, duration ->
                showVideoGenModal = false
                viewModel.createVideoFromBrief(
                    title = title,
                    prompt = prompt,
                    aspect = aspect,
                    durationPref = duration,
                    onReady = onNavigateToEditor,
                )
            },
            onDismiss = { showVideoGenModal = false },
        )
    }

    val targetRename = renamingProject
    if (targetRename != null) {
        RenameProjectModal(
            currentName = targetRename.title,
            onRename = { newName -> viewModel.renameProject(targetRename.id, newName) },
            onDismiss = { renamingProject = null },
        )
    }

    if (showPermissionsModal) {
        PermissionsConsentModal(
            onStatusUpdated = { permTick++ },
            onDismiss = {
                permTick++
                showPermissionsModal = false
            },
        )
    }
}

@Composable
private fun HmCircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badgeCount: Int = 0,
    showAmberDot: Boolean = false,
) {
    val palette = LocalStudioPalette.current
    IconButton(
        onClick = onClick,
        modifier = modifier,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .shadow(
                        elevation = 4.dp,
                        shape = CircleShape,
                        ambientColor = Color.Black.copy(alpha = palette.iconShadowAlpha),
                        spotColor = Color.Black.copy(alpha = palette.iconShadowAlpha),
                    )
                    .clip(CircleShape)
                    .background(palette.card)
                    .border(1.dp, palette.line, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = palette.txt,
                    modifier = Modifier.size(18.dp),
                )
            }
            if (badgeCount > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 4.dp, y = (-4).dp)
                        .size(width = if (badgeCount > 9) 22.dp else 18.dp, height = 18.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(palette.badgeRed),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (badgeCount > 9) "9+" else badgeCount.toString(),
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
            }
            if (showAmberDot) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 0.dp, y = 0.dp)
                        .size(11.dp)
                        .clip(CircleShape)
                        .background(palette.profileDotAmber)
                        .border(2.dp, palette.cardSolid, CircleShape),
                )
            }
        }
    }
}

@Composable
private fun HmToolTile(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalStudioPalette.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.35f)
                .shadow(
                    elevation = 4.dp,
                    shape = RoundedCornerShape(16.dp),
                    ambientColor = Color.Black.copy(alpha = palette.iconShadowAlpha),
                    spotColor = Color.Black.copy(alpha = palette.iconShadowAlpha),
                )
                .clip(RoundedCornerShape(16.dp))
                .background(palette.card)
                .border(1.dp, palette.line, RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = palette.txt,
                modifier = Modifier.size(19.dp),
            )
        }
        Text(
            text = label,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.txt,
            textAlign = TextAlign.Center,
            lineHeight = 13.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun HmSectionHeader(
    title: String,
    actionLabel: String?,
    onAction: () -> Unit,
    actionTestTag: String,
) {
    val palette = LocalStudioPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 2.dp, end = 2.dp, top = 16.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = title,
            fontSize = 14.sp,
            fontWeight = FontWeight.ExtraBold,
            color = palette.txt,
        )
        if (actionLabel != null) {
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onAction)
                    .padding(horizontal = 6.dp, vertical = 4.dp)
                    .testTag(actionTestTag),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Text(
                    text = actionLabel,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.mut,
                )
            }
        }
    }
}

@Composable
private fun HmFolderCard(
    name: String,
    itemCount: Int,
    isSelected: Boolean,
    onClick: () -> Unit,
    onNewProjectHere: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalStudioPalette.current
    var menuExpanded by remember { mutableStateOf(false) }
    val grad = FolderPlaceholderGradients[name.length % FolderPlaceholderGradients.size]
    val borderColor = when {
        isSelected -> palette.acc
        palette.isLight -> palette.line
        else -> Color.Transparent
    }
    val borderWidth = if (isSelected) 2.dp else 1.dp

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(palette.card)
            .border(borderWidth, borderColor, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(10.dp),
    ) {
        // .hmFolderCv (4:3 cover + folder icon + white bottom-left badge)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(4f / 3f)
                .clip(RoundedCornerShape(12.dp))
                .background(Brush.linearGradient(grad))
                .padding(bottom = 0.dp),
        ) {
            Icon(
                imageVector = StudioIcons.Folder,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier
                    .size(22.dp)
                    .align(Alignment.Center),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 8.dp, bottom = 8.dp)
                    .size(26.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(palette.folderBadgeBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = StudioIcons.Image,
                    contentDescription = null,
                    tint = palette.folderBadgeIcon,
                    modifier = Modifier.size(13.dp),
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        // .hmFolderFt
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = name,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.txt,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(1.dp))
                Text(
                    text = "$itemCount item${if (itemCount == 1) "" else "s"}",
                    fontSize = 11.sp,
                    color = palette.mut,
                )
            }
            Box {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { menuExpanded = true }
                        .padding(6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = StudioIcons.Dots,
                        contentDescription = "Folder options",
                        tint = palette.mut,
                        modifier = Modifier.size(15.dp),
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    modifier = Modifier
                        .width(220.dp)
                        .background(palette.menuBg),
                ) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                if (isSelected) "Show all projects" else "Show only this folder",
                                fontSize = 13.sp,
                                color = palette.txt,
                            )
                        },
                        leadingIcon = { Icon(StudioIcons.Folder, null, tint = palette.txt, modifier = Modifier.size(16.dp)) },
                        onClick = {
                            menuExpanded = false
                            onClick()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("New project here", fontSize = 13.sp, color = palette.txt) },
                        leadingIcon = { Icon(StudioIcons.Plus, null, tint = palette.txt, modifier = Modifier.size(16.dp)) },
                        onClick = {
                            menuExpanded = false
                            onNewProjectHere()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun HmRecentProjectRow(
    project: VideoProject,
    folders: List<String>,
    aiWorking: Boolean = false,
    aiActionNeeded: Boolean = false,
    aiDoneNotice: Boolean = false,
    onOpen: () -> Unit,
    onRename: () -> Unit,
    onDuplicate: () -> Unit,
    onMoveToFolder: (String) -> Unit,
    onMoveToTrash: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalStudioPalette.current
    var menuExpanded by remember { mutableStateOf(false) }
    val grad = RowPlaceholderGradients[project.title.ifEmpty { "x" }.length % RowPlaceholderGradients.size]
    val dateStr = remember(project.updatedAt) {
        DateFormat.getDateInstance(DateFormat.SHORT).format(Date(project.updatedAt))
    }
    val metaStr = remember(dateStr, project.mediaCount, project.durationMs) {
        buildList {
            add(dateStr)
            add("${project.mediaCount} media")
            if (project.durationMs > 0L) add(formatMmSs(project.durationMs))
        }.joinToString("  ·  ")
    }

    Surface(
        onClick = onOpen,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = palette.card,
        border = BorderStroke(1.dp, palette.line),
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(62.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Brush.linearGradient(grad)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = StudioIcons.Film,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = project.title.ifBlank { "Untitled" },
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.txt,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (aiWorking || aiActionNeeded || aiDoneNotice) {
                        val (pillBg, pillFg, pillText) = when {
                            aiWorking -> Triple(Color(0x26F59E0B), Color(0xFFF59E0B), "AI Working")
                            aiActionNeeded -> Triple(Color(0x26F59E0B), Color(0xFFF59E0B), "Action")
                            else -> Triple(Color(0x2610B981), Color(0xFF10B981), "AI Ready")
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(pillBg)
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = pillText,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = pillFg,
                                maxLines = 1,
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = metaStr,
                    fontSize = 11.5.sp,
                    color = palette.mut,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(
                        imageVector = StudioIcons.Dots,
                        contentDescription = "Project options",
                        tint = palette.mut,
                        modifier = Modifier.size(16.dp),
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    modifier = Modifier
                        .width(220.dp)
                        .background(palette.menuBg),
                ) {
                    DropdownMenuItem(
                        text = { Text("Open", fontSize = 13.sp, color = palette.txt) },
                        leadingIcon = { Icon(StudioIcons.Chat, null, tint = palette.txt, modifier = Modifier.size(16.dp)) },
                        onClick = {
                            menuExpanded = false
                            onOpen()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Rename", fontSize = 13.sp, color = palette.txt) },
                        leadingIcon = { Icon(StudioIcons.Edit, null, tint = palette.txt, modifier = Modifier.size(16.dp)) },
                        onClick = {
                            menuExpanded = false
                            onRename()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Duplicate", fontSize = 13.sp, color = palette.txt) },
                        leadingIcon = { Icon(StudioIcons.Copy, null, tint = palette.txt, modifier = Modifier.size(16.dp)) },
                        onClick = {
                            menuExpanded = false
                            onDuplicate()
                        },
                    )
                    HorizontalDivider(color = palette.line, modifier = Modifier.padding(vertical = 4.dp))
                    Text(
                        text = "MOVE TO FOLDER",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.7.sp,
                        color = palette.mut,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    )
                    folders.forEach { folder ->
                        DropdownMenuItem(
                            text = { Text(folder, fontSize = 13.sp, color = palette.txt) },
                            leadingIcon = { Icon(StudioIcons.Folder, null, tint = palette.txt, modifier = Modifier.size(16.dp)) },
                            onClick = {
                                menuExpanded = false
                                onMoveToFolder(folder)
                            },
                        )
                    }
                    HorizontalDivider(color = palette.line, modifier = Modifier.padding(vertical = 4.dp))
                    DropdownMenuItem(
                        text = { Text("Move to trash", fontSize = 13.sp, color = palette.danger) },
                        leadingIcon = { Icon(StudioIcons.Trash, null, tint = palette.danger, modifier = Modifier.size(16.dp)) },
                        onClick = {
                            menuExpanded = false
                            onMoveToTrash()
                        },
                    )
                }
            }
        }
    }
}

private fun formatMmSs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return String.format(Locale.US, "%02d:%02d", min, sec)
}
