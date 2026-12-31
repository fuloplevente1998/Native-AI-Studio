package com.example.ui.components

import com.repforge.app.ui.theme.liquidActionMaterial
import com.repforge.app.localization.I18nOverlay
import com.example.ui.theme.trainPilotGlassRim
import com.example.ui.theme.rememberGlassMotionEnabled
import com.repforge.app.ui.theme.trainPilotClickable

import com.example.ui.theme.GlassMaterialRole
import com.example.ui.theme.trainPilotGlassMaterial
import com.example.ui.theme.glassHeaderMaterial
import com.example.ui.theme.glassHeaderControl
import com.example.ui.theme.LocalGlassOpticsEnabled
import com.example.ui.theme.glassEffectsActive
import com.repforge.app.ui.theme.trainPilotPressIndication
import com.repforge.app.ui.theme.trainPilotBorder
import com.repforge.app.ui.theme.trainPilotSoftGlow

import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.ripple
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import com.repforge.app.ui.theme.SoftShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import com.repforge.app.ui.theme.TrainPilotButton as Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.localization.LocalizedStrings
import com.example.model.AppLanguage
import com.example.model.MainTab
import com.example.ui.theme.LocalTrainPilotPalette
import com.example.ui.theme.selectionColors

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.localization.LocalTrainPilotStrings
import com.example.model.SubScreen

@Composable
fun TrainPilotMountainLogo(
    color: Color = Color.Unspecified,
    modifier: Modifier = Modifier.size(28.dp, 28.dp)
) {
    Image(
        painter = painterResource(id = com.repforge.app.R.drawable.trainpilot_launcher_foreground),
        contentDescription = "TrainPilot Logo",
        modifier = modifier
    )
}

/**
 * Global Top Header + 5-Button Top Navigation Bar:
 * - Properly padded below the Android status bar (WindowInsets.statusBars + extra top margin)
 * - Brand followed by Coach, Journal, Calendar and Settings.
 * - Single row of the 5 primary navigation buttons at the top: Kezdőlap, Programok, Edzés, Fejlődés, Egészség
 */
@Composable
fun TrainPilotGlobalTopHeaderAndNav(
    currentTab: MainTab,
    currentSubScreen: SubScreen,
    currentLanguage: AppLanguage,
    selectedPaletteId: Int,
    strings: LocalizedStrings,
    onSelectTab: (MainTab) -> Unit,
    onNavigateToSubScreen: (SubScreen, MainTab?) -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onOpenPalettePicker: () -> Unit,
    onOpenSettings: () -> Unit,
    /** The five primary tabs live in [TrainPilotBottomTabBar] instead of this header (user choice). */
    navAtBottom: Boolean = false,
    /** Page customisation entry: null hides the button (screens without the shared page layout). */
    onCustomize: (() -> Unit)? = null,
    customizeEnabled: Boolean = true
) {
    val palette = LocalTrainPilotPalette.current
    val selection = remember(palette) { palette.selectionColors() }
    var showLangMenu by remember { mutableStateOf(false) }
    // A settings overlay takes precedence over its retained origin tab. Both rows
    // report to one header-coordinate track, with one active destination.
    val shortcutIndex = when {
        currentSubScreen == SubScreen.SETTINGS_MAIN -> 3
        currentTab == MainTab.COACH || currentSubScreen == SubScreen.COACH_DETAIL -> 0
        currentTab == MainTab.LOG -> 1
        currentTab == MainTab.CALENDAR || currentSubScreen == SubScreen.CALENDAR_PLANNER -> 2
        else -> -1
    }

    val glassNav = palette.glassEffectsActive(LocalGlassOpticsEnabled.current)
    val pillTrack = if (glassNav) remember { GlassPillTrack(commonCoordinates = true) } else null
    val tabSelected = listOf(
        currentTab == MainTab.HOME && currentSubScreen == SubScreen.NONE,
        (currentTab == MainTab.PROGRAMS || currentSubScreen == SubScreen.PROGRAMS_LIST) && currentSubScreen != SubScreen.SETTINGS_MAIN,
        isWorkoutTabSelected(currentTab, currentSubScreen),
        currentTab == MainTab.PROGRESS && currentSubScreen == SubScreen.NONE,
        currentTab == MainTab.HEALTH && currentSubScreen == SubScreen.NONE
    ).map { it && (!palette.isLiquidGlass || shortcutIndex < 0) }
    val trackShape = RoundedCornerShape(50)

    val destination = if (shortcutIndex >= 0) 5 + shortcutIndex else if (navAtBottom) -1 else tabSelected.indexOf(true)
    Box(Modifier.fillMaxWidth().glassPillHost(pillTrack)) {
    if (palette.isLiquidGlass) {
        // Only the optical background is feathered. The foreground stays sharp and
        // interactive; the shared dark upper scene is visible at the lower edge.
        // Never pulse the whole header on navigation: only the selected control animates.
        Box(Modifier.matchParentSize()
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                // Anchor the feather to the bottom edge rather than a percentage
                // of both rows: preserve the five navigation labels' backdrop.
                val fadeStart = (size.height - 8.dp.toPx()).coerceAtLeast(0f)
                drawRect(Brush.verticalGradient(
                    colors = listOf(Color.Black, Color.Transparent),
                    startY = fadeStart, endY = size.height
                ), blendMode = BlendMode.DstIn)
            }
            .glassHeaderMaterial(palette, SoftShape(0.dp), preserveOriginalMaterial = true)
            .testTag("top_header_glass_background"))
    }
    if (pillTrack != null) {
        // FIXES 187/B: the nav row's frame exists only while the row is in the header; with the tabs at the bottom its
        // last reported bounds must not keep painting an empty capsule over the page.
        LaunchedEffect(navAtBottom, pillTrack) { if (navAtBottom) pillTrack.rowBounds.remove(1) }
        GlassPillRowBackground(pillTrack, 0, trackShape, palette)
        if (!navAtBottom) GlassPillRowBackground(pillTrack, 1, trackShape, palette)
        GlassSelectionPill(pillTrack, destination, trackShape, palette, selection.border)
    }
    Surface(
        color = if (palette.isLiquidGlass) Color.Transparent else palette.customCardPaint ?: palette.background,
        modifier = Modifier.fillMaxWidth()
            .then(if (palette.isLiquidGlass) Modifier else Modifier.trainPilotBorder(
                width = 0.5.dp, color = palette.cardBorder.copy(alpha = 0.5f)))
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))) {
        val brandWidth = if (maxWidth >= 860.dp) 136.dp else 90.dp
        val inlineTabs = !navAtBottom && maxWidth >= 660.dp &&
            androidx.compose.ui.platform.LocalConfiguration.current.run { screenWidthDp > screenHeightDp }
        val navRow: @Composable () -> Unit = {
            if (pillTrack != null) {
                Box(Modifier.fillMaxWidth().glassPillRow(pillTrack, 1).padding(2.dp)) {
                    MainNavRow(tabSelected, strings, pillTrack, trackShape, onSelectTab)
                }
            } else MainNavRow(tabSelected, strings, pillTrack, trackShape, onSelectTab)
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(top = 2.dp, bottom = 4.dp, start = 12.dp, end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Brand and shortcuts
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BoxWithConstraints(
                    modifier = (if (inlineTabs) Modifier.width(brandWidth) else Modifier.weight(1f)).heightIn(min = 48.dp)
                        .trainPilotClickable(SoftShape(10.dp)) { onSelectTab(MainTab.HOME) }
                        .padding(horizontal = 4.dp)
                        .testTag("top_bar_brand_home"),
                    contentAlignment = Alignment.CenterStart
                ) {
                    val compact = maxWidth < 126.dp
                    val brandStyle = MaterialTheme.typography.titleMedium.copy(
                        fontSize = if (compact) 14.sp else 18.sp, letterSpacing = (-0.2).sp
                    )
                    if (compact) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            TrainPilotMountainLogo(modifier = Modifier.size(18.dp))
                            TrainPilotFitText("TrainPilot", style = brandStyle, color = palette.primary,
                                fontWeight = FontWeight.Bold, minSize = 9.sp)
                        }
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TrainPilotMountainLogo(modifier = Modifier.size(32.dp))
                            TrainPilotFitText("TrainPilot", style = brandStyle, color = palette.primary,
                                fontWeight = FontWeight.Bold, minSize = 11.sp)
                        }
                    }
                }

                if (inlineTabs) {
                    Box(Modifier.weight(1f).padding(horizontal = 6.dp).testTag("landscape_inline_tabs")) {
                        navRow()
                    }
                }
                if (onCustomize != null) {
                    val editLabel = when (currentLanguage) {
                        AppLanguage.HU -> "Oldal testreszabása"; AppLanguage.EN -> I18nOverlay.en("Customize page")
                        AppLanguage.DE -> "Seite anpassen"; AppLanguage.RO -> "Personalizează pagina"
                    }
                    if (palette.isLiquidGlass) {
                        val editShape = liquidTopShortcutShape
                        Surface(
                            shape = editShape,
                            color = Color.Transparent,
                            modifier = Modifier
                                .size(48.dp)
                                .alpha(if (customizeEnabled) 1f else 0.4f)
                                .glassHeaderControl(palette, editShape, GlassMaterialRole.Button)
                                .trainPilotClickable(editShape) { onCustomize() }
                                .semantics { contentDescription = editLabel }
                                .testTag("top_bar_customize_button")
                                .trainPilotBorder(1.dp, palette.cardBorder, editShape)
                                .clip(editShape)
                        ) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Edit, contentDescription = null, tint = palette.textPrimary,
                                    modifier = Modifier.size(20.dp))
                            }
                        }
                    } else {
                        FlatHeaderIconButton(Icons.Default.Edit, editLabel, active = false, onClick = { onCustomize() },
                            testTag = "top_bar_customize_button", dimmed = !customizeEnabled)
                    }
                    Spacer(Modifier.width(4.dp))
                }

                // Liquid shortcuts share the same header material and spring as the five-tab row.
                // Keep the brand outside the track and retain the original legacy controls verbatim.
                if (palette.isLiquidGlass) {
                    val shape = RoundedCornerShape(50)
                    val track = pillTrack
                    val labels = listOf(strings.navCoach, strings.navLog, strings.navCalendar, strings.settingsTitle)
                    val icons = listOf(TrainPilotCoachIcon, Icons.Default.Description, Icons.Default.CalendarMonth, Icons.Default.Settings)
                    val tags = listOf("top_bar_coach_button", "top_bar_journal_button", "top_bar_calendar_button", "top_bar_settings_button")
                    val actions = listOf<() -> Unit>(
                        { onSelectTab(MainTab.COACH) }, { onSelectTab(MainTab.LOG) },
                        { onSelectTab(MainTab.CALENDAR) }, onOpenSettings)
                    Box(Modifier.width(214.dp)
                        .then(if (track != null) Modifier.glassPillRow(track, 0)
                            else Modifier.glassHeaderControl(palette, shape, GlassMaterialRole.Navigation))
                        .testTag("top_shortcut_track").padding(2.dp)) {
                        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).selectableGroup(),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            labels.forEachIndexed { index, label ->
                                TopNavPillItem(label, icons[index], shortcutIndex == index, actions[index],
                                    modifier = Modifier.weight(1f).fillMaxHeight(),
                                    testTag = tags[index], compact = true, pillTrack = track, pillIndex = 5 + index,
                                    iconOnly = index >= 2, sharedGlassRow = true)
                            }
                        }
                    }
                } else Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    val isCalendarActive = (currentTab == MainTab.CALENDAR || currentSubScreen == SubScreen.CALENDAR_PLANNER) && currentSubScreen != SubScreen.SETTINGS_MAIN
                    val isCoachActive = (currentTab == MainTab.COACH || currentSubScreen == SubScreen.COACH_DETAIL) && currentSubScreen != SubScreen.SETTINGS_MAIN
                    val isSettingsActive = currentSubScreen == SubScreen.SETTINGS_MAIN

                    TopNavPillItem(
                        label = strings.navCoach,
                        icon = TrainPilotCoachIcon,
                        selected = isCoachActive,
                        onClick = { onSelectTab(MainTab.COACH) },
                        modifier = Modifier.width(54.dp),
                        testTag = "top_bar_coach_button",
                        compact = true
                    )
                    TopNavPillItem(
                        label = strings.navLog,
                        icon = Icons.Default.Description,
                        selected = currentTab == MainTab.LOG && currentSubScreen != SubScreen.SETTINGS_MAIN,
                        onClick = { onSelectTab(MainTab.LOG) },
                        modifier = Modifier.width(54.dp),
                        testTag = "top_bar_journal_button",
                        compact = true
                    )

                    FlatHeaderIconButton(Icons.Default.CalendarMonth, strings.navCalendar, isCalendarActive,
                        { onSelectTab(MainTab.CALENDAR) }, "top_bar_calendar_button")
                    FlatHeaderIconButton(Icons.Default.Settings, strings.settingsTitle, isSettingsActive,
                        onOpenSettings, "top_bar_settings_button")
                }
            }

            if (!navAtBottom && !inlineTabs) navRow()
        }
        }
    }
    }
}

/** The five primary tabs. Shared by the top header and the optional bottom bar (same tags, same shared glass pill). */
@Composable
internal fun MainNavRow(
    tabSelected: List<Boolean>,
    strings: LocalizedStrings,
    pillTrack: GlassPillTrack?,
    trackShape: androidx.compose.ui.graphics.Shape,
    onSelectTab: (MainTab) -> Unit
) {
    val palette = LocalTrainPilotPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .then(if (palette.isLiquidGlass && pillTrack == null) Modifier.glassHeaderControl(palette, trackShape, GlassMaterialRole.Navigation)
                .padding(2.dp) else Modifier)
            .testTag("top_nav_row")
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(if (palette.isLiquidGlass) 2.dp else 6.dp)
    ) {
        val itemModifier = Modifier.weight(1f).fillMaxHeight()

        TopNavPillItem(
            label = strings.navHome,
            icon = Icons.Default.Home,
            selected = tabSelected[0],
            onClick = { onSelectTab(MainTab.HOME) },
            modifier = itemModifier,
            testTag = "top_nav_home",
            pillTrack = pillTrack, pillIndex = 0
        )
        TopNavPillItem(
            label = strings.navPrograms,
            icon = Icons.AutoMirrored.Filled.FormatListBulleted,
            selected = tabSelected[1],
            onClick = { onSelectTab(MainTab.PROGRAMS) },
            modifier = itemModifier,
            testTag = "top_nav_programs",
            pillTrack = pillTrack, pillIndex = 1
        )
        TopNavPillItem(
            label = strings.navWorkout,
            icon = Icons.AutoMirrored.Filled.DirectionsRun,
            selected = tabSelected[2],
            onClick = { onSelectTab(MainTab.WORKOUT) },
            modifier = itemModifier,
            testTag = "top_nav_workout",
            pillTrack = pillTrack, pillIndex = 2
        )
        TopNavPillItem(
            label = strings.navProgress,
            icon = Icons.AutoMirrored.Filled.TrendingUp,
            selected = tabSelected[3],
            onClick = { onSelectTab(MainTab.PROGRESS) },
            modifier = itemModifier,
            testTag = "top_nav_progress",
            pillTrack = pillTrack, pillIndex = 3
        )
        TopNavPillItem(
            label = strings.navHealth,
            icon = if (tabSelected[4]) {
                Icons.Default.Favorite
            } else {
                Icons.Default.FavoriteBorder
            },
            selected = tabSelected[4],
            onClick = { onSelectTab(MainTab.HEALTH) },
            modifier = itemModifier,
            testTag = "top_nav_health",
            pillTrack = pillTrack, pillIndex = 4
        )
    }
}

/**
 * Optional bottom placement of the five primary tabs (user setting [NavBarPosition]). Same tags, labels and
 * shared glass pill as the header row, on its own track; the header then keeps brand, customise and shortcuts.
 */
@Composable
fun TrainPilotBottomTabBar(
    currentTab: MainTab,
    currentSubScreen: SubScreen,
    strings: LocalizedStrings,
    onSelectTab: (MainTab) -> Unit
) {
    val palette = LocalTrainPilotPalette.current
    val selection = remember(palette) { palette.selectionColors() }
    val shortcutActive = currentSubScreen == SubScreen.SETTINGS_MAIN || currentTab == MainTab.COACH ||
        currentSubScreen == SubScreen.COACH_DETAIL || currentTab == MainTab.LOG ||
        currentTab == MainTab.CALENDAR || currentSubScreen == SubScreen.CALENDAR_PLANNER
    val tabSelected = listOf(
        currentTab == MainTab.HOME && currentSubScreen == SubScreen.NONE,
        (currentTab == MainTab.PROGRAMS || currentSubScreen == SubScreen.PROGRAMS_LIST) && currentSubScreen != SubScreen.SETTINGS_MAIN,
        isWorkoutTabSelected(currentTab, currentSubScreen),
        currentTab == MainTab.PROGRESS && currentSubScreen == SubScreen.NONE,
        currentTab == MainTab.HEALTH && currentSubScreen == SubScreen.NONE
    ).map { it && (!palette.isLiquidGlass || !shortcutActive) }
    val glassNav = palette.glassEffectsActive(LocalGlassOpticsEnabled.current)
    val pillTrack = if (glassNav) remember { GlassPillTrack(commonCoordinates = true) } else null
    val trackShape = RoundedCornerShape(50)
    Box(Modifier.fillMaxWidth().glassPillHost(pillTrack).testTag("bottom_tab_bar")) {
        if (palette.isLiquidGlass) {
            // FIXES 189: the same optical band as the header, feathered on its TOP edge instead of the bottom one, so the
            // page content runs under a slightly transparent bar instead of stopping at a solid strip.
            Box(Modifier.matchParentSize()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    val fadeEnd = 8.dp.toPx().coerceAtMost(size.height)
                    drawRect(Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color.Black), startY = 0f, endY = fadeEnd
                    ), blendMode = BlendMode.DstIn)
                }
                .glassHeaderMaterial(palette, SoftShape(0.dp), preserveOriginalMaterial = true)
                .testTag("bottom_bar_glass_background"))
        }
        if (pillTrack != null) {
            GlassPillRowBackground(pillTrack, 0, trackShape, palette)
            GlassSelectionPill(pillTrack, tabSelected.indexOf(true), trackShape, palette, selection.border)
        }
        Surface(
            color = if (palette.isLiquidGlass) Color.Transparent else palette.customCardPaint ?: palette.background,
            modifier = Modifier.fillMaxWidth()
                .then(if (palette.isLiquidGlass) Modifier else Modifier.trainPilotBorder(
                    width = 0.5.dp, color = palette.cardBorder.copy(alpha = 0.5f)))
        ) {
            Box(Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.navigationBars)
                .padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 4.dp)) {
                if (pillTrack != null) {
                    Box(Modifier.fillMaxWidth().glassPillRow(pillTrack, 0).padding(2.dp)) {
                        MainNavRow(tabSelected, strings, pillTrack, trackShape, onSelectTab)
                    }
                } else MainNavRow(tabSelected, strings, null, trackShape, onSelectTab)
            }
        }
    }
}

private val liquidTopShortcutShape = RoundedCornerShape(50)

@Composable
internal fun TopNavPillItem(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "",
    compact: Boolean = false,
    /** Non-null: a shared [GlassSelectionPill] paints the selection; the item stays transparent. */
    pillTrack: GlassPillTrack? = null,
    pillIndex: Int = -1,
    iconOnly: Boolean = false,
    sharedGlassRow: Boolean = false
) {
    val palette = LocalTrainPilotPalette.current
    val selection = remember(palette) { palette.selectionColors() }
    // Material family is independent from the expensive optics gate (active measurement).
    val glass = palette.isLiquidGlass
    val hosted = glass && pillTrack != null
    val legacyShape = HeaderCapsuleShape
    val itemShape = if (glass) liquidTopShortcutShape else legacyShape
    val glowModifier = if (selected && !glass) Modifier.trainPilotSoftGlow(palette.primary, legacyShape) else Modifier
    val fill = if (glass || selected) Color.Transparent else palette.surface
    val activeBackground = if (!glass && selected) Modifier.background(activeCapsuleBrush(selection)) else Modifier
    val source = remember { MutableInteractionSource() }
    val ownGlass = !hosted && (selected || (compact && !sharedGlassRow))
    val observeDrag = if (hosted && selected && rememberGlassMotionEnabled()) pillTrack?.drag?.observe() ?: Modifier else Modifier
    val selectedModifier = if (glass) observeDrag.trainPilotPressIndication(itemShape, source, domeLens = hosted)
        .selectable(selected, interactionSource = source,
            indication = null, role = Role.Tab, onClick = onClick)
        .then(if (ownGlass) Modifier.glassHeaderControl(palette, itemShape,
            if (selected) GlassMaterialRole.Selection else GlassMaterialRole.Button) else Modifier)
    else Modifier.selectable(selected = selected, enabled = true, role = Role.Tab, onClick = onClick)

    Surface(
        shape = itemShape,
        color = fill,
        modifier = modifier
            .glassPillSlot(if (hosted) pillTrack else null, pillIndex)
            .heightIn(min = 48.dp)
            // Flat themes: the touch target (selectable + tag) keeps the full 48 dp, the capsule is 1 dp
            // shorter on each side (46 dp visible, 5% lower); Liquid keeps its own geometry.
            .then(if (glass) Modifier else Modifier.clip(itemShape).then(selectedModifier)
                .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier)
                .padding(vertical = (48.dp - HeaderCapsuleHeight) / 2))
            .then(glowModifier)
            .then(if (glass) Modifier else Modifier.trainPilotBorder(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) selection.border else palette.cardBorder,
                shape = itemShape
            ))
            .clip(itemShape)
            .then(activeBackground)
            .then(if (glass) selectedModifier else Modifier)
            .then(if (glass && testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier)
    ) {
        Column(
            modifier = Modifier.padding(
                vertical = if (compact) 3.dp else 5.dp,
                horizontal = 2.dp
            ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = if (iconOnly) label else null,
                tint = if (selected) selection.foreground else palette.textSecondary,
                modifier = Modifier.size(if (iconOnly) 20.dp else if (compact) 16.dp else 18.dp)
            )
            if (!iconOnly) {
            Spacer(modifier = Modifier.height(if (compact) 2.dp else 3.dp))
            val labelStyle = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                fontSize = 10.sp
            )
            val labelColor = if (selected) selection.foreground else palette.textPrimary
            if (compact) TrainPilotFitText(label, style = labelStyle, color = labelColor,
                minSize = 8.sp, textAlign = TextAlign.Center)
            else Text(label, style = labelStyle, color = labelColor, maxLines = 2,
                textAlign = TextAlign.Center, softWrap = true, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
fun TrainPilotRedCloseButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: androidx.compose.ui.unit.Dp = 38.dp,
    testTag: String = "",
    enabled: Boolean = true,
    closeDescription: String? = null
) {
    val strings = LocalTrainPilotStrings.current
    val palette = LocalTrainPilotPalette.current
    val interaction = remember { MutableInteractionSource() }
    val pressed = if (palette.isLiquidGlass) false else interaction.collectIsPressedAsState().value
    val colors = com.repforge.app.ui.theme.TrainPilotActionAppearance
    val shape = HeaderCapsuleShape
    val width = if (palette.isLiquidGlass) size + 10.dp else iconCapsuleWidth(false)
    val height = if (palette.isLiquidGlass) (size - 10.dp).coerceAtLeast(minOf(size, 24.dp)) else iconCapsuleHeight(false)
    val fill = lerp(colors.negativeBackground, colors.negativeForeground, if (pressed) .10f else 0f)
    val disabledAlpha = if (enabled) 1f else .5f
    // The visual capsule sits inside the same accessible hit target.
    Box(modifier = modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
        .clickable(enabled = enabled, interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
        .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier), contentAlignment = Alignment.Center) {
        Surface(shape = shape, color = if (enabled && palette.isLiquidGlass) Color.Transparent else fill.copy(alpha = disabledAlpha),
            modifier = Modifier.size(width, height).clip(shape)
                .then(if (palette.isLiquidGlass) Modifier.trainPilotPressIndication(shape, interaction, enabled) else Modifier.indication(interaction, ripple()))
                .then(if (enabled && palette.isLiquidGlass)
                    Modifier.liquidActionMaterial(palette, shape, fill, colors.negativeOutline) else Modifier)
                .border(1.dp, colors.negativeOutline.copy(alpha = if (enabled) .7f else .3f), shape)
                .then(if (testTag.isNotEmpty()) Modifier.testTag("${testTag}_visual") else Modifier)) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Icon(Icons.Default.Close, contentDescription = closeDescription ?: strings.closeAction,
                    tint = colors.negativeForeground.copy(alpha = if (enabled) 1f else .38f), modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
fun SubScreenTopBar(
    title: String,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    rightExtraContent: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    // Sheet hosts use the compact card gutter, not enough for the title and close target.
    headerInset: androidx.compose.ui.unit.Dp = if (LocalTrainPilotInSheet.current) 12.dp else 0.dp
) {
    val palette = LocalTrainPilotPalette.current
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = headerInset),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        if (leadingIcon != null) Icon(leadingIcon, null, tint = palette.primary, modifier = Modifier.padding(end = 8.dp).size(22.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = palette.textPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (rightExtraContent != null) {
                rightExtraContent()
            }
            TrainPilotRedCloseButton(
                onClick = onBack,
                testTag = "subscreen_back_button"
            )
        }
    }
}

@Composable
fun TrainPilotBottomNavigationBar(
    currentTab: MainTab,
    strings: LocalizedStrings,
    onSelectTab: (MainTab) -> Unit
) {
    val palette = LocalTrainPilotPalette.current
    Surface(
        color = if (palette.isLiquidGlass) Color.Transparent else palette.cardPaint,
        tonalElevation = if (palette.isLiquidGlass) 0.dp else 8.dp,
        modifier = Modifier
            .fillMaxWidth()
            .trainPilotGlassMaterial(palette, SoftShape(0.dp))
            .trainPilotBorder(width = 1.dp, color = palette.cardBorder.copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(vertical = 6.dp, horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val items = listOf(
                Triple(MainTab.HOME, strings.navHome, Icons.Default.Home),
                Triple(MainTab.WORKOUT, strings.navWorkout, Icons.AutoMirrored.Filled.DirectionsRun),
                Triple(MainTab.LOG, strings.navLog, Icons.Default.Description),
                Triple(MainTab.PROGRESS, strings.navProgress, Icons.AutoMirrored.Filled.TrendingUp),
                Triple(
                    MainTab.HEALTH,
                    strings.navHealth,
                    if (currentTab == MainTab.HEALTH) Icons.Default.Favorite else Icons.Default.FavoriteBorder
                )
            )

            items.forEach { (tab, label, icon) ->
                val isSelected = currentTab == tab
                val selection = remember(palette) { palette.selectionColors() }
                val tint = if (isSelected) selection.foreground else palette.textSecondary
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .background(if (isSelected) selection.surface else Color.Transparent, SoftShape(12.dp))
                        .selectable(selected = isSelected, role = Role.Tab, onClick = { onSelectTab(tab) })
                        .padding(vertical = 6.dp)
                        .testTag("bottom_nav_${tab.name.lowercase()}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = tint,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 11.5.sp
                        ),
                        color = tint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
