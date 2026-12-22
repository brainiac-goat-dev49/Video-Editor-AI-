package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Exact CSS tokens mirrored from index.html (:root and html[data-theme=light])
@Immutable
data class StudioPalette(
    val isLight: Boolean,
    val bg: Color,
    val hmBg: Color,
    val hmGradTop: Color,
    val hmGradMid: Color,
    val panel: Color,
    val card: Color,
    val cardSolid: Color,
    val inputBg: Color,
    val line: Color,
    val line2: Color,
    val txt: Color,
    val mut: Color,
    val hmDeep: Color,
    val acc: Color,
    val acc2: Color,
    val danger: Color,
    val dangerBg: Color,
    val dangerBorder: Color,
    val dangerText: Color,
    val navBg: Color,
    val navBorder: Color,
    val navActiveBg: Color,
    val navActiveTxt: Color,
    val navInactiveTxt: Color,
    val newBtnSolid: Color?,
    val modalBgTop: Color,
    val modalBgBot: Color,
    val menuBg: Color,
    val optionBg: Color,
    val sortPillBg: Color,
    val sortPillSelectedBg: Color,
    val sortPillSelectedTxt: Color,
    val toastBg: Color,
    val badgeRed: Color,
    val profileDotAmber: Color,
    val folderBadgeBg: Color,
    val folderBadgeIcon: Color,
    val sideBg: Color,
    val iconShadowAlpha: Float,
)

val DarkStudioPalette = StudioPalette(
    isLight = false,
    bg = Color(0xFF070B18),
    hmBg = Color(0xFF0B1124),
    hmGradTop = Color(0xFF0B1124),
    hmGradMid = Color(0xFF0B1124),
    panel = Color(0xC7111832),
    card = Color(0xB8162040),
    cardSolid = Color(0xFF162040),
    inputBg = Color(0xFF0A1028),
    line = Color(0x2994A3B8),
    line2 = Color(0x4D94A3B8),
    txt = Color(0xFFEEF2FF),
    mut = Color(0xFF94A3B8),
    hmDeep = Color(0x2494A3B8),
    acc = Color(0xFF6366F1),
    acc2 = Color(0xFFA855F7),
    danger = Color(0xFFF87171),
    dangerBg = Color(0x1FF87171),
    dangerBorder = Color(0x59F87171),
    dangerText = Color(0xFFFECACA),
    navBg = Color(0xF5080C1C),
    navBorder = Color(0x2994A3B8),
    navActiveBg = Color(0x386366F1),
    navActiveTxt = Color(0xFFFFFFFF),
    navInactiveTxt = Color(0xFF94A3B8),
    newBtnSolid = null, // Uses linear-gradient(135deg, #6366f1, #a855f7)
    modalBgTop = Color(0xFF141C3F),
    modalBgBot = Color(0xFF0D1330),
    menuBg = Color(0xFA0D132A),
    optionBg = Color(0x66020617),
    sortPillBg = Color(0x00000000),
    sortPillSelectedBg = Color(0xFFFFFFFF),
    sortPillSelectedTxt = Color(0xFF4F46E5),
    toastBg = Color(0xFF0E1430),
    badgeRed = Color(0xFFEF4444),
    profileDotAmber = Color(0xFFF59E0B),
    folderBadgeBg = Color(0xF0FFFFFF),
    folderBadgeIcon = Color(0xFF111827),
    sideBg = Color(0xE6080C1C),
    iconShadowAlpha = 0.25f,
)

val LightStudioPalette = StudioPalette(
    isLight = true,
    bg = Color(0xFFE9EDF3),
    hmBg = Color(0xFFE9EDF3),
    hmGradTop = Color(0xFFEFE7FB),
    hmGradMid = Color(0xFFE9EDF3),
    panel = Color(0xFFFFFFFF),
    card = Color(0xFFFFFFFF),
    cardSolid = Color(0xFFFFFFFF),
    inputBg = Color(0xFFFFFFFF),
    line = Color(0x1F0F172A),
    line2 = Color(0x380F172A),
    txt = Color(0xFF0F172A),
    mut = Color(0xFF64748B),
    hmDeep = Color(0xFFE8EAEE),
    acc = Color(0xFF6366F1),
    acc2 = Color(0xFFA855F7),
    danger = Color(0xFFDC2626),
    dangerBg = Color(0x1AEF4444),
    dangerBorder = Color(0x59EF4444),
    dangerText = Color(0xFFB91C1C),
    navBg = Color(0xF7FFFFFF),
    navBorder = Color(0xFFE5E7EB),
    navActiveBg = Color(0x0F111827),
    navActiveTxt = Color(0xFF111827),
    navInactiveTxt = Color(0xFF9CA3AF),
    newBtnSolid = Color(0xFF111827),
    modalBgTop = Color(0xFFFFFFFF),
    modalBgBot = Color(0xFFFFFFFF),
    menuBg = Color(0xFFFFFFFF),
    optionBg = Color(0xFFF8FAFC),
    sortPillBg = Color(0xFFF1F5F9),
    sortPillSelectedBg = Color(0xFFFFFFFF),
    sortPillSelectedTxt = Color(0xFF4F46E5),
    toastBg = Color(0xFFFFFFFF),
    badgeRed = Color(0xFFEF4444),
    profileDotAmber = Color(0xFFF59E0B),
    folderBadgeBg = Color(0xF0FFFFFF),
    folderBadgeIcon = Color(0xFF111827),
    sideBg = Color(0xF0FFFFFF),
    iconShadowAlpha = 0.08f,
)

// Exact placeholder gradients from app.css (.hmFolderCv.ph0..2 and .hmRowTh.ph0..3)
val FolderPlaceholderGradients = listOf(
    listOf(Color(0xFFC7D2FE), Color(0xFFF0ABFC)), // ph0
    listOf(Color(0xFFFDA4AF), Color(0xFFF97316)), // ph1
    listOf(Color(0xFF6EE7B7), Color(0xFF3B82F6)), // ph2
)

val RowPlaceholderGradients = listOf(
    listOf(Color(0xFFF97316), Color(0xFFEF4444)), // ph0
    listOf(Color(0xFF8B5CF6), Color(0xFF6366F1)), // ph1
    listOf(Color(0xFF0EA5E9), Color(0xFF22D3EE)), // ph2
    listOf(Color(0xFFF43F5E), Color(0xFFFB923C)), // ph3
)

val AccentGradient = listOf(Color(0xFF6366F1), Color(0xFFA855F7))
val DangerIconGradient = listOf(Color(0xFFEF4444), Color(0xFFF97316))

// Legacy aliases kept for EditorScreen / AiAssistantScreen compatibility
val CinDarkBg = Color(0xFF070B18)
val CinPanel = Color(0xFF111832)
val CinCard = Color(0xFF162040)
val CinPrimary = Color(0xFF6366F1)
val CinSecondary = Color(0xFFA855F7)
val CinAccent = Color(0xFF22D3EE)
val CinText = Color(0xFFEEF2FF)
val CinMuted = Color(0xFF94A3B8)
val CinDanger = Color(0xFFF87171)

val LocalStudioPalette = staticCompositionLocalOf { DarkStudioPalette }
