package com.example.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuOpen
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.data.preferences.UserPreferences
import com.example.ui.components.AppleLiquidBottomDock
import com.example.ui.components.DevouementBrandEmblem
import com.example.ui.components.DevouementWordmark
import com.example.ui.components.LiquidGlassBackground
import com.example.ui.components.LocalBottomDockInset
import com.example.ui.navigation.DevouementDestination
import com.example.ui.screens.alarms.AlarmsScreen
import com.example.ui.screens.analytics.AnalyticsScreen
import com.example.ui.screens.calendar.CalendarScreen
import com.example.ui.screens.countdowns.CountdownsScreen
import com.example.ui.screens.goals.GoalsScreen
import com.example.ui.screens.habits.HabitsScreen
import com.example.ui.screens.intro.DevouementIntroScreen
import com.example.ui.screens.intro.DevouementSplashScreen
import com.example.ui.screens.journal.JournalScreen
import com.example.ui.screens.routines.RoutinesScreen
import com.example.ui.screens.settings.SettingsScreen
import com.example.ui.screens.tasks.TasksScreen
import com.example.ui.screens.timeline.TimelineScreen
import com.example.ui.theme.DevouementTheme
import com.example.ui.theme.LocalGlassPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class AppLaunchStage {
    LOADING,
    INTRO,
    SPLASH,
    MAIN
}

@Composable
fun DevouementApp(viewModel: DevouementViewModel) {
    val prefsState by viewModel.preferences.collectAsStateWithLifecycle()
    val prefs = prefsState ?: UserPreferences()

    var stage by remember { mutableStateOf(AppLaunchStage.LOADING) }
    var initializedStage by remember { mutableStateOf(false) }

    LaunchedEffect(prefsState) {
        if (prefsState != null && !initializedStage) {
            initializedStage = true
            stage = if (prefsState!!.hasCompletedIntro) AppLaunchStage.SPLASH else AppLaunchStage.INTRO
        }
    }

    DevouementTheme(
        themeMode = prefs.themeMode,
        accentPreset = prefs.accentPreset
    ) {
        AnimatedContent(
            targetState = stage,
            transitionSpec = { fadeIn(tween(420)) togetherWith fadeOut(tween(300)) },
            label = "launch_stage"
        ) { currentStage ->
            when (currentStage) {
                AppLaunchStage.LOADING -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(LocalGlassPalette.current.canvasBackground)
                    )
                }
                AppLaunchStage.INTRO -> {
                    DevouementIntroScreen(
                        onContinue = {
                            viewModel.completeIntro()
                            stage = AppLaunchStage.MAIN
                        }
                    )
                }
                AppLaunchStage.SPLASH -> {
                    DevouementSplashScreen(
                        onFinished = { stage = AppLaunchStage.MAIN }
                    )
                }
                AppLaunchStage.MAIN -> {
                    DevouementMainShell(
                        viewModel = viewModel,
                        startRoute = DevouementDestination.fromRoute(prefs.lastRoute).route,
                        onReplayIntro = { stage = AppLaunchStage.INTRO }
                    )
                }
            }
        }
    }
}

@Composable
private fun DevouementMainShell(
    viewModel: DevouementViewModel,
    startRoute: String,
    onReplayIntro: () -> Unit
) {
    val glass = LocalGlassPalette.current
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: DevouementDestination.TIMELINE.route
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var railExpanded by remember { mutableStateOf(true) }

    // Real-time GPU blur on the background app whenever the sidebar drawer is open/opening
    val isDrawerOpeningOrOpen = drawerState.targetValue == DrawerValue.Open || drawerState.isOpen
    val backgroundBlurRadius by animateDpAsState(
        targetValue = if (isDrawerOpeningOrOpen) 18.dp else 0.dp,
        animationSpec = tween(260),
        label = "drawer_bg_blur"
    )

    LaunchedEffect(statusMessage) {
        if (statusMessage != null) {
            delay(2400L)
            viewModel.clearMessage()
        }
    }

    fun navigateTo(destination: DevouementDestination) {
        viewModel.saveLastRoute(destination.route)
        navController.navigate(destination.route) {
            popUpTo(navController.graph.startDestinationId) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpandedScreen = maxWidth >= 840.dp

        val contentHost: @Composable (Boolean) -> Unit = { showMenuBtn ->
            // Capture the entire background + NavHost into a live GraphicsLayer for real Liquid Glass dock blur
            val backdropLayer = rememberGraphicsLayer()
            var rootWindowOffset by remember { mutableStateOf(Offset.Zero) }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .onGloballyPositioned { rootWindowOffset = it.positionInWindow() }
            ) {
                // Recorded layer: background + active screen
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithContent {
                            backdropLayer.record {
                                this@drawWithContent.drawContent()
                            }
                            drawLayer(backdropLayer)
                        }
                ) {
                    LiquidGlassBackground(wallpaperAlpha = if (glass.isDark) 0.08f else 0.12f) {
                        NavHost(
                            navController = navController,
                            startDestination = startRoute,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            composable(DevouementDestination.TIMELINE.route) {
                                TimelineScreen(
                                    viewModel = viewModel,
                                    onOpenDrawer = { scope.launch { drawerState.open() } },
                                    showDrawerButton = showMenuBtn
                                )
                            }
                            composable(DevouementDestination.ALARMS.route) {
                                AlarmsScreen(
                                    viewModel = viewModel,
                                    onOpenDrawer = { scope.launch { drawerState.open() } },
                                    showDrawerButton = showMenuBtn
                                )
                            }
                            composable(DevouementDestination.HABITS.route) {
                                HabitsScreen(
                                    viewModel = viewModel,
                                    onOpenDrawer = { scope.launch { drawerState.open() } },
                                    showDrawerButton = showMenuBtn
                                )
                            }
                            composable(DevouementDestination.TASKS.route) {
                                TasksScreen(
                                    viewModel = viewModel,
                                    onOpenDrawer = { scope.launch { drawerState.open() } },
                                    showDrawerButton = showMenuBtn
                                )
                            }
                            composable(DevouementDestination.GOALS.route) {
                                GoalsScreen(
                                    viewModel = viewModel,
                                    onOpenDrawer = { scope.launch { drawerState.open() } },
                                    showDrawerButton = showMenuBtn
                                )
                            }
                            composable(DevouementDestination.ROUTINES.route) {
                                RoutinesScreen(
                                    viewModel = viewModel,
                                    onOpenDrawer = { scope.launch { drawerState.open() } },
                                    showDrawerButton = showMenuBtn
                                )
                            }
                            composable(DevouementDestination.COUNTDOWNS.route) {
                                CountdownsScreen(
                                    viewModel = viewModel,
                                    onOpenDrawer = { scope.launch { drawerState.open() } },
                                    showDrawerButton = showMenuBtn
                                )
                            }
                            composable(DevouementDestination.CALENDAR.route) {
                                CalendarScreen(
                                    viewModel = viewModel,
                                    onOpenDrawer = { scope.launch { drawerState.open() } },
                                    showDrawerButton = showMenuBtn,
                                    onOpenDateInTimeline = { epochDay ->
                                        viewModel.selectDate(epochDay)
                                        navigateTo(DevouementDestination.TIMELINE)
                                    }
                                )
                            }
                            composable(DevouementDestination.ANALYTICS.route) {
                                AnalyticsScreen(
                                    viewModel = viewModel,
                                    onOpenDrawer = { scope.launch { drawerState.open() } },
                                    showDrawerButton = showMenuBtn
                                )
                            }
                            composable(DevouementDestination.JOURNAL.route) {
                                JournalScreen(
                                    viewModel = viewModel,
                                    onOpenDrawer = { scope.launch { drawerState.open() } },
                                    showDrawerButton = showMenuBtn
                                )
                            }
                            composable(DevouementDestination.SETTINGS.route) {
                                SettingsScreen(
                                    viewModel = viewModel,
                                    onOpenDrawer = { scope.launch { drawerState.open() } },
                                    showDrawerButton = showMenuBtn,
                                    onReplayIntro = onReplayIntro
                                )
                            }
                        }
                    }
                }

                // Dynamic Island-inspired floating status capsule
                AnimatedVisibility(
                    visible = statusMessage != null,
                    enter = fadeIn(tween(180)) + slideInVertically { -it },
                    exit = fadeOut(tween(180)) + slideOutVertically { -it },
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = 12.dp, start = 24.dp, end = 24.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = glass.glassDrawerSurface,
                        border = BorderStroke(0.75.dp, glass.specularTopBorder),
                        shadowElevation = 10.dp
                    ) {
                        Text(
                            text = statusMessage ?: "",
                            style = MaterialTheme.typography.labelLarge,
                            color = glass.textPrimary,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp)
                        )
                    }
                }

                // Real-blur Apple Music Liquid Glass floating bottom dock on phones
                if (showMenuBtn) {
                    AppleLiquidBottomDock(
                        currentRoute = currentRoute,
                        onSelectDestination = { navigateTo(it) },
                        backdropLayer = backdropLayer,
                        rootWindowOffset = rootWindowOffset,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                    )
                }
            }
        }

        if (isExpandedScreen) {
            CompositionLocalProvider(LocalBottomDockInset provides 0.dp) {
                LiquidGlassBackground(wallpaperAlpha = if (glass.isDark) 0.08f else 0.12f) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        CollapsibleLiquidSidebar(
                            expanded = railExpanded,
                            currentRoute = currentRoute,
                            onToggleExpand = { railExpanded = !railExpanded },
                            onSelectDestination = { navigateTo(it) }
                        )
                        Box(modifier = Modifier.weight(1f)) {
                            contentHost(false)
                        }
                    }
                }
            }
        } else {
            CompositionLocalProvider(LocalBottomDockInset provides 88.dp) {
                ModalNavigationDrawer(
                    drawerState = drawerState,
                    // Light translucent veil so the live blurred background shines through the sidebar!
                    scrimColor = Color.Black.copy(alpha = if (glass.isDark) 0.24f else 0.10f),
                    drawerContent = {
                        ModalDrawerSheet(
                            drawerContainerColor = Color.Transparent,
                            modifier = Modifier
                                .fillMaxHeight()
                                .width(296.dp)
                                .statusBarsPadding()
                                .navigationBarsPadding()
                                .padding(12.dp)
                        ) {
                            FloatingAppleDrawerContent(
                                currentRoute = currentRoute,
                                onSelectDestination = { dest ->
                                    scope.launch { drawerState.close() }
                                    navigateTo(dest)
                                }
                            )
                        }
                    }
                ) {
                    // Live GPU blur applied cleanly to the entire app behind the opened Liquid Glass sidebar
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .blur(
                                radius = backgroundBlurRadius,
                                edgeTreatment = BlurredEdgeTreatment.Rectangle
                            )
                    ) {
                        contentHost(true)
                    }
                }
            }
        }
    }
}

@Composable
private fun FloatingAppleDrawerContent(
    currentRoute: String,
    onSelectDestination: (DevouementDestination) -> Unit
) {
    val glass = LocalGlassPalette.current
    val shape = RoundedCornerShape(30.dp)
    val sections = remember { DevouementDestination.entries.groupBy { it.section } }

    // Genuine translucent Liquid Glass sidebar so the live blurred screen shines through
    val glassBg = if (glass.isDark) {
        Color(0xFF14151B).copy(alpha = 0.62f)
    } else {
        Color.White.copy(alpha = 0.64f)
    }
    val glassSheen = Brush.verticalGradient(
        0.0f to if (glass.isDark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.65f),
        0.22f to Color.Transparent,
        0.85f to Color.Transparent,
        1.0f to if (glass.isDark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.42f)
    )
    val prismaticRim = Brush.verticalGradient(
        0.0f to if (glass.isDark) Color.White.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.96f),
        0.5f to if (glass.isDark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.42f),
        1.0f to if (glass.isDark) Color.White.copy(alpha = 0.30f) else Color.White.copy(alpha = 0.85f)
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .shadow(
                elevation = 18.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = if (glass.isDark) 0.55f else 0.16f),
                spotColor = Color.Black.copy(alpha = if (glass.isDark) 0.55f else 0.14f)
            )
            .clip(shape)
            .background(glassBg)
            .background(glassSheen)
            .border(1.1.dp, prismaticRim, shape)
            .padding(horizontal = 14.dp, vertical = 18.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            DevouementBrandEmblem(size = 38.dp)
            Spacer(modifier = Modifier.width(12.dp))
            DevouementWordmark(fontSizeSp = 14f)
        }

        Spacer(modifier = Modifier.height(14.dp))
        HorizontalDivider(color = glass.hairlineDivider)
        Spacer(modifier = Modifier.height(10.dp))

        sections.forEach { (sectionTitle, destinations) ->
            Text(
                text = sectionTitle.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                    letterSpacing = 1.1.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = glass.textTertiary,
                modifier = Modifier.padding(start = 12.dp, top = 10.dp, bottom = 4.dp)
            )
            destinations.forEach { dest ->
                val selected = currentRoute == dest.route
                val itemShape = RoundedCornerShape(16.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 46.dp)
                        .clip(itemShape)
                        .background(
                            if (selected) {
                                if (glass.isDark) Color.White.copy(alpha = 0.14f) else glass.accent.copy(alpha = 0.13f)
                            } else Color.Transparent
                        )
                        .border(
                            width = if (selected) 0.8.dp else 0.dp,
                            color = if (selected) Color.White.copy(alpha = if (glass.isDark) 0.30f else 0.85f) else Color.Transparent,
                            shape = itemShape
                        )
                        .clickable { onSelectDestination(dest) }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("nav_item_${dest.route}"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                        contentDescription = null,
                        tint = if (selected) glass.accent else glass.textSecondary,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.width(13.dp))
                    Text(
                        text = dest.label,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                        ),
                        color = if (selected) glass.textPrimary else glass.textSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun CollapsibleLiquidSidebar(
    expanded: Boolean,
    currentRoute: String,
    onToggleExpand: () -> Unit,
    onSelectDestination: (DevouementDestination) -> Unit
) {
    val glass = LocalGlassPalette.current
    val width = if (expanded) 248.dp else 76.dp
    val shape = RoundedCornerShape(26.dp)
    val glassBg = if (glass.isDark) Color(0xFF14151B).copy(alpha = 0.64f) else Color.White.copy(alpha = 0.66f)

    Column(
        modifier = Modifier
            .fillMaxHeight()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(start = 10.dp, top = 10.dp, bottom = 10.dp)
            .width(width)
            .clip(shape)
            .background(glassBg)
            .border(1.dp, glass.specularTopBorder, shape)
            .padding(horizontal = 10.dp, vertical = 14.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = if (expanded) Alignment.Start else Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = if (expanded) Arrangement.SpaceBetween else Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (expanded) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    DevouementBrandEmblem(size = 32.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                    DevouementWordmark(fontSizeSp = 12.5f)
                }
            }
            IconButton(onClick = onToggleExpand) {
                Icon(
                    imageVector = if (expanded) Icons.AutoMirrored.Rounded.MenuOpen else Icons.Rounded.Menu,
                    contentDescription = if (expanded) stringResource(R.string.cd_close_drawer) else stringResource(R.string.cd_open_drawer),
                    tint = glass.textPrimary
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        HorizontalDivider(color = glass.hairlineDivider)
        Spacer(modifier = Modifier.height(8.dp))

        DevouementDestination.entries.forEach { dest ->
            val selected = currentRoute == dest.route
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (selected) glass.accentSoft else Color.Transparent)
                    .clickable { onSelectDestination(dest) }
                    .padding(horizontal = if (expanded) 12.dp else 0.dp, vertical = 9.dp)
                    .testTag("rail_item_${dest.route}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = if (expanded) Arrangement.Start else Arrangement.Center
            ) {
                Icon(
                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                    contentDescription = dest.label,
                    tint = if (selected) glass.accent else glass.textSecondary,
                    modifier = Modifier.size(19.dp)
                )
                if (expanded) {
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = dest.label,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                        ),
                        color = if (selected) glass.textPrimary else glass.textSecondary
                    )
                }
            }
        }
    }
}
