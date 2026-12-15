package com.kamyab.liquidglass.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kamyab.liquidglass.core.LiquidGlassSurface
import com.kamyab.liquidglass.theme.LiquidGlassPresets
import com.kamyab.liquidglass.theme.LiquidGlassTokens
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/** One destination of [LiquidGlassTabBar]. [icon] receives the tint it should draw with. */
class LiquidGlassTab(
    val label: String,
    val icon: @Composable (tint: Color) -> Unit,
)

/**
 * Dark capsule tab bar whose selected tab is a liquid-glass lens. The lens is a real
 * [LiquidGlassSurface], so it refracts the host backdrop; place the bar inside a
 * `LiquidGlassBackdrop` content slot.
 *
 * The lens behaves like a drop of liquid: it springs between tabs with overshoot, stretches
 * toward its destination while travelling, swells under the finger, and can be dragged.
 */
@Composable
fun LiquidGlassTabBar(
    tabs: List<LiquidGlassTab>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    tokens: LiquidGlassTokens = LiquidGlassPresets.Clear,
) {
    require(tabs.isNotEmpty()) { "tabs must not be empty" }
    val count = tabs.size
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val position = remember { Animatable(selectedIndex.coerceIn(0, count - 1).toFloat()) }
    var dragging by remember { mutableStateOf(false) }
    var pressed by remember { mutableStateOf(false) }
    var trackWidthPx by remember { mutableFloatStateOf(0f) }
    val press by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = 420f),
        label = "tabPress",
    )

    val liquid = spring<Float>(dampingRatio = 0.56f, stiffness = 260f)
    LaunchedEffect(selectedIndex) {
        if (!dragging) position.animateTo(selectedIndex.coerceIn(0, count - 1).toFloat(), liquid)
    }

    fun select(index: Int) {
        val clamped = index.coerceIn(0, count - 1)
        if (clamped != selectedIndex) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onSelect(clamped)
    }

    val trackHeight = 60.dp
    val lensHeightPx = with(density) { 86.dp.toPx() }
    val lensExtraPx = with(density) { 18.dp.toPx() }
    fun itemWidth() = if (count == 0) 0f else trackWidthPx / count
    // Stretch grows with distance still to travel, so the lens elongates toward its target.
    fun stretch(): Float {
        val gap = abs(position.value - selectedIndex).coerceAtMost(2f)
        return if (dragging) 0.12f else (gap * 0.45f).coerceAtMost(0.55f)
    }
    fun lensWidth() = (itemWidth() + lensExtraPx) * (1f + 0.42f * stretch() + 0.07f * press)
    fun lensHeight() = lensHeightPx * (1f - 0.12f * stretch() + 0.05f * press)

    val shownIndex by remember {
        derivedStateOf { position.value.roundToInt().coerceIn(0, count - 1) }
    }

    Box(modifier.fillMaxWidth().height(90.dp), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(trackHeight)
                .shadow(16.dp, CircleShape)
                .background(Color(0xFF0A0A0B), CircleShape)
                .onSizeChanged { trackWidthPx = it.width.toFloat() }
                .pointerInput(count) {
                    detectTapGestures(
                        onPress = {
                            pressed = true
                            tryAwaitRelease()
                            pressed = false
                        },
                        onTap = { offset -> select((offset.x / itemWidth()).toInt()) },
                    )
                }
                .pointerInput(count) {
                    fun settle() {
                        dragging = false
                        pressed = false
                        val target = position.value.roundToInt().coerceIn(0, count - 1)
                        select(target)
                        scope.launch { position.animateTo(target.toFloat(), liquid) }
                    }
                    detectHorizontalDragGestures(
                        onDragStart = { dragging = true; pressed = true },
                        onDragEnd = { settle() },
                        onDragCancel = { settle() },
                        onHorizontalDrag = { change, dx ->
                            change.consume()
                            val w = itemWidth().coerceAtLeast(1f)
                            scope.launch {
                                position.snapTo((position.value + dx / w).coerceIn(0f, (count - 1).toFloat()))
                            }
                        },
                    )
                },
        ) {
            Row(Modifier.fillMaxSize()) {
                tabs.forEachIndexed { i, tab ->
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .semantics {
                                role = Role.Tab
                                selected = i == selectedIndex
                                contentDescription = tab.label
                                onClick { select(i); true }
                            }
                            .graphicsLayer {
                                // Dim icon fades out as the lens covers it.
                                alpha = (abs(position.value - i) / 0.8f).coerceIn(0f, 1f)
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        tab.icon(Color.White.copy(alpha = 0.42f))
                    }
                }
            }
        }

        // Liquid lens. Offset is applied outside the sizing layout so both read the same state.
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .offset {
                    val x = (position.value + 0.5f) * itemWidth() - lensWidth() / 2f
                    IntOffset(x.roundToInt(), 0)
                }
                .layout { measurable, _ ->
                    val w = lensWidth().roundToInt().coerceAtLeast(1)
                    val h = lensHeight().roundToInt().coerceAtLeast(1)
                    val placeable = measurable.measure(Constraints.fixed(w, h))
                    layout(w, h) { placeable.place(0, 0) }
                },
        ) {
            LiquidGlassSurface(
                Modifier.fillMaxSize(),
                RoundedCornerShape(30.dp),
                tokens.copy(elevation = 10.dp),
            ) {
                val ink = Color(0xFF0A0A0B)
                Box(
                    Modifier.fillMaxSize().background(
                        Brush.radialGradient(
                            0f to ink.copy(alpha = 0.92f),
                            0.6f to ink.copy(alpha = 0.78f),
                            1f to ink.copy(alpha = 0f),
                        ),
                    ),
                    contentAlignment = Alignment.Center,
                ) {
                    Crossfade(targetState = shownIndex, label = "tabLensContent") { index ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            tabs[index].icon(Color.White)
                            Text(tabs[index].label, color = Color.White, fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }
}
