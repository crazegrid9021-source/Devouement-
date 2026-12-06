package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.ui.navigation.DevouementDestination
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.LocalGlassPalette
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * Extra bottom clearance needed when the floating Apple-style bottom pill dock is visible.
 */
val LocalBottomDockInset = compositionLocalOf { 0.dp }

/**
 * Serene, ultra-minimal Apple Liquid Glass canvas.
 * Keeps main workspaces calm and airy while reserving richer wallpaper depth for Intro/Splash.
 */
@Composable
fun LiquidGlassBackground(
    modifier: Modifier = Modifier,
    wallpaperAlpha: Float = 0.08f,
    content: @Composable BoxScope.() -> Unit
) {
    val glass = LocalGlassPalette.current
    val artworkRes = if (glass.isDark) {
        R.drawable.img_liquid_glass_dark_1796549358888
    } else {
        R.drawable.img_liquid_glass_light_1796549358376
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(glass.canvasBackground)
    ) {
        if (wallpaperAlpha > 0.01f) {
            Image(
                painter = painterResource(id = artworkRes),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = wallpaperAlpha,
                modifier = Modifier.fillMaxSize()
            )
        }
        Canvas(modifier = Modifier.fillMaxSize()) {
            val ambientTint = glass.accent.copy(alpha = if (glass.isDark) 0.045f else 0.03f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(ambientTint, Color.Transparent),
                    center = Offset(size.width * 0.85f, size.height * 0.05f),
                    radius = size.maxDimension * 0.45f
                ),
                radius = size.maxDimension * 0.45f,
                center = Offset(size.width * 0.85f, size.height * 0.05f)
            )
        }
        content()
    }
}

/**
 * Minimal Apple-inspired frosted glass surface with whisper-thin 0.6dp specular rim.
 */
@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    elevated: Boolean = false,
    tintColor: Color? = null,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val glass = LocalGlassPalette.current
    val baseFill = tintColor ?: if (elevated) glass.glassSurfaceElevated else glass.glassSurface

    val borderBrush = Brush.verticalGradient(
        colors = listOf(
            glass.specularTopBorder,
            glass.specularBottomBorder
        )
    )

    val sheenBrush = Brush.verticalGradient(
        colors = listOf(
            if (glass.isDark) Color.White.copy(alpha = 0.03f) else Color.White.copy(alpha = 0.35f),
            Color.Transparent
        )
    )

    val cardModifier = modifier
        .shadow(
            elevation = if (glass.isDark) 0.dp else 2.dp,
            shape = shape,
            ambientColor = glass.shadowColor,
            spotColor = glass.shadowColor
        )
        .clip(shape)
        .background(baseFill)
        .background(sheenBrush)
        .border(width = 0.6.dp, brush = borderBrush, shape = shape)
        .let { m -> if (onClick != null) m.clickable(onClick = onClick) else m }

    Column(
        modifier = cardModifier.padding(contentPadding),
        content = content
    )
}

/**
 * Signature Apple Segmented Control: clean capsule track with crisp elevated frosted thumb.
 */
@Composable
fun <T> AppleSegmentedControl(
    items: List<T>,
    selectedItem: T,
    itemLabel: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    itemTestTag: ((T) -> String)? = null
) {
    val glass = LocalGlassPalette.current
    val trackShape = RoundedCornerShape(50)

    Row(
        modifier = modifier
            .clip(trackShape)
            .background(glass.subtleFill)
            .border(0.6.dp, glass.hairlineDivider, trackShape)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEach { item ->
            val selected = item == selectedItem
            val thumbBg by animateColorAsState(
                targetValue = if (selected) {
                    if (glass.isDark) Color(0xFF2C2C32) else Color.White
                } else Color.Transparent,
                animationSpec = tween(180),
                label = "seg_bg"
            )
            val textColor by animateColorAsState(
                targetValue = if (selected) glass.textPrimary else glass.textSecondary,
                animationSpec = tween(180),
                label = "seg_txt"
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 36.dp)
                    .shadow(
                        elevation = if (selected && !glass.isDark) 2.dp else 0.dp,
                        shape = trackShape,
                        ambientColor = glass.shadowColor,
                        spotColor = glass.shadowColor
                    )
                    .clip(trackShape)
                    .background(thumbBg)
                    .clickable { onSelect(item) }
                    .let { m -> itemTestTag?.invoke(item)?.let { tag -> m.testTag(tag) } ?: m }
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = itemLabel(item),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    color = textColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Refined minimal Apple pill button / chip with quiet translucent surface.
 */
@Composable
fun LiquidGlassPill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    accentOverride: Color? = null
) {
    val glass = LocalGlassPalette.current
    val activeAccent = accentOverride ?: glass.accent
    val bgColor by animateColorAsState(
        targetValue = if (selected) activeAccent.copy(alpha = if (glass.isDark) 0.22f else 0.13f)
        else glass.subtleFill,
        animationSpec = tween(180),
        label = "pill_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) activeAccent.copy(alpha = 0.45f) else Color.Transparent,
        animationSpec = tween(180),
        label = "pill_border"
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) activeAccent else glass.textSecondary,
        animationSpec = tween(180),
        label = "pill_text"
    )

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = bgColor,
        border = if (selected) BorderStroke(0.75.dp, borderColor) else null,
        modifier = modifier.defaultMinSize(minHeight = 36.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = textColor,
                    modifier = Modifier.size(15.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Minimal circular Apple Liquid Glass floating action button.
 */
@Composable
fun LiquidGlassFab(
    onClick: () -> Unit,
    icon: ImageVector,
    contentDescription: String,
    modifier: Modifier = Modifier,
    label: String? = null
) {
    val glass = LocalGlassPalette.current
    val bottomDockInset = LocalBottomDockInset.current
    val borderBrush = Brush.verticalGradient(
        colors = listOf(Color.White.copy(alpha = 0.48f), Color.White.copy(alpha = 0.08f))
    )

    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = glass.accent,
        shadowElevation = 6.dp,
        modifier = modifier
            .padding(bottom = bottomDockInset)
            .size(54.dp)
            .border(0.8.dp, borderBrush, CircleShape)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

/**
 * Real iOS 26 Apple Music-style Liquid Glass floating bottom dock.
 * Samples and blurs the live scrolling screen content underneath via GraphicsLayer,
 * layers optical glass refraction rims & specular highlights, and glides a frosted
 * Liquid Glass lens capsule smoothly behind the active tab.
 */
@Composable
fun AppleLiquidBottomDock(
    currentRoute: String,
    onSelectDestination: (DevouementDestination) -> Unit,
    backdropLayer: GraphicsLayer? = null,
    rootWindowOffset: Offset = Offset.Zero,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassPalette.current
    val primaryTabs = listOf(
        DevouementDestination.TIMELINE,
        DevouementDestination.HABITS,
        DevouementDestination.TASKS,
        DevouementDestination.CALENDAR
    )
    val selectedIndex = primaryTabs.indexOfFirst { it.route == currentRoute }

    val pillShape = RoundedCornerShape(50)
    var dockWindowOffset by remember { mutableStateOf(Offset.Zero) }

    // Ultra-translucent optical glass tint so real blurred content shines through
    val glassTint = if (glass.isDark) {
        Color(0xFF14151B).copy(alpha = 0.44f)
    } else {
        Color.White.copy(alpha = 0.42f)
    }

    // Dual-arc prismatic rim border (bright top & bottom glass light catch, delicate sides)
    val prismaticRim = Brush.verticalGradient(
        0.0f to if (glass.isDark) Color.White.copy(alpha = 0.48f) else Color.White.copy(alpha = 0.96f),
        0.35f to if (glass.isDark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.42f),
        0.68f to if (glass.isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.08f),
        1.0f to if (glass.isDark) Color.White.copy(alpha = 0.34f) else Color.White.copy(alpha = 0.88f)
    )

    // Curved specular gloss reflection across top edge + internal bounce light along bottom edge
    val opticalSheen = Brush.verticalGradient(
        0.0f to if (glass.isDark) Color.White.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.72f),
        0.24f to if (glass.isDark) Color.White.copy(alpha = 0.05f) else Color.White.copy(alpha = 0.16f),
        0.78f to Color.Transparent,
        1.0f to if (glass.isDark) Color.White.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.48f)
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp)
                .onGloballyPositioned { dockWindowOffset = it.positionInWindow() }
                .shadow(
                    elevation = if (glass.isDark) 18.dp else 14.dp,
                    shape = pillShape,
                    ambientColor = Color.Black.copy(alpha = if (glass.isDark) 0.55f else 0.18f),
                    spotColor = Color.Black.copy(alpha = if (glass.isDark) 0.55f else 0.16f)
                )
                .clip(pillShape)
        ) {
            // Layer 1: REAL live GPU-blurred backdrop sampled directly from the screen underneath
            if (backdropLayer != null) {
                val relX = dockWindowOffset.x - rootWindowOffset.x
                val relY = dockWindowOffset.y - rootWindowOffset.y
                Canvas(
                    modifier = Modifier
                        .matchParentSize()
                        .graphicsLayer {
                            // Subtle convex lens magnification like physical curved glass
                            scaleX = 1.04f
                            scaleY = 1.08f
                        }
                        .blur(radius = 22.dp, edgeTreatment = BlurredEdgeTreatment.Rectangle)
                ) {
                    if (backdropLayer.size.width > 0 && backdropLayer.size.height > 0) {
                        translate(left = -relX, top = -relY) {
                            drawLayer(backdropLayer)
                        }
                    }
                }
            }

            // Layer 2: Crystal translucent tint + optical sheen + inner chromatic depth bevel
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(glassTint)
                    .background(opticalSheen)
                    .border(width = 1.15.dp, brush = prismaticRim, shape = pillShape)
            )

            // Layer 3: Gliding Liquid Glass active tab pill + 4 evenly spaced tabs
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(5.dp)
            ) {
                val tabWidth = maxWidth / primaryTabs.size
                if (selectedIndex >= 0) {
                    val indicatorX by animateDpAsState(
                        targetValue = tabWidth * selectedIndex,
                        animationSpec = spring(
                            dampingRatio = 0.74f,
                            stiffness = Spring.StiffnessMediumLow
                        ),
                        label = "liquid_tab_slide"
                    )
                    val activePillFill = if (glass.isDark) {
                        Color.White.copy(alpha = 0.16f)
                    } else {
                        Color.Black.copy(alpha = 0.085f)
                    }
                    val activePillRim = Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = if (glass.isDark) 0.38f else 0.92f),
                            Color.White.copy(alpha = if (glass.isDark) 0.08f else 0.25f)
                        )
                    )
                    Box(
                        modifier = Modifier
                            .offset(x = indicatorX)
                            .width(tabWidth)
                            .fillMaxHeight()
                            .clip(pillShape)
                            .background(activePillFill)
                            .border(0.85.dp, activePillRim, pillShape)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    primaryTabs.forEach { tab ->
                        val selected = currentRoute == tab.route
                        val tint by animateColorAsState(
                            targetValue = if (selected) glass.accent else {
                                if (glass.isDark) Color(0xFFD1D1D6) else Color(0xFF3A3A3C)
                            },
                            animationSpec = tween(180),
                            label = "dock_tab_tint"
                        )

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(pillShape)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) { onSelectDestination(tab) }
                                .testTag("bottom_dock_${tab.route}"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = tab.label,
                                tint = tint,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.5.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    letterSpacing = 0.1.sp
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
    }
}

/**
 * Authentic iOS 26 Liquid Glass Switch inspired by Apple's optical droplet toggles:
 * - Idle: clean elongated white satin pill thumb on a refined capsule track.
 * - Pressed, dragged, or toggling: the thumb smoothly expands and morphs into a
 *   crystal-clear transparent Liquid Glass lens droplet so the colored accent track
 *   refracts visibly underneath its curved specular rim.
 */
@Composable
fun LiquidGlassSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    activeColor: Color? = null
) {
    val glass = LocalGlassPalette.current
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(if (checked) 1f else 0f) }
    var pulseGlass by remember { mutableStateOf(false) }

    LaunchedEffect(checked) {
        if (!isDragging) {
            dragFraction = if (checked) 1f else 0f
            pulseGlass = true
            delay(280L)
            pulseGlass = false
        }
    }

    val isLiquidActive = isPressed || isDragging || pulseGlass

    val targetFraction = if (isDragging) dragFraction else if (checked) 1f else 0f
    val animFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "switch_pos"
    )
    val glassMorph by animateFloatAsState(
        targetValue = if (isLiquidActive) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.70f, stiffness = Spring.StiffnessMediumLow),
        label = "switch_glass_morph"
    )

    val resolvedActive = activeColor ?: glass.positive
    val offTrack = if (glass.isDark) Color(0xFF323238) else Color(0xFFD8D8DE)
    val trackColor by animateColorAsState(
        targetValue = if (animFraction > 0.5f) resolvedActive else offTrack,
        animationSpec = tween(180),
        label = "switch_track"
    )

    val trackWidth = 58.dp
    val trackHeight = 28.dp
    val outerWidth = 66.dp
    val outerHeight = 48.dp

    Box(
        modifier = modifier
            .size(width = outerWidth, height = outerHeight)
            .pointerInput(checked) {
                detectHorizontalDragGestures(
                    onDragStart = {
                        isDragging = true
                        dragFraction = if (checked) 1f else 0f
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        val travelPx = (trackWidth - 30.dp).toPx().coerceAtLeast(1f)
                        dragFraction = (dragFraction + dragAmount / travelPx).coerceIn(0f, 1f)
                    },
                    onDragEnd = {
                        val next = dragFraction >= 0.5f
                        isDragging = false
                        if (next != checked) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onCheckedChange(next)
                        }
                    },
                    onDragCancel = {
                        isDragging = false
                        dragFraction = if (checked) 1f else 0f
                    }
                )
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Switch
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCheckedChange(!checked)
            },
        contentAlignment = Alignment.Center
    ) {
        // Track capsule + internal active accent beam that shines visibly through the crystal lens
        Canvas(
            modifier = Modifier.size(width = trackWidth, height = trackHeight)
        ) {
            val r = size.height / 2f
            // Base track
            drawRoundRect(
                color = trackColor,
                cornerRadius = CornerRadius(r, r)
            )
            // Subtle inner recessed top shadow on track
            drawRoundRect(
                brush = Brush.verticalGradient(
                    listOf(Color.Black.copy(alpha = 0.14f), Color.Transparent)
                ),
                cornerRadius = CornerRadius(r, r)
            )
            // Vivid inner accent core beam (visible refracting inside the transparent glass droplet!)
            if (glassMorph > 0.05f && animFraction > 0.05f) {
                val beamH = size.height * 0.28f
                val beamY = (size.height - beamH) / 2f
                val beamW = (size.width * (0.28f + 0.62f * animFraction)).coerceAtMost(size.width - 7.dp.toPx())
                drawRoundRect(
                    color = resolvedActive.copy(alpha = 0.90f * glassMorph),
                    topLeft = Offset(3.5.dp.toPx(), beamY),
                    size = Size(beamW, beamH),
                    cornerRadius = CornerRadius(beamH / 2f, beamH / 2f)
                )
            }
        }

        // Morphing Thumb: satin white oval at rest -> expanded crystal Liquid Glass droplet overflowing track when active
        val thumbW = (30f + 9f * glassMorph).dp
        val thumbH = (22f + 12f * glassMorph).dp
        val maxTravelDp = trackWidth - thumbW - 4.dp
        val startOffsetDp = -(trackWidth / 2) + (thumbW / 2) + 2.dp
        val thumbCenterX = startOffsetDp + maxTravelDp * animFraction
        val thumbShape = RoundedCornerShape(50)

        Box(
            modifier = Modifier
                .offset { IntOffset(thumbCenterX.roundToPx(), 0) }
                .size(width = thumbW, height = thumbH)
                .shadow(
                    elevation = (3f + 6f * glassMorph).dp,
                    shape = thumbShape,
                    ambientColor = Color.Black.copy(alpha = 0.26f),
                    spotColor = Color.Black.copy(alpha = 0.24f)
                )
                .clip(thumbShape)
        ) {
            // Core fill fades from solid pure white (0.98) to crystal transparent glass (0.18) when morphed
            val centerAlpha = 0.98f - 0.80f * glassMorph
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(Color.White.copy(alpha = centerAlpha))
            )

            // Optical Liquid Glass lens highlights & edge refraction drawn when morphed
            Canvas(modifier = Modifier.matchParentSize()) {
                val corner = CornerRadius(size.height / 2f, size.height / 2f)

                // Top specular glass reflection arc
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        0.0f to Color.White.copy(alpha = 0.92f),
                        0.32f to Color.White.copy(alpha = 0.30f * glassMorph),
                        0.72f to Color.Transparent,
                        1.0f to Color.White.copy(alpha = 0.78f * glassMorph)
                    ),
                    cornerRadius = corner
                )

                // Subtle lateral optical refraction edge shadow (gives that unmistakable thick glass lens depth!)
                if (glassMorph > 0.05f) {
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            0.0f to Color.Black.copy(alpha = 0.16f * glassMorph),
                            0.18f to Color.Transparent,
                            0.82f to Color.Transparent,
                            1.0f to Color.Black.copy(alpha = 0.16f * glassMorph)
                        ),
                        cornerRadius = corner
                    )
                    // Bright crisp outer crystal rim
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            0.0f to Color.White.copy(alpha = 0.95f * glassMorph),
                            0.5f to Color.White.copy(alpha = 0.35f * glassMorph),
                            1.0f to Color.White.copy(alpha = 0.90f * glassMorph)
                        ),
                        cornerRadius = corner,
                        style = Stroke(width = 1.4.dp.toPx())
                    )
                }
            }
        }
    }
}

/**
 * Minimal Apple-inspired navigation header with clean typography and floating circular glass controls.
 */
@Composable
fun LiquidGlassTopBar(
    title: String,
    subtitle: String? = null,
    onOpenDrawer: () -> Unit,
    showDrawerButton: Boolean = true,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {}
) {
    val glass = LocalGlassPalette.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showDrawerButton) {
            LiquidGlassIconButton(
                icon = Icons.Rounded.Menu,
                contentDescription = stringResource(R.string.cd_open_drawer),
                onClick = onOpenDrawer,
                modifier = Modifier.testTag("drawer_menu_button")
            )
            Spacer(modifier = Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.4).sp
                ),
                color = glass.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = glass.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            content = actions
        )
    }
}

@Composable
fun LiquidGlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color? = null,
    size: Dp = 42.dp
) {
    val glass = LocalGlassPalette.current
    Box(
        modifier = modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = glass.glassSurface,
            border = BorderStroke(0.6.dp, glass.specularTopBorder),
            modifier = Modifier.size(size)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = tint ?: glass.textPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

/**
 * Authentic Apple-style modal sheet dialog with Cancel | Title | Save header bar.
 */
@Composable
fun AppleSheetDialog(
    title: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    confirmLabel: String = "Save",
    confirmTestTag: String? = null,
    leadingExtra: @Composable (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val glass = LocalGlassPalette.current
    val shape = RoundedCornerShape(28.dp)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(glass.glassDrawerSurface)
                    .border(0.75.dp, glass.specularTopBorder, shape)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel", style = MaterialTheme.typography.titleMedium, color = glass.textSecondary)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = glass.textPrimary
                        )
                        leadingExtra?.invoke()
                    }
                    TextButton(
                        onClick = onConfirm,
                        modifier = if (confirmTestTag != null) Modifier.testTag(confirmTestTag) else Modifier
                    ) {
                        Text(
                            confirmLabel,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = glass.accent
                        )
                    }
                }
                HorizontalDivider(color = glass.hairlineDivider)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    content = content
                )
            }
        }
    }
}

@Composable
fun LiquidGlassSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    trailing: @Composable (() -> Unit)? = null
) {
    val glass = LocalGlassPalette.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(
                letterSpacing = 1.1.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = glass.textTertiary
        )
        trailing?.invoke()
    }
}

@Composable
fun EmptyGlassState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassPalette.current
    LiquidGlassCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(30.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(glass.accentSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = glass.accent,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = glass.textPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = glass.textSecondary
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(18.dp))
                LiquidGlassPill(
                    text = actionLabel,
                    selected = true,
                    onClick = onAction
                )
            }
        }
    }
}

@Composable
fun DevouementBrandEmblem(
    size: Dp = 88.dp,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassPalette.current
    val shape = RoundedCornerShape(size * 0.26f)
    Box(
        modifier = modifier
            .size(size)
            .shadow(
                elevation = 14.dp,
                shape = shape,
                ambientColor = glass.shadowColor,
                spotColor = glass.shadowColor
            )
            .clip(shape)
            .border(
                width = 0.8.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (glass.isDark) 0.42f else 0.9f),
                        Color.White.copy(alpha = 0.08f)
                    )
                ),
                shape = shape
            ),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_app_icon_fg_1796549356982),
            contentDescription = stringResource(R.string.cd_brand_logo),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = Color.White.copy(alpha = 0.10f),
                radius = this.size.minDimension * 0.42f,
                center = Offset(this.size.width * 0.28f, this.size.height * 0.18f),
                style = Stroke(width = 0.8.dp.toPx())
            )
        }
    }
}

@Composable
fun DevouementWordmark(
    fontSizeSp: Float = 22f,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassPalette.current
    Text(
        text = stringResource(R.string.brand_wordmark),
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.Light,
        fontSize = fontSizeSp.sp,
        letterSpacing = (fontSizeSp * 0.28f).sp,
        color = glass.textPrimary,
        modifier = modifier
    )
}
