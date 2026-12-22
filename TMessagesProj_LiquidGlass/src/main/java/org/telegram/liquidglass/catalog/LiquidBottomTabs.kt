package org.telegram.liquidglass.catalog

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.spring
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastCoerceIn
import androidx.compose.ui.util.fastRoundToInt
import androidx.compose.ui.util.lerp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import org.telegram.liquidglass.glassOuterShadow
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import com.kyant.shapes.Capsule
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sign

@Composable
fun LiquidBottomTabs(
    selectedTabIndex: () -> Int,
    onTabSelected: (index: Int) -> Unit,
    backdrop: Backdrop,
    tabsCount: Int,
    modifier: Modifier = Modifier,
    accentColor: Color = Color.Unspecified,
    stiffness: Float = 1000f,
    blurs: Boolean = true,
    refracts: Boolean = true,
    containerColor: Color = Color.Unspecified,
    isLightTheme: Boolean = !isSystemInDarkTheme(),
    barHeight: Dp = 64f.dp,
    // How much the pressed drop grows on each axis; unspecified is the catalog's 78/56 scale,
    // made for icons: a drop as wide as a word would grow by tens of dp sideways
    dropGrowth: Dp = Dp.Unspecified,
    dropLensHeight: Dp = 10f.dp,
    dropLensAmount: Dp = 14f.dp,
    dropChromaticAberration: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    val indicatorHeight = barHeight - 8f.dp
    @Suppress("NAME_SHADOWING")
    val accentColor =
        if (accentColor.isSpecified) accentColor
        else if (isLightTheme) Color(0xFF0088FF)
        else Color(0xFF0091FF)
    // Своя заливка нужна, когда размытия нет: сквозь родные 0.4 просвечивал бы
    // список, и капсула перестала бы читаться как отдельная поверхность
    @Suppress("NAME_SHADOWING")
    val containerColor =
        if (containerColor.isSpecified) containerColor
        else if (isLightTheme) Color(0xFFFAFAFA).copy(0.4f)
        else Color(0xFF121212).copy(0.4f)

    val tabsBackdrop = rememberLayerBackdrop()

    BoxWithConstraints(
        modifier,
        contentAlignment = Alignment.CenterStart
    ) {
        val density = LocalDensity.current
        val tabWidth = with(density) {
            (constraints.maxWidth.toFloat() - 8f.dp.toPx()) / tabsCount
        }
        val lensWidth = with(density) { tabWidth.coerceAtLeast(0f).toDp() }
        // Never make a narrow-cell lens taller than it is wide.
        val lensHeight = minOf(lensWidth, indicatorHeight)

        val offsetAnimation = remember { Animatable(0f) }
        val panelOffset by remember(density, constraints.maxWidth) {
            derivedStateOf {
                val fraction = (offsetAnimation.value / constraints.maxWidth).fastCoerceIn(-1f, 1f)
                with(density) {
                    4f.dp.toPx() * fraction.sign * EaseOut.transform(abs(fraction))
                }
            }
        }

        val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
        val animationScope = rememberCoroutineScope()
        var currentIndex by remember(selectedTabIndex) {
            mutableIntStateOf(selectedTabIndex())
        }
        // Drag handling lives on the stationary bar, not the moving lens.
        val dampedDragAnimation = remember(animationScope, tabsCount, stiffness) {
            DampedDragAnimation(
                animationScope = animationScope,
                initialValue = selectedTabIndex().toFloat(),
                valueRange = 0f..(tabsCount - 1).toFloat(),
                visibilityThreshold = 0.001f,
                initialScale = 1f,
                pressedScale = DROP_PRESSED_SCALE,
                stiffness = stiffness,
                onDragStarted = {},
                onDragStopped = {},
                onDrag = { _, _ -> }
            )
        }
        LaunchedEffect(selectedTabIndex) {
            snapshotFlow { selectedTabIndex() }
                .collectLatest { index ->
                    currentIndex = index
                }
        }
        LaunchedEffect(dampedDragAnimation) {
            snapshotFlow { currentIndex }
                .drop(1)
                .collectLatest { index ->
                    dampedDragAnimation.animateToValue(index.toFloat())
                    onTabSelected(index)
                }
        }

        val interactiveHighlight = remember(animationScope, isLtr, tabWidth, dampedDragAnimation) {
            InteractiveHighlight(
                animationScope = animationScope,
                position = { size, offset ->
                    Offset(
                        if (isLtr) (dampedDragAnimation.value + 0.5f) * tabWidth + panelOffset
                        else size.width - (dampedDragAnimation.value + 0.5f) * tabWidth + panelOffset,
                        size.height / 2f
                    )
                }
            )
        }

        Box(
            modifier = Modifier.fillMaxSize()
                // Observe presses without consuming them, so taps and long presses stay on the tabs.
                .pointerInput(interactiveHighlight) {
                    awaitEachGesture {
                        val down = awaitFirstDown(false, PointerEventPass.Initial)
                        interactiveHighlight.press(down.position)
                        try {
                            var pressed: Boolean
                            do {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                val pointer = event.changes.firstOrNull { it.id == down.id }
                                if (pointer != null) interactiveHighlight.move(pointer.position)
                                pressed = pointer?.pressed == true
                            } while (pressed)
                        } finally {
                            interactiveHighlight.release()
                        }
                    }
                }
                .pointerInput(tabsCount, tabWidth, isLtr) {
                    var dragIndex = selectedTabIndex().toFloat()
                    var dragging = false
                    fun updateDrag(position: Offset) {
                        if (tabWidth <= 0f) return
                        dragIndex = BottomTabGeometry.logicalPosition(
                            position.x, 4f.dp.toPx(), panelOffset, tabWidth, tabsCount, isLtr
                        )
                        dampedDragAnimation.snapToValue(dragIndex)
                    }
                    fun finish(cancelled: Boolean) {
                        if (!dragging) return
                        dragging = false
                        animationScope.launch { offsetAnimation.animateTo(0f, spring(1f, 300f, 0.5f)) }
                        val confirmed = selectedTabIndex().coerceIn(0, tabsCount - 1)
                        if (cancelled) {
                            dampedDragAnimation.animateToValue(confirmed.toFloat())
                        } else {
                            val target = dragIndex.fastRoundToInt().fastCoerceIn(0, tabsCount - 1)
                            if (target == currentIndex) {
                                dampedDragAnimation.animateToValue(target.toFloat())
                            } else {
                                currentIndex = target
                            }
                        }
                    }
                    try {
                        detectHorizontalDragGestures(
                            onDragStart = { position ->
                                dragging = true
                                dampedDragAnimation.press()
                                updateDrag(position)
                            },
                            onDragEnd = { finish(false) },
                            onDragCancel = { finish(true) }
                        ) { change, amount ->
                            updateDrag(change.position)
                            animationScope.launch { offsetAnimation.snapTo(offsetAnimation.value + amount) }
                            change.consume()
                        }
                    } finally {
                        finish(true)
                    }
                },
            contentAlignment = Alignment.CenterStart
        ) {
            Row(
                Modifier
                    .graphicsLayer {
                        translationX = panelOffset
                    }
                    .clip(Capsule())
                    .then(interactiveHighlight.modifier)
                    .height(barHeight)
                    .fillMaxWidth()
                    .padding(4f.dp),
                verticalAlignment = Alignment.CenterVertically,
                content = content
            )

            CompositionLocalProvider(
                LocalLiquidBottomTabScale provides {
                    lerp(1f, 1.2f, dampedDragAnimation.pressProgress)
                }
            ) {
                Row(
                    Modifier
                        .clearAndSetSemantics {}
                        .alpha(0f)
                        .layerBackdrop(tabsBackdrop)
                        .graphicsLayer {
                            translationX = panelOffset
                        }
                        .drawBackdrop(
                            backdrop = backdrop,
                            shadow = glassOuterShadow(),
                            shape = { Capsule() },
                            effects = {
                                val progress = dampedDragAnimation.pressProgress
                                if (blurs) {
                                    vibrancy()
                                    blur(8f.dp.toPx())
                                }
                                if (refracts) {
                                    lens(
                                        24f.dp.toPx() * progress,
                                        24f.dp.toPx() * progress,
                                        depthEffect = true
                                    )
                                }
                            },
                            highlight = {
                                val progress = dampedDragAnimation.pressProgress
                                Highlight.Default.copy(alpha = progress)
                            },
                            onDrawSurface = { drawRect(containerColor) }
                        )
                        .clip(Capsule())
                        .then(interactiveHighlight.modifier)
                        .height(indicatorHeight)
                        .fillMaxWidth()
                        .padding(horizontal = 4f.dp)
                        .graphicsLayer(colorFilter = ColorFilter.tint(accentColor)),
                    verticalAlignment = Alignment.CenterVertically,
                    content = content
                )
            }

            Box(
                Modifier
                    .padding(horizontal = 4f.dp)
                    .graphicsLayer {
                        translationX = BottomTabGeometry.lensTranslation(
                            dampedDragAnimation.value, tabWidth, size.width, panelOffset, isLtr
                        )
                    }
                    .drawBackdrop(
                        backdrop = rememberCombinedBackdrop(backdrop, tabsBackdrop),
                        shape = { Capsule() },
                        effects = {
                            // Слой у капли остаётся при любом уровне: в нём лежит ряд
                            // иконок, подкрашенных акцентом, и только благодаря ему
                            // иконка под каплей меняет цвет. Считается тут лишь
                            // преломление, его и снимаем
                            if (refracts) {
                                val progress = dampedDragAnimation.pressProgress
                                lens(
                                    dropLensHeight.toPx() * progress,
                                    dropLensAmount.toPx() * progress,
                                    chromaticAberration = dropChromaticAberration
                                )
                            }
                        },
                        highlight = {
                            val progress = dampedDragAnimation.pressProgress
                            Highlight.Default.copy(alpha = progress)
                        },
                        shadow = glassOuterShadow {
                            val progress = dampedDragAnimation.pressProgress
                            Shadow(alpha = progress)
                        },
                        innerShadow = {
                            val progress = dampedDragAnimation.pressProgress
                            InnerShadow(
                                radius = 8f.dp * progress,
                                alpha = progress
                            )
                        },
                        layerBlock = {
                            val uniformScale = if (!dropGrowth.value.isNaN()) {
                                1f + dropGrowth.toPx() / size.width *
                                    (dampedDragAnimation.scaleX - 1f) / (DROP_PRESSED_SCALE - 1f)
                            } else {
                                dampedDragAnimation.scaleX
                            }
                            scaleX = uniformScale
                            scaleY = uniformScale
                        },
                        onDrawSurface = {
                            val progress = dampedDragAnimation.pressProgress
                            drawRect(
                                if (isLightTheme) Color.Black.copy(0.1f)
                                else Color.White.copy(0.1f),
                                alpha = 1f - progress
                            )
                            drawRect(Color.Black.copy(alpha = 0.03f * progress))
                        }
                    )
                    .width(lensWidth)
                    .height(lensHeight)
            )
        }
    }
}

private const val DROP_PRESSED_SCALE = 78f / 56f
